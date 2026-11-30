package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DtcInterfaceTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    @Test fun textBadgeIsLeftOfTheEcuAndTappingOpensFaults() {
        lateinit var model:DashboardModel
        rule.runOnUiThread{model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model;model.setAutoConnect(false);val s=DashboardState(selectedProfile="MED17_4_2",dtcRead=true,codes=listOf("P0133"));rule.activity.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,s)}}}
        val badge=rule.onNodeWithTag("header_dtc").fetchSemanticsNode().boundsInRoot
        val ecu=rule.onNodeWithTag("header_ecu",useUnmergedTree=true).fetchSemanticsNode().boundsInRoot
        assertTrue(badge.right<=ecu.left)
        rule.onNodeWithTag("header_dtc").performClick()
        rule.onNodeWithTag("page_title_2").assertTextEquals("Falhas")
        rule.onNodeWithText("P0133").assertExists()
    }
    @Test fun monitoringAndAlarmConfigurationPersistAndCanBeDisabled() {
        lateinit var model:DashboardModel
        rule.runOnUiThread{model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model;model.setAutoConnect(false);rule.activity.setContent{val state by model.state.collectAsState();FrenchDiagTheme("Escuro",false){DtcSettingsCard(state,model::configureDtc)}}}
        rule.onNodeWithText("Configurar").performClick()
        rule.onNodeWithContentDescription("Monitoramento automático de DTCs").performClick()
        rule.runOnIdle{assertFalse(model.state.value.dtcSettings.monitor)}
        // Persisted settings are also loaded by a new model, independently from the editor.
        rule.runOnIdle{assertFalse(DashboardModel(rule.activity.application).state.value.dtcSettings.monitor)}
    }
}
