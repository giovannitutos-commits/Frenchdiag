package br.com.frenchdiag.data
import android.os.Looper
import android.os.SystemClock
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
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
class PerformanceIntegrationTest {
 private fun waitFor(model:DashboardModel,check:()->Boolean){
  val end=System.currentTimeMillis()+18000
  while(System.currentTimeMillis()<end){Shadows.shadowOf(Looper.getMainLooper()).idleFor(20,TimeUnit.MILLISECONDS);if(check())return;Thread.sleep(10)}
  assertTrue(model.state.value.error ?: "Expected polling progress",check())
 }
 private fun fixture(record:Boolean=false,verify:(DashboardModel,CopyOnWriteArrayList<String>,AtomicBoolean)->Unit){
  val app=RuntimeEnvironment.getApplication();app.getSharedPreferences("settings",0).edit().clear().putBoolean("tpmsTogether_MED17_4_4v2",true).commit()
  val profile=PsaCatalog(app).profiles.first{it.name=="MED17_4_4v2"};val groups=profile.usable.groupBy{it.command}
  val invalid=AtomicBoolean(false);val commands=CopyOnWriteArrayList<String>();val server=ServerSocket(0)
  val worker=thread(isDaemon=true){try{server.accept().use{socket->val input=socket.getInputStream();val line=StringBuilder();var address="6A8";var headers=false
   while(true){val c=input.read();if(c<0)break;if(c!=13){line.append(c.toChar());continue};val cmd=line.toString();line.clear();commands+=cmd
    val tp=Tpms.profile.usable.firstOrNull{it.command==cmd}
    val reply=when {
     cmd.startsWith("ATSH")-> {address=cmd.drop(4);"OK"}
     cmd=="ATH1"->{headers=true;"OK"};cmd=="ATH0"->{headers=false;"OK"}
     cmd=="ATZ"->"ELM fixture";cmd.startsWith("AT")->"OK"
     address=="6AF" && tp!=null->{val data="62"+cmd.drop(2)+if(tp.unit=="psi")"0866"else"4B";if(headers)"6C7"+(if(tp.unit=="psi")"05"else"04")+data else data}
     cmd=="81"->"C1";cmd=="1003"->"5003003201F4";cmd=="10C0"->"7F1012";cmd=="3E" || cmd=="3E00"->"7E00"
     cmd=="190226"->"5902FF";cmd=="22D4E7"->"7F2231"
     cmd in groups && cmd.startsWith("22")-> {
      val param=groups.getValue(cmd).first();val bytes=(groups.getValue(cmd).maxOf{it.end}-8+1)/2
      if(invalid.get() && param.label!="Revs")"NO DATA" else "62"+cmd.drop(2)+(if(param.label=="Revs")"0320"else"64".padStart(bytes*2,'0'))
     }
     else->"NO DATA"
    }
    socket.getOutputStream().write((reply+"\r>").toByteArray());socket.getOutputStream().flush()
   }
  }}catch(_:Exception){}}
  val model=DashboardModel(app)
  try{model.setAutoConnect(false);model.configureProfile(profile.name,0,"CAN");model.setPinned(listOf("Revs","Coolant"));model.setParameterVisible("Coolant",true)
   model.saveSettings("Escuro",false,"127.0.0.1",server.localPort.toString(),500,record);model.setTraceEnabled(true);model.connect(wifi=true)
   waitFor(model){model.state.value.connected};verify(model,commands,invalid)
  }finally{model.stop();server.close();worker.join(500)}
 }
 @Test fun automaticFaultMonitoringAndTracingDoNotSwitchToOtherModules()=fixture{model,cmds,_->
  waitFor(model){cmds.count{it=="190226"}>=2}
  assertFalse(model.state.value.tpmsEnabled)
  assertFalse(cmds.any{it in setOf("ATSH6AF","ATSH6A9","ATSH6B5","ATSH76D","ATSH765")})
  assertTrue(cmds.count{it=="22D400"}>5)
 }
 @Test fun recordingOnlyReadsExtraModulesAfterExplicitOptIn()=fixture(record=true){model,cmds,_->
  waitFor(model){model.state.value.samples>=3 && cmds.count{it=="190226"}>=2}
  assertFalse(cmds.any{it=="ATSH6A9" || it=="ATSH6B5"})
  model.setRecordOtherModules(true)
  waitFor(model){cmds.any{it=="ATSH6A9" || it=="ATSH6B5"}}
  assertTrue(model.state.value.connected)
 }
 @Test fun tpmsStartsOnOpenStopsOnCloseAndRestoresEngineReadings()=fixture{model,cmds,_->
  waitFor(model){cmds.count{it=="22D400"}>=4};assertFalse(cmds.contains("ATSH6AF"))
  model.setTpmsScreenVisible(true)
  waitFor(model){Tpms.profile.usable.all{model.state.value.readings[it.label]?.value!=null}}
  assertEquals(25.0,model.state.value.readings["P_RRtemperature"]!!.value!!,0.0)
  model.setTpmsScreenVisible(false)
  val before=cmds.count{it=="22D400"};waitFor(model){cmds.count{it=="22D400"}>=before+2}
  val tpms=cmds.count{it=="ATSH6AF"};val rpm=cmds.count{it=="22D400"}
  waitFor(model){cmds.count{it=="22D400"}>=rpm+5};assertEquals(tpms,cmds.count{it=="ATSH6AF"})
  assertTrue(cmds.contains("ATSH6A8"));assertTrue(model.state.value.connected)
  assertTrue(panelParameters(model.state.value).none{it.label.startsWith("P_FL")})
 }
 @Test fun invalidReplyKeepsThePreviousSampleWithoutInventingItsTimestamp()=fixture{model,cmds,invalid->
  waitFor(model){model.state.value.readings["Coolant"]?.value!=null}
  val invalidBefore=model.state.value.health.invalidGroups
  invalid.set(true)
  waitFor(model){model.state.value.health.invalidGroups>invalidBefore}
  val old=model.state.value.readings.getValue("Coolant");val before=cmds.size
  waitFor(model){cmds.size>=before+5 && model.state.value.health.invalidGroups>0}
  val current=model.state.value.readings.getValue("Coolant")
  assertEquals(old.value,current.value);assertEquals(old.time,current.time)
 }

