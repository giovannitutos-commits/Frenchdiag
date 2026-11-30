package br.com.frenchdiag.ui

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
class AutomaticTransmissionUiTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    @Test fun recognitionHasNoManualSwitchOrPersistedUserChoice(){
        if(rule.onAllNodesWithTag("skip_intro").fetchSemanticsNodes().isNotEmpty())rule.onNodeWithTag("skip_intro").performClick()
        if(rule.onAllNodesWithText("Voltar ao painel").fetchSemanticsNodes().isNotEmpty())rule.onAllNodesWithText("Voltar ao painel").onLast().performScrollTo().performClick()
        rule.runOnIdle{(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model.configureProfile("MED17_4_4v2",0,"CAN")}
        if(rule.onAllNodesWithTag("reveal_dock").fetchSemanticsNodes().isNotEmpty())rule.onNodeWithTag("reveal_dock").performClick()
        rule.onNodeWithContentDescription("Configurações").performClick()
        rule.onNodeWithContentDescription("Câmbio automático (P/R/N/D)").assertDoesNotExist()
        rule.onNodeWithText("Reconhecimento automático do câmbio").assertDoesNotExist()
        rule.onNodeWithText("O seletor é identificado automaticamente",substring=true).assertDoesNotExist()
        rule.runOnIdle{val m=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model;assertFalse(m.state.value.transmissionAutomatic);assertFalse(rule.activity.getSharedPreferences("settings",0).contains("transmissionAutomatic"));assertFalse(panelParameters(m.state.value).any{it.label==AutomaticTransmission.SELECTOR})}
    }
}
