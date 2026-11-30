package br.com.frenchdiag.data
import android.os.Looper
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
class AutomaticDtcIntegrationTest {
    private fun waitFor(condition:()->Boolean){val end=System.currentTimeMillis()+25000;while(System.currentTimeMillis()<end){Shadows.shadowOf(Looper.getMainLooper()).idleFor(10,java.util.concurrent.TimeUnit.MILLISECONDS);if(condition())return;Thread.sleep(10)};assertTrue("Expected automatic DTC state",condition())}
    private fun session(psa:Boolean,block:(DashboardModel,AtomicReference<String>,CopyOnWriteArrayList<String>)->Unit) {
        val app=RuntimeEnvironment.getApplication();app.getSharedPreferences("settings",0).edit().clear().commit()
        val response=AtomicReference(if(psa)"5700"else"4300");val commands=CopyOnWriteArrayList<String>();val server=ServerSocket(0)
        fun encodeBlock(size:Int,speed:Boolean=false):String {val b=ByteArray(size);b[0]=0x61;b[1]=0xFF.toByte();b[2]=0x09;b[3]=0xC4.toByte();b[4]=0x91.toByte();if(speed)b[8]=50;return b.joinToString(""){"%02X".format(it.toInt() and 255)}}
        val worker=thread(isDaemon=true){try{server.accept().use{socket->val input=socket.getInputStream();val line=StringBuilder();while(true){val c=input.read();if(c<0)break;if(c==13){val cmd=line.toString();line.clear();commands+=cmd
            val raw=when(cmd){"ATZ"->"ELM fixture";"81"->"C1";"1003"->"5003003201F4";"10C0"->"7F1012";"3E","3E00"->"7E00";"ATDPN"->"A6";"0100"->"410008180000";"010C"->"410C2710";"010D"->"410D32";"0105"->"41058C";"21C18001"->encodeBlock(23);"21CA8001"->encodeBlock(39,true);"17FF00","03"->response.get();else->if(cmd.startsWith("AT"))"OK"else"NO DATA"}
            socket.getOutputStream().write((raw+"\r>").toByteArray());socket.getOutputStream().flush()
        }else line.append(c.toChar())}}}catch(_:Exception){}}
        val model=DashboardModel(app)
        try {
            if(psa)model.configureProfile("MED17_4_2",0,"CAN")
            model.configureDtc(DtcAlertSettings(sound=false))
            model.saveSettings("Escuro",false,"127.0.0.1",server.localPort.toString(),500,false)
            model.connect(wifi=true);waitFor{model.state.value.connected && model.state.value.dtcRead}
            assertTrue(model.state.value.codes.isEmpty());assertNull(model.state.value.pendingDtcAlert)
            block(model,response,commands)
        }finally{model.onAppBackgrounded();server.close();worker.join(500)}
    }
    @Test fun movingObdVehicleUpdatesTheListPeriodicallyWithoutManualReadOrWrite()=session(false){model,response,commands->
        assertEquals(50.0,model.state.value.values["0D"]!!,.01)
        assertTrue(model.state.value.values["0C"]!!>0)
        response.set("43010133")
        waitFor{"P0133" in model.state.value.codes}
        val event=model.state.value.pendingDtcAlert!!;assertEquals(listOf("P0133"),event.codes)
        assertTrue(model.consumeDtcAlert(event.id));assertFalse(model.consumeDtcAlert(event.id))
        model.configureDtc(model.state.value.dtcSettings.copy(monitor=false));model.configureDtc(model.state.value.dtcSettings.copy(monitor=true))
        val before=commands.count{it=="03"};waitFor{commands.count{it=="03"}>before};waitFor{!model.state.value.operationBusy}
        assertNull(model.state.value.pendingDtcAlert)
        assertFalse(commands.any{it=="04" || it.startsWith("14") || it.startsWith("30")})
    }
    @Test fun psaReusesDiagnosticBlockAndRetainsValidFaultsOnRejectedReply()=session(true){model,response,commands->
        response.set("5701013328")
        model.configureDtc(model.state.value.dtcSettings.copy(monitor=false));model.configureDtc(model.state.value.dtcSettings.copy(monitor=true))
        waitFor{"P0133" in model.state.value.codes}
        assertTrue(model.state.value.values["0C"]!!>0)
        response.set("57010133")
        model.configureDtc(model.state.value.dtcSettings.copy(monitor=false));model.configureDtc(model.state.value.dtcSettings.copy(monitor=true))
        waitFor{model.state.value.dtcPollError!=null}
        assertEquals(listOf("P0133"),model.state.value.codes);assertNull(model.state.value.error);assertTrue(model.state.value.connected)
        assertFalse(commands.any{it.startsWith("14") || it.startsWith("30") || it=="04"})
    }
}
