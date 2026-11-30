package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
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
class MeterIcons338UiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 @Test fun iconOverlaySupportsEveryMeterStyleAndMovesWithinTheDial(){
  var slot by mutableStateOf(MeterSlot("Coolant"))
  val reading=InstrumentReading("Coolant","Arrefecimento",92.0,"92","°C",0.0,140.0,92.0,null)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Box(Modifier.fillMaxSize().background(Color.Black),contentAlignment=Alignment.Center){MeterDial(reading,0,Color.White,Color(0xFF8DBEDB),240.dp,slot.style,slot)}}}}
  for((style,_)in METER_STYLES){
   rule.runOnIdle{slot=slot.copy(style=style)}
   rule.onNodeWithTag("meter_icon_0").assertExists()
  }
  rule.runOnIdle{slot=slot.copy(style="arc")}
  val before=rule.onNodeWithTag("meter_icon_0").fetchSemanticsNode().boundsInRoot
  rule.runOnIdle{slot=slot.copy(iconX=.85f,iconY=.8f)}
  val after=rule.onNodeWithTag("meter_icon_0").fetchSemanticsNode().boundsInRoot
  val dial=rule.onNodeWithTag("gauge_0").fetchSemanticsNode().boundsInRoot
  assertTrue(after.left>before.left && after.top>before.top)
  assertTrue(after.right<=dial.right && after.bottom<=dial.bottom)
  rule.runOnIdle{slot=slot.copy(iconX=.5f,iconY=.18f)}
  capture("gauge338-coolant.png")
  rule.runOnIdle{slot=slot.copy(showIcon=false)}
  rule.onNodeWithTag("meter_icon_0").assertDoesNotExist()
 }
 @Test fun editorPreviewsIconChangesAndSavesTheirCoordinates(){
  var saved:MeterSlot?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){MeterSlotEditor(DashboardState(),MeterSlot("Coolant"),0,{},{saved=it})}}}
  rule.onNodeWithTag("meter_tab_5").performScrollTo().performClick()
  rule.onNodeWithTag("meter_icon_x").performScrollTo().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress){it(.8f)}
  rule.onNodeWithTag("meter_icon_toggle").performScrollTo().performClick()
  rule.onNodeWithTag("meter_icon_0").assertDoesNotExist()
  rule.onNodeWithTag("meter_icon_toggle").performClick()
  rule.onNodeWithTag("meter_icon_0").assertExists()
  capture("meter338-icon-editor.png")
  rule.onNodeWithTag("save_meter_slot").performClick()
  rule.runOnIdle{assertNotNull(saved);assertEquals(.8f,saved!!.iconX,.001f);assertTrue(saved!!.showIcon)}
 }
 @Test fun darkHeaderGradientStartsBlackWhileLightRemainsLight(){
  fun show(theme:String){rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme(theme,false){Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)){Box(Modifier.fillMaxWidth().height(140.dp).background(hyperOsHeaderBrush()))}}}}}
  fun top():Int{rule.waitForIdle();var value=0;rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));value=b.getPixel(v.width/2,1);b.recycle()};return value}
  show("Escuro");assertTrue(android.graphics.Color.red(top())<5);capture("header338-dark.png")
  show("Claro");assertTrue(android.graphics.Color.red(top())>180)
 }
 @Test fun automotiveIconCatalogRendersTheSameSymbolsUsedByThePanel(){
  val samples=listOf("Coolant" to "Arrefecimento","TurboPress" to "Turbina","OilPress" to "Óleo","FuelPress" to "Combustível","Battery" to "Bateria","Injector" to "Injeção","Ignition" to "Ignição","AirFlow" to "Admissão","Gear" to "Câmbio")
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Claro",false){AppSurface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background){Column(Modifier.padding(24.dp),verticalArrangement=Arrangement.spacedBy(28.dp)){
   samples.chunked(3).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){row.forEach{(key,label)->Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){Icon(automotiveIcon(key),null,Modifier.size(48.dp));Spacer(Modifier.height(8.dp));Text(label,style=MaterialTheme.typography.labelSmall)}}}}
  }}}}}
  capture("icons338-catalog.png")
 }

}
