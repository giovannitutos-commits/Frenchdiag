package br.com.frenchdiag.data

import org.junit.Assert.*
import org.junit.Test

class ReferenceDefaultsTest {
 private fun p(label:String)=PsaParam(label,label,"21C1","",0,1,"integer","text",1.0,100,0,0,emptyMap(),0,0,1)
 @Test fun referenceIncludesExactlyTheFortyTwoReadingsInPhotographOrder(){
  val expected=listOf("Gear","FuelLevel","ExternalTemp","IntakeAirPressInstr","IntakeAirPress","FuelPressInstr","FuelPress","FuelPressReg","AlternatorTemp","AlternatorCurrent","ECUtemp","UpO2Volt","DownO2Volt","UpO2Heat","DownO2Heat","UpMixCorr","DownMixCorr","Revs","TurboInstr","TurboPress","OilPressInstr","OilPress","AirFlowInstr","AirFlow","ThrottleAngleInstr","ThrottleAngle","InCamDephaserInstr","InCamDephaser","InCamDephaserValve","TorqIgnAdvInstr","TorqIgnAdv","TorqAirFlowInstr","TorqAirFlow","TorqLost","TurboWastegate","TurboBlowOff","AccelPedalPos","AlternatorCharge","OilPumpValve","KnockSensor","KnockSensorThr","Errors")
  assertEquals(42,expected.size)
  val preset=ReferencePanelDefaults.bothOrientations((expected.reversed()+"Battery"+"Coolant").map(::p))
  assertEquals(expected,preset.selected);assertNull(preset.config.landscapePinned)
  for(config in listOf(preset.config,preset.config.forOrientation(true))){
   assertTrue(config.showExtrema);assertFalse(config.widePanel);assertEquals(-1,config.shiftPosition)
   ReferencePanelDefaults.cardRows.flatten().forEach{assertEquals("card",config.styles[it])}
   (ReferencePanelDefaults.pressureBars+ReferencePanelDefaults.lowerBars).forEach{assertEquals("bar",config.styles[it]);assertEquals(config.columns,config.spans[it])}
   (ReferencePanelDefaults.textRows+ReferencePanelDefaults.lowerText).forEach{assertEquals("text",config.styles[it]);assertEquals(config.columns,config.spans[it])}
  }
  assertEquals(preset.config,PanelCodec.decode(PanelCodec.encode(preset.config)))
 }
 @Test fun absentParametersAreOmittedAndEnabledTpmsIsRetained(){
  val available=listOf("Revs","TurboPress","FuelLevel","P_FLpressure").map(::p)
  assertEquals(listOf("FuelLevel","Revs","TurboPress","P_FLpressure"),ReferencePanelDefaults.create(available).selected)
  val generic=listOf("0C","05","0D","42").map(::p);val fallback=ReferencePanelDefaults.create(generic)
  assertEquals(generic.map{it.label},fallback.selected);assertEquals("bar",fallback.config.styles["0C"])
 }
 @Test fun compactDockHasLabelsByDefaultAndExplicitPreviousChoicesSurvive(){
  assertTrue(AppAppearance().dockLabels);assertTrue(AppearanceCodec.decode("{}").dockLabels)
  assertFalse(AppearanceCodec.decode("{\"dockLabels\":false}").dockLabels)
 }
}
