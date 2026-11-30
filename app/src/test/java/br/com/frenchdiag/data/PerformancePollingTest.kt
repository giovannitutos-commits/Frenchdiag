package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class PerformancePollingTest {
 @Test fun failingGroupIsBackedOffAndRecoversWithoutStarvingHealthyGroups(){
  val p=TelemetryPoller(listOf("bad","healthy"))
  repeat(3){p.complete("bad",false,it*10L)}
  assertEquals(List(8){"healthy"},List(8){p.next(setOf("bad","healthy"),500)})
  assertEquals("bad",p.next(setOf("bad"),1020))
  p.complete("bad",true,1021)
  assertEquals("bad",p.next(setOf("bad"),1022))
 }
 @Test fun faultGroupHasItsOwnMinimumInterval(){
  val p=TelemetryPoller(listOf("17FF00","21C1"));p.complete("17FF00",true,100,10000)
  assertEquals(List(8){"21C1"},List(8){p.next(emptySet(),1000)})
  assertEquals("17FF00",p.next(setOf("17FF00"),10100))
 }
 @Test fun backgroundTpmsNeverReturnsToTheEnginePanelEvenWithLegacyState(){
  val params=panelParameters(DashboardState(selectedProfile="OBD-II",tpmsEnabled=true,tpmsScreenVisible=true))
  assertTrue(params.none{it.label.startsWith("P_FL")})
 }
 @Test fun invalidFramesKeepOnlyRecentSamplesAndNeverRenewThem(){
  val old=Reading(100.0,"100",1000)
  val bad=Reading(null,"—",2000,quality="invalid")
  assertEquals(old,mergeTelemetry(mapOf("Coolant" to old),mapOf("Coolant" to bad),2000)["Coolant"])
  assertEquals(bad,mergeTelemetry(mapOf("Coolant" to old),mapOf("Coolant" to bad),17000)["Coolant"])
 }
 @Test fun legitimateTextParametersAreNotMisclassifiedAsFailedQueries(){
  assertTrue(hasUsableTelemetry(mapOf("Status" to Reading(null,"ABCD",1))))
  assertFalse(hasUsableTelemetry(mapOf("Status" to Reading(null,"—",1))))
  assertFalse(hasUsableTelemetry(mapOf("Status" to Reading(null,"BAD",1,quality="invalid"))))
  assertFalse(hasUsableTelemetry(mapOf("Value" to Reading(Double.NaN,"NaN",1))))
 }
}
