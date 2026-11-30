package br.com.frenchdiag.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="en-rUS-w393dp-h852dp-port-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EnglishInterfaceTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    @Before fun baseline(){
        if(rule.onAllNodesWithTag("skip_intro").fetchSemanticsNodes().isNotEmpty())rule.onNodeWithTag("skip_intro").performClick()
        if(rule.onAllNodesWithText("Back to dashboard").fetchSemanticsNodes().isNotEmpty())rule.onAllNodesWithText("Back to dashboard").onLast().performScrollTo().performClick()
rule.runOnIdle{val m=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model;m.setAutoConnect(false);m.configureProfile("OBD-II",0,"CAN");m.setPinned(metrics.map{it.id});m.setPanel(PanelConfig())}
        if(rule.onAllNodesWithTag("reveal_dock").fetchSemanticsNodes().isNotEmpty())rule.onNodeWithTag("reveal_dock").performClick()
    }
    @Test fun englishFollowsSystemWithNoManualLanguageMenuOrHud() {
        assertEquals("en-US",AppText.tag)
        rule.onNodeWithText("Dashboard").assertIsDisplayed()
        rule.onNodeWithText("Engine").performClick()
        rule.onAllNodes(hasText("HUD",substring=true)).assertCountEquals(0)
        rule.onNodeWithText("Compare readings").assertExists()
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.onNodeWithText("Language").assertDoesNotExist()
        rule.onNodeWithText("Vehicle connection").performClick()
        rule.onNodeWithText("Let's connect in 3 steps.").assertExists()
        rule.onNodeWithText("Connect to vehicle").performScrollTo().assertIsNotEnabled()
    }
    @Test fun englishThemeLabelsPreserveCanonicalPreferenceValues() {
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.onNodeWithText("Customization").performClick()
        rule.onNodeWithText("Appearance and dock").performClick()
        rule.onNodeWithText("Light").performScrollTo().performClick()
        rule.onNodeWithText("Apply customization").performScrollTo().performClick()
        rule.runOnIdle{assertEquals("Claro",(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model.state.value.theme)}
    }
    @Test fun unitsAndWorkshopToolsAreTranslated() {
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.onNodeWithText("Units of measurement").performScrollTo().performClick()
        rule.onNodeWithText("Temperature").assertExists()
        rule.onNodeWithText("Distance and speed").assertExists()
        rule.onNodeWithText("Cancel").performClick()
        rule.onNodeWithText("Faults").performClick()
        rule.onNodeWithText("Freeze frame and workshop report").performScrollTo().performClick()
        rule.onNodeWithText("Vehicle name or license plate").assertExists()
        rule.onNodeWithText("Capture faults and live readings").performScrollTo().assertIsNotEnabled()
    }
}
