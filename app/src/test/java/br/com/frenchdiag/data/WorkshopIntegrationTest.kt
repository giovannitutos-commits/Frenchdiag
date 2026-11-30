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
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
class WorkshopIntegrationTest {
    private fun waitFor(test:()->Boolean) {val deadline=System.currentTimeMillis()+15000;while(System.currentTimeMillis()<deadline){Shadows.shadowOf(Looper.getMainLooper()).idleFor(10,java.util.concurrent.TimeUnit.MILLISECONDS);if(test())return;Thread.sleep(10)};assertTrue("Expected capture result",test())}
    @Test fun liveReportAndFactoryFreezeAreSeparateAndSavedThroughActualTcpSession() {
        val app=RuntimeEnvironment.getApplication();app.getSharedPreferences("settings",0).edit().clear().commit()
        val commands=CopyOnWriteArrayList<String>();val server=ServerSocket(0)
        val worker=thread(isDaemon=true){try{server.accept().use{socket->val input=socket.getInputStream();val b=StringBuilder();while(true){val c=input.read();if(c<0)break;if(c==13){val cmd=b.toString();b.clear();commands+=cmd
            val reply=when(cmd){"ATZ"->"ELM fixture";"ATDPN"->"A6";"0100"->"410008180000";"010C"->"410C0CA8";"010D"->"410D00";"0105"->"41058C";"03"->"43010401";"020200"->"4202000133";"020000"->"42000000100000";"020C00"->"420C001F40";else->if(cmd.startsWith("AT"))"OK"else"NO DATA"}
            socket.getOutputStream().write((reply+"\r>").toByteArray());socket.getOutputStream().flush()
        }else b.append(c.toChar())}}}catch(_:Exception){}}
        val model=DashboardModel(app)
        try {
            model.saveSettings("Escuro",false,"127.0.0.1",server.localPort.toString(),500,false);model.connect(wifi=true);waitFor{model.state.value.connected && model.state.value.values["0C"]!=null}
            model.captureWorkshop("Carro de teste","Antes",true);waitFor{model.state.value.workshop.any{it.source.startsWith("Freeze")} && !model.state.value.operationBusy}
            val freeze=model.state.value.workshop.first();assertEquals(listOf("P0133"),freeze.codes);assertEquals(2000.0,freeze.values.single().value,.001)
            assertEquals(810.0,model.state.value.values["0C"]!!,.001)
            model.captureWorkshop("Carro de teste","Depois",false);waitFor{model.state.value.workshop.size==2}
            val live=model.state.value.workshop.first();assertEquals("Leituras ao vivo",live.source);assertEquals("Fluxo de recirculação de gases insuficiente",live.descriptions["P0401"]);assertTrue(live.values.any{it.value==810.0});assertTrue(commands.containsAll(listOf("020200","020000","020C00","03")))
            val restored=WorkshopStore(java.io.File(app.filesDir,"workshop.json")).load();assertEquals(2,restored.size)
        }finally{model.onAppBackgrounded();server.close();worker.join(500)}
    }
}
