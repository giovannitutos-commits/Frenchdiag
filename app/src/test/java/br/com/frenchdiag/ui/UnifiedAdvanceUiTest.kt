package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w600dp-h900dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UnifiedAdvanceUiTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    private fun source():DashboardState {
        val p=PsaCatalog(rule.activity).profiles.first{it.name=="MED17_4_2"};val now=android.os.SystemClock.elapsedRealtime()
        val channels=listOf(-1.0,2.0,-4.0,3.0).mapIndexed{i,v->"Cyl.${i+1}AdvCorr" to Reading(v,"$v",now)}.toMap()
        return DashboardState(activeProfile=p,selectedProfile=p.name,connected=true,pressureUnit="bar",meters=MeterSettings(emptyList()),fullShift=FullShiftSettings(sound=false,vibration=false),readings=channels+mapOf("TurboPress" to Reading(2400.0,"2400",now),"AtmosphPress" to Reading(1000.0,"1000",now)))
    }
    @Test fun addingTheUnifiedGaugeProducesOneSignedValueAndSavesTheCompositeChoice(){
        var saved:MeterSettings?=null
        val s=source()
        rule.runOnUiThread{rule.activity.setContent{var meters by remember{mutableStateOf(s.meters)};FrenchDiagTheme("Escuro",false){FullShiftScreen(s.copy(meters=meters),{},{},{saved=it;meters=it})}}}
        rule.onNodeWithTag("shift_screen").performClick();rule.onNodeWithTag("edit_free_layout").performClick()
        rule.onNodeWithTag("add_free_meter").performClick();rule.onNodeWithTag("add_gauge_type").performClick()
        rule.onNodeWithTag("meter_search").performTextInput("avanço unificada")
        rule.onNodeWithText("Correção de avanço unificada").assertIsDisplayed()
        rule.onNodeWithTag("meter_pick_$UNIFIED_ADVANCE_KEY").performScrollTo().performClick()
        rule.onNodeWithTag("save_free_layout").performClick()
        rule.onNodeWithTag("gauge_title_0").assertTextContains("Correção de avanço unificada")
        rule.onNodeWithTag("gauge_value_0").onChild().assertTextContains("3")
        rule.onNodeWithTag("gauge_value_1").assertDoesNotExist()
        rule.runOnIdle{assertEquals(UNIFIED_ADVANCE_KEY,requireNotNull(saved).slots.single().parameter)}
        capture("unified-advance.png")
    }
    @Test fun anExistingTurboGaugeDisplaysBoostWithoutRequiringVacuumToBeEnabled(){
        val s=source().copy(meters=MeterSettings(listOf(MeterSlot("TurboPress",style="sport",showVacuum=false))))
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){FullShiftScreen(s,{},{})}}}
        rule.onNodeWithTag("gauge_value_0").onChild().assertTextContains("1,4")
        rule.onAllNodesWithText("2,40").assertCountEquals(0)
        capture("boost-minus-atmosphere.png")
    }
    private fun capture(name:String){rule.runOnIdle{val v=rule.activity.window.decorView;val bitmap=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(bitmap));val f=File(System.getProperty("screenshotDir"),name);f.parentFile.mkdirs();f.outputStream().use{bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()}}
}
