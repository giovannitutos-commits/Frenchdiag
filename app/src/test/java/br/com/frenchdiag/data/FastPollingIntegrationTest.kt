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
class FastPollingIntegrationTest {
    private fun waitFor(condition:()->Boolean) {
        val deadline=System.currentTimeMillis()+15000
        while(System.currentTimeMillis()<deadline){Shadows.shadowOf(Looper.getMainLooper()).idleFor(10,java.util.concurrent.TimeUnit.MILLISECONDS);if(condition())return;Thread.sleep(5)}
        assertTrue("Expected serial telemetry requests",condition())
    }
    @Test fun actualModelSwitchesExclusiveViewportAndRecordsOnlyActiveConsumers() {
        val app=RuntimeEnvironment.getApplication();app.getSharedPreferences("settings",0).edit().clear().commit()
        val commands=CopyOnWriteArrayList<String>();val server=ServerSocket(0)
        val supported=setOf(5,12,13,15,16,17)
        val mask=supported.fold(0L){value,pid->value or (1L shl (32-pid))}
        val worker=thread(isDaemon=true){try{server.accept().use{socket->
            val input=socket.getInputStream();val line=StringBuilder()
            while(true){val c=input.read();if(c<0)break
                if(c==13){val cmd=line.toString();line.clear();commands+=cmd
                    val reply=when(cmd){
                        "ATZ"->"ELM fixture";"ATDPN"->"A6";"0100"->"4100%08X".format(mask)
                        "010C"->"410C0C80";"0105"->"41057D";"010D"->"410D00"
                        "010F"->"410F40";"0110"->"41100064";"0111"->"411110"
                        else->if(cmd.startsWith("AT"))"OK"else"NO DATA"
                    }
                    socket.getOutputStream().write((reply+"\r>").toByteArray());socket.getOutputStream().flush()
                }else line.append(c.toChar())
            }
        }}catch(_:Exception){}}
        val model=DashboardModel(app)
        try {
            model.saveSettings("Escuro",false,"127.0.0.1",server.localPort.toString(),2000,false)
            model.setParameterVisible("0F",true);model.connect(wifi=true)
            waitFor{commands.count{it=="010C"}>=32}
            val first=commands.toList()
            assertTrue(first.count{it=="010F"}>first.count{it=="0110"}*2)
            assertTrue(first.containsAll(listOf("0105","010F")));assertFalse(first.any{it in listOf("010D","0110","0111")})
            assertEquals(800.0,model.state.value.values["0C"]!!,.001)
            val start=commands.size
            model.setParameterVisible("0F",false);model.setParameterVisible("0D",true)
            waitFor{commands.size-start>=100}
            val changed=commands.drop(start)
            assertTrue(changed.contains("010D"));assertFalse(changed.drop(3).contains("010F"))
            assertTrue(model.state.value.connected)
            assertTrue(model.state.value.trace.isEmpty());assertTrue(java.io.File(app.filesDir,"sessions").listFiles().orEmpty().isEmpty())
            model.setRecording(true);model.setTraceEnabled(true)
            waitFor{model.state.value.samples>0 && model.state.value.trace.isNotEmpty() && model.state.value.sessions.isNotEmpty()}
            assertTrue(model.state.value.sessions.isNotEmpty())
            model.setRecording(false);model.setTraceEnabled(false)
            val files=java.io.File(app.filesDir,"sessions").listFiles().orEmpty().associate{it.name to it.length()}
            val end=commands.size;waitFor{commands.size>end+20}
            assertEquals(files,java.io.File(app.filesDir,"sessions").listFiles().orEmpty().associate{it.name to it.length()})
            assertTrue(model.state.value.trace.isEmpty());assertTrue(model.state.value.connected)
        }finally{model.onAppBackgrounded();server.close();worker.join(500)}
    }
}
