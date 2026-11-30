package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppearanceCrashTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 @Test fun transparencyChoiceIsLiveAndOnlyCommitsOnApply(){
  var saved:AppAppearance?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){PersonalizationSheet(DashboardState(),{},{_,_,a->saved=a})}}}
  rule.onNodeWithContentDescription("Dock com transparência").performScrollTo().performClick()
  rule.onNodeWithTag("expressive_solid_surface").performScrollTo().assertExists()
  rule.onNodeWithTag("dock_opacity").assertDoesNotExist()
  rule.runOnIdle{org.junit.Assert.assertNull(saved)}
  capture("appearance333-solid.png")
  rule.onNodeWithText("Aplicar personalização").performScrollTo().performClick()
  rule.runOnIdle{org.junit.Assert.assertFalse(saved!!.dockTranslucent)}
 }
 @Test fun lightThemeUpdatesThePreviewBeforeSaving(){
  var saved=false
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){PersonalizationSheet(DashboardState(),{},{_,_,_->saved=true})}}}
  rule.onNodeWithText("Claro").performScrollTo().performClick()
  rule.onNodeWithTag("personalization_preview").performScrollTo().assertExists()
  rule.runOnIdle{org.junit.Assert.assertFalse(saved)}
  capture("appearance333-light.png")
 }
 @Test fun appearanceHasNoIconOrCircularControlsAndShowsBackdropPreview(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){PersonalizationSheet(DashboardState(),{},{_,_,_->})}}}
  rule.onNodeWithText("Ícone do aplicativo").assertDoesNotExist()
  rule.onNodeWithText("Escolher cor do ícone").assertDoesNotExist()
  rule.onNodeWithText("Botões circulares").assertDoesNotExist()
  rule.onNodeWithTag("dock_opacity").performScrollTo().assertExists()
  rule.onNodeWithTag("expressive_translucent_surface").performScrollTo().assertExists()
  rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=java.io.File(System.getProperty("screenshotDir"),"appearance333.png");f.parentFile.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}
  rule.onNodeWithText("Aplicar personalização").performScrollTo().assertExists()
 }
}
