package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AuditInterfaceTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    @Test fun technicalHelpSearchIncludesOriginalEntriesWithoutInventedSensorNames() {
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){TechnicalHelpDialog("MED17_4_2") {}}}}
        rule.onNodeWithText("Buscar parâmetro, função ou explicação").performTextInput("Revs")
        rule.onAllNodesWithText("Revs").assertCountEquals(2)
        rule.onNodeWithText(AppText.text("Engine revs per minute.")).assertExists()
    }
    @Test fun largeSystemFontReducesColumnsInsteadOfShrinkingTheAuxiliaryText() {
        fun p(label:String)=PsaParam(label,label,"21C18001","V",6,8,"integer","text",1.0,20,0,0,emptyMap(),0,0,1)
        val parameters=listOf(p("Battery"),p("Coolant"),p("Speed"),p("AirCPress"))
        val s=DashboardState(activeProfile=PsaProfile("P",0,parameters),selectionSaved=true,pinned=parameters.map{it.label},panel=PanelConfig(columns=4,dense=true))
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){CompositionLocalProvider(LocalDensity provides Density(1f,1.5f)){DensePanel(s)}}}}
        val first=rule.onNodeWithTag("panel_Battery_card").fetchSemanticsNode().boundsInRoot
        val second=rule.onNodeWithTag("panel_Coolant_card").fetchSemanticsNode().boundsInRoot
        val third=rule.onNodeWithTag("panel_Speed_card").fetchSemanticsNode().boundsInRoot
        assertEquals(first.top,second.top,1f);assertTrue(third.top>first.top)
    }
    @Test fun historicalAnalysisShowsWholeCellAndForwardsPeriodFilters() {
        var request:List<Long?>?=null
        val s=DashboardState(statsName="Teste.csv",stats=listOf(Stat("P · RPM",1,800.0,800.0,800.0,"rpm")),historyRows=listOf(listOf("1000","real","P","RPM","800","rpm","primeira\nsegunda, célula completa","1000","0","0","valid")))
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){StatisticsSheet(s,{}, {offset,from,to,_->request=listOf(offset,from,to)})}}}
        rule.onNodeWithText("De").performTextInput("900")
        rule.onNodeWithText("Até").performTextInput("1100")
        rule.onNodeWithText("Aplicar período").performClick()
        rule.runOnIdle{assertEquals(listOf(0L,900L,1100L),request)}
        rule.onNodeWithText("RPM · primeira\nsegunda, célula completa rpm").performScrollTo().assertExists()
    }
}
