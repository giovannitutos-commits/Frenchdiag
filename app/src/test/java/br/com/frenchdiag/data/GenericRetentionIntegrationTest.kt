package br.com.frenchdiag.data
import android.os.Looper
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class GenericRetentionIntegrationTest {
 @Test fun genericObdRetainsTemperatureWithoutAFalseFreshTimestamp(){
  val app=RuntimeEnvironment.getApplication();app.getSharedPreferences("settings",0).edit().clear().commit()
  val valid=AtomicBoolean(true);val cmds=CopyOnWriteArrayList<String>();val server=ServerSocket(0)
  val worker=thread(isDaemon=true){try{server.accept().use{socket->val line=StringBuilder();while(true){val c=socket.getInputStream().read();if(c<0)break;if(c!=13){line.append(c.toChar());continue};val cmd=line.toString();line.clear();cmds+=cmd
   val reply=when(cmd){"ATZ"->"ELM fixture";"ATDPN"->"A6";"0100"->"410008180000";"010C"->"410C0C80";"010D"->"410D00";"0105"->if(valid.get())"41058C"else"NO DATA";else->if(cmd.startsWith("AT"))"OK"else"NO DATA"}
   socket.getOutputStream().write((reply+"\r>").toByteArray());socket.getOutputStream().flush()
  }}}catch(_:Exception){}}
  val model=DashboardModel(app)
  fun waitFor(check:()->Boolean){val end=System.currentTimeMillis()+12000;while(System.currentTimeMillis()<end){Shadows.shadowOf(Looper.getMainLooper()).idleFor(10,TimeUnit.MILLISECONDS);if(check())return;Thread.sleep(10)};assertTrue(model.state.value.error ?: "Expected generic telemetry",check())}
  try{model.configureDtc(DtcAlertSettings(monitor=false));model.setParameterVisible("05",true);model.saveSettings("Escuro",false,"127.0.0.1",server.localPort.toString(),500,false);model.connect(wifi=true)
   waitFor{model.state.value.readings["05"]?.value!=null};val before=model.state.value.health.invalidGroups;valid.set(false)
   waitFor{model.state.value.health.invalidGroups>before};val old=model.state.value.readings.getValue("05");assertEquals(100.0,old.value!!,0.0)
   val count=cmds.count{it=="010C"};waitFor{cmds.count{it=="010C"}>=count+6}
   assertEquals(old,model.state.value.readings["05"]);assertEquals(100.0,model.state.value.values["05"]!!,0.0)
  }finally{model.stop();server.close();worker.join(500)}
 }
}
