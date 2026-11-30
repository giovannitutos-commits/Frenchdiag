package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ThirteenUiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 @Test fun changingPressureUnitOnlyChangesTheSelectedParameter(){
  val p=PsaCatalog(rule.activity).profiles.first{it.name=="MED17_4_2"}
  val s=DashboardState(activeProfile=p,selectedProfile=p.name,pinned=listOf("TurboPress","FuelPress"),selectionSaved=true,panel=PanelConfig(unitOverrides=mapOf("FuelPress" to "bar")))
  var saved:PanelConfig?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){OrientationPanelEditor(s,{},initialVisualKey="TurboPress",landscapeMode=false,onOrientation={_,_,_,_->},onSave={_,_,c->saved=c})}}}
  rule.onNodeWithText("psi").performScrollTo().performClick();rule.onNodeWithText("Salvar").performClick()
  rule.runOnIdle{assertEquals("psi",saved!!.unitOverrides["TurboPress"]);assertEquals("bar",saved!!.unitOverrides["FuelPress"])}
 }
 @Test fun fuelCalibrationComputesFactorAndClearsInputsAfterSaving(){
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  model.setAutoConnect(false);model.setFuelFactor(1.0)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){val current by model.state.collectAsState();TripsDialog(model,current,{}, {_,_->})}}}
  rule.onNodeWithText("Litros abastecidos na bomba").performScrollTo().performTextInput("10")
  rule.onNodeWithText("Litros estimados pelo app no mesmo período").performScrollTo().performTextInput("8")
  rule.onNodeWithText("Calcular e salvar calibração").performScrollTo().performClick()
  rule.runOnIdle{assertEquals(1.25,model.state.value.fuelFactor,.00001)}
  rule.onNodeWithText("Calcular e salvar calibração").assertIsNotEnabled()
  rule.onNodeWithText("Calibração salva para as próximas viagens.").performScrollTo().assertIsDisplayed()
 }
 @Test fun iconBackgroundIsAutomaticWithoutAManualSwitch(){
  var saved:AppAppearance?=null;var theme:String?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){PersonalizationSheet(DashboardState(theme="Escuro"),{}, {t,_,a->theme=t;saved=a})}}}
  rule.onNodeWithContentDescription("Fundo escuro no ícone").assertDoesNotExist()
  rule.onNodeWithText("Aplicar personalização").performScrollTo().performClick()
  rule.runOnIdle{assertNotNull(saved);assertEquals("Escuro",theme)}
 }
}
