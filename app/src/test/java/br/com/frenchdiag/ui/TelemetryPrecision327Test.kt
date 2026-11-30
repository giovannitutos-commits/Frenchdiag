package br.com.frenchdiag.ui

import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
class TelemetryPrecision327Test {
 private fun sample():DashboardState {
  val p=PsaCatalog(RuntimeEnvironment.getApplication()).profiles.first{it.name=="MED17_4_2"};val now=android.os.SystemClock.elapsedRealtime().coerceAtLeast(1)
  val values=(1..4).associate{"Cyl.${it}AdvCorr" to Reading(-it*.7,"",now)}+mapOf("TurboPress" to Reading(1090.0,"1090",now),"TurboInstr" to Reading(2400.0,"2400",now),"AtmosphPress" to Reading(1000.0,"1000",now))
  return DashboardState(connected=true,activeProfile=p,selectedProfile=p.name,readings=values,pressureUnit="bar")
 }
 @Test fun gaugesAndScaleUseOneDecimalForBoostAndIntegersForCorrectionsWithoutChangingSamples(){
  val s=sample();val now=s.readings.getValue("TurboPress").time
  val boost=meterReading(s,MeterSlot("TurboPress"),now)
  assertEquals("0,1",boost.text);assertEquals(.09,boost.value!!,.000001);assertEquals("0,0",formatMeterScale(0.0,boost));assertEquals("1,2",formatMeterScale(1.234,boost))
  val correction=meterReading(s,MeterSlot(UNIFIED_ADVANCE_KEY),now)
  assertEquals("-3",correction.text);assertEquals(-2.8,correction.value!!,.000001);assertEquals("0",formatMeterScale(0.0,correction));assertEquals("-3",formatMeterScale(-2.8,correction))
  assertEquals("-1",meterReading(s,MeterSlot("Cyl.1AdvCorr"),now).text)
  for(style in METER_STYLES.map{it.first})assertEquals("0,1",meterReading(s,MeterSlot("TurboPress",style=style),now).text)
  assertEquals(1090.0,s.readings.getValue("TurboPress").value!!,0.0)
 }
 @Test fun vacuumZeroAndParameterCardsFollowTheSamePrecision(){
  val s=sample();val now=s.readings.getValue("TurboPress").time
  val idle=s.copy(readings=s.readings+("TurboPress" to Reading(610.0,"",now)))
  assertEquals("-0,4",meterReading(idle,MeterSlot("TurboPress",showVacuum=true),now).text)
  val nearZero=s.copy(readings=s.readings+("TurboPress" to Reading(990.0,"",now)))
  assertEquals("0,0",meterReading(nearZero,MeterSlot("TurboPress",showVacuum=true),now).text)
  val correction=s.activeProfile!!.usable.first{it.label=="Cyl.4AdvCorr"}
  assertEquals("-3",displayReading(correction,s.readings[correction.label],s).first)
  val boost=s.activeProfile!!.usable.first{it.label=="TurboPress"}
  assertEquals("1,1",displayReading(boost,s.readings[boost.label],s).first) // Cards retain absolute ECU pressure.
 }
 @Test fun unifiedCorrectionIsLocalAndUsesTheExistingRpmBlockOnMed1742(){
  val s=sample();val p=s.activeProfile!!
  val blocks=advanceCorrectionParameters(s).map{it.command}.toSet()
  assertEquals(setOf(p.usable.first{it.label=="Revs"}.command),blocks)
  assertEquals(setOf("21C18001"),blocks);assertEquals(4,advanceCorrectionParameters(s).size)
 }
}
