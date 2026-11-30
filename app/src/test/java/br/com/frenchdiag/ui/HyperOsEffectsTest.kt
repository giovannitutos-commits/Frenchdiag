package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import dev.chrisbanes.haze.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HyperOsEffectsTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun bitmap():android.graphics.Bitmap{var result:android.graphics.Bitmap?=null;rule.runOnIdle{val v=rule.activity.window.decorView;result=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888).also{v.draw(android.graphics.Canvas(it))}};return result!!}
 private fun capture(name:String){val b=bitmap();val f=File(System.getProperty("screenshotDir"),name);f.parentFile.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}
 @Test fun headerFadeUsesBlackToTransparencyAndKeepsNoticeSpace(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Box(Modifier.fillMaxSize().background(Color(0xFFFFAA00))){Box(Modifier.fillMaxWidth().height(120.dp).background(hyperOsHeaderBrush()))}}}}
  rule.waitForIdle();val b=bitmap()
  assertEquals(android.graphics.Color.BLACK,b.getPixel(200,0))
  val mid=b.getPixel(200,75);assertTrue(android.graphics.Color.red(mid) in 20..230);assertTrue(android.graphics.Color.green(mid)>0);assertEquals(0,android.graphics.Color.blue(mid))
  assertEquals(android.graphics.Color.rgb(255,170,0),b.getPixel(200,125));b.recycle();capture("hyperos-header-fade.png")
  val s=DashboardState(appearance=AppAppearance(headerGradient=true))
  assertTrue(headerScrollsBehind(s,true,1000));assertFalse(headerScrollsBehind(s,false,1000));assertFalse(headerScrollsBehind(s.copy(operationBusy=true),true,1000))
  val warning=s.copy(connected=true,panel=PanelConfig(alarms=mapOf("05" to AlarmRule(enabled=true,limit=100.0))),readings=mapOf("05" to Reading(110.0,"110",1000)))
  assertFalse(headerScrollsBehind(warning,true,1100))
  assertTrue(headerScrollsBehind(warning.copy(panel=warning.panel.copy(alarms=mapOf("05" to warning.panel.alarms.getValue("05").copy(visualStyle="BORDER")))),true,1100))
 }
 @Test fun dockAndReopenArrowShareOneIndependentBackgroundSource(){
  val backdrop=HazeState();val appearance=mutableStateOf(AppAppearance(dockStyle="HYPEROS"));var opened=0;var page=-1
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Box(Modifier.fillMaxSize()){
   Canvas(Modifier.fillMaxSize().hazeSource(backdrop)) {repeat(40){i->drawRect(if(i%2==0)Color(0xFF334155)else Color(0xFF16A085),Offset(i*size.width/40,0f),Size(size.width/40,size.height))}}
   CompositionLocalProvider(LocalDockBackdrop provides backdrop){Column(Modifier.align(Alignment.BottomCenter).padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally){if(appearance.value.floatingDock)ExpressiveDock(0,{page=it},appearance=appearance.value)else TraditionalDock(0,{page=it},{});Spacer(Modifier.height(12.dp));DockRevealButton{opened++}}}
  }}}}
  rule.waitForIdle();rule.runOnIdle{assertTrue(rule.activity.window.decorView.width>0)}
  AppearanceCodec.dockStyles.forEach{style->
   rule.runOnUiThread{appearance.value=appearance.value.copy(dockStyle=style)}
   rule.onNodeWithContentDescription("Mostrar navegação").performClick()
   rule.onNodeWithText("Motor").performClick();rule.runOnIdle{assertEquals(1,page)}
   capture("reopen-${style.lowercase()}.png")
  }
  assertEquals(AppearanceCodec.dockStyles.size,opened)
 }
 @Test @Config(sdk=[28]) fun olderAndroidRetainsReadableHyperOsControls(){
  val backdrop=HazeState()
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Box(Modifier.fillMaxSize()){
   Box(Modifier.fillMaxSize().background(Color.Blue).hazeSource(backdrop))
   CompositionLocalProvider(LocalDockBackdrop provides backdrop){Column{ExpressiveDock(0,{},appearance=AppAppearance(dockStyle="HYPEROS"));DockRevealButton{}}}
  }}}}
  rule.onNodeWithText("Motor").assertIsDisplayed();rule.onNodeWithContentDescription("Mostrar navegação").assertIsDisplayed()
 }
}
