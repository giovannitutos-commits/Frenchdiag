package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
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
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[35],qualifiers="pt-rBR-w873dp-h393dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Board324UiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun bitmap():android.graphics.Bitmap{rule.waitForIdle();var out:android.graphics.Bitmap?=null;rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val n=android.graphics.RenderNode("324").apply{setPosition(0,0,v.width,v.height)};val c=n.beginRecording();v.draw(c);n.endRecording();val b=org.robolectric.util.ReflectionHelpers.callStaticMethod<android.graphics.Bitmap>(android.graphics.HardwareRenderer::class.java,"createHardwareBitmap",org.robolectric.util.ReflectionHelpers.ClassParameter.from(android.graphics.RenderNode::class.java,n),org.robolectric.util.ReflectionHelpers.ClassParameter.from(Int::class.javaPrimitiveType!!,v.width),org.robolectric.util.ReflectionHelpers.ClassParameter.from(Int::class.javaPrimitiveType!!,v.height));out=b.copy(android.graphics.Bitmap.Config.ARGB_8888,false);b.recycle()};return out!!}
 private fun capture(name:String){val b=bitmap();java.io.File(System.getProperty("screenshotDir"),name).apply{parentFile?.mkdirs()}.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}
 @Test @Config(qualifiers="pt-rBR-w393dp-h852dp-port-mdpi") fun parameterOrientationSwitchKeepsDraftAndIndividualEditorOpen(){
  var saved:PanelConfig?=null
  val state=DashboardState(selectionSaved=true,pinned=listOf("05"),panel=PanelConfig(columns=6,landscape=PanelConfig(columns=4)))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){PanelEditor(state,{},initialVisualKey="05"){_,_,config->saved=config}}}}
  rule.onNodeWithTag("edit_orientation_true").assertIsEnabled()
  rule.onNodeWithTag("parameter_style_text").performScrollTo().performClick()
  rule.onNodeWithTag("edit_orientation_true").performClick().assertIsSelected()
  rule.onNodeWithTag("parameter_style_text").performScrollTo().assertIsSelected()
  rule.onNodeWithTag("edit_orientation_false").performClick().assertIsSelected()
  rule.onNodeWithTag("parameter_style_text").performScrollTo().assertIsSelected()
  rule.onNodeWithText("Salvar").performClick()
  assertEquals("text",requireNotNull(saved).styles["05"])
  assertEquals(6,requireNotNull(saved).columns)
  assertEquals(4,requireNotNull(saved).landscape!!.columns)
 }
 @Test @Config(qualifiers="pt-rBR-w393dp-h852dp-port-mdpi") fun panelPhotoFillsEmptyScreenWithGlassOnAndOff(){
  val photo=android.graphics.Bitmap.createBitmap(20,20,android.graphics.Bitmap.Config.ARGB_8888).apply{eraseColor(android.graphics.Color.rgb(5,200,10))}
  val bytes=java.io.ByteArrayOutputStream();photo.compress(android.graphics.Bitmap.CompressFormat.PNG,100,bytes);photo.recycle()
  val data=android.util.Base64.encodeToString(bytes.toByteArray(),android.util.Base64.NO_WRAP)
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  model.markInitialConnectionShown();model.setAutoConnect(false)
  val enabled=mutableStateOf(false)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,DashboardState(selectionSaved=true,pinned=listOf("05"),experience=ExperienceConfig(panelBackground=data,panelBackgroundDim=0f,panelGlass=enabled.value)))}}}
  fun check(){val image=bitmap();val pixel=image.getPixel(image.width/10,image.height*4/5);image.recycle();assertTrue("Empty screen must show photo: $pixel",android.graphics.Color.green(pixel)>150 && android.graphics.Color.red(pixel)<50)}
  check();rule.runOnIdle{enabled.value=true};check();capture("325-full-panel-background.png")
 }
 @Test @Config(qualifiers="pt-rBR-w393dp-h852dp-port-mdpi") fun tileOpacityShowsPhotoWithVitroOff(){
  val photo=android.graphics.Bitmap.createBitmap(20,20,android.graphics.Bitmap.Config.ARGB_8888).apply{eraseColor(android.graphics.Color.GREEN)}
  val bytes=java.io.ByteArrayOutputStream();photo.compress(android.graphics.Bitmap.CompressFormat.PNG,100,bytes);photo.recycle()
  val data=android.util.Base64.encodeToString(bytes.toByteArray(),android.util.Base64.NO_WRAP)
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  model.markInitialConnectionShown();model.setAutoConnect(false)
  var opacity by mutableFloatStateOf(1f)
  rule.runOnUiThread{
   rule.activity.setSystemBarsVisible(true)
   rule.activity.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,DashboardState(
    selectionSaved=true,pinned=listOf("05"),formats=mapOf("05" to "card"),
    experience=ExperienceConfig(panelBackground=data,panelBackgroundDim=0f,panelGlass=false,panelOpacity=opacity)
   ))}}
  }
  fun green():Int{
   val bounds=rule.onNodeWithTag("panel_05_card").fetchSemanticsNode().boundsInRoot
   val image=bitmap()
   val value=android.graphics.Color.green(image.getPixel(bounds.center.x.toInt(),(bounds.bottom-5).toInt()))
   image.recycle()
   return value
  }
  assertTrue(green()<90)
  rule.runOnIdle{opacity=.15f}
  assertTrue(green()>150)
 }
 @Test @Config(qualifiers="pt-rBR-w393dp-h852dp-port-mdpi") fun dockCircleUsesSelectedAccent(){
  var accent by mutableStateOf("ORIGINAL")
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false,AppAppearance(accent=accent)){
   DockRevealButton {}
  }}}
  fun circle():Int{
   val bounds=rule.onNodeWithTag("reveal_dock").fetchSemanticsNode().boundsInRoot
   val image=bitmap()
   val value=image.getPixel((bounds.center.x+14).toInt(),bounds.center.y.toInt())
   image.recycle()
   return value
  }
  assertEquals(android.graphics.Color.rgb(192,220,11),circle())
  rule.runOnIdle{accent="BLUE"}
  val blue=circle()
  assertTrue(android.graphics.Color.blue(blue)>android.graphics.Color.green(blue))
 }
 @Test fun landscapeEditorKeepsExactCanvasAndSavedPositionWhenMenusHide(){
  val original=MeterSettings(listOf(MeterSlot("0C",style="minimal",portraitPlacement=MeterPlacement(.1f,.5f,.4f,.3f),landscapePlacement=MeterPlacement(.2f,.5f,.35f,.65f))))
  var saved:MeterSettings?=null
  rule.runOnUiThread{rule.activity.setContent{var current by remember{mutableStateOf(original)};FrenchDiagTheme("Escuro",false){FullShiftScreen(DashboardState(meters=current,fullShift=FullShiftSettings(sound=false,vibration=false)),{},{},{saved=it;current=it})}}}
  val before=rule.onNodeWithTag("instruments_landscape").getUnclippedBoundsInRoot()
  rule.onNodeWithTag("shift_screen").performClick();rule.onNodeWithTag("edit_free_layout").performClick()
  assertEquals(before,rule.onNodeWithTag("instruments_landscape").getUnclippedBoundsInRoot())
  rule.onNodeWithTag("hide_meter_tools").performClick();assertEquals(before,rule.onNodeWithTag("instruments_landscape").getUnclippedBoundsInRoot())
  rule.onNodeWithTag("free_meter_0").performTouchInput{swipe(center,center+Offset(70f,20f),400)}
  rule.onNodeWithTag("resize_meter_0",useUnmergedTree=true).performTouchInput{swipe(center,center+Offset(25f,12f),400)}
  val edited=rule.onNodeWithTag("free_meter_0").getUnclippedBoundsInRoot();capture("324-landscape-edit.png")
  rule.onNodeWithTag("show_meter_tools").performClick();rule.onNodeWithTag("save_free_layout").performClick()
  assertEquals(edited,rule.onNodeWithTag("free_meter_0").getUnclippedBoundsInRoot());assertEquals(before,rule.onNodeWithTag("instruments_landscape").getUnclippedBoundsInRoot())
  rule.runOnIdle{assertEquals(original.slots,requireNotNull(saved).slots);assertNotEquals(original.slots,requireNotNull(saved).landscapeSlots)}
 }
 @Test @Config(qualifiers="pt-rBR-w393dp-h852dp-port-mdpi") fun settingsSelectDifferentBoardsAndCancelPreservesInput(){
  val source=MeterSettings(listOf(MeterSlot("0C")),listOf(MeterSlot("05")))
  var saves=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){MeterSettingsEditor(DashboardState(meters=source),{},{saves++})}}}
  rule.onNodeWithText("Ajustando: Retrato").assertExists();rule.onNodeWithTag("meter_orientation_landscape").performClick()
  rule.onNodeWithText("Ajustando: Paisagem").assertExists();rule.onNodeWithText("Arrefecimento").assertExists()
  rule.onNodeWithTag("meter_orientation_portrait").performClick();assertEquals(0,saves)
 }
 @Test @Config(qualifiers="pt-rBR-w393dp-h852dp-port-mdpi") fun mainPhotoVitroAndPersonalizationToggleRenderAndKeepClusterImage(){
  val image=android.graphics.Bitmap.createBitmap(20,20,android.graphics.Bitmap.Config.ARGB_8888);image.eraseColor(android.graphics.Color.rgb(20,65,130));val bytes=java.io.ByteArrayOutputStream();image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,bytes);image.recycle()
  val data=android.util.Base64.encodeToString(bytes.toByteArray(),android.util.Base64.NO_WRAP)
  val config=ExperienceConfig(panelBackground=data,panelGlass=true,panelOpacity=.35f,meterBackground="unchanged")
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  model.markInitialConnectionShown();model.setAutoConnect(false)
  rule.runOnUiThread{rule.activity.setSystemBarsVisible(true);rule.activity.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,DashboardState(selectionSaved=true,pinned=listOf("05"),formats=mapOf("05" to "card"),experience=config))}}}
  rule.onNodeWithTag("main_panel_background").assertExists();rule.onNodeWithTag("panel_05_card").assertExists();capture("324-panel-vitro.png")
  var result:ExperienceConfig?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){PanelAppearanceDialog324(config,{}, {result=it})}}}
  rule.onNodeWithTag("panel_glass_switch").performScrollTo().performClick();rule.onNodeWithTag("apply_board_background").performClick()
  assertFalse(requireNotNull(result).panelGlass);assertEquals("unchanged",requireNotNull(result).meterBackground);assertEquals(data,requireNotNull(result).panelBackground)
 }
}
