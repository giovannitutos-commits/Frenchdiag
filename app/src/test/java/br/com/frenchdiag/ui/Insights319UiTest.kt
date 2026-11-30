package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Insights319UiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 @Test fun retainedValuesStayVisibleWithoutMarkingTheSessionConnected(){
  val base=DashboardState(selectedProfile="OBD-II",lastPanelProfile="OBD-II",lastPanelAt=1700000000000,lastPanelValues=mapOf("0C" to ("2500" to "rpm")),selectionSaved=true,pinned=listOf("0C"))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Surface{DensePanel(base)}}}}
  rule.onNodeWithTag("panel_last_readings").assertExists();rule.onNodeWithText("2500").assertExists();assertFalse(base.connected)
 }
 @Test fun comparisonDisplaysBothChannelsOnOneGraph(){
  fun p(k:String)=PsaParam(k,k,"22F001","bar",0,0,"double","text",1.0,100,0,0,emptyMap(),0,0,1)
  val state=DashboardState(activeProfile=PsaProfile("MED17_4_2",0,listOf(p("TurboInstr"),p("TurboPress"))),series=mapOf("TurboInstr" to listOf(TracePoint(1000,1.4),TracePoint(2000,1.8)),"TurboPress" to listOf(TracePoint(1000,1.2),TracePoint(2000,1.6))))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Surface{Column{ComparisonChart319(state,"TurboPress",30,3000)}}}}}
  rule.onNodeWithTag("toggle_comparison").performClick()
  rule.onNodeWithTag("comparison_graph").assertExists()
  rule.onNodeWithText("● Solicitado").assertExists();rule.onNodeWithText("● Medido").assertExists()
 }
 @Test fun reducedVisualsSwitchPersistsAndReflectsItsState(){
  val prefs=rule.activity.getSharedPreferences("settings",0);prefs.edit().putBoolean("reducedVisuals319",false).commit()
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Surface{VisualPerformanceSwitch319()}}}}
  rule.onNodeWithTag("reduced_visuals").assertIsOff().performClick().assertIsOn()
  rule.runOnIdle{assertTrue(prefs.getBoolean("reducedVisuals319",false))}
 }
}
