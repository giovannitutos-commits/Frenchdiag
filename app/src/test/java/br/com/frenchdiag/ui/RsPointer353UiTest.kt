package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import kotlin.math.*
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RsPointer353UiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun capture():android.graphics.Bitmap {rule.waitForIdle();var result:android.graphics.Bitmap?=null;rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};result=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888).also{v.draw(android.graphics.Canvas(it))}};return result!!}
 @Test fun needleExtendsToCentralRingRotatesAndDoesNotCoverCenter(){
  var value by mutableStateOf(50.0)
  val slot=MeterSlot("TurboPress",style="torque_rs",indicator="needle",showThemeLogo=false,showTicks=false,showNumbers=false,showValue=false,showUnit=false,showIcon=false,showStatus=false,showExtrema=false)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Box(Modifier.size(300.dp).background(Color.Black)){MeterDial(InstrumentReading("TurboPress","Turbo",value,"","bar",0.0,100.0,value,null),0,Color.White,Color.Red,300.dp,slot.style,slot)}}}}
  fun red(b:android.graphics.Bitmap,x:Int,y:Int):Boolean {val c=b.getPixel(x,y);return android.graphics.Color.red(c)>140 && android.graphics.Color.green(c)<100 && android.graphics.Color.blue(c)<100}
  listOf(0.0,50.0,100.0).forEach{v->rule.runOnIdle{value=v};val b=capture();val angle=(135+270*v/100)*PI/180
   listOf(.56,.7,.9).forEach{distance->assertTrue("Continuous needle at $v / $distance",red(b,(150+cos(angle)*147*distance).roundToInt(),(150+sin(angle)*147*distance).roundToInt()))}
   assertFalse(red(b,150,150));b.recycle()
  }
  assertEquals("RS",METER_STYLES.toMap()["torque_rs"])
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Box(Modifier.size(360.dp).background(Color.Black)){
   val full=slot.copy(showNumbers=true,showTicks=true,showValue=true,showUnit=true,showIcon=false)
   MeterDial(InstrumentReading("TurboPress","Pressão do turbo",.3,"0,3","bar",-1.0,1.6,.3,null),0,Color.White,Color.Red,360.dp,full.style,full)
  }}}}
  val b=capture();val file=java.io.File(System.getProperty("screenshotDir"),"rs353-preview.png");file.parentFile?.mkdirs();file.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()
 }
}
