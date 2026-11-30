package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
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
class Dock336Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 @Test fun settingsIsSeparateAndLabelsApplyToAllSixActions(){
  var labels by mutableStateOf(true)
  var page by mutableIntStateOf(0)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Claro",false){Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)){ExpressiveDock(page,{page=it},Modifier.align(Alignment.BottomCenter).padding(12.dp),AppAppearance(dockLabels=labels))}}}}
  rule.onNodeWithText("Configurações").assertExists()
  rule.onNode(hasTestTag("dock_settings") and hasAnyAncestor(hasTestTag("expressive_translucent_surface"))).assertDoesNotExist()
  val nav=rule.onNodeWithTag("expressive_translucent_surface").fetchSemanticsNode().boundsInRoot
  val settings=rule.onNodeWithTag("dock_settings").fetchSemanticsNode().boundsInRoot
  assertTrue(settings.left>nav.right)
  val before=rule.onNodeWithTag("dock_selection_indicator").fetchSemanticsNode().boundsInRoot.left
  rule.onNodeWithTag("dock_tab_2").performClick().assertIsSelected()
  val after=rule.onNodeWithTag("dock_selection_indicator").fetchSemanticsNode().boundsInRoot.left
  assertTrue(after>before)
  rule.runOnIdle{labels=false}
  expressiveTabs.forEach{rule.onNodeWithText(it).assertDoesNotExist()}
  rule.onNodeWithText("Configurações").assertDoesNotExist()
  rule.onNodeWithTag("dock_settings").assertHeightIsAtLeast(48.dp)
  capture("dock336-icons-only.png")
 }
 @Test fun narrowDockKeepsEveryTouchTargetAtLeast48dp(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Box(Modifier.width(296.dp)){ExpressiveDock(0,{},appearance=AppAppearance(dockLabels=true))}}}}
  for(i in expressiveTabs.indices)rule.onNodeWithTag("dock_tab_$i").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
  rule.onNodeWithTag("dock_settings").assertWidthIsAtLeast(48.dp)
 }
 @Test fun lightLaunchHasTransparentBrandAssetAndCompletesOnce(){
  assertEquals(R.drawable.frenchdiag_launch_light,launchLogoResource(false))
  assertEquals(R.drawable.frenchdiag_launch_dark,launchLogoResource(true))
  var finishes=0
  rule.mainClock.autoAdvance=false
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Claro",false){LaunchAnimation{finishes++}}}}
  rule.mainClock.advanceTimeBy(1000)
  rule.onNodeWithTag("launch_animation").assertExists()
  capture("launch336-light.png")
  rule.mainClock.advanceTimeBy(1000)
  rule.runOnIdle{assertEquals(1,finishes)}
 }
}
