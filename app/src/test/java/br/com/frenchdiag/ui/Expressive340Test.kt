package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.MainActivity
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Expressive340Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{
  val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0}
  val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888)
  v.draw(android.graphics.Canvas(b));val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile.mkdirs()
  f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()
 }}
 @Test fun chipsSliderAndCollapsedToolsKeepTheirActions(){
  var selected by mutableStateOf(false);var value by mutableFloatStateOf(.2f)
  var frozen by mutableStateOf(false);var chosen=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Claro",false){
   Surface(Modifier.fillMaxSize()){Column(Modifier.fillMaxSize().padding(16.dp)){
    ExpressiveFilterChip(selected,{selected=!selected},{Text("Retrato")},Modifier.testTag("choice"))
    ExpressiveFilterChip(false,{}, {Text("Indisponível")},Modifier.testTag("disabled"),enabled=false)
    ExpressiveSlider(value,{value=it},Modifier.fillMaxWidth().testTag("value"))
    ExpressiveGraphActions(frozen,{chosen++},{frozen=!frozen})
   }}
  }}}
  rule.onNodeWithTag("choice").performClick().assertIsSelected()
  rule.onNodeWithTag("disabled").assertIsNotEnabled()
  rule.onNodeWithTag("value").performSemanticsAction(SemanticsActions.SetProgress){it(.7f)}
  rule.runOnIdle{assertEquals(.7f,value,.01f)}
  rule.onNodeWithTag("graph_tools_choose").performClick()
  rule.runOnIdle{assertEquals(1,chosen)}
  capture("expressive340-controls-light.png")
  rule.onNodeWithTag("graph_tools_toggle").performTouchInput{longClick()}
  rule.onNodeWithText("Recolher ferramentas").assertIsDisplayed()
  rule.mainClock.advanceTimeBy(2500)
  rule.onNodeWithTag("graph_tools_toggle").performClick()
  rule.onNodeWithTag("graph_tools_choose").assertDoesNotExist()
  rule.onNodeWithTag("graph_tools_freeze").performClick()
  rule.runOnIdle{assertTrue(frozen)}
  rule.onNodeWithTag("graph_tools_toggle").performClick()
  rule.onNodeWithTag("graph_tools_choose").assertIsDisplayed()
 }
 @Test fun scrollbarStaysInsideViewportAtBothEnds(){
  assertNull(scrollbarGeometry(100f,100f,0f,24f))
  val start=scrollbarGeometry(100f,1000f,0f,24f)!!
  val end=scrollbarGeometry(100f,1000f,900f,24f)!!
  assertEquals(0f,start.first,.001f);assertEquals(24f,start.second,.001f)
  assertEquals(100f,end.first+end.second,.001f)
  assertEquals(end,scrollbarGeometry(100f,1000f,2000f,24f))
 }
}
