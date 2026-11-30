package br.com.frenchdiag.data
import org.junit.Test
import org.junit.Assert.*
class Insights319Test {
 private fun p(key:String,unit:String="bar")=PsaParam(key,key,"22F001",unit,0,0,"double","text",1.0,100,0,0,emptyMap(),0,0,1)
 @Test fun comparisonsRequireBothChannelsAndIdenticalUnits(){
  val target=p("TurboInstr");val measured=p("TurboPress")
  assertNull(comparisonPair(target.label,listOf(target)))
  assertNotNull(comparisonPair(measured.label,listOf(target,measured)))
  assertNull(comparisonPair(target.label,listOf(target,measured.copy(unit="kPa"))))
  assertNull(comparisonPair("Coolant",listOf(target,measured)))
 }
 @Test fun partialResetsPreserveAlarmAndUnitSettings(){
  val alarm=AlarmRule(enabled=true,limit=120.0)
  val c=PanelConfig(fontSize=32,textSizes=mapOf("Coolant" to 40),spans=mapOf("Coolant" to 2),alarms=mapOf("Coolant" to alarm),unitOverrides=mapOf("Coolant" to "°F"),columns=4)
  LayoutPart.entries.forEach{val restored=restorePanelPart(c,it);assertEquals(c.alarms,restored.alarms);assertEquals(c.unitOverrides,restored.unitOverrides);assertEquals(4,restored.columns)}
  assertEquals(c.textSizes,restorePanelPart(c,LayoutPart.APPEARANCE).textSizes)
 }
 @Test fun clusterPartialResetKeepsOtherBoardAndInstruments(){
  val slot=MeterSlot("TurboPress",style="text",min=0.0,max=3.0,valueSp=42,portraitPlacement=MeterPlacement(.1f,.2f,.3f,.4f))
  val landscape=listOf(MeterSlot("Coolant",style="lcd"));val boards=MeterSettings(listOf(slot),landscape)
  LayoutPart.entries.forEach{part->val restored=restoreMeterPart(boards,part,false);assertEquals(landscape,restored.landscapeSlots);assertEquals("TurboPress",restored.slots.first().parameter);assertEquals(slot.min,restored.slots.first().min);assertEquals(slot.max,restored.slots.first().max)}
  assertEquals(slot.portraitPlacement,restoreMeterPart(boards,LayoutPart.APPEARANCE,false).slots.first().portraitPlacement)
 }
 @Test fun connectionDiagnosisUsesConfirmedTransportEvidence(){
  assertTrue(connectionDiagnosis(DashboardState(connecting=true)).stage.contains("Bluetooth"))
  assertEquals("Resposta do adaptador",connectionDiagnosis(DashboardState(connecting=true,adapterReady=true)).stage)
  val s=DashboardState(connecting=true,adapterReady=true,health=ConnectionHealth(exchanges=listOf(ExchangeResult(1,10,true))))
  assertEquals("Comunicação com a ECU",connectionDiagnosis(s).stage)
 }
 @Test fun explanationDoesNotConfuseRegulatorPercentWithPressure(){
  assertFalse(sensorHelp(p("FuelPressReg","%")).measures.contains("Pressão do combustível"))
  assertTrue(sensorHelp(p("FuelPress")).measures.contains("Pressão"))
 }
}
