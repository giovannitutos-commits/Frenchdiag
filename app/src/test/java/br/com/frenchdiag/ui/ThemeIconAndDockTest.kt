package br.com.frenchdiag.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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
class ThemeIconAndDockTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    private fun physicalTap(node:SemanticsNodeInteraction){
        rule.mainClock.advanceTimeBy(100)
        val point=node.fetchSemanticsNode().boundsInRoot.center
        rule.runOnUiThread {
            val time=android.os.SystemClock.uptimeMillis()
            listOf(android.view.MotionEvent.ACTION_DOWN to time,android.view.MotionEvent.ACTION_UP to time+40).forEach{(action,t)->
                val event=android.view.MotionEvent.obtain(time,t,action,point.x,point.y,0)
                event.source=android.view.InputDevice.SOURCE_TOUCHSCREEN
                rule.activity.dispatchTouchEvent(event);event.recycle()
            }
        }
        rule.waitForIdle()
    }
    @Test fun physicalDockTapKeepsVisibleBarsAndNextBackgroundTapCanHideThem(){
        if(rule.onAllNodesWithText("Voltar ao painel").fetchSemanticsNodes().isNotEmpty())
            rule.onAllNodesWithText("Voltar ao painel").onLast().performScrollTo().performClick()
        rule.runOnIdle {rule.activity.setSystemBarsVisible(true)}
        physicalTap(rule.onNodeWithTag("reveal_dock"))
        rule.onNodeWithTag("expressive_dock").assertIsDisplayed()
        rule.runOnIdle {assertTrue(rule.activity.systemBarsVisible)}
        physicalTap(rule.onNodeWithText("Motor"))
        rule.onNodeWithTag("page_title_1").assertExists()
        rule.runOnIdle {assertTrue(rule.activity.systemBarsVisible)}
        physicalTap(rule.onNodeWithTag("page_title_1"))
        rule.runOnIdle {assertFalse(rule.activity.systemBarsVisible)}
    }
    @Test fun savedModeImmediatelySelectsIconAndIgnoresOldManualPreference(){
        val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
        rule.runOnIdle {model.savePersonalization("Claro",false,model.state.value.appearance.copy(iconDark=true))}
        rule.waitForIdle()
        rule.waitUntil(10000){LauncherIconController.candidate(0,false)==rule.activity.getSharedPreferences("launcher_icon",0).getString("pending",null)}
        rule.runOnIdle {model.savePersonalization("Escuro",false,model.state.value.appearance.copy(iconDark=false))}
        rule.waitForIdle()
        rule.waitUntil(10000){LauncherIconController.candidate(0,true)==rule.activity.getSharedPreferences("launcher_icon",0).getString("pending",null)}
        assertFalse(launcherDark("Claro",true));assertTrue(launcherDark("Escuro",false))
        assertFalse(launcherDark("Sistema",false));assertTrue(launcherDark("Sistema",true))
    }
}
