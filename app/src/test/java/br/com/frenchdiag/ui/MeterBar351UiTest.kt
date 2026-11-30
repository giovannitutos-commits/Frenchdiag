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
class MeterBar351UiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun bitmap():android.graphics.Bitmap {rule.waitForIdle();var result:android.graphics.Bitmap?=null;rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};result=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888).also{v.draw(android.graphics.Canvas(it))}};return result!!}
 @Test fun barsAreOpaqueHaveNoEmptyTrackAndRespectThickness(){
  var value by mutableStateOf<Double?>(null)
  var width by mutableStateOf(.5f)
  var style by mutableStateOf("arc")
  val slot=MeterSlot("Boost",indicator="fill",showTrack=true,showFace=false,showRim=false,showTicks=false,showNumbers=false,showValue=false,showUnit=false,showIcon=false,showExtrema=false,showStatus=false)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Box(Modifier.size(300.dp).background(Color.Black)){
   MeterDial(InstrumentReading("Boost","Turbo",value,"","",0.0,100.0,null,null),0,Color.White,Color.Red.copy(alpha=.2f),300.dp,style,slot.copy(style=style,thickness=width))
  }}}}
  listOf("arc","sport","segments","bar").forEach{family->
   rule.runOnIdle{style=family;value=null;width=.5f}
   bitmap().let{b->for(y in 0 until 300)for(x in 0 until 300)assertEquals("Empty track in $family",android.graphics.Color.BLACK,b.getPixel(x,y));b.recycle()}
   rule.runOnIdle{value=40.0}
   fun redCount():Int {val b=bitmap();var n=0;for(y in 0 until 300)for(x in 0 until 300){val c=b.getPixel(x,y);if(android.graphics.Color.red(c)>240 && android.graphics.Color.green(c)<10)n++};b.recycle();return n}
   val thin=redCount();assertTrue("Opaque fill in $family",thin>20)
   rule.runOnIdle{width=3f}
   assertTrue("Thickness in $family",redCount()>thin*2)
  }
 }
 @Test fun editorExposesAndSavesBarThickness(){
  var saved:MeterSlot?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){MeterSlotEditor(DashboardState(),MeterSlot("Revs",indicator="fill"),0,{},{saved=it})}}}
  rule.onNodeWithTag("meter_bar_thickness").performScrollTo().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress){it(2f)}
  rule.onNodeWithTag("save_meter_slot").performClick()
  rule.runOnIdle{assertEquals(2f,saved!!.thickness,.001f);assertEquals(2f,MeterCodec.decodeStrict(MeterCodec.encode(MeterSettings(listOf(saved!!)))).slots.single().thickness,.001f)}
 }
}
