package br.com.frenchdiag.ui
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class MeterFrameTest {
 private fun sample(at:Long):DashboardState {
  fun p(label:String,unit:String)=PsaParam(label,label,"21C1",unit,0,2,"integer","text",1.0,100,0,0,emptyMap(),0,0,1)
  val profile=PsaProfile("TEST",0,listOf(p("Revs","rpm"),p("Coolant","°C"),p("TurboPress","mbar")))
  return DashboardState(connected=true,selectedProfile=profile.name,activeProfile=profile,rpmAt=at,values=mapOf("0C" to 800.0),readings=mapOf("Revs" to Reading(800.0,"800",at),"Coolant" to Reading(92.0,"92",at),"TurboPress" to Reading(1800.0,"1800",at)))
 }
 @Test fun packetsBetweenTimerTicksNeverBlinkToMissing(){
  val tick=1000L
  for(at in listOf(1001L,1025L,1050L,1075L,1099L)){
   val s=sample(at).copy(values=mapOf("0C" to at.toDouble()))
   // The old timer-only path rejects each new valid packet as being in the future.
   assertTrue(s.meters.slots.map{meterReading(s,it,tick)}.all{it.raw==null})
   val frame=meterFrameReadings(s,tick,at)
   assertEquals(listOf(at.toDouble(),92.0,786.75),frame.map{it.raw});assertTrue(frame.all{it.text!="—" && !it.delayed})
  }
 }
 @Test fun delayedAndExpiredReadingsKeepTheirOriginalLimits(){
  val s=sample(1000)
  val delayed=meterFrameReadings(s,4001,4050);assertNull(delayed[0].raw);assertTrue(delayed.drop(1).all{it.raw!=null && it.delayed})
  val expired=meterFrameReadings(s,16001,16050);assertTrue(expired.all{it.raw==null && it.text=="—"})
  assertEquals(1000L,s.readings.getValue("Coolant").time)
 }
 @Test fun disconnectedAndActuallyFutureSamplesAreNotDisplayedAsLive(){
  val s=sample(1000)
  assertTrue(meterFrameReadings(s.copy(connected=false),1000,1050).all{it.raw==null})
  assertTrue(meterFrameReadings(sample(5000),1000,1050).all{it.raw==null})
 }
}
