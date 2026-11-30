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
import androidx.compose.ui.unit.*
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.AppAppearance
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
class DockGlass338Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 @Test fun glassLayerKeepsItsWholeSizeAndMovesDownWithoutARevealButtonLayoutJump(){
  var visible by mutableStateOf(true)
  rule.mainClock.autoAdvance=false
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){
   val source=remember{HazeState()}
   Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)){
    Column(Modifier.fillMaxSize().hazeSource(source)){repeat(12){i->Box(Modifier.fillMaxWidth().weight(1f).background(if(i%2==0)MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)){Text("Turbo 0,7 bar · Água 92 °C",Modifier.padding(16.dp))}}}
    CompositionLocalProvider(LocalDockBackdrop provides source){Box(Modifier.align(Alignment.BottomCenter).padding(horizontal=12.dp).padding(bottom=120.dp),contentAlignment=Alignment.BottomCenter){
     FloatingDockVisibility(visible){ExpressiveDock(0,{},appearance=AppAppearance(dockOpacity=.42f))}
     if(!visible)DockRevealButton{visible=true}
    }}
   }
  }}}
  rule.mainClock.advanceTimeBy(32)
  rule.waitForIdle()
  val initial=rule.onNodeWithTag("expressive_translucent_surface").getUnclippedBoundsInRoot()
  capture("dock338-glass-dark.png")
  rule.runOnIdle{visible=false};rule.mainClock.advanceTimeBy(80)
  val moving=rule.onNodeWithTag("expressive_translucent_surface").getUnclippedBoundsInRoot()
  assertEquals(initial.width,moving.width);assertEquals(initial.height,moving.height);assertTrue(moving.top>=initial.top)
  capture("dock338-exit-mid.png")
  rule.mainClock.advanceTimeBy(1000)
  rule.onNodeWithTag("expressive_dock").assertDoesNotExist()
  rule.onNodeWithTag("reveal_dock").assertExists()
  rule.runOnIdle{visible=true}
  rule.mainClock.advanceTimeBy(32);rule.waitForIdle();rule.mainClock.advanceTimeBy(80)
  rule.onNodeWithTag("expressive_translucent_surface").assertExists()
  capture("dock338-enter-mid.png")
  rule.mainClock.advanceTimeBy(1000)
  assertEquals(initial.height,rule.onNodeWithTag("expressive_translucent_surface").getUnclippedBoundsInRoot().height)
 }
 @Test fun glassLightModeSupportsOpacityAndTabChanges(){
  var page by mutableStateOf(0)
  var opacity by mutableStateOf(.1f)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Claro",false){
   val source=remember{HazeState()}
   Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)){
    Column(Modifier.fillMaxSize().hazeSource(source)){repeat(12){i->Box(Modifier.fillMaxWidth().weight(1f).background(if(i%2==0)MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)){Text("Turbo 0,7 bar · Água 92 °C",Modifier.padding(16.dp))}}}
    CompositionLocalProvider(LocalDockBackdrop provides source){ExpressiveDock(page,{page=it},Modifier.align(Alignment.BottomCenter).padding(12.dp),AppAppearance(dockLabels=true,dockOpacity=opacity))}
   }
  }}}
  capture("dock339-glass-light-10.png")
  rule.onNodeWithTag("dock_tab_1").performClick()
  rule.runOnIdle{assertEquals(1,page);opacity=.9f}
  rule.onNodeWithTag("dock_tab_1").assertIsSelected()
  capture("dock339-glass-light-90.png")
 }

}
