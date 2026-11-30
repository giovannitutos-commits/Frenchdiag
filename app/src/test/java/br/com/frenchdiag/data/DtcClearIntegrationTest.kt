package br.com.frenchdiag.data

import android.os.Looper
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collect
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
class DtcClearIntegrationTest {
    private fun waitFor(condition:()->Boolean){val end=System.currentTimeMillis()+15000;while(System.currentTimeMillis()<end){Shadows.shadowOf(Looper.getMainLooper()).idleFor(10,java.util.concurrent.TimeUnit.MILLISECONDS);if(condition())return;Thread.sleep(10)};assertTrue("Expected clear operation state",condition())}
    private fun checkClear(uds:Boolean,missing:Boolean=false,rpm:Int=0,speed:Int=0,refuse:Boolean=false) {
        val app=RuntimeEnvironment.getApplication();app.getSharedPreferences("settings",0).edit().clear().commit()
        val commands=CopyOnWriteArrayList<String>();val unavailable=AtomicBoolean(false);val server=ServerSocket(0)
        fun data(size:Int,revs:Int,velocity:Int?=null):String {val b=ByteArray(size);b[0]=0x61;b[1]=0xFF.toByte();b[2]=(revs shr 8).toByte();b[3]=revs.toByte();if(velocity!=null)b[8]=velocity.toByte();return b.joinToString(""){"%02X".format(it.toInt() and 255)}}
        val worker=thread(isDaemon=true){try{server.accept().use{socket->val input=socket.getInputStream();val line=StringBuilder();while(true){val c=input.read();if(c<0)break;if(c==13){val cmd=line.toString();line.clear();commands+=cmd
            val reply=when(cmd){
                "ATZ"->"ELM fixture"
                "81"->"C1"
                "1003"->if(uds)"5003003201F4"else"7F1012"
                "10C0"->if(uds)"7F1012"else"50C0"
                "21C18001"->if(unavailable.get())"NO DATA"else data(23,rpm)
                "21CA8001"->if(unavailable.get())"NO DATA"else data(39,rpm,speed)
                "17FF00"->"5701C30528"
                "14FFFFFF","14FF00"->if(refuse)"7F1422"else"54"
                "3E00","3E"->"7E00"
                else->if(cmd.startsWith("AT"))"OK"else"NO DATA"
            }
            socket.getOutputStream().write((reply+"\r>").toByteArray());socket.getOutputStream().flush()
        }else line.append(c.toChar())}}}catch(_:Exception){}}
        val model=DashboardModel(app)
        val events=CopyOnWriteArrayList<UiFeedbackEvent>()
        val feedback=CoroutineScope(Dispatchers.Unconfined).launch(start=CoroutineStart.UNDISPATCHED){model.contextualFeedback.collect{events+=it}}
        try {
            model.configureProfile("MED17_4_2",0,"CAN")
            model.saveSettings("Escuro",false,"127.0.0.1",server.localPort.toString(),500,false)
            model.connect(wifi=true);waitFor{model.state.value.connected}
            model.requestCodes();waitFor{model.state.value.dtcRead && !model.state.value.operationBusy}
            assertEquals(listOf("U0305"),model.state.value.codes)
            assertTrue("Wi-Fi connection must not emit the Bluetooth pulse",events.isEmpty())
            unavailable.set(missing)
            model.clearCodes(true)
            waitFor{!model.state.value.operationBusy && (model.state.value.message!=null || model.state.value.error!=null)}
            assertEquals(if(rpm>0 || speed>0 || refuse)emptyList<UiFeedbackEvent>()else listOf(UiFeedbackEvent.DTC_CLEAR_CONFIRMED),events.toList())
            val clear=if(uds)"14FFFFFF"else"14FF00"
            if(rpm>0 || speed>0){assertFalse(commands.contains(clear));assertEquals(listOf("U0305"),model.state.value.codes);assertTrue(model.state.value.error!!.contains(if(rpm>0)"Motor em funcionamento"else"Veículo em movimento"))}
            else if(refuse){assertTrue(commands.contains(clear));assertNotNull(model.state.value.error);assertNull(model.state.value.message);assertEquals(listOf("U0305"),model.state.value.codes)}
            else {assertTrue(commands.contains(clear));assertNull(model.state.value.error);assertTrue(model.state.value.message!!.contains("confirmou o apagamento"));assertTrue(model.state.value.codes.isEmpty());assertFalse(model.state.value.dtcRead)}
        }finally{feedback.cancel();model.onAppBackgrounded();server.close();worker.join(500)}
    }
    @Test fun med17ClearSucceedsWithUnavailableStopTelemetryAndActualSingleByteUdsReply(){checkClear(true,missing=true)}
    @Test fun med17LegacyClearAcceptsSingleByteConfirmationWithFreshZeroReadings(){checkClear(false)}
    @Test fun liveEngineStillBlocksTheClearRequest(){checkClear(true,rpm=810)}
    @Test fun movingVehicleStillBlocksTheClearRequest(){checkClear(true,speed=10)}
    @Test fun ecuRefusalNeverErasesDisplayedFaultsOrClaimsSuccess(){checkClear(true,missing=true,refuse=true)}
    @Test fun standardObdClearAcceptsTheSingleByte44Confirmation(){
        val app=RuntimeEnvironment.getApplication();app.getSharedPreferences("settings",0).edit().clear().commit()
        val commands=CopyOnWriteArrayList<String>();val server=ServerSocket(0)
        val worker=thread(isDaemon=true){try{server.accept().use{socket->val input=socket.getInputStream();val line=StringBuilder();while(true){val c=input.read();if(c<0)break;if(c==13){val cmd=line.toString();line.clear();commands+=cmd
            val reply=when(cmd){"ATZ"->"ELM fixture";"ATDPN"->"A6";"0100"->"410008180000";"010C"->"410C0000";"010D"->"410D00";"0105"->"41058C";"03"->"4301C305";"04"->"44";else->if(cmd.startsWith("AT"))"OK"else"NO DATA"}
            socket.getOutputStream().write((reply+"\r>").toByteArray());socket.getOutputStream().flush()
        }else line.append(c.toChar())}}}catch(_:Exception){}}
        val model=DashboardModel(app)
        try {
            model.saveSettings("Escuro",false,"127.0.0.1",server.localPort.toString(),500,false)
            model.connect(wifi=true);waitFor{model.state.value.connected}
            model.requestCodes();waitFor{model.state.value.dtcRead && !model.state.value.operationBusy}
            assertEquals(listOf("U0305"),model.state.value.codes)
            model.clearCodes(true);waitFor{!model.state.value.operationBusy && model.state.value.message!=null}
            assertTrue(commands.contains("04"));assertNull(model.state.value.error);assertTrue(model.state.value.codes.isEmpty())
        }finally{model.onAppBackgrounded();server.close();worker.join(500)}
    }
    @Test fun unconfirmedCallNeverQueuesAWrite(){
        val app=RuntimeEnvironment.getApplication();val model=DashboardModel(app)
        model.clearCodes(false);assertFalse(model.state.value.operationBusy);assertNull(model.state.value.error)
    }
}
