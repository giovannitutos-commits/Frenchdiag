package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import android.os.SystemClock
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
class HomeVacuum352Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun sample(now:Long):DashboardState{
  val base=PsaCatalog(rule.activity).profiles.first{it.name=="MED17_4_2"}
  val turbo=base.parameters.first{it.label=="TurboPress"}
  val manifold=turbo.copy(label="IntakeAirPress",unit="kPa",command="220001")
  val profile=base.copy(parameters=base.parameters.filter{it.label!="IntakeAirPress"}+manifold)
  return DashboardState(connected=true,activeProfile=profile,selectedProfile=profile.name,pressureUnit="bar",selectionSaved=true,pinned=listOf("TurboPress","TurboInstr"),readings=mapOf("TurboPress" to Reading(1100.0,"1100",now),"TurboInstr" to Reading(1200.0,"1200",now),"IntakeAirPress" to Reading(40.0,"40",now),"AtmosphPress" to Reading(1000.0,"1000",now)))
 }
 @Test fun homeUsesSameManifoldAsGaugeAndLeavesRequestedPressureIndependent(){
  val now=10000L;val s=sample(now);val params=panelParameters(s)
  val p=params.first{it.label=="TurboPress"};val target=params.first{it.label=="TurboInstr"}
  assertEquals(-600.0,panelRelativePressure(p,s.readings[p.label],s,now)!!.value!!,.001)
  assertEquals(-.6,meterReading(s,MeterSlot("TurboPress",showVacuum=true),now).value!!,.001)
  assertEquals(200.0,panelRelativePressure(target,s.readings[target.label],s,now)!!.value!!,.001)
  assertEquals(1100.0,s.readings[p.label]!!.value!!,0.0)
  val off=s.copy(panel=s.panel.copy(vacuumEnabled=mapOf("TurboPress" to false)))
  assertEquals(0.0,panelRelativePressure(p,s.readings[p.label],off,now)!!.value!!,0.0)
  assertEquals(200.0,panelRelativePressure(target,s.readings[target.label],off,now)!!.value!!,.001)
 }
 @Test fun missingStaleOrInvalidManifoldDoesNotInventVacuum(){
  val now=10000L;val s=sample(now);val p=panelParameters(s).first{it.label=="TurboPress"}
  for(bad in listOf<Reading?>(null,Reading(40.0,"40",1),Reading(0.0,"0",now),Reading(Double.NaN,"",now))){
   val readings=if(bad==null)s.readings-"IntakeAirPress"else s.readings+("IntakeAirPress" to bad)
   assertEquals(100.0,panelRelativePressure(p,readings[p.label],s.copy(readings=readings),now)!!.value!!,.001)
  }
  assertEquals(-600.0,panelRelativePressure(p,null,s.copy(readings=s.readings-"TurboPress"),now)!!.value!!,.001)
  assertNull(panelRelativePressure(p,null,s.copy(connected=false),now))
 }
 @Test fun manifoldIsPrioritizedOnlyWithActualTurboVisibleAndExtremaUseItsHistory(){
  val now=10000L;val s=sample(now).copy(extrema=mapOf("TurboPress" to (1100.0 to 1800.0),"IntakeAirPress" to (30.0 to 140.0)))
  assertTrue("IntakeAirPress" in pollingPriority(s,setOf("TurboPress"),now))
  assertFalse("IntakeAirPress" in panelPressureDependencies(s,setOf("TurboInstr"),now))
  assertFalse("IntakeAirPress" in panelPressureDependencies(s,setOf("Coolant"),now))
  val p=panelParameters(s).first{it.label=="TurboPress"}
  assertEquals(300.0 to 1400.0,panelPressureExtrema(p,s,now))
 }
 @Test fun individualChoicesSurviveBackupAndOldLayouts(){
  val s=sample(10000L);val config=s.panel.copy(vacuumEnabled=mapOf("TurboPress" to false,"TurboInstr" to true),landscape=PanelConfig(vacuumEnabled=mapOf("TurboPress" to true)))
  assertEquals(config,PanelCodec.decode(PanelCodec.encode(config)))
  val layout=LayoutFileCodec.snapshot(s.copy(panel=config))
  assertEquals(config,LayoutFileCodec.decode(LayoutFileCodec.encode(layout)).panel)
  val old=org.json.JSONObject(LayoutFileCodec.encode(LayoutFileCodec.snapshot(s)));old.getJSONObject("panel").remove("vacuumEnabled")
  assertTrue(panelVacuumEnabled("TurboPress",LayoutFileCodec.decode(old.toString()).panel))
 }
 @Test fun homeActuallyDisplaysVacuumAndSwitchSavesPerParameter(){
  val now=SystemClock.elapsedRealtime();val s=sample(now)
  var saved:PanelConfig?=null
  val p=panelParameters(s).first{it.label=="TurboPress"}
  val expected=displayReading(p,panelRelativePressure(p,s.readings[p.label],s,now),s).first
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){DensePanel(s)}}}
  rule.onAllNodesWithText(expected).assertCountEquals(1)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){OrientationPanelEditor(s,{ },initialVisualKey="TurboPress",landscapeMode=false,onOrientation={_,_,_,_->},onSave={_,_,config->saved=config})}}}
  rule.onNodeWithTag("parameter_show_vacuum").performScrollTo().assertIsOn().performClick()
  rule.onNodeWithText("Salvar",useUnmergedTree=true).performClick()
  rule.runOnIdle{assertNotNull(saved);assertFalse(panelVacuumEnabled("TurboPress",saved!!));assertTrue(panelVacuumEnabled("TurboInstr",saved!!))}
 }
}
