package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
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
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DockAlertUiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun capture(name:String){rule.runOnIdle{val v=rule.activity.window.decorView;val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=File(System.getProperty("screenshotDir"),name);f.parentFile.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 @Test fun availableDockOptionsKeepAllRoutesAndSeparateSettingsAction(){
  val a=mutableStateOf(AppAppearance());var page=-1;var settings=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Column(Modifier.fillMaxWidth()){DockStylePicker(a.value){a.value=it};Spacer(Modifier.height(16.dp));if(a.value.floatingDock)ExpressiveDock(0,{page=it},appearance=a.value,onSettings={settings++})else TraditionalDock(0,{page=it},{settings++})}}}}
  AppearanceCodec.dockStyles.forEach{style->
   rule.onNodeWithTag("dock_style_$style").performClick();rule.runOnIdle{assertEquals(style,a.value.effectiveDockStyle)}
   expressiveTabs.drop(1).forEachIndexed{i,label->rule.onNodeWithText(label).performClick();rule.runOnIdle{assertEquals(i+1,page)}}
   rule.onNodeWithContentDescription("Configurações").performClick()
   capture("dock-${style.lowercase()}.png")
  }
  assertEquals(AppearanceCodec.dockStyles.size,settings)
 }
 @Test fun messageAndColoredBorderAreExclusiveAndBothCardsAndGaugesFollowTheBands(){
  val at=android.os.SystemClock.elapsedRealtime()
  val alarm=AlarmRule(enabled=true,limit=100.0,sound=false,visualStyle="MESSAGE",borderBands=AlarmBorderBands(70.0,100.0,"#FFFFFF","#00C853","#FF3B30"))
  val state=mutableStateOf(DashboardState(connected=true,selectionSaved=true,pinned=listOf("05"),panel=PanelConfig(alarms=mapOf("05" to alarm)),readings=mapOf("05" to Reading(110.0,"110",at))))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Column{AlarmMonitor(state.value);DensePanel(state.value);val settings=MeterSettings(listOf(MeterSlot("05",style="text")));FreeMeterCanvas(state.value,settings,listOf(meterReading(state.value,settings.slots.single(),android.os.SystemClock.elapsedRealtime())),false,false,null,Modifier.fillMaxWidth().height(250.dp),{},{_,_->},{},{})}}}}
  rule.mainClock.advanceTimeBy(600);rule.onNodeWithText("ALARME").assertExists()
  rule.runOnUiThread{state.value=state.value.copy(panel=state.value.panel.copy(alarms=mapOf("05" to alarm.copy(visualStyle="BORDER"))))}
  rule.mainClock.advanceTimeBy(600);rule.onNodeWithText("ALARME").assertDoesNotExist()
  fun border(hex:String){listOf("panel_05_card","free_meter_0").forEach{rule.onNodeWithTag(it).assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription,"Contorno: $hex"))}}
  border("#FF3B30");capture("alert-border-high.png")
  rule.runOnUiThread{state.value=state.value.copy(readings=mapOf("05" to Reading(85.0,"85",android.os.SystemClock.elapsedRealtime())))}
  border("#00C853");capture("alert-border-ideal.png")
  rule.runOnUiThread{state.value=state.value.copy(readings=mapOf("05" to Reading(50.0,"50",android.os.SystemClock.elapsedRealtime())))}
  border("#FFFFFF");capture("alert-border-low.png")
  rule.runOnUiThread{state.value=state.value.copy(connected=false)}
  rule.onNodeWithTag("panel_05_card").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
 }
 @Test fun editorSavesThreeIndependentUserColorsAndRejectsInvalidBandLimits(){
  var saved:AlarmRule?=null
  val p=metrics.first{it.id=="05"}.let{PsaParam(it.id,it.hint,"0105",it.unit,0,0,"double","text",1.0,100,0,0,emptyMap(),0,0,1)}
  val initial=AlarmRule(enabled=true,sound=false,visualStyle="BORDER",borderBands=AlarmBorderBands(70.0,100.0))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){AlarmEditor(p,DashboardState(),initial,{},{saved=it})}}}
  rule.onNodeWithTag("alarm_band_low").performScrollTo().performTextReplacement("101")
  rule.onNodeWithText("Aplicar").assertIsNotEnabled()
  rule.onNodeWithTag("alarm_band_low").performTextReplacement("70")
  for((label,hex) in listOf("Cor abaixo da faixa" to "#112233","Cor na faixa ideal" to "#445566","Cor acima da faixa" to "#778899")){
   rule.onNode(hasSetTextAction() and hasText(label)).performScrollTo().performTextReplacement(hex)
  }
  rule.onNodeWithText("Aplicar").performClick()
  rule.runOnIdle{assertEquals(AlarmBorderBands(70.0,100.0,"#112233","#445566","#778899"),requireNotNull(saved).borderBands)}
 }
 @Test fun applicationSwitchesBetweenFixedAndFloatingDocksAndRetainsNavigation(){
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  model.markInitialConnectionShown();model.setAutoConnect(false)
  val state=mutableStateOf(DashboardState(appearance=AppAppearance(circularHeader=true,headerGradient=true)))
  rule.runOnUiThread{rule.activity.setSystemBarsVisible(true);rule.activity.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,state.value)}}}
  AppearanceCodec.dockStyles.forEach{style->
   rule.runOnUiThread{state.value=state.value.copy(appearance=state.value.appearance.copy(dockStyle=style))}
   if(rule.onAllNodesWithTag("reveal_dock").fetchSemanticsNodes().isNotEmpty())rule.onNodeWithTag("reveal_dock").performClick()
   rule.onNodeWithTag("expressive_dock").assertIsDisplayed()
   rule.onNode(hasText("Motor") and hasAnyAncestor(hasTestTag("expressive_dock"))).performClick();rule.onNodeWithTag("page_title_1").assertExists()
   capture("app-dock-${style.lowercase()}.png")
  }
  rule.onNodeWithTag("dock_settings").performClick();rule.onNodeWithTag("settings_group_3").performScrollTo().performClick()
  rule.onNodeWithText("Aparência e dock").performScrollTo().performClick()
  rule.onNodeWithTag("dock_style_HYPEROS").performScrollTo().assertIsDisplayed()
  rule.onNodeWithContentDescription("Botões circulares").performScrollTo().assertExists()
 }

}
