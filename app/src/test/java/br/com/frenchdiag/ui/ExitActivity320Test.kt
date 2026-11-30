package br.com.frenchdiag.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[35],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExitActivity320Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 @Test fun confirmExitReallyFinishesActivityAndStopsRecording(){
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  rule.runOnUiThread{model.setRecording(true);rule.activity.requestExitChoice()}
  rule.onNodeWithTag("exit_app_confirm").assertIsDisplayed().performClick()
  rule.runOnIdle{assertTrue(rule.activity.isFinishing);assertFalse(model.state.value.recording);assertFalse(model.state.value.connected)}
 }
 @Test fun minimizingKeepsRecordingAndDoesNotFinishActivity(){
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  rule.runOnUiThread{model.setRecording(true);rule.activity.requestExitChoice()}
  rule.onNodeWithTag("minimize_app_confirm").assertIsDisplayed().performClick()
  rule.runOnIdle{assertFalse(rule.activity.isFinishing);assertTrue(model.state.value.recording)}
 }
}
