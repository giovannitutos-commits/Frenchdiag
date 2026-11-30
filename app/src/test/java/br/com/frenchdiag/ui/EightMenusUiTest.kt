package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.*
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.FrenchDiagApplication
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import java.io.File
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EightMenusUiTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    private fun state():DashboardState {val profile=PsaCatalog(rule.activity).profiles.first{it.name=="MED17_4_2"};return DashboardState(activeProfile=profile,selectedProfile=profile.name,profiles=PsaCatalog(rule.activity).profiles,selectionSaved=true,pinned=profile.usable.take(3).map{it.label},panel=PanelConfig(columns=3,styles=mapOf("Revs" to "text")))}
    private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
    @Test fun plusTouchAreaFitsInsideTheFullscreenHeaderWithLargeFonts(){
        val m=(rule.activity.application as FrenchDiagApplication).carRuntime.model;m.markInitialConnectionShown();m.setAutoConnect(false)
        rule.runOnUiThread{rule.activity.setContent{val d=LocalDensity.current;CompositionLocalProvider(LocalDensity provides Density(d.density,1.5f)){FrenchDiagTheme("Escuro",false){FrenchDiagApp(m,state())}}}}
        val h=rule.onNodeWithTag("app_header",useUnmergedTree=true).getUnclippedBoundsInRoot();val b=rule.onNodeWithTag("header_panel_actions").getUnclippedBoundsInRoot()
        assertTrue(b.top>=h.top);assertTrue(b.bottom<=h.bottom);assertTrue(b.right<=h.right);assertTrue(b.height>=48.dp)
        capture("teste8-cabecalho.png")
    }
    @Test fun moduleListScrollsWithoutMovingItsHeaderAndExposesTpms(){
        var selected:Int?=null;rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){VehicleModulesSheet(state(),{}){selected=it}}}}
        val before=rule.onNodeWithText("Fechar").getUnclippedBoundsInRoot()
        repeat(3){rule.onNodeWithTag("modules_scroll").performTouchInput{swipeUp()};rule.onNodeWithTag("modules_scroll").performTouchInput{swipeDown()}}
        assertEquals(before,rule.onNodeWithText("Fechar").getUnclippedBoundsInRoot())
        rule.onNodeWithTag("choose_module_9").performScrollTo().performClick();assertEquals(9,selected)
        capture("teste8-centrais.png")
    }
    @Test fun portraitAndLandscapeCanBeEditedAndSavedIndependently(){
        val s=state();var labels:List<String>?=null;var saved:PanelConfig?=null
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){PanelEditor(s,{}){l,_,c->labels=l;saved=c}}}}
        rule.onNodeWithTag("edit_orientation_true").performClick();rule.onNodeWithText("Layout").performClick()
        rule.onNodeWithTag("landscape_overview").performScrollTo().performClick()
        rule.onNodeWithText("Salvar").performClick()
        assertEquals(s.pinned,labels);assertEquals(3,saved!!.columns);assertEquals(12,saved!!.landscape!!.columns);assertEquals(s.activeProfile!!.usable.size,saved!!.landscapePinned!!.size)
        assertEquals("text",saved!!.landscape!!.styles["Revs"])
        capture("teste8-editor-paisagem.png")
    }
    @Test fun motorPageIncludesGearboxSteeringAndTpmsShortcuts(){
        val m=(rule.activity.application as FrenchDiagApplication).carRuntime.model;m.markInitialConnectionShown();m.setAutoConnect(false)
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(m,state())}}}
        rule.onNodeWithTag("reveal_dock").performClick();rule.onNodeWithText("Motor").performClick()
        rule.onNodeWithTag("module_shortcut_8").assertIsDisplayed();rule.onNodeWithTag("module_shortcut_4").assertIsDisplayed();rule.onNodeWithTag("module_shortcut_9").assertIsDisplayed()
        capture("teste8-motor-centrais.png")
    }
    @Test fun switchingFromTpms250ToGearboxResetsToTheSupportedCanProtocol(){
        var chosen:Triple<String,Int,String>?=null
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){ProfileSheet(state().copy(selectedProfile=Tpms.PROFILE,category=Tpms.CATEGORY,protocol="CAN 250 kbps"),{},onSave={name,category,protocol->chosen=Triple(name,category,protocol)},initialCategory=8)}}}
        rule.onNodeWithText("AL4").performScrollTo().performClick();rule.onNodeWithText("Usar este perfil").performClick()
        assertEquals(Triple("AL4",8,"CAN"),chosen)
    }
    @Test @Config(qualifiers="pt-rBR-w800dp-h400dp-land-mdpi")
    fun landscapeOverviewFitsAllMed17ParametersIn344Dp(){
        val s=state().copy(selectionSaved=false);val effective=s.forPanelOrientation(true)
        assertEquals(12,effective.panel.columns);assertEquals(s.activeProfile!!.usable.size,effective.pinned.size)
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Column(Modifier.fillMaxWidth().height(344.dp).verticalScroll(rememberScrollState()).padding(8.dp)){DensePanel(s)}}}}
        val last=effective.pinned.last();val style=panelStyle(s.activeProfile!!.usable.last(),effective.panel,effective.formats)
        rule.onNodeWithTag("panel_${last}_$style").assertIsDisplayed()
        capture("teste8-visao-geral.png")
    }
}
