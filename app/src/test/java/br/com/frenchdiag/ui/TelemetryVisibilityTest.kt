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

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TelemetryVisibilityTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    @Test fun clippedCardsLosePriorityWhenScrolledAndDisposedCardsAreRemoved() {
        val profile=PsaCatalog(rule.activity).profiles.first{it.name=="MED17_4_2"}
        val parameters=profile.usable.take(30)
        val state=DashboardState(activeProfile=profile,selectionSaved=true,pinned=parameters.map{it.label},panel=PanelConfig(columns=1))
        val visible=mutableSetOf<String>()
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){
            Column(Modifier.height(220.dp).verticalScroll(rememberScrollState())) {
                DensePanel(state,onVisible={label,on->if(on)visible.add(label)else visible.remove(label)})
            }
        }}}
        rule.waitForIdle()
        rule.runOnIdle{assertTrue(parameters.first().label in visible);assertFalse(parameters.last().label in visible)}
        rule.onNodeWithContentDescription(parameterTitle(parameters.last(),state)).performScrollTo()
        rule.waitForIdle()
        rule.runOnIdle{assertFalse(parameters.first().label in visible);assertTrue(parameters.last().label in visible)}
        rule.runOnUiThread{rule.activity.setContent{}}
        rule.waitForIdle();rule.runOnIdle{assertTrue(visible.isEmpty())}
    }
}
