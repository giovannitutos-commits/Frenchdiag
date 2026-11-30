package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MeterCustom348UiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private val reading=InstrumentReading("Revs","Rotação",3000.0,"3000","rpm",0.0,6000.0,3000.0,null)
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 @Test fun valueAndUnitMoveIndependentlyInAllGaugeFamilies(){
  var slot by mutableStateOf(MeterSlot("Revs",style="torque_rs",showIcon=false,showExtrema=false))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Box(Modifier.fillMaxSize().background(Color.Black)){MeterDial(reading,0,Color.White,Color.Red,360.dp,slot.style,slot)}}}}
  listOf("torque_rs","arc","lcd","race_led","bar","custom").forEach{style->
   rule.runOnIdle{slot=slot.copy(style=style,valuePosition=null,unitPosition=null)}
   val first=rule.onNodeWithTag("meter_value_position_0").fetchSemanticsNode().boundsInRoot;val unit=rule.onNodeWithTag("meter_unit_position_0").fetchSemanticsNode().boundsInRoot
   rule.runOnIdle{slot=slot.copy(valuePosition=MeterExtremaPosition(.2f,.2f))}
   assertTrue(rule.onNodeWithTag("meter_value_position_0").fetchSemanticsNode().boundsInRoot.top<first.top);assertEquals(unit,rule.onNodeWithTag("meter_unit_position_0").fetchSemanticsNode().boundsInRoot)
   val moved=rule.onNodeWithTag("meter_value_position_0").fetchSemanticsNode().boundsInRoot
   rule.runOnIdle{slot=slot.copy(unitPosition=MeterExtremaPosition(.7f,.9f))};assertEquals(moved,rule.onNodeWithTag("meter_value_position_0").fetchSemanticsNode().boundsInRoot)
  }
 }
 @Test fun editorSavesSeparatePositions(){
  var saved:MeterSlot?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){MeterSlotEditor(DashboardState(),MeterSlot("Revs",style="torque_rs"),0,{},{saved=it})}}}
  rule.onNodeWithTag("meter_indicator_needle").assertIsDisplayed()
  rule.onNodeWithTag("meter_tab_9").performScrollTo().performClick()
  rule.onNodeWithTag("meter_value_y").performScrollTo().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress){it(.4f)}
  rule.onNodeWithTag("meter_unit_y").performScrollTo().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress){it(.72f)}
  capture("meter348-text-controls.png");rule.onNodeWithTag("save_meter_slot").performClick()
  rule.runOnIdle{assertEquals(.4f,saved!!.valuePosition!!.y,.001f);assertEquals(.72f,saved!!.unitPosition!!.y,.001f)}
 }
 private fun png(needle:Boolean):String {
  val b=android.graphics.Bitmap.createBitmap(if(needle)80 else 400,if(needle)240 else 400,android.graphics.Bitmap.Config.ARGB_8888);val c=android.graphics.Canvas(b);val p=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
  if(needle){p.color=android.graphics.Color.RED;c.drawRect(32f,10f,48f,230f,p)}else{p.color=android.graphics.Color.rgb(12,30,48);c.drawCircle(200f,200f,196f,p);p.style=android.graphics.Paint.Style.STROKE;p.strokeWidth=10f;p.color=android.graphics.Color.LTGRAY;c.drawCircle(200f,200f,190f,p)}
  val out=java.io.ByteArrayOutputStream();b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);b.recycle();return android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP)
 }
 @Test fun customLayersRenderAndPivotControlsAreAvailable(){
  val custom=MeterCustom(background=MeterArtwork(png(false)),needle=MeterArtwork(png(true),scale=.45f),pivotY=.95f)
  val slot=MeterSlot("Revs",style="custom",indicator="needle",custom=custom,showIcon=false,showExtrema=false,valuePosition=MeterExtremaPosition(.5f,.65f),unitPosition=MeterExtremaPosition(.5f,.8f))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Box(Modifier.fillMaxSize().background(Color.Black)){MeterDial(reading,0,Color.White,Color.Green,360.dp,"custom",slot)}}}}
  rule.onNodeWithTag("gauge_value_0").assertExists();capture("meter348-custom-built.png")
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){MeterSlotEditor(DashboardState(),slot,0,{},{})}}}
  rule.onNodeWithTag("meter_tab_7").performScrollTo().performClick();rule.onNodeWithTag("custom_part_1").performScrollTo().performClick();rule.onNodeWithTag("custom_pivot_y").performScrollTo().assertExists();capture("meter348-custom-controls.png")
 }
 @Test fun importedPngKeepsTransparencyAndSurvivesDeletingTheOriginal(){
  val b=android.graphics.Bitmap.createBitmap(2048,1024,android.graphics.Bitmap.Config.ARGB_8888);val canvas=android.graphics.Canvas(b);val p=android.graphics.Paint().apply{color=android.graphics.Color.RED};canvas.drawRect(512f,128f,1536f,896f,p)
  val file=java.io.File.createTempFile("custom-gauge-",".png",rule.activity.cacheDir);file.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()
  val encoded=readMeterImage(rule.activity,android.net.Uri.fromFile(file));file.delete();val bytes=android.util.Base64.decode(encoded,0);val image=android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size)
  assertTrue(image.width<=1024 && image.height<=1024);assertEquals(0,android.graphics.Color.alpha(image.getPixel(0,0)));assertEquals(255,android.graphics.Color.alpha(image.getPixel(image.width/2,image.height/2)));image.recycle()
  val all=MeterSettings(listOf(MeterSlot("Revs",style="custom",custom=MeterCustom(background=MeterArtwork(encoded)))));assertEquals(encoded,MeterCodec.decodeStrict(MeterCodec.encode(all)).slots.single().custom.background.data)
 }
}
