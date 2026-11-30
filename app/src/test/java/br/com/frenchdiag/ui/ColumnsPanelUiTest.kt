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
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ColumnsPanelUiTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    private fun fixture():DashboardState {
        val keys=listOf("Inj.1Time","Inj.2Time","Inj.3Time","Inj.4Time","TurboPress","Revs")
        val params=keys.map{PsaParam(it,it,"21C1",if(it.startsWith("Inj"))"ms"else if(it=="Revs")"rpm"else"bar",0,1,"double","text",1.0,6000,0,0,emptyMap(),0,0,1)}
        val now=android.os.SystemClock.elapsedRealtime()
        return DashboardState(activeProfile=PsaProfile("MED17_4_2",0,params),selectedProfile="MED17_4_2",connected=true,pinned=keys,selectionSaved=true,
            panel=PanelConfig().moreReadings().copy(columns=3,styles=keys.mapIndexed{i,k->k to if(i%3==1)"bar"else"text"}.toMap()),
            readings=keys.associateWith{Reading(1.25,"1.25",now)},extrema=keys.associateWith{0.0 to 2.89})
    }
    private fun showMain(state:DashboardState) {
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp)){DensePanel(state)}}}}
    }
    private fun bounds(key:String,style:String)=rule.onNodeWithTag("panel_${key}_$style").fetchSemanticsNode().boundsInRoot
    @Test fun textAndBarUseExactlyThreeCompactColumns() {
        val state=fixture();showMain(state)
        val a=bounds("Inj.1Time","text");val b=bounds("Inj.2Time","bar");val c=bounds("Inj.3Time","text");val d=bounds("Inj.4Time","text")
        assertEquals(a.top,b.top,.5f);assertEquals(a.top,c.top,.5f);assertTrue(d.top>=maxOf(a.bottom,b.bottom,c.bottom))
        assertEquals(panelCellWidth(377f,3,dense=true),a.width,1f)
        assertEquals(a.width,d.width,.5f);assertTrue("Compact shared row: ${a.height}",a.height<=72f);assertTrue("Compact bar row: ${b.height}",b.height<=72f)
        rule.onAllNodesWithText("↓ 0,00").onFirst().assertIsDisplayed();rule.onAllNodesWithText("↑ 2,89").onFirst().assertIsDisplayed()
        capture("three-columns-cells.png")
    }
    @Test fun previewAndDashboardUseTheSameCellWidthAndHeight() {
        val state=fixture();showMain(state)
        val main=bounds("Inj.1Time","text")
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){PanelEditor(state,{},initialVisualKey="Inj.1Time",panelWidthDp=377f){_,_,_->}}}}
        val preview=rule.onNodeWithTag("panel_Inj.1Time_text").performScrollTo().fetchSemanticsNode().boundsInRoot
        assertEquals(main.width,preview.width,.5f);assertEquals(main.height,preview.height,.5f)
        capture("three-columns-editor-preview.png")
    }
    @Test fun barSelectionPersistsAndShowsAnEmptyTrackWithoutInventingAReading() {
        val state=fixture().copy(connected=false,readings=emptyMap());var saved:PanelConfig?=null
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){PanelEditor(state,{},initialVisualKey="Inj.1Time",panelWidthDp=377f){_,_,c->saved=c}}}}
        rule.onNodeWithTag("parameter_style_bar").performScrollTo().performClick().assertIsSelected()
        rule.onNodeWithTag("panel_Inj.1Time_progress").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("panel_Inj.1Time_progress").assertContentDescriptionEquals("Barra sem leitura atual")
        rule.onNodeWithTag("parameter_style_text").performScrollTo().performClick().assertIsSelected()
        rule.onNodeWithTag("panel_Inj.1Time_progress").assertDoesNotExist()
        rule.onNodeWithTag("parameter_style_bar").performClick()
        rule.onNodeWithText("Salvar").performClick()
        assertEquals("bar",saved!!.styles["Inj.1Time"])
        showMain(state.copy(panel=saved!!))
        rule.onNodeWithTag("panel_Inj.1Time_bar").assertIsDisplayed();rule.onNodeWithTag("panel_Inj.1Time_progress").assertIsDisplayed()
        rule.onAllNodesWithText("—").onFirst().assertIsDisplayed()
    }
    @Test fun optimizeSpaceKeepsFourChosenColumnsAndUsesMinimumValueSize() {
        val state=fixture().copy(panel=fixture().panel.copy(columns=4,fontSize=40,textSizes=mapOf("Inj.1Time" to 48)));var saved:PanelConfig?=null
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){PanelEditor(state,{},panelWidthDp=377f){_,_,c->saved=c}}}}
        rule.onNodeWithText("Layout").performClick();rule.onNodeWithText("Otimizar espaço").performScrollTo().performClick()
        rule.onNodeWithText("Salvar").performClick()
        assertEquals(4,saved!!.columns);assertEquals(16,saved!!.fontSize);assertEquals(16,saved!!.textSizes["Inj.1Time"]);assertTrue(saved!!.dense)
    }
    @Test fun fullDashboardRendersCompactThreeColumnExample() {
        val state=fixture().copy(panel=fixture().panel.copy(columns=2));val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
        rule.runOnUiThread{model.markInitialConnectionShown();model.setAutoConnect(false);rule.activity.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,state)}}}
        rule.onNodeWithTag("panel_Inj.1Time_text").assertIsDisplayed();rule.onNodeWithTag("panel_Inj.3Time_text").assertIsDisplayed()
        capture("two-columns-dashboard.png")
    }
    @Test fun mixedRowsAlignTheirBottomsAndTheOddLastCellKeepsItsWidth() {
        val state=fixture().copy(pinned=fixture().pinned.take(5),panel=fixture().panel.copy(columns=2,extremaVisible=mapOf("Inj.1Time" to false)))
        showMain(state)
        val a=bounds("Inj.1Time","text");val b=bounds("Inj.2Time","bar")
        assertEquals(a.bottom,b.bottom,.5f)
        val last=bounds("TurboPress","bar")
        assertEquals(panelCellWidth(377f,2,dense=true),last.width,1f)
        assertEquals(8f,last.left,1f)
    }
    @Test fun eachFormatCanUseTwoColumnsWithoutChangingTheGridOrOtherParameters() {
        for(style in listOf("card","bar","text")){
            val state=fixture().copy(panel=fixture().panel.copy(columns=4,styles=fixture().panel.styles+("Inj.1Time" to style)));var saved:PanelConfig?=null
            rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){PanelEditor(state,{},initialVisualKey="Inj.1Time",panelWidthDp=377f){_,_,c->saved=c}}}}
            rule.onNodeWithTag("parameter_columns").assertDoesNotExist();rule.onNodeWithTag("quick_panel_density").assertDoesNotExist()
            rule.onNode(hasText("2") and hasAnyAncestor(hasTestTag("parameter_span"))).performScrollTo().performClick()
            rule.onNodeWithText("Salvar").performClick()
            assertEquals(4,saved!!.columns);assertEquals(mapOf("Inj.1Time" to 2),saved!!.spans);assertEquals(state.panel.styles,saved!!.styles)
            showMain(state.copy(panel=saved!!))
            assertEquals(panelCellWidth(377f,4,2,true),bounds("Inj.1Time",style).width,1f)
            assertEquals(panelCellWidth(377f,4,1,true),bounds("Inj.2Time","bar").width,1f)
        }
    }
    @Test fun twoColumnTextAndBarsUseThinRows() {
        val state=fixture().copy(panel=fixture().panel.copy(columns=2));showMain(state)
        val text=bounds("Inj.1Time","text");val bar=bounds("Inj.2Time","bar")
        assertTrue("Thin text row: ${text.height}",text.height<=44f)
        assertTrue("Thin bar row: ${bar.height}",bar.height<=44f)
        assertEquals(text.bottom,bar.bottom,.5f)
        rule.onAllNodesWithText("↓ 0,00").onFirst().assertIsDisplayed()
        rule.onAllNodesWithText("↑ 2,89").onFirst().assertIsDisplayed()
        capture("thin-two-columns.png")
    }
    @Test fun fourColumnsUseFourRealCellsAndTheSameSizeInThePreview() {
        val state=fixture().copy(panel=fixture().panel.copy(columns=4));showMain(state)
        val main=bounds("Inj.1Time","text")
        assertEquals(main.top,bounds("Inj.4Time","text").top,.5f)
        assertTrue(bounds("TurboPress","bar").top>=main.bottom)
        assertEquals(panelCellWidth(377f,4,dense=true),main.width,1f)
        capture("thin-four-columns.png")
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){PanelEditor(state,{},initialVisualKey="Inj.1Time",panelWidthDp=377f){_,_,_->}}}}
        val preview=rule.onNodeWithTag("panel_Inj.1Time_text").performScrollTo().fetchSemanticsNode().boundsInRoot
        assertEquals(main.width,preview.width,.5f);assertEquals(main.height,preview.height,.5f)
        capture("thin-four-columns-preview.png")
    }
    private fun capture(name:String) {
        rule.waitForIdle();rule.runOnIdle{
            val view=android.view.inspector.WindowInspector.getGlobalWindowViews().lastOrNull{it.isShown && it.width>0} ?: rule.activity.window.decorView
            val bitmap=android.graphics.Bitmap.createBitmap(view.width,view.height,android.graphics.Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(bitmap));val file=File(System.getProperty("screenshotDir"),name);file.parentFile?.mkdirs()
            file.outputStream().use{bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()
        }
    }
}
