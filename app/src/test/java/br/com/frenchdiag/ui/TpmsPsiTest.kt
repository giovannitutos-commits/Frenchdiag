package br.com.frenchdiag.ui
import br.com.frenchdiag.data.*
import android.os.SystemClock
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class TpmsPsiTest {
 private fun state()=DashboardState(connected=true,selectedProfile=Tpms.PROFILE,activeProfile=Tpms.profile,pressureUnit="bar")
 @Test fun allFourTiresUsePsiInCardsAndMetersDespiteEngineUnit(){
  val at=SystemClock.elapsedRealtime();val wheels=Tpms.profile.usable.filter{it.unit=="psi"};assertEquals(4,wheels.size)
  for(p in wheels){val s=state().copy(readings=mapOf(p.label to Reading(35.0,"35",at)))
   val card=displayReading(p,s.readings[p.label],s);assertEquals("psi",card.second);assertEquals(35.0,card.first.replace(',','.').toDouble(),.0001)
   val meter=meterReading(s,MeterSlot(p.label),at);assertEquals("psi",meter.unit);assertEquals(35.0,meter.value!!,.0001)
  }
 }
 @Test fun missingTireReadingsKeepPsiAndTemperatureKeepsItsOwnUnit(){
  val s=state();val pressure=Tpms.profile.usable.first{it.unit=="psi"};assertEquals("—" to "psi",displayReading(pressure,null,s))
  val t=Tpms.profile.usable.first{it.unit=="°C"};assertEquals("°C",displayReading(t,Reading(25.0,"25",SystemClock.elapsedRealtime()),s).second)
 }
 @Test fun enginePressureKeepsTheChosenUnitAndConversion(){
  val p=PsaParam("FuelPress","","21C1","mbar",0,2,"double","text",1.0,100,0,0,emptyMap(),0,0,1)
  val at=SystemClock.elapsedRealtime();val s=state().copy(activeProfile=PsaProfile("ENGINE",0,listOf(p)),readings=mapOf(p.label to Reading(1000.0,"1000",at)))
  val value=displayReading(p,s.readings[p.label],s);assertEquals("bar",value.second);assertEquals(1.0,value.first.replace(',','.').toDouble(),.0001)
  val meter=meterReading(s,MeterSlot(p.label),at);assertEquals("bar",meter.unit);assertEquals(1.0,meter.value!!,.0001)
 }
}
