package br.com.frenchdiag.data
import org.junit.Test
import org.junit.Assert.*

class Orientation324Test {
 @Test fun legacySeedsBothAndFirstSaveFreezesOtherOrientation(){
  val old=MeterSettings(listOf(MeterSlot("0C",style="sport")))
  val loaded=MeterCodec.decodeStrict(MeterCodec.encode(old));assertNull(loaded.landscapeSlots)
  val portrait=loaded.withOrientation324(MeterSettings(listOf(MeterSlot("05",style="text"))),false)
  assertEquals("05",portrait.slots.single().parameter);assertEquals(old.slots,portrait.forOrientation324(true).slots)
  val both=portrait.withOrientation324(MeterSettings(emptyList()),true)
  assertTrue(both.forOrientation324(true).slots.isEmpty());assertEquals(portrait.slots,both.slots)
  assertEquals(both,MeterCodec.decodeStrict(MeterCodec.encode(both)))
 }
 @Test fun visualsAndGlobalBackupRoundTripIndependently(){
  val p=MeterSlot("0C",style="torque_rs",portraitPlacement=MeterPlacement(.1f,.2f,.3f,.4f))
  val l=MeterSlot("05",style="text",landscapePlacement=MeterPlacement(.7f,.6f,.4f,.5f))
  val c=MeterSettings(listOf(p),listOf(l));assertTrue(MeterCodec.valid(c))
  val decoded=MeterCodec.decodeStrict(MeterCodec.encode(c));assertEquals(c,decoded)
  val saved=LayoutFileCodec.snapshot(DashboardState(meters=c))
  assertEquals(c,LayoutFileCodec.decode(LayoutFileCodec.encode(saved)).meters)
  assertFalse(MeterCodec.valid(c.copy(landscapeSlots=listOf(l.copy(size=Float.NaN)))))
 }
 @Test fun pollingUsesActiveBoardOnly(){
  val s=DashboardState(fullShiftVisible=true,meters=MeterSettings(listOf(MeterSlot("0C")),listOf(MeterSlot("05"))))
  assertTrue("0C" in gaugePollingDependencies(s,null));assertFalse("05" in gaugePollingDependencies(s,null))
  assertTrue("05" in gaugePollingDependencies(s.copy(meterLandscape=true),null));assertFalse("0C" in gaugePollingDependencies(s.copy(meterLandscape=true),null))
 }
 @Test fun clusterBackgroundEditsAndRemovalStayInTheirOrientation(){
  val original=ExperienceConfig(meterBackground="legacy",meterBackgroundDim=.2f)
  val portrait=original.withMeterBackground(original.copy(meterBackground="portrait",meterBackgroundFit="FIT"),false)
  assertEquals("legacy",portrait.forMeterBackground(true).meterBackground)
  val both=portrait.withMeterBackground(portrait.copy(meterBackground="",meterBackgroundDim=.6f),true)
  val saved=ExperienceCodec.decode(ExperienceCodec.encode(both))
  assertEquals("portrait",saved.forMeterBackground(false).meterBackground)
  assertEquals("FIT",saved.forMeterBackground(false).meterBackgroundFit)
  assertEquals("",saved.forMeterBackground(true).meterBackground)
  assertEquals(.6f,saved.forMeterBackground(true).meterBackgroundDim)
 }
 @Test fun panelImageAndGlassAreIndependentFromClusterAndKeepPreferences(){
  val c=ExperienceConfig(meterBackground="cluster",panelBackground="panel",panelGlass=true,panelOpacity=.3f)
  assertEquals(c,ExperienceCodec.decode(ExperienceCodec.encode(c)))
  assertFalse(c.copy(panelOpacity=Float.NaN).valid());assertFalse(c.copy(panelOpacity=0f).valid())
  assertFalse(triggerSettingsChanged(c,c.copy(panelGlass=false,panelBackground="other")))
 }
}
