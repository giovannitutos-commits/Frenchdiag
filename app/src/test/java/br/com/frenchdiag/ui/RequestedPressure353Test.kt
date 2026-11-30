package br.com.frenchdiag.ui
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class RequestedPressure353Test {
 private val now=10000L
 private fun sample():DashboardState {
  val base=PsaCatalog(RuntimeEnvironment.getApplication()).profiles.first{it.name=="MED17_4_2"}
  val profile=base
  return DashboardState(connected=true,activeProfile=profile,selectedProfile=profile.name,pressureUnit="bar",readings=mapOf("TurboPress" to Reading(1100.0,"1100",now),"TurboInstr" to Reading(900.0,"900",now),"IntakeAirPress" to Reading(250.0,"250",now),"IntakeAirPressInstr" to Reading(400.0,"400",now),"AtmosphPress" to Reading(1000.0,"1000",now)))
 }
 @Test fun requestedVacuumUsesRequestedManifoldNotActualManifold(){
  val s=sample();val p=panelParameters(s).first{it.label=="TurboInstr"}
  assertEquals(-600.0,panelRelativePressure(p,s.readings[p.label],s,now)!!.value!!,.001)
  assertEquals(-.6,meterReading(s,MeterSlot("TurboInstr",showVacuum=true),now).value!!,.001)
  assertEquals(-.75,meterReading(s,MeterSlot("TurboPress",showVacuum=true),now).value!!,.001)
  assertEquals(900.0,s.readings["TurboInstr"]!!.value!!,0.0)
  val changed=s.copy(readings=s.readings+("IntakeAirPressInstr" to Reading(1800.0,"1800",now)))
  assertEquals(800.0,panelRelativePressure(p,changed.readings[p.label],changed,now)!!.value!!,.001)
 }
 @Test fun requestedAdmissionAlwaysSubtractsAtmosphereAndRespectsVacuumChoice(){
  val s=sample();val p=panelParameters(s).first{it.label=="IntakeAirPressInstr"}
  assertEquals(-600.0,panelRelativePressure(p,s.readings[p.label],s,now)!!.value!!,.001)
  val off=s.copy(panel=s.panel.copy(vacuumEnabled=mapOf(p.label to false)))
  assertEquals(0.0,panelRelativePressure(p,s.readings[p.label],off,now)!!.value!!,0.0)
  assertEquals(-.6,meterReading(s,MeterSlot(p.label,showVacuum=true),now).value!!,.001)
  val positive=s.copy(readings=s.readings+(p.label to Reading(2200.0,"2200",now)))
  assertEquals(1.2,meterReading(positive,MeterSlot(p.label),now).value!!,.001)
 }
 @Test fun missingRequestedManifoldFallsBackToRequestedTurboNeverActual(){
  val s=sample();val p=panelParameters(s).first{it.label=="TurboInstr"}
  for(r in listOf<Reading?>(null,Reading(400.0,"400",1),Reading(0.0,"0",now))){
   val readings=if(r==null)s.readings-"IntakeAirPressInstr"else s.readings+("IntakeAirPressInstr" to r)
   assertEquals(-100.0,panelRelativePressure(p,readings[p.label],s.copy(readings=readings),now)!!.value!!,.001)
  }
 }
 @Test fun requestedSourceIsScheduledAndHistoryUsesSameSource(){
  val s=sample().copy(extrema=mapOf("IntakeAirPressInstr" to (300.0 to 2200.0),"TurboInstr" to (900.0 to 1800.0)))
  val p=panelParameters(s).first{it.label=="TurboInstr"}
  assertTrue("IntakeAirPressInstr" in panelPressureDependencies(s,setOf(p.label),now))
  assertFalse("IntakeAirPress" in panelPressureDependencies(s,setOf(p.label),now))
  assertEquals(300.0 to 2200.0,panelPressureExtrema(p,s,now))
  assertTrue("AtmosphPress" in panelPressureDependencies(s,setOf("IntakeAirPressInstr"),now+1000))
 }
}
