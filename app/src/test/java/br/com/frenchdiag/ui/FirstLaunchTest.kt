package br.com.frenchdiag.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.DashboardModel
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
class FirstLaunchTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    @Test fun firstInstallOpensConnectionAndExposesInjectionSelection() {
        rule.onNodeWithTag("intro_screen").assertExists()
        rule.onNodeWithTag("skip_intro").performClick()
        rule.onNodeWithText("Vamos conectar em 3 passos.").assertExists()
        rule.onNodeWithText("Selecionar injeção / central").performScrollTo().performClick()
        rule.onNodeWithText("Sua central").assertIsDisplayed()
        rule.onNodeWithText("OBD-II").assertExists()
        rule.onNodeWithText("Usar este perfil").performClick()
        rule.onNodeWithText("Selecionar injeção / central").assertExists()
        rule.onNodeWithTag("first_run_skip_connection").performScrollTo().performClick()
        rule.activityRule.scenario.recreate()
        rule.onNodeWithTag("intro_screen").assertDoesNotExist()
        rule.onNodeWithText("Vamos conectar em 3 passos.").assertDoesNotExist()
        rule.onNodeWithContentDescription("Personalizar painel e alarmes").assertDoesNotExist()
        rule.runOnIdle{rule.activity.setSystemBarsVisible(true)}
        rule.onNodeWithTag("header_edit").assertIsDisplayed()
    }
    @Test fun existingConfigurationDoesNotBecomeFirstInstallWhenUpgrading() {
        rule.onNodeWithTag("skip_intro").performClick()
        rule.onNodeWithTag("first_run_skip_connection").performScrollTo().performClick()
        rule.runOnIdle {
            val prefs=rule.activity.getSharedPreferences("settings",0)
            prefs.edit().clear().putString("profile","MED17_4_2").apply()
            assertFalse((rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model.needsInitialConnection())
        }
        rule.activityRule.scenario.recreate()
        rule.onNodeWithTag("intro_screen").assertDoesNotExist()
        rule.onNodeWithText("Vamos conectar em 3 passos.").assertDoesNotExist()
    }
}
