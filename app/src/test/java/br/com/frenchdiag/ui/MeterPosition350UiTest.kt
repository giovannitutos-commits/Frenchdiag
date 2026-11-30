package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MeterPosition350UiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 @Test fun actualTextCentersAndReachesBothEdgesForShortAndLongValues(){
  var position by mutableStateOf(.5f)
  var unitX by mutableStateOf(.5f)
  var value by mutableStateOf("0,3")
  var style by mutableStateOf("arc")
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Box(Modifier.size(300.dp).background(Color.Black).testTag("area")){
   MeterReadoutLayer(InstrumentReading("Boost","Turbo",.3,value,"bar",-1.0,1.6,.3,null),0,MeterSlot("Boost",style=style,valuePosition=MeterExtremaPosition(position,.5f),unitPosition=MeterExtremaPosition(unitX,.8f)),Color.White)
  }}}}
  listOf("arc","torque_rs","lcd","custom").forEach{family->listOf("0,3","3000","—").forEach{text->
   rule.runOnIdle{style=family;value=text;position=.5f}
   val area=rule.onNodeWithTag("area").fetchSemanticsNode().boundsInRoot
   val unit=rule.onNodeWithText("bar",useUnmergedTree=true).fetchSemanticsNode().boundsInRoot
   val center=rule.onNodeWithText(text,useUnmergedTree=true).fetchSemanticsNode().boundsInRoot
   assertEquals(area.center.x,center.center.x,1.1f)
   rule.runOnIdle{position=0f}
   assertEquals(area.left,rule.onNodeWithText(text,useUnmergedTree=true).fetchSemanticsNode().boundsInRoot.left,1.1f)
   rule.runOnIdle{position=1f}
   assertEquals(area.right,rule.onNodeWithText(text,useUnmergedTree=true).fetchSemanticsNode().boundsInRoot.right,1.1f)
   assertEquals(unit,rule.onNodeWithText("bar",useUnmergedTree=true).fetchSemanticsNode().boundsInRoot)
   val number=rule.onNodeWithText(text,useUnmergedTree=true).fetchSemanticsNode().boundsInRoot
   rule.runOnIdle{unitX=0f}
   assertEquals(area.left,rule.onNodeWithText("bar",useUnmergedTree=true).fetchSemanticsNode().boundsInRoot.left,1.1f)
   rule.runOnIdle{unitX=1f}
   assertEquals(area.right,rule.onNodeWithText("bar",useUnmergedTree=true).fetchSemanticsNode().boundsInRoot.right,1.1f)
   assertEquals(number,rule.onNodeWithText(text,useUnmergedTree=true).fetchSemanticsNode().boundsInRoot)
   rule.runOnIdle{unitX=.5f}
  }}
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Box(Modifier.size(300.dp).background(Color.Black)){
   val slot=MeterSlot("Boost",style="arc",showIcon=false,showExtrema=false,valuePosition=MeterExtremaPosition(.5f,.5f),unitPosition=MeterExtremaPosition(.5f,.8f))
   MeterDial(InstrumentReading("Boost","Pressão do turbo",.3,"0,3","bar",-1.0,1.6,.3,null),0,Color.White,Color.Red,300.dp,"arc",slot)
  }}}}
  rule.waitForIdle()
  rule.runOnIdle{
   val view=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0}
   val bitmap=android.graphics.Bitmap.createBitmap(view.width,view.height,android.graphics.Bitmap.Config.ARGB_8888)
   view.draw(android.graphics.Canvas(bitmap))
   val file=java.io.File(System.getProperty("screenshotDir"),"meter350-centered.png");file.parentFile?.mkdirs()
   file.outputStream().use{bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()
  }
 }
}
