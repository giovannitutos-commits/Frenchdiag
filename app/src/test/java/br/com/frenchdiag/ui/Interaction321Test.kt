@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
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
class Interaction321Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private val model get()=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
 private fun app(state:DashboardState){model.markInitialConnectionShown();model.setAutoConnect(false);rule.runOnUiThread{rule.activity.setSystemBarsVisible(true);rule.activity.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,state)}}}}
 @Test fun freshReadArrivingAfterHeaderTickDoesNotBecomeNoData(){
  val base=DashboardState(connected=true,ecuLastValidAt=10050)
  assertEquals(HeaderLink.LIVE,headerLink(base,10000))
  assertEquals(HeaderLink.LIVE,headerLink(base,13050))
  assertEquals(HeaderLink.NO_DATA,headerLink(base,13051))
  assertEquals(HeaderLink.LIVE,headerLink(base.copy(ecuLastValidAt=0,readings=mapOf("05" to Reading(80.0,"80",10050))),10000))
  assertEquals(HeaderLink.NO_DATA,headerLink(base.copy(ecuLastValidAt=0),10000))
  assertEquals(HeaderLink.RECONNECTING,headerLink(base.copy(reconnecting=true),10000))
  assertEquals(HeaderLink.OFFLINE,headerLink(DashboardState(),10000))
 }
 @Test fun healthyPillStaysActiveDuringFrequentRecompositions(){
  val state=mutableStateOf(DashboardState(connected=true,ecuLastValidAt=android.os.SystemClock.elapsedRealtime().coerceAtLeast(1)))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){LiveHeader320("Painel",state.value,false,{},{},{},false)}}}
  repeat(8){rule.runOnIdle{state.value=state.value.copy(telemetryCount=state.value.telemetryCount+1,ecuLastValidAt=android.os.SystemClock.elapsedRealtime().coerceAtLeast(1))};rule.onNodeWithText("Ativo").assertExists();rule.onNodeWithText("Reconectar").assertDoesNotExist()}
 }
 @Test fun dockLongPressTogglesRecordingWithoutNavigatingInBothStyles(){
  for(classic in listOf(false,true)){
   var active by mutableStateOf(false);var page=-1;var toggles=0
   rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){CompositionLocalProvider(LocalRecordingActive provides active,LocalDockDtcCount321 provides 2,LocalDockRecordToggle321 provides {active=!active;toggles++}){if(classic)ClassicDock(0,{page=it},{})else ExpressiveDock(0,{page=it},appearance=AppAppearance(dockLabels=true))}}}}
   val tab=rule.onNodeWithTag(if(classic)"traditional_tab_4"else"dock_tab_4")
   tab.performTouchInput{longClick()};assertEquals(1,toggles);assertEquals(-1,page)
   rule.onNodeWithTag("dock_recording_indicator",useUnmergedTree=true).assertExists();rule.onNodeWithTag("dock_dtc_indicator",useUnmergedTree=true).assertExists()
   tab.performTouchInput{advanceEventTime(500);longClick()};assertEquals(2,toggles);assertEquals(-1,page)
   rule.onNodeWithTag("dock_recording_indicator",useUnmergedTree=true).assertDoesNotExist()
   tab.performTouchInput{advanceEventTime(500);click()};assertEquals(4,page);assertEquals(2,toggles)
  }
 }
 @Test fun landscapeRailAlsoSupportsLongPress(){
  for(wide in listOf(false,true)){
   var toggles=0;var page=-1
   rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){CompositionLocalProvider(LocalDockRecordToggle321 provides {toggles++}){ExpressiveRail(0,{page=it},wide)}}}}
   rule.onNodeWithTag("rail_tab_4").performTouchInput{longClick()}
   assertEquals(1,toggles);assertEquals(-1,page)
  }
 }
 @Test fun noFaultBadgeBeforeAnyCodesAndKnownCountsIncludeOtherModules(){
  assertEquals(0,dockDtcCount321(DashboardState()))
  assertEquals(1,dockDtcCount321(DashboardState(codes=listOf("P0001","P0001"))))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){ExpressiveDock(0,{})}}}
  rule.onNodeWithTag("dock_dtc_indicator",useUnmergedTree=true).assertDoesNotExist()
 }
 @Test fun singleTapTogglesFullscreenDoubleTapKeepsCustomizationAndGraphIsExplicit(){
  app(DashboardState(selectionSaved=true,pinned=listOf("05"),formats=mapOf("05" to "card")))
  rule.onNodeWithTag("recording_floating_toolbar").assertDoesNotExist()
  val sensor=rule.onNodeWithTag("panel_05_card",useUnmergedTree=true)
  sensor.performTouchInput{click()};rule.mainClock.advanceTimeBy(400)
  rule.runOnIdle{assertFalse(rule.activity.systemBarsVisible)}
  rule.onNodeWithTag("shared_detail_card").assertDoesNotExist()
  sensor.performTouchInput{advanceEventTime(500);click()};rule.mainClock.advanceTimeBy(400)
  rule.runOnIdle{assertTrue(rule.activity.systemBarsVisible)}
  sensor.performTouchInput{advanceEventTime(500);doubleClick()};rule.mainClock.advanceTimeBy(400)
  rule.onNodeWithText("Visual · Arrefecimento").assertExists()
  rule.onNodeWithTag("parameter_open_graph").performScrollTo().performClick()
  rule.onNodeWithTag("sensor_full_graph").assertExists()
  rule.onAllNodesWithContentDescription("Voltar").onLast().performClick()
  rule.onNodeWithTag("sensor_full_graph").assertDoesNotExist()
  rule.onNodeWithText("Visual · Arrefecimento").assertExists()
 }
 @Test fun workshopHasExpressiveBackIconAndNoTextBack(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){WorkshopDialog(model,DashboardState(),{},{_,_->})}}}
  rule.onNodeWithContentDescription("Voltar").assertIsDisplayed();rule.onNodeWithText("Voltar").assertDoesNotExist()
 }
}
