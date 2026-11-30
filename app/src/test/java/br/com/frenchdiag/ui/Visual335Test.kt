package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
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
class Visual335Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 @Test fun lightGradientUsesLightStatusIconsAndDialogDoesNotInheritDarkBar(){
  var dialogWindow:android.view.Window?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Claro",false,AppAppearance(headerGradient=true,accent="PINK")){
   StableModal({ },"Configurações"){
    val view=LocalView.current
    SideEffect{dialogWindow=(view.parent as? DialogWindowProvider)?.window}
    Column(Modifier.fillMaxSize().padding(16.dp)){Text("Meu carro e conexão");Spacer(Modifier.height(24.dp));Box(Modifier.fillMaxWidth().height(80.dp).background(hyperOsHeaderBrush())){Text("FrenchDiag",Modifier.padding(16.dp),color=MaterialTheme.colorScheme.onBackground)}}
   }
  }}}
  rule.waitForIdle();rule.runOnIdle{
   assertTrue(WindowCompat.getInsetsController(rule.activity.window,rule.activity.window.decorView).isAppearanceLightStatusBars)
   val window=dialogWindow!!
   assertTrue(WindowCompat.getInsetsController(window,window.decorView).isAppearanceLightStatusBars)
   @Suppress("DEPRECATION")
   assertEquals(android.graphics.Color.TRANSPARENT,window.statusBarColor)
   assertFalse(window.isStatusBarContrastEnforced)
  }
  capture("status335-light-gradient.png")
 }
 private fun glass(theme:String,name:String){
  var settings=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme(theme,false,AppAppearance(accent="PINK")){
   val haze=remember{HazeState()}
   Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)){
    Column(Modifier.fillMaxSize().hazeSource(haze).padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){repeat(10){i->
     AppSurface(Modifier.fillMaxWidth().weight(1f),shape=androidx.compose.foundation.shape.RoundedCornerShape(24.dp),color=if(i%2==0)MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh){Row(Modifier.padding(16.dp)){Text("Pressão do turbo",Modifier.weight(1f));PanelValue("1,2",28)}}
    }}
    CompositionLocalProvider(LocalDockBackdrop provides haze){ExpressiveDock(0,{},Modifier.align(Alignment.BottomCenter).padding(12.dp),AppAppearance(dockOpacity=.42f),{settings++})}
   }
  }}}
  rule.onNode(hasTestTag("dock_settings") and hasAnyAncestor(hasTestTag("expressive_dock"))).assertExists().performClick()
  rule.runOnIdle{assertEquals(1,settings)}
  rule.onNodeWithTag("dock_settings").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
  capture(name)
 }
 @Test fun glassLightKeepsSettingsInTheDock(){glass("Claro","dock335-light.png")}
 @Test fun glassDarkKeepsSettingsInTheDock(){glass("Escuro","dock335-dark.png")}
 @Test fun fullPanelHasNoBlackHeaderWithLightGradient(){
  val model=DashboardModel(rule.activity.application)
  model.markInitialConnectionShown()
  val profile=PsaCatalog(rule.activity).profiles.first{it.name=="MED17_4_2"}
  val params=profile.usable.filter{it.label!="Errors"}.take(24)
  val state=DashboardState(activeProfile=profile,selectionSaved=true,connected=true,demo=true,theme="Claro",appearance=AppAppearance(accent="PINK",headerGradient=true),pinned=params.map{it.label})
  rule.runOnUiThread{rule.activity.setSystemBarsVisible(true);rule.activity.setContent{FrenchDiagTheme(state.theme,false,state.appearance){FrenchDiagApp(model,state)}}}
  rule.onNodeWithTag("reveal_dock").performClick()
  rule.onNodeWithTag("expressive_dock").assertExists()
  capture("panel335-light-gradient.png")
  rule.onNodeWithTag("dock_settings").performClick();rule.onNodeWithTag("settings_header").assertExists();capture("settings335-light.png")
  rule.runOnIdle{model.stop()}
 }
 @Test fun telemetryDigitsUseTabularFeatureAndExtraBoldWithoutInterpolation(){
  var value by mutableStateOf("1111")
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Claro",false){AppSurface{PanelValue(value,32,Modifier.width(160.dp))}}}}
  val first=mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
  rule.onNodeWithText("1111").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult){it(first)}
  assertEquals("tnum",first.single().layoutInput.style.fontFeatureSettings)
  assertEquals(androidx.compose.ui.text.font.FontWeight.ExtraBold,first.single().layoutInput.style.fontWeight)
  rule.runOnIdle{value="8888"}
  rule.onNodeWithText("8888").assertExists()
  val second=mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
  rule.onNodeWithText("8888").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult){it(second)}
  assertEquals(first.single().size.width,second.single().size.width)
 }

}
