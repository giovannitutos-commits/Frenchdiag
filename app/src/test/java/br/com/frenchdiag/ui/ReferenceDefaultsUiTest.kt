package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.*
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import android.os.SystemClock
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReferenceDefaultsUiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun state():DashboardState {
  val p=PsaCatalog(rule.activity).profiles.first{it.name=="MED17_4_2"};val preset=ReferencePanelDefaults.bothOrientations(p.usable);val now=SystemClock.elapsedRealtime()
  return DashboardState(activeProfile=p,selectedProfile=p.name,pinned=preset.selected,selectionSaved=true,panel=preset.config,connected=true,demo=true,rpmAt=now,values=mapOf("0C" to 1400.0),readings=p.usable.associate{it.label to Reading(if(it.label=="Revs")1400.0 else if(it.unit=="mbar")890.0 else 14.0,"14",now)},extrema=p.usable.associate{it.label to (0.0 to if(it.unit=="mbar")900.0 else 20.0)})
 }
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 @Test fun labeledDockStaysCompactAndFitsEveryLabelWithLargeFonts(){
  rule.runOnUiThread{rule.activity.setContent{val d=LocalDensity.current;CompositionLocalProvider(LocalDensity provides Density(d.density,1.5f)){FrenchDiagTheme("Escuro",false){ExpressiveDock(4,{},appearance=AppAppearance())}}}}
  assertTrue(rule.onNodeWithTag("expressive_dock").getUnclippedBoundsInRoot().height<=60.dp)
  assertEquals(48.dp,rule.onNodeWithTag("dock_settings").getUnclippedBoundsInRoot().height)
  expressiveTabs.forEach{label->
   val layouts=mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
   rule.onNodeWithText(label).assertIsDisplayed().performSemanticsAction(SemanticsActions.GetTextLayoutResult){it(layouts)}
   val l=layouts.single();assertFalse(label,l.didOverflowHeight);assertFalse(label,l.isLineEllipsized(0));assertTrue(label,l.getLineRight(0)<=l.size.width+1f)
  }
  capture("teste12-dock-compacta.png")
 }
 @Test fun referenceRowsFollowThePhotoWithoutGapsAndWithFullWidthBarsAndText(){
  val s=state();val rows=panelGridRows(s)
  assertEquals(ReferencePanelDefaults.cardRows,rows.take(3).map{r->r.map{it.parameter.label}})
  rows.forEach{assertEquals(s.panel.columns,it.sumOf{cell->cell.span})}
  assertEquals(ReferencePanelDefaults.order,rows.flatten().map{it.parameter.label})
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())){DensePanel(s)}}}}
  rule.onNodeWithTag("panel_Gear_card").assertIsDisplayed();rule.onNodeWithTag("panel_IntakeAirPress_card").assertIsDisplayed();capture("teste12-painel-padrao.png")
  rule.onNodeWithTag("panel_Errors_text").performScrollTo().assertIsDisplayed();capture("teste12-painel-final.png")
 }
 @Test fun firstUseSeedsBothOrientationsAndUpdatesKeepCustomAndEmptyLayouts(){
  val m=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  rule.waitUntil(10000){m.state.value.profiles.isNotEmpty()};m.setAutoConnect(false)
  m.configureProfile("MED17_4_2",0,"CAN")
  assertEquals(ReferencePanelDefaults.order,m.state.value.pinned);assertEquals(6,m.state.value.panel.columns);assertEquals(12,m.state.value.panel.landscape!!.columns)
  val custom=m.state.value.panel.copy(fontSize=31,styles=mapOf("Battery" to "text"))
  m.setPinned(listOf("Battery"));m.setPanel(custom);m.configureProfile("AL4",1,"CAN");m.configureProfile("MED17_4_2",0,"CAN")
  assertEquals(listOf("Battery"),m.state.value.pinned);assertEquals(custom,m.state.value.panel)
  m.setPinned(emptyList());m.configureProfile("AL4",1,"CAN");m.configureProfile("MED17_4_2",0,"CAN")
  assertTrue(m.state.value.selectionSaved);assertTrue(m.state.value.pinned.isEmpty());assertEquals(custom,m.state.value.panel)
  rule.runOnIdle{val recreated=DashboardModel(rule.activity.application);assertEquals(custom,recreated.state.value.panel);assertTrue(recreated.state.value.pinned.isEmpty());androidx.lifecycle.ViewModelStore().apply{put("recreated",recreated);clear()}}
 }
 @Test fun resetIsAvailableOnReadingsTabAndOnlySavesTheCurrentOrientation(){
  val base=state();val alarm=AlarmRule(enabled=true,limit=100.0);val original=base.panel.copy(columns=2,fontSize=32,styles=mapOf("Battery" to "bar"),alarms=mapOf("Coolant" to alarm))
  var saved:Triple<List<String>,Map<String,String>,PanelConfig>?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){OrientationPanelEditor(base.copy(panel=original,pinned=listOf("Battery")),{},landscapeMode=false,onOrientation={_,_,_,_->},onSave={a,b,c->saved=Triple(a,b,c)})}}}
  rule.onNodeWithTag("restore_panel_default").performScrollTo().performClick();assertNull(saved);capture("teste12-redefinir-painel.png")
  rule.onNodeWithText("Salvar").performClick()
  rule.runOnIdle{val result=requireNotNull(saved);assertEquals(ReferencePanelDefaults.order,result.first);assertEquals(6,result.third.columns);assertEquals(alarm,result.third.alarms["Coolant"]);assertEquals(original.landscape,result.third.landscape);assertEquals("bar",result.third.styles["Revs"])}
 }
 @Test fun individualResetChangesOnlyTheChosenParameterAndKeepsAlarms(){
  val base=state();val alarm=AlarmRule(enabled=true,limit=1800.0)
  val custom=base.panel.copy(columns=3,styles=base.panel.styles+mapOf("TurboPress" to "card","Battery" to "text"),spans=base.panel.spans+mapOf("TurboPress" to 1,"Battery" to 2),textSizes=mapOf("TurboPress" to 40,"Battery" to 24),alarms=mapOf("TurboPress" to alarm))
  var saved:PanelConfig?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){OrientationPanelEditor(base.copy(panel=custom),{},initialVisualKey="TurboPress",landscapeMode=false,onOrientation={_,_,_,_->},onSave={_,_,c->saved=c})}}}
  rule.onNodeWithTag("restore_parameter_default").performScrollTo().performClick();rule.onNodeWithText("Salvar").performClick()
  rule.runOnIdle{val result=requireNotNull(saved);assertEquals("bar",result.styles["TurboPress"]);assertEquals(3,result.spans["TurboPress"]);assertEquals(16,result.textSizes["TurboPress"]);assertEquals(custom.styles["Battery"],result.styles["Battery"]);assertEquals(custom.spans["Battery"],result.spans["Battery"]);assertEquals(24,result.textSizes["Battery"]);assertEquals(alarm,result.alarms["TurboPress"])}
 }
 @Test fun cancelAfterResetDoesNotSaveTheDraft(){
  var saved=false;var dismissed=false;val s=state().copy(pinned=listOf("Battery"))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){OrientationPanelEditor(s,{dismissed=true},landscapeMode=false,onOrientation={_,_,_,_->},onSave={_,_,_->saved=true})}}}
  rule.onNodeWithTag("restore_panel_default").performScrollTo().performClick();rule.onNodeWithText("Cancelar").performClick();assertTrue(dismissed);assertFalse(saved)
 }
}
