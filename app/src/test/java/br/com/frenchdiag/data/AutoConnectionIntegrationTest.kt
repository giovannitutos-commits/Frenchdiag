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
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
class AutoConnectionIntegrationTest {
    private fun waitFor(test:()->Boolean) {
        val deadline=System.currentTimeMillis()+12000
        while(System.currentTimeMillis()<deadline){Shadows.shadowOf(Looper.getMainLooper()).idle();if(test())return;Thread.sleep(10)}
        assertTrue("Expected asynchronous connection state",test())
    }
    @Test fun successfulWifiIsRememberedAndReconnectsOnceWhenAppOpens() {
        val app=RuntimeEnvironment.getApplication();app.getSharedPreferences("settings",0).edit().clear().commit()
        val count=AtomicInteger();val server=ServerSocket(0)
        val accept=thread(isDaemon=true){try{while(!server.isClosed){val socket=server.accept();count.incrementAndGet();thread(isDaemon=true){try{socket.use{s->val input=s.getInputStream();val b=StringBuilder();while(true){val c=input.read();if(c<0)break;if(c==13){val cmd=b.toString();b.clear();val reply=when{cmd=="ATZ"->"ELM327 fixture";cmd=="ATDPN"->"A6";cmd.startsWith("AT")->"OK";cmd=="0100"->"410000100000";cmd=="010C"->"410C0FA0";else->"NO DATA"};s.getOutputStream().write((reply+"\r>").toByteArray());s.getOutputStream().flush()}else b.append(c.toChar())}}}catch(_:Exception){}}}}catch(_:Exception){}}
        val first=DashboardModel(app);var restored:DashboardModel?=null
        try {
            first.saveSettings("Escuro",false,"127.0.0.1",server.localPort.toString(),1000,false)
            first.connect(wifi=true);waitFor{first.state.value.connected}
            assertEquals("wifi",first.state.value.autoTarget?.kind);assertEquals(1,count.get())
            first.stop();val second=DashboardModel(app);restored=second
            second.onAppOpened();second.onAppOpened();waitFor{second.state.value.connected}
            assertEquals(2,count.get())
            second.stop();second.onAppOpened();Shadows.shadowOf(Looper.getMainLooper()).idle()
            assertFalse(second.state.value.connected);assertFalse(second.state.value.connecting);assertEquals(2,count.get())
            second.onAppBackgrounded();second.onAppOpened();Shadows.shadowOf(Looper.getMainLooper()).idle()
            assertFalse(second.state.value.connected);assertEquals(2,count.get())
            second.retrySavedConnection();waitFor{second.state.value.connected};assertEquals(3,count.get())
            second.forgetAutoTarget();assertNull(second.state.value.autoTarget)
        }finally{first.onAppBackgrounded();restored?.onAppBackgrounded();server.close();accept.join(500)}
    }
    @Test fun missingBluetoothPermissionDoesNotPromptOrConnectAndPreferencePersists() {
        val app=RuntimeEnvironment.getApplication();val prefs=app.getSharedPreferences("settings",0)
        prefs.edit().clear().putString("autoTarget",AutoTargetCodec.encode(AutoTarget("bluetooth","ELM","AA:BB:CC:DD:EE:FF"))).commit()
        Shadows.shadowOf(app).denyPermissions(android.Manifest.permission.BLUETOOTH_CONNECT)
        val model=DashboardModel(app)
        try {
            model.onAppOpened();waitFor{model.state.value.autoNotice!=null}
            assertFalse(model.state.value.connecting);assertNull(model.state.value.error)
            model.setAutoConnect(false);assertFalse(DashboardModel(app).state.value.autoConnect)
        }finally{model.onAppBackgrounded()}
    }
}
