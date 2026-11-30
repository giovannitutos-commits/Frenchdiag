package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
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
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RpmGaugeTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    @Test fun gaugeReportsRealRpmClampsAtTargetAndNeverTreatsMissingDataAsZero() {
        var rpm by mutableStateOf<Double?>(4200.0)
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){RpmGauge(rpm,6000,Color.White,Color.Green,Modifier.size(340.dp))}}}
        rule.onNodeWithText("4200").assertIsDisplayed()
        fun progress()=rule.onNodeWithTag("rpm_gauge").fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].current
        assertEquals(.7f,progress(),.001f)
        rule.runOnIdle{rpm=8000.0};assertEquals(1f,progress(),.001f)
        rule.runOnIdle{rpm=0.0};rule.onAllNodesWithText("0").onFirst().assertExists();assertEquals(0f,progress(),.001f)
        listOf(null,Double.NaN,-1.0).forEach{value->rule.runOnIdle{rpm=value};rule.onNodeWithText("—").assertIsDisplayed();assertFalse(rule.onNodeWithTag("rpm_gauge").fetchSemanticsNode().config.contains(SemanticsProperties.ProgressBarRangeInfo))}
    }
    @Test fun fullscreenRetainsRealShiftAlertsWithoutTheRemovedGlobalEditor() {
        var state by mutableStateOf(sample(4200.0))
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){FullShiftScreen(state,{},{})}}}
        rule.onNodeWithText("4200").assertIsDisplayed()
        rule.onNodeWithTag("shift_screen").performTouchInput{click(center)}
        rule.onNodeWithContentDescription("Configurar medidores").performClick()
        rule.onNodeWithTag("open_meter_editor").performClick()
        rule.onNodeWithTag("edit_shift_colors").assertDoesNotExist()
        rule.onNodeWithText("Shiftlight · cores e rotações").assertDoesNotExist()
        rule.onNodeWithTag("edit_meter_0").assertExists();rule.onNodeWithTag("edit_meter_1").assertExists();rule.onNodeWithTag("edit_meter_2").assertExists()
        rule.onNodeWithText("Cancelar").performClick()
        rule.runOnIdle{state=sample(6000.0)}
        rule.waitUntil(5000){rule.onAllNodesWithText("TROQUE A MARCHA").fetchSemanticsNodes().isNotEmpty()}
        rule.onNodeWithText("TROQUE A MARCHA").assertIsDisplayed();capture("shiftlight-gauge-limit.png")
        rule.runOnIdle{state=state.copy(connected=false)}
        rule.waitUntil(5000){rule.onAllNodesWithText("TROQUE A MARCHA").fetchSemanticsNodes().isEmpty()}
        rule.onNodeWithText("SEM ROTAÇÃO ATUAL").assertDoesNotExist()
    }
    @Test @Config(qualifiers="pt-rBR-w873dp-h393dp-land-mdpi") fun landscapeKeepsRpmAndSettingsVisible() {
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){FullShiftScreen(sample(4200.0),{}, {})}}}
        rule.waitUntil(5000){rule.onAllNodesWithText("4200").fetchSemanticsNodes().isNotEmpty()}
        rule.onNodeWithText("4200").assertIsDisplayed();rule.onNodeWithTag("shift_settings").assertDoesNotExist();capture("shiftlight-gauge-landscape.png")
    }
    @Test fun paletteIncludesBasicColorsAndPreservesEveryOriginalPreset() {
        val colors=shiftSwatches.map{it.second}.toSet()
        assertTrue(colors.containsAll(listOf("#000000","#FFFFFF","#FF0000","#00FF00","#0000FF","#FFFF00","#00695C","#1565C0","#F9A825","#EF6C00","#C62828","#6A1B9A")))
        assertEquals(shiftSwatches.size,colors.size)
    }
    @Test fun tappingRevealsAndHidesToolbarWithoutMovingGauge() {
        var back=0
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){FullShiftScreen(sample(4200.0),{back++},{})}}}
        rule.onNodeWithTag("shift_toolbar").assertDoesNotExist()
        val bounds=rule.onNodeWithTag("gauge_0").fetchSemanticsNode().boundsInRoot
        capture("shiftlight-controls-hidden.png")
        rule.onNodeWithTag("shift_screen").performTouchInput{click(center)}
        rule.onNodeWithTag("shift_toolbar").assertIsDisplayed()
        assertEquals(bounds,rule.onNodeWithTag("gauge_0").fetchSemanticsNode().boundsInRoot)
        capture("shiftlight-controls-visible.png")
        rule.onNodeWithTag("shift_screen").performTouchInput{click(center)}
        rule.onNodeWithTag("shift_toolbar").assertDoesNotExist()
        rule.onNodeWithTag("shift_screen").performTouchInput{click(center)}
        rule.onNodeWithContentDescription("Configurar medidores").performClick()
        rule.onNodeWithTag("open_meter_editor").performClick()
        rule.onNodeWithText("Cancelar").performClick()
        rule.onNodeWithTag("shift_toolbar").assertIsDisplayed()
        rule.onNodeWithContentDescription("Voltar").performClick()
        rule.runOnIdle{assertEquals(1,back)}
    }
    private fun sample(rpm:Double)=DashboardState(connected=true,values=mapOf("0C" to rpm),rpmAt=android.os.SystemClock.elapsedRealtime(),fullShift=FullShiftSettings(zones=listOf(RpmColor(0,"#C4EB84")),sound=false,vibration=false))
    private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().lastOrNull{it.isShown && it.width>0} ?: rule.activity.window.decorView;val bitmap=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(bitmap));val f=File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()}}
}
