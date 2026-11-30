package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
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
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h640dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CompactSevenUiTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    private fun state():DashboardState {
        val keys=listOf("TurboInstr","OilPressInstr","ExternalTemp","AirFlowInstr","InCamDephaserInstr","TorqAirFlowInstr")
        val params=keys.map{PsaParam(it,it,"21C1","bar",0,1,"double","text",1.0,2000,0,0,emptyMap(),0,0,1)}
        return DashboardState(selectedProfile="Fixture",activeProfile=PsaProfile("Fixture",0,params),selectionSaved=true,pinned=keys,panel=PanelConfig(columns=3))
    }
    private fun editor(state:DashboardState,onSave:(PanelConfig)->Unit={}){rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){PanelEditor(state,{}){_,_,c->onSave(c)}}}}}
    private fun capture(name:String) {
        rule.waitForIdle();rule.runOnIdle{
            val view=android.view.inspector.WindowInspector.getGlobalWindowViews().lastOrNull{it.isShown && it.width>0} ?: rule.activity.window.decorView
            val bitmap=android.graphics.Bitmap.createBitmap(view.width,view.height,android.graphics.Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(bitmap));val file=File(System.getProperty("screenshotDir"),name);file.parentFile?.mkdirs()
            file.outputStream().use{bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()
        }
    }
    @Test fun portraitLayoutScrollsToLastOptionAndSavesSixColumns(){
        var saved:PanelConfig?=null;editor(state()){saved=it}
        rule.onNodeWithText("Layout",useUnmergedTree=true).performClick()
        rule.onNodeWithText("6",useUnmergedTree=true).performClick()
        rule.onNodeWithText("Deslizar para os lados").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Salvar").assertIsDisplayed().performClick()
        assertEquals(6,saved!!.columns)
        capture("teste7-editor-layout.png")
    }
    @Test fun alarmsHaveTheirOwnTabAndApplyNumericThreshold(){
        val state=state();var saved:PanelConfig?=null;editor(state){saved=it}
        rule.onNodeWithText("Alarmes",useUnmergedTree=true).performClick()
        rule.onNodeWithContentDescription("Alarme de Turbo solicitado").performScrollTo().performClick()
        rule.onNodeWithText("Limite do aviso · bar").performScrollTo().performTextReplacement("1,8")
        rule.onAllNodes(isToggleable()).onFirst().performClick()
        rule.onNodeWithText("Aplicar").performClick()
        rule.onNodeWithText("Salvar").performClick()
        assertEquals(1.8,saved!!.alarms.getValue("TurboInstr").limit,0.0);assertTrue(saved!!.alarms.getValue("TurboInstr").enabled)
    }
    @Test fun abbreviatedDashboardKeepsSixColumnsReachableBySwiping(){
        val s=state().copy(panel=PanelConfig(columns=6,widePanel=true))
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp)){DensePanel(s)}}}}
        rule.onNodeWithText("Turbo sol.",useUnmergedTree=true).assertIsDisplayed()
        rule.onNodeWithTag("panel_TorqAirFlowInstr_text").performScrollTo().assertIsDisplayed()
        capture("teste7-seis-colunas-lateral.png")
    }
    @Test fun modulePickerExposesOriginalGearboxAndSteerCategories(){
        var category:Int?=null
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){VehicleModulesSheet(state(),{}){category=it}}}}
        rule.onNodeWithText("Câmbio · Gearbox").performClick();assertEquals(8,category)
        rule.onNodeWithText("Direção · Steer").performScrollTo().performClick();assertEquals(4,category)
        capture("teste7-centrais.png")
    }
    @Test fun exactSteeringProfileCanBeSelectedInPortrait(){
        val catalog=PsaCatalog(rule.activity);var result:Triple<String,Int,String>?=null
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){ProfileSheet(state().copy(profiles=catalog.profiles),{},onSave={name,cat,protocol->result=Triple(name,cat,protocol)},initialCategory=4)}}}
        rule.onNodeWithText("DAE_CAN").performScrollTo().performClick()
        rule.onNodeWithText("Usar este perfil").assertIsDisplayed().performClick()
        assertEquals(Triple("DAE_CAN",4,"CAN"),result)
    }
}
