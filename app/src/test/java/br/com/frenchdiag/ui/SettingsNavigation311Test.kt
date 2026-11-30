package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import br.com.frenchdiag.*
import br.com.frenchdiag.data.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsNavigation311Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private val model get()=(rule.activity.application as FrenchDiagApplication).carRuntime.model
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 private fun content(){model.markInitialConnectionShown();model.setAutoConnect(false);rule.runOnUiThread{rule.activity.setSystemBarsVisible(true);rule.activity.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,DashboardState())}}}}
 private fun open(){rule.onNodeWithTag("reveal_dock").performClick();rule.onNodeWithTag("dock_settings").performClick()}
 private fun group(i:Int){rule.onNodeWithTag("settings_group_$i").performScrollTo().performClick()}
 private fun entry(text:String){rule.onNodeWithText(text).performScrollTo().performClick()}
 private fun back(){rule.onAllNodesWithContentDescription("Voltar").onLast().performClick()}
 private fun inGroup(title:String){rule.onNode(hasText(title) and hasAnyAncestor(hasTestTag("settings_header"))).assertExists()}
 @Test fun allTopLevelSettingsChildrenReturnToTheirOwnGroup(){
  content();open();group(1)
  for(label in listOf("Parâmetros e layout","Personalizar manômetros","Salvar/carregar layout","Unidades de medida")){
   entry(label);back();inGroup("Painel e manômetros");rule.onNodeWithText(label).assertExists()
  }
  rule.onNodeWithTag("settings_back").performClick();group(2)
  for(label in listOf("Alarmes por parâmetro","Shiftlight da tela principal","Aviso de troca","Novas falhas")){
   entry(label);back();inGroup("Alertas e shiftlight");rule.onNodeWithText(label).assertExists()
  }
  rule.onNodeWithTag("settings_back").performClick();group(3);entry("Aparência e dock");back();inGroup("Aparência e navegação")
  rule.onNodeWithTag("settings_back").performClick();group(4);entry("Viagens, mapa e consumo");back();inGroup("Registros e viagens")
  rule.onNodeWithTag("settings_back").performClick();group(5)
  for(label in listOf("Ajuda e suporte","Rever introdução")){entry(label);back();inGroup("Ajuda e diagnóstico")}
 }
 @Test fun nestedProfileAndTpmsScreensFollowActualHistory(){
  content();open();group(0);entry("Conexão com o carro");entry("Selecionar injeção / central")
  rule.onNodeWithText("Sua central").assertExists();back()
  rule.onNodeWithText("Conexão com o carro").assertExists();back();inGroup("Conexão e veículo")
  entry("Centrais do veículo");rule.onNodeWithTag("choose_module_9").performScrollTo().performClick()
  rule.onNodeWithText("Pneus · TPMS").assertExists();rule.onNodeWithText("Escolher motor").performClick();back()
  rule.onNodeWithText("Pneus · TPMS").assertExists();back();rule.onNodeWithText("Motor e centrais").assertExists();back();inGroup("Conexão e veículo")
 }
 @Test fun nestedMeterParameterPickerReturnsOneLevelAtATime(){
  content();open();group(1);entry("Personalizar manômetros")
  rule.onNodeWithTag("edit_meter_0").performScrollTo().performClick()
  rule.onNodeWithTag("meter_tab_2").performClick();rule.onNodeWithTag("choose_meter_parameter").performScrollTo().performClick()
  rule.onNodeWithText("Escolher parâmetro").assertExists();back();rule.onNodeWithText("Medidor 1").assertExists()
  back();rule.onNodeWithText("Personalizar medidores").assertExists();back();inGroup("Painel e manômetros")
 }
 @Test fun vehicleStatusIsInformationalAndSearchReturnsToSameResults(){
  content();open();capture("main311-settings.png");rule.onNodeWithTag("settings_vehicle_status").assertHasNoClickAction()
  rule.onNodeWithTag("settings_search").performTextInput("rpm");entry("Shiftlight da tela principal");back()
  rule.onNodeWithTag("settings_search").assertTextContains("rpm");rule.onNodeWithText("Shiftlight da tela principal").assertExists()
  rule.onNodeWithTag("settings_back").performClick();group(0);capture("main311-connection.png")
  rule.onNodeWithTag("settings_vehicle_status").assertHasNoClickAction()
  rule.onAllNodesWithText("Conexão com o carro").assertCountEquals(1)
 }
 @Test fun historySurvivesStateRestorationWithChildOpen(){
  model.markInitialConnectionShown();model.setAutoConnect(false)
  rule.runOnUiThread{rule.activity.setSystemBarsVisible(true);val root=rule.activity.findViewById<android.view.ViewGroup>(android.R.id.content);(root.getChildAt(0) as? androidx.compose.ui.platform.AbstractComposeView)?.disposeComposition();root.removeAllViews()}
  val restore=StateRestorationTester(rule);restore.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,DashboardState())}}
  open();group(0);entry("Conexão com o carro");entry("Selecionar injeção / central")
  restore.emulateSavedInstanceStateRestore();back();rule.onNodeWithText("Conexão com o carro").assertExists();back();inGroup("Conexão e veículo")
 }
 @Test fun applyingAppearanceAndUnitsReturnsToTheirSettingsCategory(){
  content();open();group(3);entry("Aparência e dock");entry("Aplicar personalização");inGroup("Aparência e navegação")
  rule.onNodeWithTag("settings_back").performClick();group(1);entry("Unidades de medida")
  rule.onNodeWithText("Salvar unidades").performClick();inGroup("Painel e manômetros")
 }
 @Test fun technicalHelpReturnsToSupportBeforeReturningToSettings(){
  content();open();group(5);entry("Ajuda e suporte");entry("Ajuda técnica dos parâmetros e funções");back()
  rule.onNodeWithText("Ajuda técnica dos parâmetros e funções").assertExists();back();inGroup("Ajuda e diagnóstico")
 }

}
