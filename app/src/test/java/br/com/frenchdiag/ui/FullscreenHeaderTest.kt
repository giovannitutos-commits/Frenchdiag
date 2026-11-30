package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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
class FullscreenHeaderTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 @Test fun fullscreenHidesHeaderAndHandleRevealsActionsWithoutShowingSystemBars(){
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  rule.runOnUiThread{rule.activity.setSystemBarsVisible(false);rule.activity.setContent{FrenchDiagTheme("Escuro",false){Box(Modifier.toggleBarsOnlyOnBlankSpace()){FrenchDiagApp(model,DashboardState(connected=true))}}}}
  rule.onNodeWithTag("app_header").assertDoesNotExist()
  rule.onNodeWithTag("reveal_app_header").assertIsDisplayed().performClick()
  rule.onNodeWithTag("app_header").assertIsDisplayed()
  rule.onNodeWithTag("open_modules").assertIsDisplayed()
  rule.onNodeWithTag("header_panel_actions").assertIsDisplayed().performClick()
  rule.onNodeWithTag("expressive_fab_menu").assertExists()
  rule.runOnIdle{assertFalse(rule.activity.systemBarsVisible)}
  rule.onNodeWithTag("hide_app_header").performClick()
  rule.onNodeWithTag("app_header").assertDoesNotExist()
  rule.onNodeWithTag("expressive_fab_menu").assertDoesNotExist()
  rule.onNodeWithTag("reveal_app_header").assertIsDisplayed()
  rule.runOnIdle{rule.activity.setSystemBarsVisible(true)}
  rule.onNodeWithTag("app_header").assertIsDisplayed()
  rule.onNodeWithTag("reveal_app_header").assertDoesNotExist()
  rule.runOnIdle{rule.activity.setSystemBarsVisible(false)}
  rule.onNodeWithTag("app_header").assertDoesNotExist()
 }
 @Test fun revealHandleDisappearsWithoutMovingPanelAndBlankTapRestoresHeader(){
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  rule.runOnUiThread{rule.activity.setSystemBarsVisible(false);rule.activity.setContent{FrenchDiagTheme("Escuro",false){Box(Modifier.toggleBarsOnlyOnBlankSpace()){FrenchDiagApp(model,DashboardState(connected=true))}}}}
  rule.mainClock.autoAdvance=false
  rule.onNodeWithTag("reveal_app_header").assertExists()
  val before=rule.onNodeWithTag("app_content").fetchSemanticsNode().boundsInRoot
  rule.mainClock.advanceTimeBy(3200)
  rule.onNodeWithTag("reveal_app_header").assertDoesNotExist()
  assertEquals(before,rule.onNodeWithTag("app_content").fetchSemanticsNode().boundsInRoot)
  rule.runOnIdle{rule.activity.setSystemBarsVisible(true)}
  rule.mainClock.advanceTimeByFrame()
  rule.mainClock.autoAdvance=true
  rule.onNodeWithTag("app_header").assertExists()
 }
 @Test fun hiddenHeaderReservesNoTopSpaceEvenWithCutoutAndStaleStatusInsets(){
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  rule.runOnUiThread{rule.activity.setSystemBarsVisible(false);rule.activity.setContent{androidx.compose.runtime.CompositionLocalProvider(LocalHeaderCutouts provides listOf(androidx.compose.ui.geometry.Rect(150f,0f,210f,64f))){FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,DashboardState(connected=true))}}}}
  fun insets(top:Int,left:Int){
   rule.runOnUiThread{
    val cutout=androidx.core.view.DisplayCutoutCompat(android.graphics.Rect(left,top,0,0),listOf(if(top>0)android.graphics.Rect(150,0,210,top)else android.graphics.Rect(0,100,left,160)))
    val i=androidx.core.view.WindowInsetsCompat.Builder().setDisplayCutout(cutout)
     .setInsets(androidx.core.view.WindowInsetsCompat.Type.displayCutout(),androidx.core.graphics.Insets.of(left,top,0,0))
     .setInsets(androidx.core.view.WindowInsetsCompat.Type.statusBars(),androidx.core.graphics.Insets.of(0,24,0,0))
     .setInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars(),androidx.core.graphics.Insets.of(0,0,0,48))
     .setVisible(androidx.core.view.WindowInsetsCompat.Type.systemBars(),true)
     .setVisible(androidx.core.view.WindowInsetsCompat.Type.displayCutout(),true).build()
    androidx.core.view.ViewCompat.dispatchApplyWindowInsets(rule.activity.findViewById(android.R.id.content),i)
   };rule.waitForIdle()
  }
  insets(64,0)
  repeat(2){
   insets(64,0) // Reapply the simulated physical cutout after a new inset consumer mounts.
   rule.onNodeWithTag("app_header").assertDoesNotExist()
   assertEquals("No header or camera band may remain above the panel",0f,rule.onNodeWithTag("app_content").fetchSemanticsNode().boundsInRoot.top,.5f)
   rule.onNodeWithTag("reveal_app_header").performClick()
   insets(64,0)
   val shown=rule.onNodeWithTag("app_header").fetchSemanticsNode().boundsInRoot
   assertEquals("The camera band contains the header, not an empty top margin",0f,shown.top,.5f)
   val left=rule.onNodeWithTag("header_left").fetchSemanticsNode().boundsInRoot
   val right=rule.onNodeWithTag("header_right").fetchSemanticsNode().boundsInRoot
   assertTrue("Left controls must stay before the camera: $left",left.right<=150.5f)
   assertTrue("Right controls must stay after the camera: $right",right.left>=209.5f)
   assertEquals("No gap may remain between toolbar and panel",shown.bottom,rule.onNodeWithTag("app_content").fetchSemanticsNode().boundsInRoot.top,.5f)
   rule.onNodeWithTag("hide_app_header").performClick()
  }
  insets(64,0)
  assertEquals(0f,rule.onNodeWithTag("app_content").fetchSemanticsNode().boundsInRoot.top,.5f)
  insets(0,48)
  val content=rule.onNodeWithTag("app_content").fetchSemanticsNode().boundsInRoot
  assertEquals(0f,content.top,.5f);assertTrue("Side camera protection stays active",content.left>=48f)
 }

}
