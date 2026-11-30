package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SystemBarsInsetsTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun bars(visible:Boolean){rule.waitForIdle();rule.runOnUiThread {
  val insets=WindowInsetsCompat.Builder().setInsetsIgnoringVisibility(WindowInsetsCompat.Type.systemBars(),Insets.of(0,24,0,48))
   .setInsets(WindowInsetsCompat.Type.statusBars(),Insets.of(0,if(visible)24 else 0,0,0))
   .setInsets(WindowInsetsCompat.Type.navigationBars(),Insets.of(0,0,0,if(visible)48 else 0))
   .setVisible(WindowInsetsCompat.Type.systemBars(),visible).build()
  ViewCompat.dispatchApplyWindowInsets(rule.activity.findViewById(android.R.id.content),insets)
 };rule.waitForIdle()}
 @Test fun headerUsesStatusSpaceOnlyWhenSystemBarsAreActuallyShown(){
  val model=DashboardModel(rule.activity.application)
  rule.runOnUiThread {rule.activity.setContent {FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,DashboardState(connected=true))}}}
  bars(false);rule.onNodeWithTag("reveal_app_header").performClick()
  val hidden=rule.onNodeWithTag("app_header",true).fetchSemanticsNode().boundsInRoot
  assertEquals(0f,hidden.top,.5f)
  val plus=rule.onNodeWithTag("header_panel_actions",true).fetchSemanticsNode().boundsInRoot
  assertTrue(plus.top>=hidden.top && plus.bottom<=hidden.bottom)
  rule.runOnIdle{rule.activity.setSystemBarsVisible(true)};bars(true)
  val shown=rule.onNodeWithTag("app_header",true).fetchSemanticsNode().boundsInRoot
  assertEquals(24f,shown.top-hidden.top,1f)
  rule.runOnIdle{rule.activity.setSystemBarsVisible(false)};bars(false)
  rule.onNodeWithTag("app_header").assertDoesNotExist()
  rule.onNodeWithTag("reveal_app_header").performClick()
  assertEquals(0f,rule.onNodeWithTag("app_header",true).fetchSemanticsNode().boundsInRoot.top,.5f)
  model.stop()
 }
 @Test fun dockArrowStaysAboveVisibleNavigationAndReturnsWhenHidden(){
  val model=DashboardModel(rule.activity.application)
  rule.runOnUiThread {rule.activity.setContent {FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,DashboardState(connected=true))}}}
  bars(false)
  val hidden=rule.onNodeWithTag("reveal_dock",true).fetchSemanticsNode().boundsInRoot
  val viewport=rule.onRoot().fetchSemanticsNode().boundsInRoot
  bars(true)
  val shown=rule.onNodeWithTag("reveal_dock",true).fetchSemanticsNode().boundsInRoot
  assertEquals(48f,hidden.bottom-shown.bottom,1f)
  assertTrue("Dock arrow must be above the navigation bar",shown.bottom<=viewport.bottom-48f)
  bars(false)
  assertEquals(hidden,rule.onNodeWithTag("reveal_dock",true).fetchSemanticsNode().boundsInRoot)
  bars(true)
  rule.onNodeWithTag("reveal_dock").performClick();rule.waitForIdle()
  rule.onNodeWithText("Painel").assertIsDisplayed()
  assertTrue(rule.onNodeWithText("Painel").fetchSemanticsNode().boundsInRoot.bottom<=viewport.bottom-48f)
  model.stop()
 }
 @Test fun floatingPaddingIgnoresInsetsConsumedByScaffold(){
  rule.runOnUiThread {rule.activity.setContent {
   Box(Modifier.fillMaxSize().consumeWindowInsets(WindowInsets.navigationBars).testTag("floating_viewport")){
    Box(Modifier.align(Alignment.BottomCenter).floatingNavigationPadding()){
     Box(Modifier.size(48.dp).testTag("floating_button"))
    }
   }
  }}
  bars(true)
  val viewport=rule.onNodeWithTag("floating_viewport",true).fetchSemanticsNode().boundsInRoot
  val button=rule.onNodeWithTag("floating_button",true).fetchSemanticsNode().boundsInRoot
  assertEquals(48f,viewport.bottom-button.bottom,1f)
  bars(false)
  assertEquals(viewport.bottom,rule.onNodeWithTag("floating_button",true).fetchSemanticsNode().boundsInRoot.bottom,1f)
 }
}
