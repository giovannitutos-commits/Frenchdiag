package br.com.frenchdiag.ui

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Base64
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PanelGlass325Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun photo():String {
  val b=Bitmap.createBitmap(1600,800,Bitmap.Config.ARGB_8888)
  b.eraseColor(Color.RED)
  android.graphics.Canvas(b).drawRect(800f,0f,1600f,800f,android.graphics.Paint().apply{color=Color.BLUE})
  val out=java.io.ByteArrayOutputStream();b.compress(Bitmap.CompressFormat.PNG,100,out);b.recycle()
  return Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP)
 }
 @Test fun frostedPhotoIsSmallAndActuallyBlendsTheEdge(){
  val image=requireNotNull(frostedPanelImage325(photo())).asAndroidBitmap()
  assertTrue(image.width<=512);assertTrue(image.height<=512)
  val color=image.getPixel(image.width/2,image.height/2)
  assertTrue(Color.red(color)>0);assertTrue(Color.blue(color)>0)
  assertEquals(255,Color.alpha(color))
  assertNull(frostedPanelImage325("invalid"));assertNull(frostedPanelImage325(""))
 }
 @Test fun readingRecompositionsReuseTheSameFrostedImage(){
  val data=photo();val tick=mutableIntStateOf(0);var current:ImageBitmap?=null;var observed=-1
  rule.runOnUiThread { rule.activity.setContent {
   val value=rememberPanelFrost325(data,true);val t=tick.intValue
   SideEffect { current=value;observed=t }
  } }
  rule.waitUntil(10000) { current!=null };val original=current
  repeat(20) { n->rule.runOnIdle{tick.intValue=n+1};rule.waitForIdle();assertSame(original,current) }
  assertEquals(20,observed)
 }
}
