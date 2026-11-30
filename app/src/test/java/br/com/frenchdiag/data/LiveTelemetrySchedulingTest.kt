package br.com.frenchdiag.data

import org.junit.Assert.*
import org.junit.Test

class LiveTelemetrySchedulingTest {
 @Test fun overlappingScreensKeepIndependentVisibilityOwnersAndReleaseWithoutLeaks(){
  val c=TelemetryConsumers();c.report("Revs",true);c.report("Revs",true);c.report("TurboPress",true)
  c.report("Revs",false);assertEquals(setOf("Revs","TurboPress"),c.snapshot())
  c.report("Revs",false);c.report("TurboPress",false);c.report("Revs",false);assertTrue(c.snapshot().isEmpty())
 }
 @Test fun eachActiveBlockGetsAnEqualTurnInsteadOfRpmBeforeEveryOtherRead(){
  val poller=TelemetryPoller(telemetryPollingCommands(listOf("rpm","turbo","oil","coolant","hidden"),"rpm",null))
  val active=setOf("rpm","turbo","oil","coolant")
  val sequence=List(80){poller.next(active,it*100L,foregroundOnly=true)}
  active.forEach{assertEquals(20,sequence.count{x->x==it})}
  assertFalse(sequence.contains("hidden"));assertTrue(sequence.windowed(4).all{it.toSet()==active})
 }
 @Test fun changingScreensStopsTheOtherScreenEvenDuringRecordingAndTrips(){
  val base=DashboardState(meters=MeterSettings(listOf(MeterSlot("0B",showVacuum=true))),graphKeys=listOf("oldGraph"),panel=PanelConfig(alarms=mapOf("05" to AlarmRule(enabled=true))))
  for(s in listOf(base,base.copy(recording=true),base.copy(currentTrip=Trip(profile="OBD-II")))){
   val gauges=s.copy(fullShiftVisible=true)
   val keys=pollingPriority(gauges,pollingVisible(gauges,setOf("oldMain"),setOf("42")),2000)
   assertTrue(keys.containsAll(setOf("0B","05","42")))
   assertFalse(keys.contains("oldMain"));assertFalse(keys.contains("oldGraph"))
   val main=pollingPriority(s,pollingVisible(s,setOf("0D"),emptySet()),2000)
   assertFalse(main.contains("0B"));assertFalse(main.contains("33"));assertTrue(main.contains("0D"))
   assertTrue(livePollingFocused(gauges,emptySet(),emptySet()));assertTrue(livePollingFocused(s,setOf("0D"),emptySet()))
  }
 }
}
