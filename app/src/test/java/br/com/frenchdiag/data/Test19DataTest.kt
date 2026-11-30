package br.com.frenchdiag.data
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import android.os.SystemClock
import java.nio.file.Files
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class Test19DataTest {
 @Test fun freshnessIsExplicitForRpmOrdinaryAndTpms(){
  for((key,ttl) in listOf("Revs" to 1500L,"Coolant" to 8000L,"P_FL" to 60000L)){
   assertTrue(ReadingFreshness.fresh(key,1000,1000+ttl));assertFalse(ReadingFreshness.fresh(key,1000,1001+ttl))
   assertFalse(ReadingFreshness.fresh(key,1000,999))
   val rule=AlarmRule(enabled=true,limit=10.0)
   assertTrue(AlarmEvaluator.active(rule,Reading(20.0,"20",1000),true,1000+ttl,false,key))
   assertFalse(AlarmEvaluator.active(rule,Reading(20.0,"20",1000),true,1001+ttl,false,key))
  }
 }
 @Test fun failedFramesNeitherRefreshOldSamplesNorKeepExpiredOnes(){
  val previous=mapOf("Coolant" to Reading(90.0,"90",1000))
  val failed=mapOf("Coolant" to Reading(null,"—",8000,quality="unavailable"))
  assertEquals(1000L,mergeTelemetry(previous,failed,8000).getValue("Coolant").time)
  assertNull(mergeTelemetry(previous,failed,9001).getValue("Coolant").value)
 }
 @Test fun batchingPreservesProfilesAcquisitionTimesAndStaleQuality(){
  val store=SessionStore(Files.createTempDirectory("test19-csv").toFile());val f=store.start("real","OBD-II")
  org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(10))
  val t=SystemClock.elapsedRealtime()
  fun p(key:String)=PsaParam(key,"","01", "rpm",0,0,"integer","text",1.0,100,0,0,emptyMap(),0,0,1)
  store.appendBatch("real",listOf("Motor" to mapOf(p("Revs") to Reading(900.0,"900",t-2000,acquiredAt=1234)),"Câmbio" to mapOf(p("OilTemp") to Reading(80.0,"80",t,acquiredAt=5678))))
  val rows=f.readLines().drop(1).map{SessionStore.parse(it)}
  assertEquals(2,rows.size);assertEquals("Motor",rows[0][2]);assertEquals("stale",rows[0][10]);assertEquals("1234",rows[0][7]);assertEquals("Câmbio",rows[1][2]);assertEquals("valid",rows[1][10])
 }
 @Test fun economyNeverSlowsVisibleUiOrConfiguredAlarms(){
  assertEquals(250L,pollingPause(true,false,false,false))
  assertEquals(1L,pollingPause(true,false,false,true));assertEquals(1L,pollingPause(true,true,false,false));assertEquals(1L,pollingPause(true,false,true,false));assertEquals(1L,pollingPause(false,false,false,false))
 }
}