 @Test fun lateCallbackCannotRestoreTelemetryAfterDisconnect()=fixture{model,cmds,_->
  val profile=model.state.value.activeProfile!!
  val publish=DashboardModel::class.java.getDeclaredMethod("publish",Map::class.java,PsaProfile::class.java).apply{isAccessible=true}
  model.stop()
  publish.invoke(model,mapOf("Revs" to Reading(800.0,"800",SystemClock.elapsedRealtime())),profile)
  assertFalse(model.state.value.connected);assertTrue(model.state.value.readings.isEmpty());assertTrue(model.state.value.values.isEmpty())
 }
 @Test fun lateTpmsCallbackIsDroppedAfterClosingItsScreen()=fixture{model,cmds,_->
  val profile=model.state.value.activeProfile!!
  val publish=DashboardModel::class.java.getDeclaredMethod("publish",Map::class.java,PsaProfile::class.java).apply{isAccessible=true}
  model.setTpmsScreenVisible(true);model.setTpmsScreenVisible(false)
  publish.invoke(model,mapOf("P_FLpressure" to Reading(31.0,"31",SystemClock.elapsedRealtime())),profile)
  assertTrue(model.state.value.readings.keys.none{it in Tpms.keys})
  val count=cmds.count{it=="22D400"};waitFor(model){cmds.count{it=="22D400"}>=count+3}
  assertTrue(model.state.value.readings.keys.none{it in Tpms.keys})
 }
}
