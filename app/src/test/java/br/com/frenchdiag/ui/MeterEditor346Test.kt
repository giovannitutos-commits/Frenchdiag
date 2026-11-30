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
class MeterEditor346Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 @Test fun indicatorIsVisibleImmediatelyAndCustomPointsCanBeEdited(){
  var saved:MeterSlot?=null
  val initial=MeterSlot("Coolant",style="torque_rs",min=0.0,max=100.0,colors=listOf(MeterColor(0.0,"#00FF00")),pointCount=3)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){MeterSlotEditor(DashboardState(),initial,0,{},{saved=it})}}}
  rule.onNodeWithTag("meter_indicator_fill").assertIsDisplayed().performClick()
  capture("meter346-editor.png")
  rule.onNodeWithTag("meter_tab_2").performScrollTo().performClick()
  rule.onNodeWithTag("meter_toggle_Definir o valor de cada ponto").performScrollTo().performClick()
  rule.onNodeWithTag("meter_scale_point_1").performScrollTo().performTextReplacement("35")
  rule.onNodeWithTag("save_meter_slot").performClick()
  rule.runOnIdle{assertNotNull(saved);assertEquals("fill",saved!!.indicator);assertEquals(listOf(0.0,35.0,100.0),saved!!.scalePoints)}
 }
 @Test fun referenceThemeHasLiveBarAndNeedleAndCanHideElements(){
  val r=InstrumentReading("Coolant","Arrefecimento",65.0,"65","°C",0.0,100.0,65.0,null)
  var slot by mutableStateOf(MeterSlot("Coolant",style="torque_rs",indicator="fill",min=0.0,max=100.0,pointCount=6,showIcon=false,showExtrema=false))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Box(Modifier.fillMaxSize().background(Color.Black)){MeterDial(r,0,Color.White,Color(0xFFFA3434),360.dp,"torque_rs",slot)}}}}
  rule.onNodeWithTag("gauge_value_0").assertExists();capture("meter346-rs-bar.png")
  rule.runOnIdle{slot=slot.copy(indicator="needle",showValue=false,showNumbers=false,showTicks=false,showFace=false,showRim=false)}
  rule.onNodeWithTag("gauge_value_0").assertDoesNotExist();capture("meter346-elements-hidden.png")
 }
}
