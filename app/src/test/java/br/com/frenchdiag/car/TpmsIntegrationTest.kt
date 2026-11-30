package br.com.frenchdiag.car
import br.com.frenchdiag.FrenchDiagApplication
import br.com.frenchdiag.data.*
import android.os.Looper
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
@Config(application=CarTestApplication::class,sdk=[34])
class TpmsIntegrationTest {
    private fun runFixture(supported:Boolean){
        val app=RuntimeEnvironment.getApplication() as FrenchDiagApplication;val model=app.carRuntime.model
        val server=ServerSocket(0);val commands=CopyOnWriteArrayList<String>()
        val worker=thread(isDaemon=true){try{server.accept().use{socket->val line=StringBuilder();var headers=false;while(true){val c=socket.getInputStream().read();if(c<0)break;if(c==13){val cmd=line.toString();line.clear();commands+=cmd
            val p=Tpms.profile.usable.firstOrNull{it.command==cmd}
            val reply=when{cmd=="ATH1"->{headers=true;"OK"};cmd=="ATH0"->{headers=false;"OK"};cmd.startsWith("AT")->"OK";p!=null && supported->{val payload="62"+cmd.drop(2)+if(p.unit=="psi")"0866"else"4B";if(headers)"6C7"+(if(p.unit=="psi")"05"else"04")+payload+(if(p.unit=="psi")"0000"else"000000")else payload};else->"NO DATA"}
            socket.getOutputStream().write((reply+"\r>").toByteArray());socket.getOutputStream().flush()
        }else line.append(c.toChar())}}}catch(_:Exception){}}
        fun waitFor(check:()->Boolean){val end=System.currentTimeMillis()+15000;while(System.currentTimeMillis()<end){Shadows.shadowOf(Looper.getMainLooper()).idleFor(20,TimeUnit.MILLISECONDS);if(check())return;Thread.sleep(10)};assertTrue(model.state.value.error ?: "Expected TPMS state",check())}
        try {
            waitFor{model.state.value.profiles.any{it.name==Tpms.PROFILE}}
            model.setAutoConnect(false);model.setReconnectOnLoss(false);model.configureProfile(Tpms.PROFILE,Tpms.CATEGORY,"CAN");model.saveSettings("Escuro",false,"127.0.0.1",server.localPort.toString(),500,false);model.configureDtc(DtcAlertSettings(monitor=true));model.setTpmsScreenVisible(true);model.connect(wifi=true)
            if(supported){waitFor{model.state.value.connected && Tpms.profile.usable.all{model.state.value.readings[it.label]?.value!=null}}
                assertEquals((8*255+102)/69.0,model.state.value.readings["P_FLpressure"]!!.value!!,1e-9);assertEquals(25.0,model.state.value.readings["P_RRtemperature"]!!.value!!,0.0)
                assertTrue(commands.contains("ATSH6AF"));assertTrue(commands.contains("ATCRA6C7"));assertFalse(commands.contains("ATCRA68F"))
            }else{waitFor{!model.state.value.connecting && model.state.value.error!=null};assertFalse(model.state.value.connected);assertTrue(model.state.value.readings.values.none{it.value!=null})}
            assertFalse(commands.any{it in listOf("81","1003","10C0","3E","3E00","17FF00","190226","03","04")})
        }finally{model.stop();server.close();worker.join(1000)}
    }
    @Test fun allEightPidsArePolledAt6afAndTheActualResponseAddressIsLearned(){runFixture(true)}
    @Test fun noDataDoesNotClaimConnectionToTpmsOrShowFakeZero(){runFixture(false)}
}
