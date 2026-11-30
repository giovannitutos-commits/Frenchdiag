package br.com.frenchdiag.car

import android.content.Intent
import android.content.ComponentName
import android.content.pm.ServiceInfo
import android.os.Looper
import br.com.frenchdiag.*
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import java.net.ServerSocket
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(application=CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
class BackgroundObdTest {
    private val app get()=RuntimeEnvironment.getApplication() as FrenchDiagApplication
    private fun waitFor(check:()->Boolean){val end=System.currentTimeMillis()+15000;while(System.currentTimeMillis()<end){Shadows.shadowOf(Looper.getMainLooper()).idleFor(20,TimeUnit.MILLISECONDS);if(check())return;Thread.sleep(10)};assertTrue("Expected OBD state",check())}
    @Test fun oneSocketKeepsReceivingAfterMinimizeAndResumeThenNotificationDisconnectClosesIt(){
        app.getSharedPreferences("trial_clock",0).edit().putBoolean("expired",true).putLong("deadline",1L).commit()
        app.getSharedPreferences("device_activation",0).edit().putString("grant","obsolete-expired-grant").commit()
        val r=app.carRuntime;val server=ServerSocket(0);val connections=AtomicInteger();val rpmReads=AtomicInteger()
        val worker=thread(isDaemon=true){try{server.accept().use{socket->connections.incrementAndGet();val line=StringBuilder();val input=socket.getInputStream();while(true){val c=input.read();if(c<0)break;if(c==13){val cmd=line.toString();line.clear();val reply=when(cmd){"ATZ"->"ELM fixture";"ATDPN"->"A6";"0100"->"410008180000";"010C"->{rpmReads.incrementAndGet();"410C0C80"};"010D"->"410D00";"0105"->"41055A";"03"->"430000";else->if(cmd.startsWith("AT"))"OK"else"NO DATA"};socket.getOutputStream().write((reply+"\r>").toByteArray());socket.getOutputStream().flush()}else line.append(c.toChar())}}}catch(_:Exception){}}
        val owner=Any();var controller:org.robolectric.android.controller.ServiceController<ObdConnectionService>?=null
        try {
            r.model.markInitialConnectionShown();r.model.setAutoConnect(false);r.model.configureProfile("OBD-II",0,"CAN")
            r.phoneStarted(owner);r.model.saveSettings("Escuro",false,"127.0.0.1",server.localPort.toString(),500,false);r.model.connect(wifi=true)
            waitFor{r.model.state.value.connected && rpmReads.get()>1}
            controller=Robolectric.buildService(ObdConnectionService::class.java).create().startCommand(0,0)
            val info=app.packageManager.getServiceInfo(ComponentName(app,ObdConnectionService::class.java),0)
            assertFalse(info.exported);assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE or ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,info.foregroundServiceType)
            val before=rpmReads.get();r.phoneStopped(owner);Shadows.shadowOf(Looper.getMainLooper()).idleFor(1100,TimeUnit.MILLISECONDS)
            waitFor{rpmReads.get()>before+2};assertTrue(r.model.state.value.connected);assertFalse(r.phoneVisible);assertEquals(1,connections.get())
            r.phoneStarted(owner);Shadows.shadowOf(Looper.getMainLooper()).idleFor(900,TimeUnit.MILLISECONDS);assertTrue(r.model.state.value.connected);assertEquals(1,connections.get())
            controller.get().onStartCommand(Intent(app,ObdConnectionService::class.java).setAction("br.com.frenchdiag.STOP_OBD"),0,2)
            waitFor{!r.model.state.value.connected}
            controller.destroy();controller=null
        }finally{controller?.destroy();r.model.stop();r.phoneStopped(owner);server.close();worker.join(1000)}
    }
}
