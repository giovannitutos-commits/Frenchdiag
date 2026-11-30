package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Test19UiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun restorer():StateRestorationTester {
  rule.runOnUiThread{val root=rule.activity.findViewById<android.view.ViewGroup>(android.R.id.content);(root.getChildAt(0) as? androidx.compose.ui.platform.AbstractComposeView)?.disposeComposition();root.removeAllViews()}
  return StateRestorationTester(rule)
 }
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 @Test @Config(qualifiers="pt-rBR-w873dp-h393dp-land-mdpi") fun groupedSettingsWorkInLandscape(){groupedSettingsKeepDirtyRecordingOptionsOnRecreation()}
 @Test fun groupedSettingsKeepDirtyRecordingOptionsOnRecreation(){
  val restore=restorer();var saved=false
  restore.setContent{FrenchDiagTheme("Escuro",false){SettingsSheet(DashboardState(),{},{},{},{},{},{},onSave={_,_,interval,recording,_->assertEquals(500L,interval);assertTrue(recording);saved=true})}}
  for(i in 0..5)rule.onNodeWithTag("settings_group_$i").assertExists()
  capture("test19-settings-${rule.activity.resources.configuration.orientation}.png")
  rule.onNodeWithTag("settings_group_4").performScrollTo().performClick()
  rule.onNodeWithText("0,5 s").performClick()
  rule.onNodeWithText("Gravar sessão em CSV").performScrollTo()
  rule.onNodeWithContentDescription("Gravar sessão em CSV").assertIsOff().performClick().assertIsOn()
  restore.emulateSavedInstanceStateRestore()
  rule.onNodeWithContentDescription("Gravar sessão em CSV").assertIsOn()
  rule.onNodeWithTag("settings_save").performClick();assertTrue(saved)
 }
 @Test fun meterDraftAndSelectedTabSurviveRecreation(){
  val restore=restorer();var saved:MeterSettings?=null
  restore.setContent{FrenchDiagTheme("Escuro",false){MeterSettingsEditor(DashboardState(),{}, {saved=it})}}
  rule.onNodeWithTag("edit_meter_1").performScrollTo().performClick()
  rule.onNodeWithTag("meter_tab_1").performClick()
  rule.onNodeWithTag("meter_value_size").performScrollTo().performTouchInput{click(center)}
  val label=rule.onAllNodes(hasText("Tamanho do valor",substring=true)).fetchSemanticsNodes().single().config[androidx.compose.ui.semantics.SemanticsProperties.Text].single().text
  restore.emulateSavedInstanceStateRestore()
  rule.onNodeWithTag("meter_tab_1").assertIsSelected()
  rule.onNodeWithText(label).assertExists()
  rule.onNodeWithTag("meter_live_preview").assertIsDisplayed()
  capture("test19-meter-size.png")
  rule.onNodeWithTag("save_meter_slot").performClick()
  rule.onNodeWithTag("save_meters").performClick()
  assertTrue(saved!!.slots[1].valueSp>12);assertEquals(0,saved!!.slots[0].valueSp)
 }
 @Test fun completeShiftAlertIsReachableFromInstruments(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){FullShiftScreen(DashboardState(),{}, {})}}}
  rule.onNodeWithTag("shift_screen").performTouchInput{click()}
  rule.onNodeWithTag("shift_settings").performClick()
  rule.onNodeWithTag("open_shift_alert").performClick()
  rule.onNodeWithText("Cores e rotações").assertIsDisplayed()
  rule.onNodeWithText("Alerta sonoro na troca").performScrollTo().assertIsDisplayed()
  rule.onNodeWithText("Vibração na troca").assertExists()
 }
 @Test fun primaryEcuStatusWinsOverFreshOptionalReadings(){
  val now=10000L
  val s=DashboardState(connected=true,ecuLastValidAt=1000,readings=mapOf("P_FL" to Reading(32.0,"32",now)))
  assertEquals(HeaderLink.NO_DATA,headerLink(s,now))
  assertEquals(HeaderLink.RECONNECTING,headerLink(s.copy(reconnecting=true),now))
 }
}
