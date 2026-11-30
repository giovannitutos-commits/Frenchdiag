@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[35],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Chrome323Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private val model get()=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
 private fun setup(state:State<DashboardState>){model.markInitialConnectionShown();model.setAutoConnect(false);rule.runOnUiThread{rule.activity.setSystemBarsVisible(true);rule.activity.setContent{FrenchDiagTheme(state.value.theme,false,appearance=state.value.appearance){FrenchDiagApp(model,state.value)}}}}
 private fun bitmap():android.graphics.Bitmap{rule.waitForIdle();var result:android.graphics.Bitmap?=null;rule.runOnIdle{
  val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0}
  val node=android.graphics.RenderNode("chrome323").apply{setPosition(0,0,v.width,v.height)};val canvas=node.beginRecording();v.draw(canvas);node.endRecording()
  val rendered=org.robolectric.util.ReflectionHelpers.callStaticMethod<android.graphics.Bitmap>(android.graphics.HardwareRenderer::class.java,"createHardwareBitmap",org.robolectric.util.ReflectionHelpers.ClassParameter.from(android.graphics.RenderNode::class.java,node),org.robolectric.util.ReflectionHelpers.ClassParameter.from(Int::class.javaPrimitiveType!!,v.width),org.robolectric.util.ReflectionHelpers.ClassParameter.from(Int::class.javaPrimitiveType!!,v.height))
  result=rendered.copy(android.graphics.Bitmap.Config.ARGB_8888,false);rendered.recycle()
 };return result!!}
 @Test fun gradientSwitchChangesActualHeaderPixelsNotOnlyItsPreview(){
  val s=mutableStateOf(DashboardState(selectionSaved=true,pinned=listOf("05"),appearance=AppAppearance(headerGradient=true)))
  setup(s)
  for(theme in listOf("Escuro","Claro")){
   rule.runOnIdle{s.value=s.value.copy(theme=theme,appearance=s.value.appearance.copy(headerGradient=true))}
   val bounds=rule.onNodeWithTag("header_gradient_enabled").fetchSemanticsNode().boundsInRoot
   val b=bitmap();val x=(bounds.right-2).toInt();val top=b.getPixel(x,(bounds.top+2).toInt());val bottom=b.getPixel(x,(bounds.bottom-2).toInt())
   assertNotEquals("Header must fade rather than paint a solid rectangle",top,bottom)
   assertTrue(android.graphics.Color.red(top)<android.graphics.Color.red(bottom))
   java.io.File(System.getProperty("screenshotDir"),"323-gradient-$theme.png").apply{parentFile?.mkdirs()}.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()
   rule.runOnIdle{s.value=s.value.copy(appearance=s.value.appearance.copy(headerGradient=false))}
   rule.onNodeWithTag("header_gradient_disabled").assertExists();rule.onNodeWithTag("header_gradient_enabled").assertDoesNotExist()
   val flat=bitmap();assertEquals(flat.getPixel(x,(bounds.top+2).toInt()),flat.getPixel(x,(bounds.bottom-2).toInt()));flat.recycle()
  }
 }
 @Test fun editIsSpecificToPanelAndOtherTabsNeverRedirectToIt(){
  setup(mutableStateOf(DashboardState()))
  rule.onNodeWithTag("header_edit").assertExists();rule.onNodeWithTag("reveal_dock").performClick()
  for((tab,title) in listOf(2 to "Diagnóstico",3 to "Oficina",4 to "Registros")){
   rule.onNodeWithTag("dock_tab_$tab").performClick();rule.onNodeWithTag("header_screen_title").assertTextEquals(title)
   rule.onNodeWithTag("header_edit").assertDoesNotExist()
   if(tab==4)rule.onNodeWithTag("header_record").assertExists()else rule.onNodeWithTag("header_record").assertDoesNotExist()
  }
  rule.onNodeWithTag("dock_tab_0").performClick();rule.onNodeWithTag("header_edit").performClick()
  rule.onNodeWithTag("header_screen_title").assertTextEquals("Painel");rule.onNodeWithText("Concluir").assertExists()
 }
 @Test fun originalUsesColorSampledFromSportBarsWhileLightTextStaysReadable(){
  var color=Color.Unspecified;var ink=Color.Unspecified
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){color=MaterialTheme.colorScheme.primary;ink=MaterialTheme.colorScheme.onPrimary}}}
  rule.waitForIdle();assertEquals(Color(0xFFC0DC0B),color);assertTrue(androidx.core.graphics.ColorUtils.calculateContrast(ink.toArgb(),color.toArgb())>=4.5)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Claro",false){color=MaterialTheme.colorScheme.primary;ink=MaterialTheme.colorScheme.primaryContainer}}}
  rule.waitForIdle();assertEquals(PeugeotSport323,ink);assertTrue(androidx.core.graphics.ColorUtils.calculateContrast(color.toArgb(),android.graphics.Color.WHITE)>=4.5)
 }
 @Test fun changingDockStyleKeepsChosenGradientAndSettingsHasReadableLabel(){
  var a by mutableStateOf(AppAppearance(headerGradient=true));var opened=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){DockStylePicker(a,{a=it})}}}
  rule.onNodeWithTag("dock_style_CLASSIC").performClick();assertTrue(a.headerGradient)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){ExpressiveDock(0,{},appearance=AppAppearance(dockLabels=true),onSettings={opened++})}}}
  rule.onNodeWithTag("dock_settings").performClick();assertEquals(1,opened);rule.onNodeWithText("Config.").assertExists()
  val image=bitmap();java.io.File(System.getProperty("screenshotDir"),"323-dock.png").apply{parentFile?.mkdirs()}.outputStream().use{image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};image.recycle()
 }
}
