package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Appearance332Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 @Test fun onlyClassicAndExpressiveAreOfferedAndOldHyperosMigrates(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){DockStylePicker(AppAppearance(dockStyle="HYPEROS"),{})}}}
  rule.onNodeWithText("Clássico").assertExists();rule.onNodeWithText("Expressive").assertExists();rule.onNodeWithText("HyperOS").assertDoesNotExist()
  rule.onNodeWithTag("dock_style_EXPRESSIVE").assertIsSelected()
  listOf("HYPEROS","GLASS").forEach{old->
   assertEquals("EXPRESSIVE",AppearanceCodec.decode("{\"dockStyle\":\"$old\"}").effectiveDockStyle)
   assertEquals("EXPRESSIVE",AppAppearance(dockStyle=old,dockCompact=false).effectiveDockStyle)
  }
 }
 @Test fun opacityControlChangesRenderedPixelsOverTheBackdrop(){
  var opacity by mutableFloatStateOf(.25f)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Box(Modifier.fillMaxSize().background(Color.Black)){ExpressiveDockPreview(AppAppearance(dockOpacity=opacity))}}}}
  fun pixels():IntArray {
   rule.waitForIdle();var result=IntArray(0)
   rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));result=IntArray(v.width*v.height);b.getPixels(result,0,v.width,0,0,v.width,v.height);b.recycle()}
   return result
  }
  val clear=pixels();capture("dock333-opacity25.png")
  rule.runOnIdle{opacity=.85f}
  val opaque=pixels();capture("dock333-opacity85.png")
  assertTrue("The actual toolbar must respond visually to its opacity",clear.indices.count{clear[it]!=opaque[it]}>100)
 }
 @Test fun expressiveBackdropRendersWithoutBlurringItsControls(){
  var page by mutableIntStateOf(0)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){
   val haze=remember{HazeState()}
   Box(Modifier.fillMaxSize()){
    Column(Modifier.fillMaxSize().hazeSource(haze)){repeat(16){i->Box(Modifier.fillMaxWidth().weight(1f).background(if(i%2==0)Color(0xFF26374F)else Color(0xFF435232)))}}
    CompositionLocalProvider(LocalDockBackdrop provides haze){ExpressiveDock(page,{page=it},Modifier.align(Alignment.BottomCenter).padding(16.dp))}
   }
  }}}
  rule.onNodeWithTag("expressive_translucent_surface").assertExists()
  rule.onNodeWithText("Motor").performClick();rule.runOnIdle{assertEquals(1,page)}
  capture("expressive332-backdrop.png")
 }
}
