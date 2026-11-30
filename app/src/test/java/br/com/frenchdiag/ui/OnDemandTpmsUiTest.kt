package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OnDemandTpmsUiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 @Test fun openingAndClosingTheRealMenuControlsTheTransientSubscription(){
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  model.stop();model.setAutoConnect(false);model.markInitialConnectionShown()
  rule.waitUntil(15000){model.state.value.profiles.any{it.name=="MED17_4_2"}}
  model.configureProfile("MED17_4_2",0,"CAN")
  rule.runOnUiThread{rule.activity.setContent{val s by model.state.collectAsState();FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,s)}}}
  rule.onNodeWithTag("open_modules").performClick()
  rule.onNodeWithTag("choose_module_9").performClick()
  rule.waitUntil(5000){model.state.value.tpmsScreenVisible}
  rule.onNodeWithTag("tpms_reading_P_FLpressure").assertExists()
  rule.onNodeWithTag("tpms_together").assertDoesNotExist()
  rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
  assertFalse(model.state.value.tpmsScreenVisible)
  rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
  rule.waitUntil(5000){model.state.value.tpmsScreenVisible}
  rule.onNodeWithText("Fechar").performClick()
  rule.waitUntil(5000){!model.state.value.tpmsScreenVisible}
  assertFalse(model.state.value.tpmsEnabled)
 }
}
