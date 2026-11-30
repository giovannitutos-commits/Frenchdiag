package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.window.DialogWindowProvider
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.R
import br.com.frenchdiag.data.AppAppearance
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HyperOsMotionTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 @Test fun pageSlidesForwardAndBackAndSettlesWithoutChangingContent(){
  val page=mutableIntStateOf(0)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false,AppAppearance(dockStyle="HYPEROS")){
   AnimatedContent(page.intValue,modifier=Modifier.fillMaxSize(),transitionSpec={hyperOsScreenTransition(hyperOsForward(initialState,targetState))}){value->Box(Modifier.fillMaxSize().testTag("motion_$value")){Text("Page $value")}}
  }}}
  rule.waitForIdle();rule.mainClock.autoAdvance=false
  rule.runOnIdle{page.intValue=1};rule.mainClock.advanceTimeByFrame();rule.waitForIdle();rule.mainClock.advanceTimeBy(96);rule.waitForIdle()
  val incoming=rule.onNodeWithTag("motion_1").fetchSemanticsNode().positionInRoot.x
  assertTrue("Next page enters from right",incoming>0)
  rule.mainClock.advanceTimeBy(500);rule.waitForIdle();rule.onNodeWithTag("motion_0").assertDoesNotExist()
  assertEquals(0f,rule.onNodeWithTag("motion_1").fetchSemanticsNode().positionInRoot.x,.1f)
  rule.runOnIdle{page.intValue=0};rule.mainClock.advanceTimeByFrame();rule.waitForIdle();rule.mainClock.advanceTimeBy(96);rule.waitForIdle()
  assertTrue("Previous page enters from left",rule.onNodeWithTag("motion_0").fetchSemanticsNode().positionInRoot.x<0)
  rule.mainClock.advanceTimeBy(500);rule.waitForIdle();rule.onNodeWithTag("motion_1").assertDoesNotExist()
  rule.mainClock.autoAdvance=true
 }
 @Test fun dialogWindowMotionIsLimitedToHyperOsAndDismissesOnce(){
  val style=mutableStateOf("HYPEROS");val open=mutableStateOf(true);var animations=0;var dismisses=0;var window:android.view.Window?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false,AppAppearance(dockStyle=style.value)){
   if(open.value)ScreenDialog({dismisses++;open.value=false}){
    val view=LocalView.current
    SideEffect{window=(view.parent as DialogWindowProvider).window;animations=window!!.attributes.windowAnimations}
    Text("Animated window")
   }
  }}}
  rule.waitForIdle();rule.runOnIdle{assertEquals(R.style.HyperOsScreenMotion,animations)}
  rule.runOnUiThread{style.value="EXPRESSIVE"};rule.waitForIdle()
  rule.runOnIdle{assertNotEquals(R.style.HyperOsScreenMotion,animations)}
  rule.onNodeWithText("Animated window").assertExists()
  rule.runOnUiThread{window!!.decorView.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN,android.view.KeyEvent.KEYCODE_BACK));window!!.decorView.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP,android.view.KeyEvent.KEYCODE_BACK))};rule.waitForIdle()
  rule.runOnIdle{assertEquals(1,dismisses)};rule.onNodeWithText("Animated window").assertDoesNotExist()
 }
}
