package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.*
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.FrenchDiagApplication
import br.com.frenchdiag.data.*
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
class NineUiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun state():DashboardState {val cat=PsaCatalog(rule.activity);val profile=cat.profiles.first{it.name=="MED17_4_2"};return DashboardState(activeProfile=profile,selectedProfile=profile.name,profiles=cat.profiles,selectionSaved=true,pinned=listOf("Revs","TurboInstr","ExternalTemp","Battery"),panel=PanelConfig(columns=6,spans=mapOf("ExternalTemp" to 2),shortLabels=true,alarms=mapOf("Revs" to AlarmRule(enabled=true)),landscape=PanelConfig(columns=10,spans=mapOf("Revs" to 3))))}
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 @Test fun widerNameAndCompactHeaderKeepPlusWhole(){
  val m=(rule.activity.application as FrenchDiagApplication).carRuntime.model;m.markInitialConnectionShown();m.setAutoConnect(false)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(m,state())}}}
  rule.onNodeWithText("Temperatura externa").assertIsDisplayed();rule.onNodeWithText("Turbo sol.").assertIsDisplayed()
  val h=rule.onNodeWithTag("app_header",true).getUnclippedBoundsInRoot();val b=rule.onNodeWithTag("header_panel_actions").getUnclippedBoundsInRoot()
  assertTrue(h.height<=60.dp);assertTrue(b.top>=h.top);assertTrue(b.bottom<=h.bottom);assertTrue(b.height>=48.dp);capture("teste9-painel.png")
 }
 private fun settings(){
  var saved=false;rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){SettingsSheet(state(),{},{},{},{},{},{},onSave={_,_,_,_,_->saved=true})}}}
  rule.onNodeWithTag("settings_group_4").performScrollTo().performClick()
  val h=rule.onNodeWithTag("settings_header").getUnclippedBoundsInRoot();val foot=rule.onNodeWithTag("settings_save").getUnclippedBoundsInRoot()
  repeat(8){rule.onNodeWithTag("settings_scroll").performTouchInput{swipeUp()}}
  val label="Exporte sessões pela aba Registros. O CSV informa o horário, a idade e a qualidade de cada leitura."
  val bottom=rule.onNodeWithText(label).getUnclippedBoundsInRoot();repeat(3){rule.onNodeWithTag("settings_scroll").performTouchInput{swipeUp()}}
  assertEquals(bottom,rule.onNodeWithText(label).getUnclippedBoundsInRoot());assertEquals(h,rule.onNodeWithTag("settings_header").getUnclippedBoundsInRoot());assertEquals(foot,rule.onNodeWithTag("settings_save").getUnclippedBoundsInRoot())
  rule.onNodeWithText("Painel e alarmes").assertDoesNotExist();rule.onNodeWithTag("settings_save").performClick();assertTrue(saved);capture("teste9-configuracoes.png")
 }
 @Test fun settingsEndStaysStillInPortrait(){settings()}
 @Test @Config(qualifiers="pt-rBR-w800dp-h400dp-land-mdpi") fun settingsEndStaysStillInLandscape(){settings()}
 @Test fun moduleShortcutOpensCombinedTpmsWithoutSwitchingEcu(){
  val m=(rule.activity.application as FrenchDiagApplication).carRuntime.model;m.markInitialConnectionShown();m.setAutoConnect(false)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(m,state())}}}
  rule.onNodeWithTag("open_modules").performClick();rule.onNodeWithTag("choose_module_9").performScrollTo().performClick()
  rule.onNodeWithTag("tpms_together").assertIsDisplayed();rule.onNodeWithText("Sua central").assertDoesNotExist();rule.onNodeWithTag("save_tpms").assertIsEnabled();capture("teste9-tpms.png")
 }
 @Test fun holdAndDragMovesOnlyTheChosenItemAndKeepsWidths(){
  var current by mutableStateOf(state());var order:List<String>?=null;var timeout=600L
  rule.runOnUiThread{rule.activity.setContent{timeout=LocalViewConfiguration.current.longPressTimeoutMillis+100;FrenchDiagTheme("Escuro",false){Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())){DensePanel(current,onCustomize={},onReorder={l,_->order=l;current=current.copy(pinned=l)})}}}}
  val source=rule.onNodeWithTag("panel_Revs_bar").getUnclippedBoundsInRoot();val target=rule.onNodeWithTag("panel_Battery_card").getUnclippedBoundsInRoot();val parent=rule.onNodeWithTag("panel_drag_area").getUnclippedBoundsInRoot()
  rule.onNodeWithTag("panel_drag_area").performTouchInput{down(Offset(((source.left+source.right)/2-parent.left).toPx(),((source.top+source.bottom)/2-parent.top).toPx()));advanceEventTime(timeout);moveTo(Offset(((target.left+target.right)/2-parent.left).toPx(),((target.top+target.bottom)/2-parent.top).toPx()),500);up()}
  rule.waitForIdle();assertEquals(listOf("TurboInstr","ExternalTemp","Battery","Revs"),order);assertEquals(2,current.panel.spans["ExternalTemp"]);capture("teste9-reordenado.png")
 }
 private fun reset(landscape:Boolean){
  val s=state();var saved:PanelConfig?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){PanelEditor(s,{}){_,_,c->saved=c}}}}
  if(landscape)rule.onNodeWithTag("edit_orientation_true").performClick()
  rule.onNodeWithText("Layout").performClick();rule.onNodeWithTag("restore_panel_default").performScrollTo().performClick();rule.onNodeWithText("Salvar").performClick()
  assertEquals(s.panel.alarms,saved!!.alarms)
  if(landscape){assertEquals(s.panel.spans,saved!!.spans);assertEquals(12,saved!!.landscape!!.columns);assertTrue(saved!!.landscape!!.spans.isEmpty())}
  else{assertEquals(2,saved!!.columns);assertTrue(saved!!.spans.isEmpty());assertEquals(s.panel.landscape,saved!!.landscape)}
 }
 @Test fun portraitResetKeepsLandscapeAndAlarms(){reset(false)}
 @Test fun landscapeResetKeepsPortraitAndAlarms(){reset(true)}
 @Test fun dtcsFromOtherModulesShowTheirSourceAndMissingIsNotReportedAsNoFault(){
  val s=state().copy(tpmsEnabled=true,modules=mapOf(8 to ModuleReadings(8,PsaProfile("AM6v2",8,emptyList()),faults=listOf(PsaFault("P0700","28","Falha de câmbio",""))),4 to ModuleReadings(4,notice="Sem resposta")))
  val m=(rule.activity.application as FrenchDiagApplication).carRuntime.model;m.markInitialConnectionShown();m.setAutoConnect(false)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(m,s)}}}
  // A remaining gearbox DTC stays visible in the header after the motor's list was cleared.
  rule.onNodeWithTag("header_dtc").assertExists().performClick()
  rule.onNodeWithTag("page_title_2").assertTextEquals("Falhas")
  rule.onNodeWithText("P0700").performScrollTo().assertIsDisplayed();rule.onNodeWithText("Câmbio · AM6v2").assertExists();rule.onNodeWithText("Sem resposta").assertExists();rule.onNodeWithText("Nenhum DTC retornado nesta consulta.").assertDoesNotExist();capture("teste9-falhas.png")
 }
}
