package br.com.frenchdiag.car
import android.os.Looper
import br.com.frenchdiag.FrenchDiagApplication
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread
@RunWith(RobolectricTestRunner::class)
@Config(application=CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
class UnifiedVehicleTest {
 private fun fixture(tyreMode:String,others:Boolean){
  val app=RuntimeEnvironment.getApplication() as FrenchDiagApplication;val model=app.carRuntime.model
  val server=ServerSocket(0);val commands=CopyOnWriteArrayList<String>();val badRoutes=CopyOnWriteArrayList<String>();val sockets=AtomicInteger();val afterTyres=AtomicInteger();val tyreReads=AtomicInteger();val allowTyres=AtomicBoolean(tyreMode!="timeout")
  val worker=thread(isDaemon=true){try{server.accept().use{socket->
   sockets.incrementAndGet();val line=StringBuilder();var tx="";var rx="";var headers=false;var flow="";var tyreSeen=false;var waitingAbort=false;var pendingTail=""
   while(true){val c=socket.getInputStream().read();if(c<0)break;if(waitingAbort && c==' '.code){commands+="ABORT";waitingAbort=false;socket.getOutputStream().write((pendingTail+"STOPPED\r>").toByteArray());pendingTail="";socket.getOutputStream().flush();continue};if(c==13){val cmd=line.toString();line.clear();commands+=cmd
    val p=Tpms.profile.usable.firstOrNull{it.command==cmd}
    val reply=when {
     cmd.startsWith("ATSH")->{tx=cmd.drop(4);"OK"};cmd.startsWith("ATCRA")->{rx=cmd.drop(5);"OK"};cmd.startsWith("ATFCSM")->{flow=cmd.drop(6);"OK"};cmd=="ATH1"->{headers=true;"OK"};cmd=="ATH0"->{headers=false;"OK"};cmd=="ATCM000"->{rx="";"OK"};cmd.startsWith("AT")->"OK"
     tx=="6AF" && p!=null->{
      tyreSeen=true;tyreReads.incrementAndGet();if(!headers || flow!="1" || rx !in listOf("","6C7"))badRoutes+=cmd+":tyres"
      val body=(if(p.unit=="psi")"05"else"04")+"62"+cmd.drop(2)+(if(p.unit=="psi")"0866"else"4B")
      when {
       tyreMode=="timeout" && !allowTyres.get()->{waitingAbort=true;null}
       tyreMode=="noise-split" && rx==""->{waitingAbort=true;pendingTail=body.takeLast(4)+"\r";"1230011223344556677\r".repeat(40)+"6C7"+body.dropLast(4)}
       tyreMode=="noise" && rx==""->{waitingAbort=true;"1230011223344556677\r".repeat(40)+"6C7$body\r"}
       tyreMode=="missing"->"NO DATA"
       tyreMode=="ambiguous"->"6C7$body\r6C8$body"
       else->"6C7$body"
      }
     }
     tx=="6AF"->{badRoutes+=cmd+":unsupported-tyre-command";"NO DATA"}
     else->{
      val expected=mapOf("6A8" to "688","6A9" to "689","6B5" to "695","76D" to "66D","765" to "665")[tx]
      if(rx!=expected || headers || flow!="1")badRoutes+=cmd+":"+tx+":"+rx
      when {
       cmd=="81"->"C1";cmd=="1003"->"5003003201F4";cmd=="10C0"->"7F1012";cmd in listOf("3E","3E00")->"7E00"
       tx=="6A8" && cmd=="21C18001"->{if(tyreSeen)afterTyres.incrementAndGet();"017\r0:61FF032A9251\r1:76774D64646465\r2:FFFF60606060FF\r3:FF765F"}
       tx in listOf("6A9","6B5") && others && cmd=="2180"->{val id=if(tx=="6A9")"0000510640"else"9644595080";val body=StringBuilder("6180"+"00".repeat(40));body.replace(18,28,id);body.toString()}
       (tx=="6A8" || others && tx in listOf("6A9","6B5")) && cmd.startsWith("17")->"5701123401"
       (tx=="6A8" || others && tx in listOf("6A9","6B5")) && cmd.startsWith("19")->"5902FF12340028"
       tx in listOf("6A9","6B5") && others && cmd.startsWith("21") && cmd !in listOf("21FE","2180")->"61"+cmd.substring(2,4)+"11".repeat(50)
       else->"NO DATA"
      }
     }
    }
    if(reply!=null){socket.getOutputStream().write((reply+if(waitingAbort)""else"\r>").toByteArray());socket.getOutputStream().flush()}
   }else line.append(c.toChar())}
  }}catch(_:Exception){}}
  fun waitFor(check:()->Boolean){val end=System.currentTimeMillis()+45000;while(System.currentTimeMillis()<end){Shadows.shadowOf(Looper.getMainLooper()).idleFor(40,TimeUnit.MILLISECONDS);if(check())return;Thread.sleep(10)};assertTrue(model.state.value.error ?: model.state.value.toString(),check())}
  try {
   waitFor{model.state.value.profiles.any{it.name=="MED17_4_2"}}
   model.markInitialConnectionShown();model.setAutoConnect(false);model.configureProfile("MED17_4_2",0,"CAN");model.setPinned(listOf("Revs","Battery"));model.setPanel(PanelConfig(columns=6,spans=mapOf("Revs" to 2),landscape=PanelConfig(columns=12),landscapePinned=listOf("Revs")))
   model.configureDtc(DtcAlertSettings(monitor=false));model.saveSettings("Escuro",false,"127.0.0.1",server.localPort.toString(),500,others);model.connect(wifi=true)
   waitFor{model.state.value.connected && model.state.value.readings["Revs"]?.value!=null};model.configureTpms(true)
   val keys=Tpms.profile.usable.map{it.label};assertTrue(model.state.value.pinned.containsAll(keys));assertTrue(model.state.value.panel.landscapePinned!!.containsAll(keys))
   if(tyreMode in listOf("valid","noise","noise-split"))waitFor{keys.all{model.state.value.readings[it]?.value!=null} && afterTyres.get()>2}
   else waitFor{tyreReads.get()>=(if(tyreMode in listOf("ambiguous","timeout"))1 else 8) && afterTyres.get()>2 && model.state.value.tpmsNotice!=null}
   assertEquals("MED17_4_2",model.state.value.activeProfile!!.name);assertEquals(810.0,model.state.value.readings["Revs"]!!.value!!,.001)
   if(tyreMode in listOf("valid","noise","noise-split")){assertEquals((8*255+102)/69.0,model.state.value.readings["P_FLpressure"]!!.value!!,1e-9);assertEquals(25.0,model.state.value.readings["P_RRtemperature"]!!.value!!,0.0);assertTrue(commands.contains("ATCRA6C7"))}
   else assertTrue(keys.all{model.state.value.readings[it]?.value==null})
   if(tyreMode in listOf("noise","noise-split","timeout"))assertTrue(commands.contains("ABORT"))
   if(tyreMode=="timeout"){
    allowTyres.set(true);model.configureTpms(true)
    waitFor{keys.all{model.state.value.readings[it]?.value!=null}}
    assertTrue(model.state.value.connected);assertNull(model.state.value.tpmsNotice)
   }
   if(others){
    waitFor{listOf(8,4).all{model.state.value.modules[it]?.readings?.values?.any{r->r.value!=null}==true}}
    assertEquals("AM6v2",model.state.value.modules[8]!!.profile!!.name);assertEquals("DAE_CAN",model.state.value.modules[4]!!.profile!!.name)
    model.requestCodes();waitFor{model.state.value.dtcRead && listOf(8,4).all{model.state.value.modules[it]?.faults?.isNotEmpty()==true}}
    assertTrue(combinedDtcCodes(model.state.value).any{it.startsWith("Câmbio")});assertTrue(combinedDtcCodes(model.state.value).any{it.startsWith("Direção")})
    waitFor{model.state.value.sessions.isNotEmpty()};val logs=java.io.File(app.filesDir,"sessions").walkTopDown().filter{it.extension=="csv"}.map{it.readText()}.joinToString("\n")
    assertTrue("TPMS in log",logs.contains("P_FLpressure"));assertTrue("Gearbox in log",logs.contains("Câmbio/AM6v2:"));assertTrue("Steering in log",logs.contains("Direção/DAE_CAN:"));assertTrue("DTC source in log",logs.contains("DTC Câmbio"))
    assertTrue(model.state.value.modules.values.filter{it.category in listOf(1,2)}.all{it.profile==null && it.faults==null})
   }
   assertTrue(model.state.value.connected);assertEquals(1,sockets.get());assertEquals(1,commands.count{it=="ATZ"});assertTrue(badRoutes.toString(),badRoutes.isEmpty())
   model.reorderPanel(listOf("Battery","Revs")+keys,true);assertEquals("Battery",model.state.value.forPanelOrientation(true).pinned.first());assertEquals("Battery",model.state.value.pinned.first());assertEquals(2,model.state.value.panel.spans["Revs"])
   model.configureTpms(false);assertFalse(panelParameters(model.state.value).any{it.label in keys});assertTrue(keys.none{it in model.state.value.readings});assertTrue(model.state.value.connected)
   model.configureTpms(true);model.stop();model.configureProfile("AL4",8,"CAN");assertFalse(model.state.value.tpmsEnabled);model.configureProfile("MED17_4_2",0,"CAN");assertTrue(model.state.value.tpmsEnabled)
  }finally{model.stop();server.close();worker.join(1000)}
 }
 @Test fun allAvailableReadingsAndDtcsShareOneConnectionAndLog(){fixture("valid",true)}
 @Test fun anInterruptedPartialTpmsFrameIsReassembledBeforeLearningItsAddress(){fixture("noise-split",false)}
 @Test fun aBusyCanBusLearnsTheRealTpmsAddressFromTheRecoveredReplyWithoutDroppingMotor(){fixture("noise",false)}
 @Test fun aTimedOutTpmsQueryRestoresThePromptAndKeepsTheSameMotorConnection(){fixture("timeout",false)}
 @Test fun missingTyresDoNotDisconnectTheMotorOrCreateFakeZero(){fixture("missing",false)}
 @Test fun ambiguousTyresPauseOnlyTpmsAndRestoreTheMotorRoute(){fixture("ambiguous",false)}
}
