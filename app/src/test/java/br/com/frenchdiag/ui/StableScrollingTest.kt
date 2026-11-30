package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.*
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.DashboardState
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StableScrollingTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun endIsStable(tag:String,anchor:String){
  val scroll=rule.onNodeWithTag(tag)
  repeat(12){scroll.performTouchInput{swipeUp()}}
  rule.waitForIdle()
  val range=scroll.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
  val end=range.value();assertEquals(range.maxValue(),end,1f)
  val bounds=rule.onNodeWithTag(anchor).fetchSemanticsNode().boundsInRoot
  repeat(4){scroll.performTouchInput{swipeUp()};rule.waitForIdle();
   assertEquals(end,scroll.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value(),1f)
   assertEquals(bounds,rule.onNodeWithTag(anchor).fetchSemanticsNode().boundsInRoot)
  }
  if(end>0){scroll.performTouchInput{swipeDown()};assertTrue(scroll.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()<end)}
 }
 @Test fun appearanceDoesNotMoveAtTheBottom(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){PersonalizationSheet(DashboardState(),{}, {_,_,_->})}}}
  endIsStable("personalization_sheet","stable_modal_close")
  rule.onNodeWithText("Aplicar personalização").performScrollTo().assertIsDisplayed()
 }
 @Test @Config(qualifiers="pt-rBR-w852dp-h393dp-land-mdpi") fun appearanceAlsoRemainsStableInLandscape(){appearanceDoesNotMoveAtTheBottom()}
 @Test fun fixedModalKeepsItsBoundsAfterRepeatedEdgeGestures(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){StableModal({}){
   Column(Modifier.fillMaxSize().testTag("long_list").verticalScroll(rememberScrollState())){
    repeat(50){Text("Parâmetro $it",Modifier.height(48.dp))}
   }
  }}}}
  endIsStable("long_list","stable_modal_body")
 }
 @Test fun settingsFooterDoesNotMoveAtTheBottom(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){SettingsSheet(DashboardState(),{},{},{},{},{},{},{_,_,_,_,_->})}}}
  rule.onNodeWithTag("settings_group_4").performScrollTo().performClick()
  endIsStable("settings_scroll","settings_save")
 }

 @Test fun scrollingReleasesAnInputAfterTheKeyboardHasClosed(){
  var focused=false
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){StableModal({}){
   Column(Modifier.fillMaxSize().testTag("input_list").verticalScroll(rememberScrollState())){
    OutlinedTextField("17",{},Modifier.testTag("input").onFocusChanged{focused=it.isFocused})
    repeat(30){Text("Opção $it",Modifier.height(48.dp))}
   }
  }}}}
  rule.onNodeWithTag("input").performClick();rule.runOnIdle{assertTrue(focused)}
  rule.onNodeWithTag("input_list").performTouchInput{swipeUp()};rule.runOnIdle{assertFalse(focused)}
 }
 @Test fun tripsDoesNotJumpAfterEditingCalibration(){
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  model.setAutoConnect(false)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){TripsDialog(model,DashboardState(),{}, {_,_->})}}}
  rule.onNodeWithText("Litros abastecidos na bomba").performScrollTo().performTextInput("17")
  val scroll=rule.onNodeWithTag("trips_scroll")
  repeat(8){scroll.performTouchInput{swipeUp()}}
  val range=scroll.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
  val end=range.value();assertEquals(range.maxValue(),end,1f)
  repeat(4){scroll.performTouchInput{swipeUp()};assertEquals(end,scroll.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value(),1f)}
  rule.onNodeWithText("Nenhuma viagem salva.").assertIsDisplayed()
 }
}
