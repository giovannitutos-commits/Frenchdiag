package br.com.frenchdiag.ui

import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
class VacuumSource328Test {
 private val now=10000L
 private fun sample(name:String="MED17_4_2"):DashboardState {
  val p=PsaCatalog(RuntimeEnvironment.getApplication()).profiles.first{it.name==name}
  val turbo=p.usable.first{it.label.equals("TurboPress",true)}.label
  return DashboardState(connected=true,fullShiftVisible=true,selectedProfile=p.name,activeProfile=p,pressureUnit="bar",meters=MeterSettings(listOf(MeterSlot("TurboPress",showVacuum=true))),readings=mapOf(turbo to Reading(1000.0,"1000",now),"AtmosphPress" to Reading(1000.0,"1000",now),"IntakeAirPress" to Reading(380.0,"380",now-200)))
 }
 @Test fun vacuumUsesFreshManifoldPressureWhenTheTurboSensorStaysAtAtmosphere(){
  val s=sample();val slot=s.meters.slots.single();val shown=meterReading(s,slot,now)
  assertEquals(-.62,shown.value!!,.000001);assertEquals("-0,6",shown.text);assertEquals(-1.0,shown.min,0.0)
  assertEquals(1000.0,s.readings.getValue("TurboPress").value!!,0.0);assertEquals(380.0,s.readings.getValue("IntakeAirPress").value!!,0.0)
  assertEquals(0.0,meterReading(s,slot.copy(showVacuum=false),now).value!!,0.0)
  assertEquals(now-200,meterVacuumReading(slot,s,now,"mbar")!!.time)
 }
 @Test fun theSameRealSourceMovesFromVacuumThroughZeroToBoostWithoutDoubleSubtraction(){
  val s=sample();val slot=s.meters.slots.single()
  for((absolute,relative) in listOf(380.0 to -.62,1000.0 to 0.0,2400.0 to 1.4)){
   val state=s.copy(readings=s.readings+("IntakeAirPress" to Reading(absolute,"",now)))
   assertEquals(relative,meterReading(state,slot,now).value!!,.000001)
  }
  val altitude=s.copy(readings=s.readings+("AtmosphPress" to Reading(850.0,"",now)))
  assertEquals(-.47,meterReading(altitude,slot,now).value!!,.000001)
 }
 @Test fun theActiveGaugeQueuesOnlyItsManifoldDependencyAndReleasesItWhenVacuumIsDisabled(){
  for(name in listOf("MED17_4_2","MED17_4_4")){
   val s=sample(name);val slot=s.meters.slots.single()
   val on=pollingPriority(s,pollingVisible(s,setOf("OilPress"),emptySet()),now)
   assertTrue(on.contains("IntakeAirPress"));assertFalse(on.any{meterIsBoostPressure(it)});assertFalse(on.contains("OilPress"));assertFalse(on.contains("IntakeAirPressInstr"))
   val off=s.copy(meters=MeterSettings(listOf(slot.copy(showVacuum=false))))
   assertFalse(pollingPriority(off,emptySet(),now).contains("IntakeAirPress"))
   val main=s.copy(fullShiftVisible=false)
   assertFalse(pollingPriority(main,setOf("OilPress"),now).contains("IntakeAirPress"))
  }
 }
 @Test fun staleMissingFutureOrInvalidManifoldSamplesNeverBecomeInventedVacuum(){
  val s=sample();val slot=s.meters.slots.single()
  val invalid=listOf<Reading?>(null,Reading(380.0,"",1),Reading(380.0,"",now+1),Reading(0.0,"",now),Reading(-1.0,"",now),Reading(Double.NaN,"",now))
  for(r in invalid){
   val state=s.copy(readings=if(r==null)s.readings-"IntakeAirPress"else s.readings+("IntakeAirPress" to r))
   assertNull(meterVacuumReading(slot,state,now,"mbar"));assertEquals(0.0,meterReading(state,slot,now).value!!,0.0)
  }
  assertNull(meterReading(s.copy(connected=false),slot,now).value)
 }
 @Test fun unitsAndTheExistingVacuumSettingSurviveBackupAndDoNotResetTheGauge(){
  val s=sample();val slot=s.meters.slots.single().copy(style="sport",vacuumReferenceMbar=980.0)
  val intake=s.activeProfile!!.usable.first{it.label=="IntakeAirPress"}.copy(unit="kPa")
  val profile=s.activeProfile!!.copy(parameters=s.activeProfile!!.parameters.map{if(it.label==intake.label)intake else it})
  val state=s.copy(activeProfile=profile,readings=s.readings+(intake.label to Reading(38.0,"38",now)))
  assertEquals(-.62,meterReading(state,slot,now).value!!,.000001)
  val saved=LayoutFileCodec.decode(LayoutFileCodec.encode(LayoutFileCodec.snapshot(state.copy(meters=MeterSettings(listOf(slot))))))
  assertEquals(slot,saved.meters.slots.single())
 }
}
