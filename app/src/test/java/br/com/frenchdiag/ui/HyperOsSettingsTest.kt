package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HyperOsSettingsTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private var closed=0;private var layoutOpened=0
 private fun content(){rule.runOnUiThread{rule.activity.setSystemBarsVisible(true);rule.activity.setContent{FrenchDiagTheme("Escuro",false,AppAppearance(dockStyle="HYPEROS")){SettingsSheet(DashboardState(appearance=AppAppearance(dockStyle="HYPEROS")),{closed++},{},{},{},{},{},{_,_,_,_,_->},onLayouts={layoutOpened++})}}}}
 private fun capture(name:String){rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=File(System.getProperty("screenshotDir"),name);f.parentFile.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 @Test fun rootUsesLargeHeadingPillSearchAndColoredGroupsWithWorkingSearch(){
  content();rule.onNodeWithTag("hyperos_settings_title").assertIsDisplayed();rule.onNodeWithTag("settings_search").assertIsDisplayed()
  val heading=rule.onNodeWithTag("hyperos_settings_title").fetchSemanticsNode().boundsInRoot
  val search=rule.onNodeWithTag("settings_search").fetchSemanticsNode().boundsInRoot
  assertTrue(search.top>heading.bottom)
  assertTrue(listOf(Icons.Rounded.Bluetooth,Icons.Rounded.Speed,Icons.Rounded.Palette,Icons.Rounded.Route).map{hyperOsIconColor(it)}.distinct().size>=4)
  capture("hyperos-settings-reference.png")
  rule.onNodeWithTag("settings_search").performTextInput("backup")
  rule.onNodeWithText("Salvar/carregar layout").performScrollTo().performClick();rule.runOnIdle{assertEquals(1,layoutOpened)}
  rule.onNodeWithContentDescription("Limpar pesquisa").performClick()
  rule.onNodeWithTag("settings_group_1").performScrollTo().performClick()
  rule.onNode(hasText("Painel e manômetros") and hasAnyAncestor(hasTestTag("settings_header"))).assertExists()
  capture("hyperos-settings-panel.png")
  rule.onNodeWithTag("settings_back").performClick();rule.onNodeWithTag("hyperos_settings_title").assertIsDisplayed()
  rule.onNodeWithTag("settings_back").performClick();rule.runOnIdle{assertEquals(1,closed)}
 }
 @Test @Config(qualifiers="pt-rBR-w393dp-h640dp-port-mdpi") fun smallScreensScrollAndKeepTheBackControlAndCompactHeading(){
  content();rule.onNodeWithTag("settings_scroll").performTouchInput{swipeUp()}
  rule.onNode(hasText("Configurações") and hasAnyAncestor(hasTestTag("settings_header"))).assertIsDisplayed()
  rule.onNodeWithTag("settings_group_5").performScrollTo().performClick();rule.onNodeWithText("Ajuda e suporte").assertExists()
  rule.onNodeWithTag("settings_back").performClick();rule.onNodeWithTag("hyperos_settings_title").assertExists()
 }
 @Test fun glassIsRemovedAndLegacyPreferencesAndBackupsMigrateWithoutDroppingLayouts(){
  assertEquals(listOf("CLASSIC","EXPRESSIVE","HYPEROS"),AppearanceCodec.dockStyles)
  assertEquals("HYPEROS",AppearanceCodec.decode("""{"dockStyle":"GLASS","customHex":"#112233","accent":"CUSTOM"}""").effectiveDockStyle)
  val s=LayoutFileCodec.snapshot(DashboardState(panel=PanelConfig(columns=6,alarms=mapOf("05" to AlarmRule(enabled=true,limit=105.0))),appearance=AppAppearance(dockStyle="HYPEROS",accent="CUSTOM",customHex="#112233")))
  val old=JSONObject(LayoutFileCodec.encode(s));old.getJSONObject("appearance").put("dockStyle","GLASS")
  val restored=LayoutFileCodec.decode(old.toString());assertEquals("HYPEROS",restored.appearance.effectiveDockStyle);assertEquals(s.panel,restored.panel);assertEquals("#112233",restored.appearance.customHex)
  val imported=PersonalizationBackupCodec.decode(PersonalizationBackupCodec.encode(PersonalizationBackup(1000,listOf(restored))))
  assertEquals(restored,imported.layouts.single())
 }
}
