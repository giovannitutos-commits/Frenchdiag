package br.com.frenchdiag.data
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import java.io.File
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class RecordingScope354Test {
 private fun profile()=PsaCatalog(RuntimeEnvironment.getApplication()).profiles.first{it.name=="MED17_4_2"}
 @Test fun allScopeWorksWithGaugesAndDoesNotReactivateHiddenUiOrFlattenPriority(){
  val s=DashboardState(recording=true,recordAllParameters=true,phonePollingManaged=true,fullShiftVisible=true)
  assertTrue(gaugesFocused(s));assertTrue(pollingVisible(s,setOf("Coolant"),emptySet()).isEmpty())
  assertFalse(telemetryForegroundOnly(s,setOf("Coolant"),emptySet()))
  assertTrue(telemetryForegroundOnly(s.copy(recording=false),setOf("Coolant"),emptySet()))
  assertTrue(telemetryForegroundOnly(s.copy(recordAllParameters=false),setOf("Coolant"),emptySet()))
 }
 @Test fun allRowsIncludeHiddenMissingAndOldSamplesWithoutForgingFreshValues(){
  val params=profile().usable.take(3);val old=Reading(321.0,"321",1,1234,"valid")
  val s=DashboardState(recordAllParameters=true,readings=mapOf(params[0].label to old))
  val rows=recordingRows(s,params.map{it to it.label},null,100000)
  assertEquals(3,rows.size);assertEquals(old,rows[params[0]])
  assertNull(rows[params[1]]!!.value);assertEquals("unavailable",rows[params[1]]!!.quality)
  assertEquals(0L,rows[params[1]]!!.time)
  val used=recordingRows(s.copy(recordAllParameters=false),params.map{it to it.label},setOf(params[0].label),1000)
  assertEquals(setOf(params[0]),used.keys)
 }
 @Test fun csvKeepsOriginalTimestampAndDistinguishesMissingFromStale(){
  val params=profile().usable.take(2);val now=android.os.SystemClock.elapsedRealtime()
  val s=DashboardState(recordAllParameters=true,readings=mapOf(params[0].label to Reading(321.0,"321",now-100000,1234,"valid")))
  val dir=File(RuntimeEnvironment.getApplication().cacheDir,"scope354-${System.nanoTime()}");val store=SessionStore(dir);val file=store.start("real","test")
  store.append("real","test",recordingRows(s,params.map{it to it.label},null,now))
  val lines=file.readLines();assertEquals(3,lines.size);assertTrue(lines[1].contains("1234"));assertTrue(lines[1].contains("stale"));assertTrue(lines[2].contains("unavailable"));assertFalse(lines[2].contains(",valid"))
 }
 @Test fun recordingPreferenceSurvivesModelRecreationAndDefaultsOff(){
  val app=RuntimeEnvironment.getApplication();app.getSharedPreferences("settings",0).edit().clear().commit()
  val model=DashboardModel(app);assertFalse(model.state.value.recordAllParameters)
  model.setRecordAllParameters(true);assertTrue(DashboardModel(app).state.value.recordAllParameters)
  model.setRecordAllParameters(false);assertFalse(DashboardModel(app).state.value.recordAllParameters)
 }
 @Test fun balancedQueueCoversAllTelemetryButKeepsThreeForegroundSlots(){
  val poller=TelemetryPoller(listOf("F","H1","H2","17DTC"),setOf("17DTC"));val seen=mutableListOf<String>()
  repeat(400){seen+=poller.next(setOf("F"),it.toLong(),foregroundOnly=false)!!}
  assertEquals(300,seen.count{it=="F"});assertEquals(100,seen.count{it.startsWith("H")});assertFalse("17DTC" in seen)
  repeat(20){assertEquals("F",poller.next(setOf("F"),1000,foregroundOnly=true))}
 }
 @Test fun sharedCanBlocksNeedNoExtraRequestsAndSimulationQuantifiesLatency(){
  val p=profile();val commands=p.usable.groupBy{it.command};assertTrue(commands.values.any{it.size>5})
  fun simulate(hiddenMs:Int,all:Boolean):Triple<Double,Int,Int>{
   val poller=TelemetryPoller(listOf("F","H1","H2"));var elapsed=0;val foregroundAt=mutableListOf<Int>();var hidden=0
   repeat(4000){val cmd=poller.next(setOf("F"),elapsed.toLong(),foregroundOnly=!all)!!;elapsed+=if(cmd=="F")50 else hiddenMs;if(cmd=="F")foregroundAt+=elapsed else hidden++}
   val gaps=foregroundAt.zipWithNext{a,b->b-a};return Triple(gaps.average(),gaps.maxOrNull()!!,hidden)
  }
  val base=simulate(50,false);val equal=simulate(50,true);val slow=simulate(200,true)
  assertEquals(50.0,base.first,.01);assertEquals(66.67,equal.first,.1);assertEquals(116.67,slow.first,.1);assertEquals(1000,equal.third)
  val json=org.json.JSONObject().put("kind","serial-transport-simulation-not-vehicle-measurement").put("foreground_cost_ms",50).put("baseline_mean_gap_ms",base.first).put("equal_cost_all_mean_gap_ms",equal.first).put("equal_cost_all_max_gap_ms",equal.second).put("slow_hidden_cost_ms",200).put("slow_hidden_all_mean_gap_ms",slow.first).put("slow_hidden_all_max_gap_ms",slow.second).put("profile_parameters",p.usable.size).put("profile_command_groups",commands.size)
  val f=File(System.getProperty("screenshotDir"),"recording354-latency.json");f.parentFile?.mkdirs();f.writeText(json.toString(2));println(json)
 }
 @Test fun failedHiddenCommandsBackOffAndStopCompetingWithVisibleReads(){
  val poller=TelemetryPoller(listOf("F","H"));repeat(3){poller.complete("H",false,0)}
  repeat(12){assertEquals("F",poller.next(setOf("F"),100,foregroundOnly=false))}
 }
 @Test fun csvWriteBenchmarkComparesVisibleAndCompleteFrames(){
  val params=profile().usable;val now=android.os.SystemClock.elapsedRealtime()
  fun measure(items:List<PsaParam>):Double {
   val dir=File(RuntimeEnvironment.getApplication().cacheDir,"write354-${System.nanoTime()}");val store=SessionStore(dir);store.start("real","MED17_4_2")
   val rows=items.associateWith{Reading(123.0,"123",now)}
   repeat(5){store.append("real","MED17_4_2",rows)}
   val start=System.nanoTime();repeat(50){store.append("real","MED17_4_2",rows)}
   val ms=(System.nanoTime()-start)/1000000.0/50
   assertEquals(1+55*items.size,store.current!!.readLines().size)
   return ms
  }
  val report=org.json.JSONObject().put("kind","host-filesystem-benchmark-not-phone-storage").put("visible_parameters",8).put("all_parameters",params.size).put("visible_append_mean_ms",measure(params.take(8))).put("all_append_mean_ms",measure(params))
  val file=File(System.getProperty("screenshotDir"),"recording354-write.json");file.parentFile?.mkdirs();file.writeText(report.toString(2));println(report)
 }

}
