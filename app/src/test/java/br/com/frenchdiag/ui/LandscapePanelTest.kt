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
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w800dp-h400dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LandscapePanelTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    private fun fixture():DashboardState {
        val params=(1..18).map{PsaParam("Sensor $it","","21C1","°C",0,1,"integer","text",1.0,130,0,0,emptyMap(),0,0,1)}
        val now=android.os.SystemClock.elapsedRealtime()
        return DashboardState(activeProfile=PsaProfile("TEST",0,params),selectedProfile="TEST",connected=true,
            selectionSaved=true,pinned=params.map{it.label},panel=PanelConfig(columns=3,fontSize=18,dense=false,styles=params.associate{it.label to "card"}),
            readings=params.associate{it.label to Reading(95.0,"95",now)},extrema=params.associate{it.label to (80.0 to 100.0)}).let{it.copy(panel=it.panel.copy(landscape=it.panel.copy(dense=true)))}
    }
    private fun show(state:DashboardState,width:Int?=null) {
        val shown=state.copy(panel=state.panel.copy(landscape=state.panel.copy(dense=true,landscape=null)))
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){
            Column((if(width==null)Modifier.fillMaxSize()else Modifier.width(width.dp).fillMaxHeight()).verticalScroll(rememberScrollState())){DensePanel(shown)}
        }}}
    }
    private fun bounds(index:Int,kind:String="card")=rule.onNodeWithTag("panel_Sensor ${index}_$kind").fetchSemanticsNode().boundsInRoot
    @Test fun landscapeKeepsThreeChosenColumnsAndValuesUnitsAndExtrema() {
        val state=fixture();show(state)
        assertEquals(bounds(1).top,bounds(3).top,.5f)
        assertTrue(bounds(4).top>=bounds(1).bottom)
        rule.onNodeWithTag("panel_Sensor 18_card").assertIsDisplayed()
        rule.onAllNodesWithText("95").onFirst().assertIsDisplayed()
        rule.onAllNodesWithText("°C").onFirst().assertIsDisplayed()
        rule.onAllNodesWithText("↓ 80").onFirst().assertIsDisplayed()
        rule.onAllNodesWithText("↑ 100").onFirst().assertIsDisplayed()
        assertFalse(state.panel.dense);assertEquals(3,state.panel.columns)
        capture("panel-landscape.png")
    }
    @Test fun stripsKeepChosenColumnsAndIncompleteRowCellWidth() {
        val state=fixture();show(state.copy(pinned=state.pinned.take(4),panel=state.panel.copy(styles=state.pinned.associate{it to "bar"})))
        assertEquals(bounds(1,"bar").top,bounds(3,"bar").top,.5f)
        assertTrue(bounds(4,"bar").top>=bounds(1,"bar").bottom)
        assertEquals(panelCellWidth(800f,3,dense=true),bounds(4,"bar").width,1f)
    }
    @Test fun measuredContainerWidthLimitsColumnsOnAWideScreen() {
        show(fixture(),400)
        assertEquals(bounds(1).top,bounds(3).top,.5f)
        assertTrue(bounds(4).top>=bounds(1).bottom)
    }
    @Test fun mixedStylesShareTheSameLandscapeRow() {
        val state=fixture();show(state.copy(panel=state.panel.copy(styles=state.pinned.mapIndexed{i,k->k to listOf("card","bar","text")[i%3]}.toMap())))
        assertEquals(bounds(1).top,bounds(2,"bar").top,.5f)
        assertEquals(bounds(1).top,bounds(3,"text").top,.5f)
        assertTrue(bounds(4).top>=bounds(1).bottom)
    }
    @Test fun orientationChangesRestoreThePortraitLayoutWithoutSavingPreferences() {
        val state=fixture()
        val configuration=androidx.compose.runtime.mutableStateOf(android.content.res.Configuration(rule.activity.resources.configuration).apply{orientation=android.content.res.Configuration.ORIENTATION_PORTRAIT})
        rule.runOnUiThread{rule.activity.setContent{
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalConfiguration provides configuration.value){
                FrenchDiagTheme("Escuro",false){Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())){DensePanel(state)}}
            }
        }}
        val portrait=bounds(1)
        assertTrue(bounds(4).top>=portrait.bottom)
        rule.runOnIdle{configuration.value=android.content.res.Configuration(configuration.value).apply{orientation=android.content.res.Configuration.ORIENTATION_LANDSCAPE}}
        assertEquals(bounds(1).top,bounds(3).top,.5f)
        assertTrue(bounds(1).height<portrait.height)
        rule.runOnIdle{configuration.value=android.content.res.Configuration(configuration.value).apply{orientation=android.content.res.Configuration.ORIENTATION_PORTRAIT}}
        assertEquals(portrait.width,bounds(1).width,.5f)
        assertEquals(portrait.height,bounds(1).height,.5f)
        assertFalse(state.panel.dense);assertEquals(3,state.panel.columns)
    }
    @Test @Config(qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
    fun portraitKeepsThreeColumnsAndNonDenseLayout() {
        show(fixture())
        assertEquals(bounds(1).top,bounds(3).top,.5f)
        assertTrue(bounds(4).top>=bounds(1).bottom)
        rule.onAllNodesWithText("Mín 80").onFirst().assertIsDisplayed()
        capture("panel-portrait.png")
    }
    @Test fun everyStyleKeepsTheChosenColumnCountAcrossOrientationAndFontChanges() {
        for(width in listOf(393f,800f,1280f))for(scale in listOf(1f,1.8f))for(landscape in listOf(false,true)) {
            assertEquals(PanelLayout(3,3),panelLayout(width,scale,landscape,3))
        }
        assertEquals(PanelLayout(4,4),panelLayout(393f,1f,false,4))
    }
    private fun capture(name:String) {
        rule.waitForIdle();rule.runOnIdle{
            val view=rule.activity.window.decorView
            val bitmap=android.graphics.Bitmap.createBitmap(view.width,view.height,android.graphics.Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(bitmap))
            val file=File(System.getProperty("screenshotDir"),name);file.parentFile?.mkdirs()
            file.outputStream().use{bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()
        }
    }
}
