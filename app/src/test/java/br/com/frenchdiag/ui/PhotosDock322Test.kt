package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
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
class PhotosDock322Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 @Test fun everyDestinationAndSettingsRemainReachable(){
  var current by mutableStateOf(0);var settings=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Column(Modifier.fillMaxWidth()){PhotosDock322(current,{current=it},appearance=AppAppearance(dockStyle="PHOTOS"),onSettings={settings++})}}}}
  (0..4).forEach{i->rule.onNodeWithTag("dock_tab_$i").performClick();rule.runOnIdle{assertEquals(i,current)}}
  rule.onNodeWithContentDescription("Configurações").performClick();rule.runOnIdle{assertEquals(1,settings)}
 }
 @Test fun narrowDockDoesNotHideDestinations(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Claro",false){Box(Modifier.width(320.dp)){PhotosDock322(2,{},appearance=AppAppearance(dockStyle="PHOTOS"),onSettings={})}}}}
  (0..4).forEach{rule.onNodeWithTag("dock_tab_$it").assertExists()};rule.onNodeWithTag("dock_active_label_2",useUnmergedTree=true).assertExists();rule.onNodeWithTag("dock_settings").assertIsDisplayed()
 }
 @Test fun activeNameMovesWithSelection(){
  var current by mutableStateOf(0)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){PhotosDock322(current,{current=it},appearance=AppAppearance(dockStyle="PHOTOS"),onSettings={})}}}
  rule.onNodeWithTag("dock_active_label_0",useUnmergedTree=true).assertExists()
  rule.onNodeWithTag("dock_active_label_1",useUnmergedTree=true).assertDoesNotExist()
  rule.onNodeWithTag("dock_tab_1").performClick()
  rule.onNodeWithTag("dock_active_label_1",useUnmergedTree=true).assertExists()
  rule.onNodeWithTag("dock_active_label_0",useUnmergedTree=true).assertDoesNotExist()
 }
 @Test fun removedDestinationsLeaveNoReplacement(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){PhotosDock322(0,{},appearance=AppAppearance(dockStyle="PHOTOS",dockDestinations=listOf(4,0)),onSettings={})}}}
  rule.onNodeWithTag("dock_tab_4").assertIsDisplayed();rule.onNodeWithTag("dock_tab_0").assertIsDisplayed()
  (1..3).forEach{rule.onNodeWithTag("dock_tab_$it").assertDoesNotExist()}
  rule.onNodeWithTag("dock_more").assertDoesNotExist();rule.onNodeWithContentDescription("Mais destinos").assertDoesNotExist();rule.onNodeWithTag("dock_settings").assertIsDisplayed()
 }
 @Test fun shortcutEditorChangesOrderAndPreviewImmediately(){
  val a=mutableStateOf(AppAppearance(dockStyle="PHOTOS",dockTranslucent=false))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Column{DockShortcutEditor323(a.value){a.value=it};ExpressiveDockPreview(a.value)}}}}
  rule.onNodeWithTag("dock_move_up_4").performClick();rule.runOnIdle{assertEquals(listOf(0,1,2,4,3),a.value.dockDestinations)}
  rule.onNodeWithTag("dock_include_2").performClick();rule.onNodeWithTag("dock_tab_2").assertDoesNotExist()
  rule.onNodeWithTag("dock_tab_4").performClick()
  rule.onNodeWithTag("dock_preview").assert(SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.StateDescription,"Registros"))
  rule.onNodeWithTag("dock_shortcuts_reset").performClick();rule.runOnIdle{assertEquals(listOf(0,1,2,3,4),a.value.dockDestinations)}
 }
 @Test fun previewNeverStartsRealRecording(){
  var toggled=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){CompositionLocalProvider(LocalDockRecordToggle321 provides {toggled++}){ExpressiveDockPreview(AppAppearance(dockStyle="PHOTOS",dockTranslucent=false))}}}}
  rule.onNodeWithTag("dock_tab_4").performTouchInput{longClick()};rule.runOnIdle{assertEquals(0,toggled)}
 }
 @Test fun removingShortcutShrinksExpressiveAndKeepsItemWidth(){
  val a=mutableStateOf(AppAppearance(dockStyle="PHOTOS"))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){PhotosDock322(0,{},appearance=a.value,onSettings={})}}}
  val before=rule.onNodeWithTag("photos_dock_surface").fetchSemanticsNode().boundsInRoot.width
  val tabWidth=rule.onNodeWithTag("dock_tab_1").fetchSemanticsNode().boundsInRoot.width
  rule.runOnUiThread{a.value=a.value.copy(dockDestinations=listOf(0,1,2,4))}
  val after=rule.onNodeWithTag("photos_dock_surface").fetchSemanticsNode().boundsInRoot.width
  assertTrue(after<before);assertEquals(tabWidth,rule.onNodeWithTag("dock_tab_1").fetchSemanticsNode().boundsInRoot.width,.1f)
  rule.onNodeWithTag("dock_tab_3").assertDoesNotExist()
 }
 @Test fun classicUsesSelectedOrderAndShrinks(){
  val a=mutableStateOf(AppAppearance(dockStyle="CLASSIC"))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){TraditionalDock(0,{},{},a.value)}}}
  val before=rule.onNodeWithTag("classic_dock_surface").fetchSemanticsNode().boundsInRoot.width
  val cell=rule.onNodeWithTag("traditional_tab_1").fetchSemanticsNode().boundsInRoot.width
  rule.runOnUiThread{a.value=a.value.copy(dockDestinations=listOf(4,1,0))}
  assertTrue(rule.onNodeWithTag("classic_dock_surface").fetchSemanticsNode().boundsInRoot.width<before)
  assertEquals(cell,rule.onNodeWithTag("traditional_tab_1").fetchSemanticsNode().boundsInRoot.width,.1f)
  assertTrue(rule.onNodeWithTag("traditional_tab_4").fetchSemanticsNode().boundsInRoot.left<rule.onNodeWithTag("traditional_tab_0").fetchSemanticsNode().boundsInRoot.left)
  rule.onNodeWithTag("traditional_tab_2").assertDoesNotExist();rule.onNodeWithTag("dock_settings").assertIsDisplayed()
 }
 @Test fun colorOsKeepsSeparatePanelAndSettingsWhileCustomizingCenter(){
  val a=mutableStateOf(AppAppearance(dockStyle="COLOROS",dockTranslucent=false))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){ExpressiveDock(0,{},appearance=a.value,onSettings={})}}}
  val before=rule.onNodeWithTag("expressive_solid_surface").fetchSemanticsNode().boundsInRoot.width
  val cell=rule.onNodeWithTag("dock_tab_1").fetchSemanticsNode().boundsInRoot.width
  rule.runOnUiThread{a.value=a.value.copy(dockDestinations=listOf(4,1))}
  val panel=rule.onNodeWithTag("dock_tab_0").fetchSemanticsNode().boundsInRoot
  val center=rule.onNodeWithTag("expressive_solid_surface").fetchSemanticsNode().boundsInRoot
  val settings=rule.onNodeWithTag("dock_settings").fetchSemanticsNode().boundsInRoot
  assertTrue(center.width<before);assertTrue(panel.right<center.left);assertTrue(center.right<settings.left)
  assertEquals(cell,rule.onNodeWithTag("dock_tab_1").fetchSemanticsNode().boundsInRoot.width,.1f)
  assertTrue(rule.onNodeWithTag("dock_tab_4").fetchSemanticsNode().boundsInRoot.left<rule.onNodeWithTag("dock_tab_1").fetchSemanticsNode().boundsInRoot.left)
  rule.onNodeWithTag("dock_tab_2").assertDoesNotExist();assertEquals(listOf(0,4,1),a.value.orderedDockDestinations)
 }
 @Test fun colorOsEditorKeepsPanelFixed(){
  val a=mutableStateOf(AppAppearance(dockStyle="COLOROS",dockTranslucent=false))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Column{DockShortcutEditor323(a.value){a.value=it};ExpressiveDockPreview(a.value)}}}}
  rule.onNodeWithTag("dock_include_0").assertIsNotEnabled();rule.onNodeWithTag("dock_move_down_0").assertIsNotEnabled();rule.onNodeWithTag("dock_move_up_1").assertIsNotEnabled()
  rule.onNodeWithTag("dock_include_2").performClick();rule.onNodeWithTag("dock_tab_2").assertDoesNotExist()
  rule.onNodeWithTag("dock_tab_0").assertIsDisplayed();rule.onNodeWithTag("dock_settings").assertIsDisplayed()
 }
 @Test fun legacyStyleKeepsTransparencyAndCustomShortcutsRoundTrip(){
  val original=AppAppearance(dockStyle="EXPRESSIVE",dockOpacity=.23f,dockTranslucent=true,dockDestinations=listOf(4,0,2))
  val restored=AppearanceCodec.decode(AppearanceCodec.encode(original));assertEquals("PHOTOS",restored.effectiveDockStyle);assertEquals(.23f,restored.dockOpacity);assertTrue(restored.dockTranslucent);assertEquals(listOf(4,0,2),restored.dockDestinations)
  assertFalse(AppearanceCodec.dockStyles.contains("EXPRESSIVE"));assertEquals("PHOTOS",AppAppearance().effectiveDockStyle)
  assertEquals(listOf(0,1,2,3,4),AppearanceCodec.normalizeDockDestinations(listOf(-1,4,4,99)))
 }
 @Test fun stylePersistsAndDefaultMigrationDoesNotOverrideLaterChoices(){
  val prefs=rule.activity.getSharedPreferences("photos_migration_test",0);prefs.edit().clear().commit()
  applyPhotosDock322(prefs);assertEquals("PHOTOS",AppearanceCodec.decode(prefs.getString("appAppearance",null)).effectiveDockStyle)
  prefs.edit().putString("appAppearance",AppearanceCodec.encode(AppAppearance(dockStyle="CLASSIC"))).commit();applyPhotosDock322(prefs)
  assertEquals("CLASSIC",AppearanceCodec.decode(prefs.getString("appAppearance",null)).effectiveDockStyle)
  assertEquals("PHOTOS",AppearanceCodec.decode(AppearanceCodec.encode(AppAppearance(dockStyle="PHOTOS"))).effectiveDockStyle)
 }
}
