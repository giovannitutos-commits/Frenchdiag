package br.com.frenchdiag.data

import android.os.Looper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
class CanBatchIntegrationTest {
    private class Peer(private val reply:(String)->String):AutoCloseable {
        val commands=CopyOnWriteArrayList<String>()
        val server=ServerSocket(0)
        @Volatile private var client:Socket?=null
        private val worker=thread(isDaemon=true){try{server.accept().use{socket->
            client=socket
            val input=socket.getInputStream();val line=StringBuilder();var awaitingInterrupt=false
            while(true) {
                val c=input.read();if(c<0)break
                if(c==' '.code && awaitingInterrupt) {
                    // Delayed batch data must be discarded while recovering the ELM prompt.
                    socket.getOutputStream().write("410CFFFF057D0D32\rSTOPPED\r>".toByteArray())
                    socket.getOutputStream().flush();awaitingInterrupt=false;continue
                }
                if(c==13) {
                    val command=line.toString();line.clear();commands+=command
                    val response=reply(command)
                    if(response=="WAIT_FOR_INTERRUPT"){awaitingInterrupt=true;continue}
                    socket.getOutputStream().write((response+"\r>").toByteArray())
                    socket.getOutputStream().flush()
                }else line.append(c.toChar())
            }
        }}catch(_:Exception){}}
        override fun close(){server.close();client?.close();worker.join(500)}
    }
    private fun waitFor(model:DashboardModel,condition:()->Boolean) {
        val end=System.currentTimeMillis()+15000
        while(System.currentTimeMillis()<end) {
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(10,TimeUnit.MILLISECONDS)
            if(condition())return
            Thread.sleep(5)
        }
        assertTrue(model.state.value.error ?: model.state.value.status,condition())
    }
    private fun obdReply(command:String):String=when(command) {
        "ATZ"->"ELM CAN fixture";"ATDPN"->"A6";"0100"->"410008180000"
        "03"->"4300";"010C"->"410C0C80";"0105"->"41057D";"010D"->"410D32"
        else->if(command.startsWith("AT"))"OK"else if(command.startsWith("01")) {
            val values=mapOf("0C" to "0C80","05" to "7D","0D" to "32")
            "41"+command.drop(2).chunked(2).joinToString(""){it+values.getValue(it)}
        }else"NO DATA"
    }
    @Test fun dashboardPublishesBatchedRpmCoolantAndSpeedFromActualSocket() {
        val app=RuntimeEnvironment.getApplication()
        app.getSharedPreferences("settings",0).edit().clear().commit()
        val model=DashboardModel(app)
        val peer=Peer(::obdReply)
        try {
            model.setFastCommunication(true);model.setAutoConnect(false)
            model.setParameterVisible("0D",true)
            model.saveSettings("Escuro",false,"127.0.0.1",peer.server.localPort.toString(),500,false)
            model.connect(wifi=true)
            waitFor(model){peer.commands.count{it.startsWith("01") && it.length>4}>=4 && model.state.value.fastStatus.contains("agrupadas")}
            assertEquals(800.0,model.state.value.values["0C"]!!,.001)
            assertEquals(85.0,model.state.value.values["05"]!!,.001)
            assertEquals(50.0,model.state.value.values["0D"]!!,.001)
            assertTrue(model.state.value.connected)
            assertTrue(model.state.value.rpmHistory.isNotEmpty())
        }finally{model.stop();peer.close()}
    }
    @Test fun rejectedBatchesRecoverOnSameSocketAndAreNotRetried() {
        val app=RuntimeEnvironment.getApplication()
        app.getSharedPreferences("settings",0).edit().clear().commit()
        val model=DashboardModel(app)
        val peer=Peer{if(it.startsWith("01") && it.length>4)"7F0112"else obdReply(it)}
        try {
            model.setAutoConnect(false);model.setFastCommunication(true)
            model.saveSettings("Escuro",false,"127.0.0.1",peer.server.localPort.toString(),500,false)
            model.connect(wifi=true)
            waitFor(model){model.state.value.fastStatus.contains("indisponível") && peer.commands.count{it=="010C"}>15}
            assertEquals(1,peer.commands.count{it.startsWith("01") && it.length>4})
            assertEquals(1,peer.commands.count{it=="ATZ"})
            assertEquals(800.0,model.state.value.values["0C"]!!,.001)
            assertEquals(85.0,model.state.value.values["05"]!!,.001)
            assertTrue(model.state.value.connected)
        }finally{model.stop();peer.close()}
    }
    @Test fun psaSessionBatchesUdsDidsButKeepsOtherCommandsIndividual()=runBlocking {
        val app=RuntimeEnvironment.getApplication();val catalog=PsaCatalog(app)
        val profile=catalog.profiles.first{it.name=="MED17_4_4v2"}
        val commands=listOf("22D400","22D40A")
        val groups=commands.associateWith{command->profile.usable.filter{it.command==command}}
        val data=mapOf("D400" to "0320","D40A" to "0064")
        val peer=Peer{wire->val c=wire.substringBefore(' ');when {
            c.startsWith("AT")->"OK";c=="81"->"C1";c=="1003"->"5003003201F4";c=="10C0"->"7F1012"
            c.startsWith("3E")->"7E00"
            c.startsWith("22")->"62"+c.drop(2).chunked(4).joinToString(""){it+data.getValue(it)}
            else->"NO DATA"
        }}
        val elm=ElmClient(app){ }
        try {
            elm.connectWifi("127.0.0.1",peer.server.localPort)
            val session=PsaSession(elm,catalog);session.setup(0,"CAN");session.configureFast(true)
            repeat(2){commands.forEach{session.telemetry(it,groups.getValue(it))}}
            val responses=session.telemetryBatch(groups)
            assertTrue(peer.commands.contains("22D400D40A"))
            assertEquals("62D4000320",responses["22D400"])
            assertEquals("62D40A0064",responses["22D40A"])
            assertTrue(session.fastStatus.contains("agrupadas"))
            assertFalse(peer.commands.any{it.startsWith("1003") && it!="1003"})
        }finally{elm.close();peer.close()}
    }
    @Test fun timedOutBatchMustRecoverPromptBeforeIndividualRetryAndDiscardDelayedData() {
        val app=RuntimeEnvironment.getApplication()
        app.getSharedPreferences("settings",0).edit().clear().commit()
        val model=DashboardModel(app)
        val peer=Peer{if(it.startsWith("01") && it.length>4)"WAIT_FOR_INTERRUPT"else obdReply(it)}
        try {
            model.setAutoConnect(false);model.setFastCommunication(true)
            model.saveSettings("Escuro",false,"127.0.0.1",peer.server.localPort.toString(),500,false)
            model.connect(wifi=true)
            waitFor(model){model.state.value.fastStatus.contains("indisponível") && peer.commands.count{it=="010C"}>15}
            assertEquals(1,peer.commands.count{it=="ATZ"})
            assertEquals(1,peer.commands.count{it.startsWith("01") && it.length>4})
            assertEquals(800.0,model.state.value.values["0C"]!!,.001)
            assertTrue(model.state.value.rpmHistory.all{it==800f})
            assertTrue(model.state.value.connected)
        }finally{model.stop();peer.close()}
    }
    @Test fun med1742CatalogUsesSevenSharedLocalBlocksAndDoesNotQualifyForDidBatching() {
        val profile=PsaCatalog(RuntimeEnvironment.getApplication()).profiles.first{it.name=="MED17_4_2"}
        val telemetry=profile.usable.filter{!it.command.startsWith("17")}
        assertEquals(61,telemetry.size)
        assertEquals(7,telemetry.map{it.command}.distinct().size)
        assertTrue(telemetry.all{it.command.startsWith("21")})
        val reader=CanReadBatch("22")
        assertFalse(reader.canCombine(telemetry.map{CanReadRequest(it.command)}.distinct().take(2)))
    }
}
