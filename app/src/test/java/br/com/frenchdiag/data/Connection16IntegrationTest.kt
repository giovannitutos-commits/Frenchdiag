package br.com.frenchdiag.data
import android.os.Looper
import android.content.Intent
import br.com.frenchdiag.FrenchDiagApplication
import br.com.frenchdiag.ObdConnectionService
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.*
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
class Connection16IntegrationTest {
 private fun waitFor(model:DashboardModel,check:()->Boolean){val end=System.currentTimeMillis()+22000;while(System.currentTimeMillis()<end){Shadows.shadowOf(Looper.getMainLooper()).idleFor(20,TimeUnit.MILLISECONDS);if(check())return;Thread.sleep(10)};assertTrue(model.state.value.error ?: model.state.value.status,check())}
 private fun runFor(ms:Long){val end=System.currentTimeMillis()+ms;while(System.currentTimeMillis()<end){Shadows.shadowOf(Looper.getMainLooper()).idleFor(20,TimeUnit.MILLISECONDS);Thread.sleep(10)}}
 private class Peer(val profile:PsaProfile,val fastReply:Int):AutoCloseable {
  val server=ServerSocket(0);val commands=CopyOnWriteArrayList<String>();val sockets=CopyOnWriteArrayList<Socket>();val connections=AtomicInteger();val active=AtomicInteger();val maxActive=AtomicInteger();val ecuAlive=AtomicBoolean(true);val running=AtomicBoolean(true)
  private val groups=profile.usable.groupBy{it.command}
  private val worker=thread(isDaemon=true){while(running.get())try{val socket=server.accept();sockets+=socket;connections.incrementAndGet();thread(isDaemon=true){val count=active.incrementAndGet();maxActive.updateAndGet{maxOf(it,count)};try{socket.use{val line=StringBuilder();while(true){val c=socket.getInputStream().read();if(c<0)break;if(c!=13){line.append(c.toChar());continue};val wire=line.toString();line.clear();commands+=wire;val cmd=wire.substringBefore(' ')
   val reply=when {
    !ecuAlive.get() && !cmd.startsWith("AT")->"NO DATA"
    wire.contains(' ') && fastReply==0->"?"
    wire.contains(' ') && fastReply==2->if(cmd.startsWith("22"))"62"+cmd.drop(2)else"61"+cmd.substring(2,4)
    cmd=="ATZ"->"ELM test fixture";cmd.startsWith("AT")->"OK";cmd=="81"->"C1";cmd=="1003"->"5003003201F4";cmd=="10C0"->"7F1012";cmd in setOf("3E","3E00")->"7E00";cmd=="22D4E7"->"7F2231";cmd=="190226"->"5902FF";cmd=="17FF00"->"5700"
    cmd in groups && cmd.startsWith("22")-> {val ps=groups.getValue(cmd);val size=(ps.maxOf{it.end}-8+1)/2;"62"+cmd.drop(2)+(if(ps.first().label=="Revs")"0320"else"64".padStart(size*2,'0'))}
    cmd in groups && cmd.startsWith("21")-> {val size=(groups.getValue(cmd).maxOf{it.end}-6+1)/2;"61"+cmd.substring(2,4)+"00".repeat(size)}
    else->"NO DATA"
   }
   socket.getOutputStream().write((reply+"\r>").toByteArray());socket.getOutputStream().flush()
  }}}catch(_:Exception){}finally{sockets.remove(socket);active.decrementAndGet()}}}catch(_:Exception){}}
  fun drop(){sockets.toList().forEach{try{it.close()}catch(_:Exception){}}}
  override fun close(){running.set(false);server.close();drop();worker.join(500)}
 }
 private fun fixture(mode:Int=1,profileName:String="MED17_4_4v2",body:(DashboardModel,Peer)->Unit){
  val app=RuntimeEnvironment.getApplication() as FrenchDiagApplication;app.getSharedPreferences("settings",0).edit().clear().commit();val model=app.carRuntime.model
  val profile=PsaCatalog(app).profiles.first{it.name==profileName};val peer=Peer(profile,mode)
  try{model.setAutoConnect(false);model.setReconnectOnLoss(true);model.setLossBeep(false);model.setFastCommunication(true);model.configureProfile(profileName,0,"CAN");model.setParameterVisible("Coolant",true);model.saveSettings("Escuro",false,"127.0.0.1",peer.server.localPort.toString(),500,false);model.connect(wifi=true);waitFor(model){model.state.value.connected};body(model,peer)}finally{model.stop();peer.close()}
 }
 @Test fun ignitionCyclesRecoverEvenWhileAdapterKeepsAnsweringPrompts()=fixture{model,peer->
  repeat(2){
   val before=peer.connections.get();val sample=model.state.value.ecuLastValidAt
   peer.ecuAlive.set(false)
   waitFor(model){model.state.value.reconnecting || peer.connections.get()>before}
   assertTrue("The adapter still responds to AT commands",peer.commands.any{it=="ATZ"})
   peer.ecuAlive.set(true)
   waitFor(model){model.state.value.connected && peer.connections.get()>before && model.state.value.ecuLastValidAt>sample}
   assertEquals(800.0,model.state.value.values["0C"]!!,0.0)
  }
  peer.ecuAlive.set(false);waitFor(model){model.state.value.reconnecting}
  model.stop();val count=peer.connections.get();peer.ecuAlive.set(true);runFor(2200)
  assertEquals(count,peer.connections.get());assertFalse(model.state.value.reconnecting)
 }
 @Test fun learnedFastRequestsReallyReachTheSocketWithoutChangingWriteCommands()=fixture{model,peer->
  waitFor(model){peer.commands.any{it=="22D400 1"} && model.state.value.fastStatus=="Comunicação rápida ativa"}
  assertEquals(800.0,model.state.value.readings["Revs"]!!.value!!,0.0)
  assertFalse(peer.commands.any{it.startsWith("1003 ") || it.startsWith("10C0 ") || it.startsWith("3E ")})
 }
 @Test fun rejectedFastCommandsFallBackOnceAndReadingsContinue()=fixture(mode=0){model,peer->
  waitFor(model){peer.commands.any{it.contains(' ')} && model.state.value.fastStatus.startsWith("Modo normal:")}
  val before=peer.commands.size;waitFor(model){peer.commands.size>before+10}
  assertEquals(1,peer.commands.count{it.contains(' ')});assertTrue(model.state.value.connected);assertEquals(800.0,model.state.value.readings["Revs"]!!.value!!,0.0)
 }
 @Test fun truncatedFastResponsesAreRetriedNormallyAndNeverPublishedAsZero()=fixture(mode=2){model,peer->
  waitFor(model){model.state.value.fastStatus.startsWith("Modo normal:")};assertTrue(peer.commands.any{it.contains(' ')});assertEquals(800.0,model.state.value.readings["Revs"]!!.value!!,0.0);assertTrue(model.state.value.connected)
 }
 @Test fun med1742ExtendedLocalIdsUseTheLearnedMultiframeCount()=fixture(profileName="MED17_4_2"){model,peer->
  waitFor(model){peer.commands.any{it.startsWith("21C18001 ")}}
  assertTrue(peer.commands.contains("21C18001 3"));assertTrue(model.state.value.connected)
 }
 @Test fun socketLossReconnectsInBackgroundAndManualStopPreventsNewAttempts()=fixture{model,peer->
  val app=RuntimeEnvironment.getApplication() as FrenchDiagApplication;val owner=Any();val runtime=app.carRuntime;runtime.phoneStarted(owner)
  val controller=Robolectric.buildService(ObdConnectionService::class.java).create().startCommand(0,0)
  try{runtime.phoneStopped(owner);peer.drop();waitFor(model){model.state.value.reconnecting};assertTrue(peer.connections.get()==1)
   waitFor(model){peer.connections.get()>=2 && model.state.value.connected};assertTrue(peer.maxActive.get()<=1)
   model.setAutoConnect(true);peer.drop();waitFor(model){model.state.value.reconnecting}
   val retryDelay=ReconnectBackoff.delayMillis(model.state.value.reconnectAttempt)
   controller.get().onStartCommand(Intent(app,ObdConnectionService::class.java).setAction("br.com.frenchdiag.STOP_OBD"),0,3)
   val count=peer.connections.get();runFor(retryDelay+400);assertEquals(count,peer.connections.get());assertFalse(model.state.value.connected);assertFalse(model.state.value.reconnecting)
   model.onAppBackgrounded();runtime.phoneStarted(owner);runFor(800);assertEquals(count,peer.connections.get())
  }finally{runtime.phoneStopped(owner);controller.destroy()}
 }
 @Test fun applyingALayoutDuringLiveReadsPreservesTheSocketAndTransportSettings()=fixture{model,peer->
  val old=model.savedLayout();val host=model.state.value.wifiHost;val count=peer.connections.get()
  model.applySavedLayout(old.copy(panel=old.panel.copy(columns=4,landscape=PanelConfig(columns=10)),pinned=listOf("Revs","Coolant")))
  val before=peer.commands.size;waitFor(model){peer.commands.size>before+5}
  assertEquals(count,peer.connections.get());assertEquals(host,model.state.value.wifiHost);assertEquals(4,model.state.value.panel.columns);assertTrue(model.state.value.connected)
 }
}
