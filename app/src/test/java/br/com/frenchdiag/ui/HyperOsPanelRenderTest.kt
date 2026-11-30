package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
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
import org.robolectric.annotation.*
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HyperOsPanelRenderTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun screenshot(name:String):android.graphics.Bitmap {var result:android.graphics.Bitmap?=null;rule.runOnIdle{val v=rule.activity.window.decorView;val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=File(System.getProperty("screenshotDir"),name);f.parentFile.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};result=b};return result!!}
 @Test fun denseHyperOsKeepsParameterBoundsAndSingleCardLayers(){
  val p=PsaCatalog(rule.activity).profiles.first{it.name=="MED17_4_2"}
  val chosen=listOf("Cyl.1AdvCorr","Battery","Coolant","AirTemp","TurboPress","Revs","TurboInstr","OilPress")
  val state=DashboardState(activeProfile=p,selectedProfile=p.name,selectionSaved=true,pinned=chosen,panel=PanelConfig(columns=6,fontSize=16,dense=true))
  val style=mutableStateOf("EXPRESSIVE")
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false,AppAppearance(dockStyle=style.value)){Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(8.dp)){DensePanel(state)}}}}
  fun bounds()=chosen.filter{key->rule.onAllNodes(hasTestTag("panel_${key}_card") or hasTestTag("panel_${key}_bar") or hasTestTag("panel_${key}_text")).fetchSemanticsNodes().isNotEmpty()}.associateWith{key->rule.onNode(hasTestTag("panel_${key}_card") or hasTestTag("panel_${key}_bar") or hasTestTag("panel_${key}_text")).fetchSemanticsNode().boundsInRoot}
  val original=bounds();assertTrue(original.size>=4)
  rule.runOnUiThread{style.value="HYPEROS"}
  val hyperos=bounds();assertEquals(original.keys,hyperos.keys)
  original.forEach{(key,b)->val other=hyperos.getValue(key);assertEquals(key,b.width,other.width,1f);assertEquals(key,b.height,other.height,1f)}
  screenshot("hyperos-dense-corrected.png").recycle()
 }
 @Test fun hyperosFillRespectsCardSizeAndExplicitAlarmBorder(){
  var scale=1f
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false,AppAppearance(dockStyle="HYPEROS")){scale=LocalDensity.current.density;Column(Modifier.fillMaxSize().background(Color.Black).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   AppSurface(Modifier.width(300.dp).height(72.dp).testTag("hyperos_card"),shape=RoundedCornerShape(8.dp),color=MaterialTheme.colorScheme.surfaceContainer){Text("Pressão do turbo",Modifier.padding(8.dp))}
   AppSurface(Modifier.width(300.dp).height(72.dp).testTag("alarm_card"),shape=RoundedCornerShape(8.dp),color=MaterialTheme.colorScheme.surfaceContainer,border=BorderStroke(2.dp,Color.Green)){Text("Alarme",Modifier.padding(8.dp))}
  }}}}
  val b=rule.onNodeWithTag("hyperos_card").fetchSemanticsNode().boundsInRoot
  assertEquals(300*scale,b.width,1f);assertEquals(72*scale,b.height,1f)
  val alarm=rule.onNodeWithTag("alarm_card").fetchSemanticsNode().boundsInRoot
  val bitmap=screenshot("hyperos-card-and-alarm-corrected.png")
  val c=bitmap.getPixel((alarm.left+scale).toInt(),alarm.center.y.toInt());assertTrue(android.graphics.Color.green(c)>220);assertTrue(android.graphics.Color.red(c)<40);bitmap.recycle()
 }
 @Test fun interactiveAndReadOnlyHyperOsUseTheSameSingleFill(){
  var clicked=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false,AppAppearance(dockStyle="HYPEROS")){Column(Modifier.fillMaxSize().background(Color.Black).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   AppSurface(Modifier.width(300.dp).height(72.dp).testTag("read_only"),shape=RoundedCornerShape(8.dp),color=MaterialTheme.colorScheme.surfaceContainer){Text("Leitura",Modifier.padding(8.dp))}
   AppSurface(onClick={clicked++},modifier=Modifier.width(300.dp).height(72.dp).testTag("interactive"),shape=RoundedCornerShape(8.dp),color=MaterialTheme.colorScheme.surfaceContainer){Text("Configuração",Modifier.padding(8.dp))}
  }}}}
  val a=rule.onNodeWithTag("read_only").fetchSemanticsNode().boundsInRoot;val b=rule.onNodeWithTag("interactive").fetchSemanticsNode().boundsInRoot
  val bitmap=screenshot("hyperos-interactive-corrected.png")
  val first=bitmap.getPixel(a.center.x.toInt(),(a.top+a.height*.8f).toInt());val second=bitmap.getPixel(b.center.x.toInt(),(b.top+b.height*.8f).toInt())
  // Native gradients can dither by one channel step at different screen positions.
  assertTrue(kotlin.math.abs(android.graphics.Color.red(first)-android.graphics.Color.red(second))<=1)
  assertTrue(kotlin.math.abs(android.graphics.Color.green(first)-android.graphics.Color.green(second))<=1)
  assertTrue(kotlin.math.abs(android.graphics.Color.blue(first)-android.graphics.Color.blue(second))<=1)
  assertTrue(android.graphics.Color.blue(second)>20);bitmap.recycle()
  rule.onNodeWithTag("interactive").performClick();rule.runOnIdle{assertEquals(1,clicked)}
 }

}
