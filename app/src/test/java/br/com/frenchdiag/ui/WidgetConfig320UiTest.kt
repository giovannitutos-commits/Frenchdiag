package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import br.com.frenchdiag.widget.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetConfig320UiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val bitmap=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(bitmap));val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()}}
 @Test fun themedWidgetConfigurationCanChooseAndSaveLiveProfileParameters(){
  var keys by mutableStateOf(listOf("Revs"));var saved=false
  val options=listOf(WidgetOption320("Revs","Rotação"),WidgetOption320("FuelPress","Pressão de combustível"))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){WidgetConfigurationScreen320(options,keys,false,false,null,true,"MED17_4_2",{},{slot,key->keys=(0..2).map{if(it==slot)key else keys.getOrNull(it).orEmpty()}},{saved=true})}}}
  rule.onNodeWithTag("widget_parameter_0").performClick()
  rule.onNodeWithTag("widget_choice_0_FuelPress").performClick()
  rule.onNodeWithText("Pressão de combustível").assertExists()
  rule.onNodeWithTag("save_widget_configuration").assertIsDisplayed().performClick();assertTrue(saved)
  capture("320-widget-config-dark.png")
 }
 @Test @Config(qualifiers="pt-rBR-w852dp-h393dp-land-mdpi") fun configurationKeepsSaveAccessibleInLandscape(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Claro",false){WidgetConfigurationScreen320(listOf(WidgetOption320("Revs","Rotação")),listOf("Revs"),false,false,null,true,"MED17_4_2",{},{_,_->},{})}}}
  rule.onNodeWithTag("save_widget_configuration").assertIsDisplayed()
  capture("320-widget-config-landscape.png")
 }
 @Test fun performanceControlFollowsCategoriesAndItsSwitchFitsInsideTheCard(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){SettingsSheet(DashboardState(),{},{},{},{},{},{},{_,_,_,_,_->})}}}
  rule.onNodeWithTag("visual_performance_card").performScrollTo().assertIsDisplayed()
  val card=rule.onNodeWithTag("visual_performance_card").fetchSemanticsNode().boundsInRoot
  val toggle=rule.onNodeWithTag("reduced_visuals").fetchSemanticsNode().boundsInRoot
  assertTrue(toggle.right<=card.right);assertTrue(toggle.left>=card.left)
  rule.onNodeWithTag("reduced_visuals").performClick().assertIsOn()
  capture("320-performance-bottom.png")
 }
}
