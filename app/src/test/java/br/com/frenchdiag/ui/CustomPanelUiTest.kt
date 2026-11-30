package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CustomPanelUiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun param(key:String,unit:String,limit:Int=100)=PsaParam(key,key,"21C1",unit,0,1,"integer","text",1.0,limit,0,0,emptyMap(),0,0,1)
 private val params=listOf(param("Battery","V",18),param("Coolant","°C",130),param("AirCPress","bar",20),param("Speed","km/h",250),param("AirManifold","°C",130),param("OilTemp","°C",150),param("AtmosphPress","mbar",1200),param("FuelPress","bar",10),param("Revs","rpm",6000),param("TurboInstr","mbar",2000),param("TurboPress","mbar",2000),param("OilPress","mbar",2000),param("AirFlow","kg/h",100),param("ThrottlePos","°",90))
 private fun fixture():DashboardState {
  val now=android.os.SystemClock.elapsedRealtime();val vals=listOf(12.0,95.0,9.0,0.0,64.0,85.0,910.0,5.0,850.0,890.0,880.0,944.0,4.0,12.0)
  return DashboardState(activeProfile=PsaProfile("MED17_4_2",0,params),selectedProfile="MED17_4_2",connected=true,pinned=params.map{it.label},selectionSaved=true,panel=PanelConfig(columns=3,fontSize=20,dense=false),readings=params.zip(vals).associate{(p,v)->p.label to Reading(v,v.toString(),now)},extrema=params.zip(vals).associate{(p,v)->p.label to (maxOf(0.0,v-1) to v+1)})
 }
 @Test fun mixedViewsUseRealExtremaAndResetCallbackAndRenderNoDataHonestly() {
  val state=fixture();var reset=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())){DensePanel(state,onResetExtrema={reset++})}}}}
  rule.onNodeWithTag("panel_Battery_card").assertExists();rule.onNodeWithTag("panel_Revs_bar").assertExists();rule.onNodeWithTag("panel_AirFlow_text").assertExists()
  rule.onNodeWithText("Máx 96").assertIsDisplayed()
  assertEquals("94" to "96",panelExtremaText(params[1],state))
  assertEquals("201" to "205",panelExtremaText(params[1],state.copy(celsius=false)))
  assertNull(panelExtremaText(params[1],state.copy(panel=state.panel.copy(showExtrema=false))))
  assertEquals("—" to "—",panelExtremaText(params[1],state.copy(extrema=emptyMap())))
  rule.onNodeWithTag("reset_panel_extrema").performScrollTo().performClick();rule.runOnIdle{assertEquals(1,reset)}
 }
 @Test fun perParameterEditorAppliesFormatSizeScaleAndVisibilityToDraft() {
  val state=fixture().copy(pinned=listOf("Coolant"));var saved:PanelConfig?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){PanelEditor(state,{}){_,_,c->saved=c}}}}
  rule.onNodeWithTag("visual_Coolant").performScrollTo().performClick()
  rule.onNodeWithText("Barra").performClick()
  rule.onNodeWithText("Início da escala").performScrollTo().performTextReplacement("60")
  rule.onNodeWithText("Fim da escala").performScrollTo().performTextReplacement("120")
  rule.onNodeWithText("Salvar").performClick()
  rule.onNodeWithText("Salvar").performClick()
  rule.runOnIdle{assertEquals("bar",saved!!.styles["Coolant"]);assertEquals(PanelRange(60.0,120.0),saved!!.ranges["Coolant"])}
 }
 @Test fun holdingAParameterOpensItsEditorAndSaveOrCancelClosesItDirectly() {
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  rule.runOnUiThread{
   model.markInitialConnectionShown();model.setAutoConnect(false);model.configureProfile("OBD-II",0,"CAN");model.setPinned(listOf("05"));model.setPanel(PanelConfig(styles=mapOf("05" to "card")))
   rule.activity.setContent{val state by model.state.collectAsState();FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,state)}}
  }
  rule.onNodeWithTag("panel_05_card").performClick();rule.onNodeWithText("Visual · Arrefecimento").assertIsDisplayed();rule.onNodeWithText("Cancelar").performClick()
  rule.onNodeWithTag("panel_05_card").performTouchInput{doubleClick(center)}
  rule.onNodeWithText("Visual · Arrefecimento").assertIsDisplayed()
  rule.onNodeWithTag("parameter_style_bar").performClick()
  rule.onNodeWithText("Salvar").performClick()
  rule.onNodeWithText("Seu painel").assertDoesNotExist();rule.onNodeWithTag("panel_05_bar").assertIsDisplayed()
  rule.runOnIdle{assertEquals("bar",model.state.value.panel.styles["05"])}
  rule.onNodeWithTag("panel_05_bar").performTouchInput{doubleClick(center)}
  rule.onNodeWithTag("parameter_style_text").performClick();rule.onNodeWithText("Cancelar").performClick()
  rule.onNodeWithText("Seu painel").assertDoesNotExist();rule.onNodeWithTag("panel_05_bar").assertIsDisplayed()
  rule.runOnIdle{assertEquals("bar",model.state.value.panel.styles["05"])}
 }
 @Test fun alarmIsAvailableFromHoldingAndAppliesWithoutChangingTheSelectedReadings() {
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  rule.runOnUiThread{
   model.markInitialConnectionShown();model.setAutoConnect(false);model.configureProfile("OBD-II",0,"CAN");model.setPinned(listOf("05"));model.setPanel(PanelConfig(styles=mapOf("05" to "card")))
   rule.activity.setContent{val state by model.state.collectAsState();FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,state)}}
  }
  rule.onNodeWithTag("panel_05_card").performTouchInput{doubleClick(center)}
  rule.onNodeWithTag("parameter_alarm").performClick()
  rule.onNodeWithText("Alarme · Arrefecimento").assertIsDisplayed()
  rule.onNodeWithText("Limite do aviso · °C").performTextReplacement("103")
  rule.onAllNodes(isToggleable()).onFirst().performClick()
  rule.onNodeWithText("Aplicar").performClick()
  rule.onNodeWithTag("panel_05_card").assertIsDisplayed();rule.onNodeWithText("Seu painel").assertDoesNotExist()
  rule.runOnIdle{assertEquals(103.0,model.state.value.panel.alarms.getValue("05").limit,0.0);assertTrue(model.state.value.panel.alarms.getValue("05").enabled);assertEquals(listOf("05"),model.state.value.pinned)}
 }
 @Test fun highDensityReducesTileHeightAndRetainsValuesAndBothExtrema() {
  val snapshot=androidx.compose.runtime.mutableStateOf(fixture())
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())){DensePanel(snapshot.value)}}}}
  val normal=rule.onNodeWithTag("panel_Coolant_card").fetchSemanticsNode().boundsInRoot.height
  rule.runOnIdle{snapshot.value=snapshot.value.copy(panel=snapshot.value.panel.moreReadings())}
  val compact=rule.onNodeWithTag("panel_Coolant_card").fetchSemanticsNode().boundsInRoot.height
  assertTrue(compact<normal*.8f)
  rule.onNodeWithText("95").assertIsDisplayed();rule.onNodeWithText("↓ 94").assertIsDisplayed();rule.onNodeWithText("↑ 96").assertIsDisplayed()
 }
 @Test fun barsAndTextStripsFollowThreeColumnsWithoutStretchingOtherItems() {
  val state=fixture().copy(pinned=listOf("Revs","TurboInstr","TurboPress","AirFlow","ThrottlePos"))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())){DensePanel(state)}}}}
  fun bounds(key:String,style:String)=rule.onNodeWithTag("panel_${key}_$style").fetchSemanticsNode().boundsInRoot
  val a=bounds("Revs","bar");val b=bounds("TurboInstr","bar");val c=bounds("TurboPress","bar");val d=bounds("AirFlow","text");val last=bounds("ThrottlePos","text")
  assertEquals(a.top,b.top,.5f);assertTrue(b.left>a.right);assertEquals(a.top,c.top,.5f);assertTrue(d.top>a.bottom);assertEquals(d.top,last.top,.5f);assertTrue(last.right<c.right);assertEquals(d.width,last.width,1f)
 }
 @Test fun shiftlightDoubleTapOpensItsSettings() {
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  rule.runOnUiThread{
   model.markInitialConnectionShown();model.setAutoConnect(false);model.configureProfile("OBD-II",0,"CAN");model.setPinned(listOf("05"));model.setPanel(PanelConfig(styles=mapOf("05" to "card"),shiftPosition=0))
   rule.activity.setContent{val state by model.state.collectAsState();FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,state)}}
  }
  assertTrue(rule.onNodeWithTag("panel_shiftlight").fetchSemanticsNode().boundsInRoot.top<rule.onNodeWithTag("panel_05_card").fetchSemanticsNode().boundsInRoot.top)
  rule.onNodeWithTag("panel_shiftlight").performTouchInput{doubleClick(center)}
  rule.onNodeWithText("Sua hora de trocar").assertIsDisplayed()
  rule.onNodeWithTag("shift_scale").performScrollTo().assertExists()

 }
 @Test fun mixedDashboardMatchesApprovedStructureAndKeepsHeaderDockAndTheme() {
  val state=fixture().copy(theme="Escuro",dynamic=false,appearance=AppAppearance(amoled=true,accent="CUSTOM",customHex="#C4EB84"));val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme(state.theme,state.dynamic,state.appearance){FrenchDiagApp(model,state)}}}
  rule.onNodeWithTag("header_ecu",useUnmergedTree=true).assertIsDisplayed();rule.onNodeWithTag("header_panel_actions").assertIsDisplayed();rule.onNodeWithTag("expressive_dock").assertDoesNotExist()
  rule.onNodeWithText("Tensão").assertIsDisplayed();rule.onNodeWithText("Máx 96").assertIsDisplayed()

 }
}
