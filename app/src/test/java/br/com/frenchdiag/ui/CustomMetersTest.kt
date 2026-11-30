package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import java.io.File
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w873dp-h393dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CustomMetersTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 @Test fun landscapeCenterIsLargerAndStylesRenderOnBlackInLightMode(){
  for(style in listOf("arc","needle","segments","digital","semicircle","bar","numbered","sport")){
   rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Claro",false){FullShiftScreen(DashboardState(connected=true,values=mapOf("0C" to 2450.0),rpmAt=android.os.SystemClock.elapsedRealtime(),meters=MeterSettings(List(3){MeterSlot("0C",style=style)})),{},{})}}}
   val middle=rule.onNodeWithTag("gauge_1").fetchSemanticsNode().boundsInRoot
   val side=rule.onNodeWithTag("gauge_0").fetchSemanticsNode().boundsInRoot
   assertTrue(middle.width>side.width*1.4f)
   rule.runOnIdle{
    val view=rule.activity.window.decorView
    val image=android.graphics.Bitmap.createBitmap(view.width,view.height,android.graphics.Bitmap.Config.ARGB_8888)
    view.draw(android.graphics.Canvas(image));assertEquals(android.graphics.Color.BLACK,image.getPixel(view.width/2,view.height-1))
    val f=File(System.getProperty("screenshotDir"),"style-$style.png");f.parentFile.mkdirs();f.outputStream().use{image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)}
   }
  }
 }
 @Test fun parameterRequiresDoubleTap(){
  var calls=0
  var doubleTapBarChanges=0
  rule.runOnUiThread{rule.activity.setSystemBarsVisible(false);rule.activity.setContent{FrenchDiagTheme("Escuro",false){androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.toggleBarsOnlyOnBlankSpace()){DensePanel(DashboardState(selectionSaved=true,pinned=listOf("0C")),onCustomize={calls++},onReorder={_,_->})}}}}
  rule.onNodeWithTag("panel_0C_progress",useUnmergedTree=true).performTouchInput{click()}
  rule.mainClock.advanceTimeBy(400)
  rule.runOnIdle{assertEquals(0,calls);assertTrue(rule.activity.systemBarsVisible)}
  rule.onNodeWithTag("panel_0C_progress",useUnmergedTree=true).performTouchInput{advanceEventTime(500);click()}
  rule.mainClock.advanceTimeBy(400)
  rule.runOnIdle{assertFalse(rule.activity.systemBarsVisible)}
  rule.onNodeWithTag("panel_0C_progress",useUnmergedTree=true).performTouchInput{advanceEventTime(500);longClick()}
  rule.runOnIdle{assertEquals(0,calls);assertFalse(rule.activity.systemBarsVisible)}
  rule.runOnIdle{rule.activity.systemBarsVisibility.addListener{doubleTapBarChanges++}}
  rule.onNodeWithTag("panel_0C_progress",useUnmergedTree=true).performTouchInput{advanceEventTime(500);doubleClick()}
  rule.mainClock.advanceTimeBy(400)
  rule.runOnIdle{assertEquals(1,calls);assertFalse(rule.activity.systemBarsVisible);assertEquals(0,doubleTapBarChanges)}
 }
 @Test fun longDragStillReordersParameters(){
  var reorders=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){DensePanel(DashboardState(selectionSaved=true,pinned=listOf("0C","05"),panel=PanelConfig(styles=mapOf("0C" to "bar","05" to "bar"))),onCustomize={},onReorder={_,_->reorders++})}}}
  val source=rule.onNodeWithTag("panel_0C_progress",useUnmergedTree=true).fetchSemanticsNode().boundsInRoot
  val target=rule.onNodeWithTag("panel_05_progress",useUnmergedTree=true).fetchSemanticsNode().boundsInRoot
  rule.onNodeWithTag("panel_0C_progress",useUnmergedTree=true).performTouchInput{down(center)}
  rule.mainClock.advanceTimeBy(650)
  rule.onNodeWithTag("panel_0C_progress",useUnmergedTree=true).performTouchInput{moveTo(target.center-source.topLeft);up()}
  rule.runOnIdle{assertEquals(1,reorders)}
 }
 @Test fun dockHandleHidesInFullscreenAndReturnsWithSystemBars(){
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  rule.runOnUiThread{rule.activity.setSystemBarsVisible(false);rule.activity.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,DashboardState(connected=true))}}}
  rule.onNodeWithTag("reveal_dock").assertDoesNotExist()
  rule.runOnIdle{rule.activity.setSystemBarsVisible(true)}
  rule.onNodeWithTag("reveal_dock").assertExists()
 }
 @Test @Config(qualifiers="pt-rBR-w393dp-h852dp-port-mdpi") fun eachMeterEditorHasLivePreview(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){MeterSettingsEditor(DashboardState(),{}, {})}}}
  rule.onNodeWithTag("edit_meter_1").performScrollTo().performClick()
  rule.onNodeWithTag("meter_live_preview").assertIsDisplayed()
  val previewBounds=rule.onNodeWithTag("meter_live_preview").fetchSemanticsNode().boundsInRoot
  rule.onNodeWithTag("meter_tab_1").performClick()
  rule.onNodeWithTag("meter_value_size").performScrollTo().performTouchInput{click(center)}
  rule.onNodeWithTag("meter_live_preview").assertIsDisplayed()
  assertEquals(previewBounds,rule.onNodeWithTag("meter_live_preview").fetchSemanticsNode().boundsInRoot)
  rule.onNodeWithTag("meter_tab_0").performScrollTo().performClick()
  rule.onNodeWithTag("meter_style_arc").performScrollTo()
  rule.onNodeWithText("Ponteiro").performScrollTo().performClick()
  rule.onNodeWithTag("gauge_1").assertExists()
 }
 @Test fun catalogContainsAllTenActuatorsFromReference(){
  val actions=PsaCatalog(rule.activity).actions["MED17_4_2"]!!.map{it.name.lowercase()}
  listOf("engine fan low speed","engine fan high speed or fan unit with variable speed","injector 1","injector 2","injector 3","injector 4","controlled thermostat","turbo blowoff","turbo press. regulator valve","motorised butterfly").forEach{assertTrue(it,actions.contains(it))}
 }
 @Test fun vacuumSwitchPersistsTheRelativeScaleOnlyForChosenTurboSlot(){
  val profile=PsaCatalog(rule.activity).profiles.first{it.name=="MED17_4_2"}
  val source=DashboardState(activeProfile=profile,selectedProfile=profile.name,pressureUnit="bar")
  var saved:MeterSettings?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){MeterSettingsEditor(source,{}, {saved=it})}}}
  rule.onNodeWithTag("edit_meter_2").performScrollTo().performClick()
  rule.onNodeWithTag("meter_tab_2").performClick()
  rule.onNodeWithTag("meter_show_vacuum").performScrollTo().performClick()
  rule.onNodeWithTag("meter_min").assertTextContains("-1000")
  rule.onNodeWithTag("meter_vacuum_reference").performScrollTo().assertIsDisplayed()
  rule.onNodeWithTag("save_meter_slot").performClick();rule.onNodeWithTag("save_meters").performClick()
  rule.runOnIdle{val value=requireNotNull(saved);assertTrue(value.slots[2].showVacuum);assertEquals(-1000.0,value.slots[2].min!!,.00001);assertFalse(value.slots[0].showVacuum);assertEquals(source.meters.slots[0],value.slots[0])}
 }

}
