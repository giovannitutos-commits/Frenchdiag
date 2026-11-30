package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsProperties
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
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[35],qualifiers="pt-rBR-w873dp-h393dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Fixes326UiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 @Test fun appearanceCategoryOpensAndItsPhotoShortcutWorks(){
  var destination=""
  rule.runOnUiThread { rule.activity.setContent { FrenchDiagTheme("Escuro",false) {
   SettingsSheet(DashboardState(),{},{},{},{},{},{},onSave={_,_,_,_,_->},onExperience={destination=it})
  } } }
  rule.onNodeWithTag("settings_group_2").performScrollTo().performClick()
  rule.onNodeWithText("Fundo e glass do Painel").performScrollTo().performClick()
  assertEquals("panelLook",destination)
  rule.onNodeWithText("Feedback ao toque").performScrollTo().assertIsDisplayed()
 }
 @Test fun landscapeMeterControlsScrollByTouchWhilePreviewUpdates(){
  val slot=MeterSlot("0C",style="arc")
  rule.runOnUiThread { rule.activity.setContent { FrenchDiagTheme("Escuro",false) {
   MeterSlotEditor(DashboardState(),slot,0,{},{})
  } } }
  val controls=rule.onNodeWithTag("meter_controls_scroll")
  val range=controls.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
  assertTrue(range.maxValue()>0)
  controls.performTouchInput { swipeUp() }
  assertTrue("Touch must move controls",controls.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()>0)
  rule.onNodeWithText("Redefinir somente este manômetro").performScrollTo().assertIsDisplayed()
  val end=controls.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
  rule.mainClock.advanceTimeBy(1200);rule.waitForIdle()
  assertEquals(end,controls.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value(),1f)
  controls.performTouchInput { swipeDown() }
  assertTrue(controls.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()<end)
  rule.onNodeWithTag("save_meter_slot").assertIsDisplayed()
  controls.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.ScrollBy){it(0f,-100000f)}
  assertEquals(0f,controls.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value(),1f)
  rule.onNodeWithTag("meter_preview_scroll").performTouchInput{swipeUp()}
  assertTrue("Dragging over preview must also reach options",controls.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()>0)
  rule.onNodeWithTag("save_meter_slot").assertIsDisplayed()
 }
}
