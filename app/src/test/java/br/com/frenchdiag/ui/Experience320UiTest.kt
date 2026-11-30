@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[35],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Experience320UiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun model():DashboardModel{val app=rule.activity.application;app.getSharedPreferences("settings",0).edit().putBoolean("connectionIntroShown",true).apply();return (app as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model}
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{
  val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0}
  val node=android.graphics.RenderNode("qa").apply{setPosition(0,0,v.width,v.height)};val canvas=node.beginRecording();v.draw(canvas);node.endRecording()
  val rendered=org.robolectric.util.ReflectionHelpers.callStaticMethod<android.graphics.Bitmap>(android.graphics.HardwareRenderer::class.java,"createHardwareBitmap",org.robolectric.util.ReflectionHelpers.ClassParameter.from(android.graphics.RenderNode::class.java,node),org.robolectric.util.ReflectionHelpers.ClassParameter.from(Int::class.javaPrimitiveType!!,v.width),org.robolectric.util.ReflectionHelpers.ClassParameter.from(Int::class.javaPrimitiveType!!,v.height))
  val b=rendered.copy(android.graphics.Bitmap.Config.ARGB_8888,false);rendered.recycle();val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()
 }}
 private fun back(){rule.waitForIdle();rule.runOnUiThread{rule.activity.onBackPressedDispatcher.onBackPressed()};rule.waitForIdle()}
 @Test fun mainBackOffersExitMinimizeCancelAndInternalBackKeepsNavigation(){
  val model=model()
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,DashboardState())}}}
  back();capture("320-exit.png");rule.onNodeWithTag("exit_app_confirm").assertIsDisplayed();rule.onNodeWithTag("minimize_app_confirm").assertIsDisplayed();rule.onNodeWithText("Cancelar").performClick();rule.onNodeWithTag("exit_app_confirm").assertDoesNotExist();assertFalse(rule.activity.isFinishing)
  rule.runOnUiThread{rule.activity.setSystemBarsVisible(true)}
  rule.onNodeWithTag("reveal_dock").performClick()
  rule.onNodeWithTag("dock_tab_1").performClick()
  rule.onNodeWithTag("shift_screen").assertExists()
  back();rule.onNodeWithTag("exit_app_confirm").assertDoesNotExist()
  back();rule.onNodeWithTag("exit_app_confirm").assertIsDisplayed()
  rule.onNodeWithText("Cancelar").performClick()
 }
 @Test fun exitDialogCallbacksAreIndependent(){
  var cancelled=0;var minimized=0;var exited=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){ExitChoice320({cancelled++},{minimized++},{exited++})}}}
  rule.onNodeWithTag("minimize_app_confirm").performClick();assertEquals(1,minimized);assertEquals(0,exited)
  rule.onNodeWithTag("exit_app_confirm").performClick();assertEquals(1,exited)
  rule.onNodeWithText("Cancelar").performClick();assertEquals(1,cancelled)
 }
 @Test fun sevenSettingsCategoriesAndPersistentSearchReachNewAndExistingCallbacks(){
  var meters=0;var terminal=0;var selected=""
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){SettingsSheet(DashboardState(),{},{},{},{},{},{},{_,_,_,_,_->},onMeters={meters++},onExperience={selected=it},onTerminal={terminal++})}}}
  capture("320-settings.png")
  for(i in 0..6)rule.onNodeWithTag("settings_group_$i").performScrollTo().assertExists()
  rule.onNodeWithTag("settings_group_1").performScrollTo().performClick()
  rule.onNodeWithTag("settings_search").assertIsDisplayed().performTextInput("ponteiro")
  rule.onNodeWithText("Personalizar manômetros").performScrollTo().performClick();assertEquals(1,meters)
  rule.onNodeWithTag("settings_search").performTextClearance();rule.onNodeWithTag("settings_search").performTextInput("luminosidade")
  rule.onNodeWithText("Modo noturno / AMOLED automático").performScrollTo().performClick();assertEquals("night",selected)
  rule.onNodeWithTag("settings_search").performTextClearance();rule.onNodeWithTag("settings_search").performTextInput("sniffer")
  rule.onNodeWithText("Terminal OBD / CAN").performScrollTo().performClick();assertEquals(1,terminal)
 }
 @Test fun fiveMainDestinationsPlusSeparateSettings(){
  var page=-1;var settings=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){ExpressiveDock(0,{page=it},appearance=AppAppearance(dockLabels=true),onSettings={settings++})}}}
  for(i in 0..4)rule.onNodeWithTag("dock_tab_$i").assertExists()
  rule.onNodeWithTag("dock_settings").assertExists()
  rule.onNodeWithTag("dock_tab_5").assertDoesNotExist()
  rule.onNodeWithTag("dock_tab_2").performClick();assertEquals(2,page)
  rule.onNodeWithTag("dock_settings").performClick();assertEquals(1,settings)
 }
 @Test fun searchHasBreathingRoomAndSettingsHaveOneHomeForBackupsAndTechnicalRecording(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){SettingsSheet(DashboardState(),{},{},{},{},{},{},{_,_,_,_,_->})}}}
  val search=rule.onNodeWithTag("settings_search").fetchSemanticsNode().boundsInRoot
  val status=rule.onNodeWithTag("settings_vehicle_status").fetchSemanticsNode().boundsInRoot
  assertTrue(status.top-search.bottom>=11.9f)
  rule.onNodeWithTag("settings_group_2").performScrollTo().performClick()
  rule.onNodeWithText("Salvar/carregar layout").assertDoesNotExist()
  rule.onNodeWithTag("settings_back").performClick()
  rule.onNodeWithTag("settings_group_6").performScrollTo().performClick()
  rule.onNodeWithText("Salvar/carregar layout").performScrollTo().assertExists()
  rule.onNodeWithContentDescription("Gravar log de comunicação").assertDoesNotExist()
  rule.onNodeWithTag("settings_back").performClick()
  rule.onNodeWithTag("settings_group_4").performScrollTo().performClick()
  rule.onNodeWithTag("recording_advanced").performScrollTo().performClick()
  rule.onNodeWithContentDescription("Gravar log de comunicação").performScrollTo().assertExists()
 }
 @Test fun parameterAlarmEntryOpensItsOwnTab(){
  var alarms=0;var panel=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){SettingsSheet(DashboardState(),{},{},{},{},{},{},{_,_,_,_,_->},onPanel={panel++},onParameterAlarms={alarms++})}}}
  rule.onNodeWithTag("settings_group_3").performScrollTo().performClick()
  rule.onNodeWithText("Alarmes por parâmetro").performScrollTo().performClick();assertEquals(1,alarms);assertEquals(0,panel)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){PanelEditor(DashboardState(),{},initialTab=2){_,_,_->}}}}
  rule.onNodeWithText("Alarmes").assertIsSelected()
 }
 @Test fun guideShowsCurrentNavigationAndRoutesThroughEveryStep(){
  var done=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){IntroScreen{done++}}}}
  introSteps.forEachIndexed{i,item->
   rule.onNodeWithTag("intro_title").performScrollTo().assertTextEquals(item.title)
   rule.onNodeWithTag("intro_route").performScrollTo().assertExists()
   assertTrue(item.location.contains("→"));assertTrue(item.destination in 0..5)
   if(i==2)capture("320-teste2-guide.png")
   rule.onNodeWithTag("intro_next").performClick()
  }
  assertEquals(1,done)
  val prefs=rule.activity.getSharedPreferences("welcome",0);prefs.edit().putBoolean("introComplete",true).remove("guideVersion").commit()
  assertTrue(IntroPreferences(rule.activity).complete);IntroPreferences(rule.activity).finish();assertTrue(IntroPreferences(rule.activity).complete)
 }
 @Test @Config(qualifiers="pt-rBR-w873dp-h393dp-land-mdpi") fun landscapeSettingsKeepSearchBackAndLastCategoryReachable(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){SettingsSheet(DashboardState(),{},{},{},{},{},{},{_,_,_,_,_->})}}}
  rule.onNodeWithTag("settings_search").assertIsDisplayed();rule.onNodeWithTag("settings_back").assertIsDisplayed();rule.onNodeWithTag("settings_group_6").performScrollTo().assertIsDisplayed();capture("320-teste2-settings-landscape.png")
 }

 @Test fun searchOpensTechnicalRecordingAndClearsTheQuery(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){SettingsSheet(DashboardState(),{},{},{},{},{},{},{_,_,_,_,_->})}}}
  rule.onNodeWithTag("settings_search").performTextInput("log comunicação")
  rule.onNodeWithText("Gravar log de comunicação",useUnmergedTree=true).performScrollTo().performClick()
  assertEquals("",rule.onNodeWithTag("settings_search").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.EditableText].text)
  rule.onNodeWithContentDescription("Gravar log de comunicação").performScrollTo().assertExists()
 }

 @Test fun settingsRemainUsableWithLargeTextAcrossAllExistingStyles(){
  rule.runOnUiThread{org.robolectric.RuntimeEnvironment.setFontScale(1.3f)}
  assertEquals(1.3f,org.robolectric.RuntimeEnvironment.getFontScale(),.001f)
  for(style in listOf("EXPRESSIVE","HYPEROS","CLASSIC")){
   val appearance=AppAppearance(dockStyle=style)
   rule.runOnUiThread{rule.activity.setContent{androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(1f,1.3f)){FrenchDiagTheme("Escuro",false,appearance){SettingsSheet(DashboardState(appearance=appearance),{},{},{},{},{},{},{_,_,_,_,_->})}}}}
   rule.onNodeWithTag("settings_search").assertIsDisplayed();rule.onNodeWithTag("settings_back").assertIsDisplayed();rule.onNodeWithTag("settings_group_6").performScrollTo().assertIsDisplayed()
   if(style=="EXPRESSIVE")capture("320-teste2-settings-large-text.png")
  }
 }

 @Test fun settingsButtonIsOutsideTheFiveDestinationDock(){
  var settings=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){ExpressiveDock(0,{},appearance=AppAppearance(dockLabels=true),onSettings={settings++})}}}
  val end=rule.onNodeWithTag("dock_tab_4").fetchSemanticsNode().boundsInRoot
  val gear=rule.onNodeWithTag("dock_settings").fetchSemanticsNode().boundsInRoot
  assertTrue(gear.left>end.right);capture("320-teste3-dock.png")
  rule.onNodeWithTag("dock_settings").performClick();assertEquals(1,settings)
 }
 @Test fun activeNightUsesBlueForAllThemeControlsAcrossStyles(){
  val prefs=rule.activity.getSharedPreferences("settings",0)
  rule.runOnUiThread{prefs.edit().putString("experience320",ExperienceCodec.encode(ExperienceConfig(night="ON"))).commit()}
  var palette:androidx.compose.material3.ColorScheme?=null
  for(style in listOf("EXPRESSIVE","HYPEROS","CLASSIC")){
   val appearance=AppAppearance(dockStyle=style)
   rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false,appearance){val colors=androidx.compose.material3.MaterialTheme.colorScheme;androidx.compose.runtime.SideEffect{palette=colors};SettingsSheet(DashboardState(appearance=appearance),{},{},{},{},{},{},{_,_,_,_,_->})}}}
   rule.waitForIdle();val colors=palette!!
   assertEquals(androidx.compose.ui.graphics.Color.Black,colors.background)
   for(color in listOf(colors.primary,colors.secondary,colors.tertiary,colors.primaryContainer,colors.secondaryContainer,colors.tertiaryContainer,colors.primaryFixed,colors.primaryFixedDim,colors.secondaryFixed,colors.secondaryFixedDim,colors.tertiaryFixed,colors.tertiaryFixedDim))assertTrue(color.blue>color.green)
   if(style!="CLASSIC")capture("320-teste3-night-$style.png")
  }
 }

 @Test fun pictureInPictureIsAvailableInSettingsOnly(){
  var topic=""
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){SettingsSheet(DashboardState(),{},{},{},{},{},{},{_,_,_,_,_->},onExperience={topic=it})}}}
  rule.onNodeWithTag("settings_group_2").performScrollTo().performClick()
  rule.onNodeWithText("Picture-in-Picture (PiP)").performScrollTo().performClick();assertEquals("pip",topic)
 }
 @Test fun livePanelAndGaugeMenuHaveNoPictureInPictureShortcut(){
  val model=model()
  rule.runOnUiThread{rule.activity.setSystemBarsVisible(true);rule.activity.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,DashboardState())}}}
  rule.onNodeWithText("Picture-in-Picture").assertDoesNotExist()
  rule.onNodeWithTag("reveal_dock").performClick();rule.onNodeWithTag("dock_tab_1").performClick()
  rule.onNodeWithTag("shift_screen").performClick();rule.onNodeWithTag("shift_settings").performClick()
  rule.onNodeWithTag("open_gauge_pip").assertDoesNotExist()
 }


}
