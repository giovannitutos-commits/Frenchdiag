package br.com.frenchdiag.data

import android.os.Looper
import br.com.frenchdiag.FrenchDiagApplication
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
class GaugeLatencyTransportTest {
    @Test fun liveGaugeLoopReadsOnlyItsSharedBlocksOnTheSameConnection(){
        val app=RuntimeEnvironment.getApplication() as FrenchDiagApplication
        app.getSharedPreferences("settings",0).edit().clear().commit()
        val model=app.carRuntime.model
        val server=ServerSocket(0);val commands=CopyOnWriteArrayList<String>()
        val worker=thread(isDaemon=true){try{server.accept().use{socket->
            val line=StringBuilder()
            while(true){val c=socket.getInputStream().read();if(c<0)break
                if(c!=13){line.append(c.toChar());continue}
                val wire=line.toString();line.clear();val cmd=wire.substringBefore(' ');commands+=cmd
                val answer=when {
                    cmd=="ATZ"->"ELM327 fixture"
                    cmd=="ATDPN"->"A6"
                    cmd.startsWith("AT")->"OK"
                    cmd=="81"->"C1"
                    cmd=="1003"->"5003003201F4"
                    cmd=="10C0"->"7F1012"
                    cmd in listOf("3E","3E00")->"7E00"
                    cmd in listOf("21C18001","21C58001","21CB8001")->"61FF"+"00".repeat(64)
                    cmd.startsWith("21") && cmd.endsWith("8001")->{Thread.sleep(200);"NO DATA"}
                    else->"NO DATA"
                }
                socket.getOutputStream().write((answer+"\r>").toByteArray());socket.getOutputStream().flush()
            }
        }}catch(_:Exception){}}
        fun waitFor(check:()->Boolean){val deadline=System.currentTimeMillis()+15000
            while(System.currentTimeMillis()<deadline){Shadows.shadowOf(Looper.getMainLooper()).idleFor(20,TimeUnit.MILLISECONDS);if(check())return;Thread.sleep(10)}
            assertTrue(model.state.value.error ?: "Timed out waiting for gauge packets: $commands",check())
        }
        try{
            waitFor{model.state.value.profiles.any{it.name=="MED17_4_2"}}
            model.markInitialConnectionShown();model.setAutoConnect(false);model.configureProfile("MED17_4_2",0,"CAN")
            model.configureMeters(MeterSettings(listOf(MeterSlot("Revs"),MeterSlot("TurboPress"),MeterSlot(UNIFIED_ADVANCE_KEY))))
            model.configureDtc(DtcAlertSettings(monitor=false));model.setFullShiftVisible(true)
            model.saveSettings("Escuro",false,"127.0.0.1",server.localPort.toString(),1000,false)
            model.connect(wifi=true)
            waitFor{model.state.value.connected && model.state.value.readings["Revs"]?.value!=null}
            val start=commands.size
            waitFor{commands.drop(start).count{it=="21C58001"}>=12}
            val data=commands.drop(start).filter{it.startsWith("21") && it.endsWith("8001") || it.startsWith("17") || it.startsWith("19")}
            assertTrue(data.toString(),data.all{it in setOf("21C18001","21C58001")})
            assertTrue(data.count{it=="21C18001"}>=10)
            assertNotNull(unifiedAdvanceReading(model.state.value,android.os.SystemClock.elapsedRealtime()))
            // Switching to the main screen must stop gauge-only C5 queries on this same connection.
            model.setParameterVisible("OilPress",true);model.setFullShiftVisible(false)
            val mainStart=commands.size
            waitFor{commands.drop(mainStart).count{it=="21CB8001"}>=8}
            val main=commands.drop(mainStart).drop(2).filter{it.startsWith("21") && it.endsWith("8001")}
            assertTrue(main.toString(),main.none{it=="21C58001"})
            assertTrue(main.contains("21CB8001"));assertTrue(main.contains("21C18001"))
            // Even an overlapping main-screen owner cannot leak into the gauge queue.
            model.setFullShiftVisible(true)
            val returnStart=commands.size
            waitFor{commands.drop(returnStart).count{it=="21C58001"}>=8}
            val back=commands.drop(returnStart).drop(2).filter{it.startsWith("21") && it.endsWith("8001")}
            assertTrue(back.toString(),back.all{it in setOf("21C18001","21C58001")})
            model.setParameterVisible("OilPress",false)
            assertTrue(model.state.value.connected);assertEquals(1,commands.count{it=="ATZ"})
        }finally{model.stop();server.close();worker.join(1000)}
    }
}
