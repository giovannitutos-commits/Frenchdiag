package br.com.frenchdiag.data

import android.os.Looper
import android.os.SystemClock
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
class MedV2TelemetryIntegrationTest {
    private fun waitFor(condition:()->Boolean){val end=System.currentTimeMillis()+15000;while(System.currentTimeMillis()<end){Shadows.shadowOf(Looper.getMainLooper()).idleFor(10,java.util.concurrent.TimeUnit.MILLISECONDS);if(condition())return;Thread.sleep(10)};assertTrue("Expected MED17.4.4v2 readings",condition())}
    private fun session(unsupported:Boolean,legacyPref:Boolean?=null,initialSelector:Int=0,verify:(DashboardModel,AtomicInteger,CopyOnWriteArrayList<String>)->Unit) {
        val app=RuntimeEnvironment.getApplication();app.getSharedPreferences("settings",0).edit().clear().commit();if(legacyPref!=null)app.getSharedPreferences("settings",0).edit().putBoolean("transmissionAutomatic",legacyPref).commit()
        val profile=PsaCatalog(app).profiles.first{it.name=="MED17_4_4v2"};val groups=profile.usable.groupBy{it.command}
        val commands=CopyOnWriteArrayList<String>();val selector=AtomicInteger(initialSelector);val server=ServerSocket(0)
        val worker=thread(isDaemon=true){try{server.accept().use{socket->val input=socket.getInputStream();val line=StringBuilder();while(true){val c=input.read();if(c<0)break;if(c==13){val cmd=line.toString();line.clear();commands+=cmd
            val reply=when {
                cmd=="ATZ"->"ELM fixture"
                cmd.startsWith("AT")->"OK"
                cmd=="81"->"C1"
                cmd=="1003"->"5003003201F4"
                cmd=="10C0"->"7F1012"
                cmd=="22D4E7"->if(unsupported)"7F2231"else"62D4E7%02X".format(selector.get())
                cmd in setOf("3E00","3E")->"7E00"
                cmd=="190226"->"5902FF"
                cmd in groups && cmd.startsWith("22")-> {
                    val p=groups.getValue(cmd).first()
                    val bytes=(groups.getValue(cmd).maxOf{it.end}-8+1)/2
                    val data=when {p.label.startsWith("Cyl.") && p.label.endsWith("Adv")->"70";p.label=="Revs"->"0320";p.label=="GearB"->"03";p.label.contains("AdvCorr")->"0000";else->"64".padStart(bytes*2,'0')}
                    "62"+cmd.drop(2)+data
                }
                else->"NO DATA"
            }
            socket.getOutputStream().write((reply+"\r>").toByteArray());socket.getOutputStream().flush()
        }else line.append(c.toChar())}}}catch(_:Exception){}}
        val model=DashboardModel(app)
        try {model.configureProfile(profile.name,0,"CAN");model.setPinned(listOf("GearB","Cyl.1Adv"))
            model.saveSettings("Escuro",false,"127.0.0.1",server.localPort.toString(),500,false);model.connect(wifi=true);waitFor{model.state.value.connected}
            verify(model,selector,commands)
        }finally{model.onAppBackgrounded();server.close();worker.join(500)}
    }
    @Test fun all48BaseParametersAndOptionalPrndDecodeThroughTheActualTcpPath()=session(false){model,selector,commands->
        waitFor{model.state.value.activeProfile?.let{TelemetryCoverage.validCount(it,model.state.value.readings,SystemClock.elapsedRealtime())==49}==true}
        val s=model.state.value;assertTrue(s.transmissionAutomatic);assertEquals(49,s.activeProfile!!.usable.size)
        (1..4).forEach{assertEquals(6.0,s.readings["Cyl.${it}Adv"]!!.value!!,.001)}
        assertEquals(listOf("AutoSelector","GearB","Cyl.1Adv"),s.pinned)
        assertEquals("P",s.readings[AutomaticTransmission.SELECTOR]!!.display)
        listOf(1 to "R",2 to "N",3 to "D").forEach{(value,text)->selector.set(value);waitFor{model.state.value.readings[AutomaticTransmission.SELECTOR]?.display==text}}
        assertEquals(3.0,model.state.value.readings["GearB"]!!.value!!,.001)
        assertTrue(commands.containsAll(listOf("22D60A","22D60B","22D60C","22D60D","22D4E7")))
    }
    @Test fun unsupportedSelectorRemainsUnknownAndIsNotRepeatedEverySamplingRound()=session(true,legacyPref=true){model,_,commands->
        waitFor{model.state.value.readings["AutoSelector"]!=null && model.state.value.readings["Cyl.4Adv"]?.value!=null}
        assertNull(model.state.value.readings["AutoSelector"]!!.value)
        assertFalse(model.state.value.transmissionAutomatic)
        assertEquals(48,model.state.value.activeProfile!!.usable.size)
        assertEquals(1,commands.count{it=="22D4E7"})
        assertTrue(model.state.value.connected)
    }
    @Test fun oldDisabledPreferenceDoesNotPreventAutomaticRecognition()=session(false,legacyPref=false,initialSelector=6){model,_,commands->
        waitFor{model.state.value.transmissionAutomatic}
        assertTrue(commands.contains("22D4E7"));assertEquals("M",model.state.value.readings["AutoSelector"]!!.display)
        model.stop();assertFalse(model.state.value.transmissionAutomatic)
    }
    @Test fun oldEnabledPreferenceAndUnknownValuesDoNotProveAutomaticUntilRealSelectorDataArrives()=session(false,legacyPref=true,initialSelector=99){model,selector,_->
        waitFor{model.state.value.readings["AutoSelector"]!=null}
        assertFalse(model.state.value.transmissionAutomatic);assertEquals(48,model.state.value.activeProfile!!.usable.size)
        assertEquals(listOf("GearB","Cyl.1Adv"),model.state.value.pinned)
        selector.set(3);waitFor{model.state.value.transmissionAutomatic}
        assertEquals("D",model.state.value.readings["AutoSelector"]!!.display)
        assertTrue("AutoSelector" in model.state.value.pinned)
    }
}
