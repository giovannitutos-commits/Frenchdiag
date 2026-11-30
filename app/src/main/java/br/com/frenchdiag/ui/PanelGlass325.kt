package br.com.frenchdiag.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

internal data class PanelGlassImage325(val image:ImageBitmap?,val frame:Rect,val fit:Boolean,val dim:Float)
internal val LocalPanelGlassImage325=staticCompositionLocalOf { PanelGlassImage325(null,Rect.Zero,false,0f) }

/** One small, immutable frosted photo per selection; no live backdrop or per-sensor shader. */
internal fun frostedPanelImage325(data:String):ImageBitmap? {
 if(data.isBlank())return null
 return runCatching {
  val bytes=Base64.decode(data,Base64.DEFAULT)
  val bounds=BitmapFactory.Options().apply { inJustDecodeBounds=true }
  BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
  require(bounds.outWidth>0 && bounds.outHeight>0)
  var sample=1
  while(maxOf(bounds.outWidth,bounds.outHeight)/sample>512)sample*=2
  val decoded=requireNotNull(BitmapFactory.decodeByteArray(bytes,0,bytes.size,BitmapFactory.Options().apply { inSampleSize=sample }))
  val ratio=minOf(1f,512f/maxOf(decoded.width,decoded.height))
  val bitmap=if(ratio<1f)Bitmap.createScaledBitmap(decoded,(decoded.width*ratio).roundToInt().coerceAtLeast(1),(decoded.height*ratio).roundToInt().coerceAtLeast(1),true).also { if(it!==decoded)decoded.recycle() }else decoded
  try {
   val w=bitmap.width;val h=bitmap.height
   var pixels=IntArray(w*h);bitmap.getPixels(pixels,0,w,0,0,w,h)
   var scratch=IntArray(pixels.size)
   // Sliding box blur: bounded linear work, performed off the UI thread.
   repeat(2) {
    for(horizontal in listOf(true,false)) {
     val length=if(horizontal)w else h;val lines=if(horizontal)h else w
     val radius=3;val count=radius*2+1
     fun index(line:Int,p:Int)=if(horizontal)line*w+p else p*w+line
     for(line in 0 until lines) {
      var a=0;var r=0;var g=0;var b=0
      fun add(p:Int,sign:Int) { val c=pixels[index(line,p.coerceIn(0,length-1))];a+=(c ushr 24)*sign;r+=((c ushr 16)and 255)*sign;g+=((c ushr 8)and 255)*sign;b+=(c and 255)*sign }
      for(p in -radius..radius)add(p,1)
      for(p in 0 until length) {
       scratch[index(line,p)]=((a/count)shl 24)or((r/count)shl 16)or((g/count)shl 8)or(b/count)
       add(p-radius,-1);add(p+radius+1,1)
      }
     }
     val swap=pixels;pixels=scratch;scratch=swap
    }
   }
   Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888).asImageBitmap()
  } finally { bitmap.recycle() }
 }.getOrNull()
}

@Composable internal fun rememberPanelFrost325(data:String,enabled:Boolean):ImageBitmap? {
 // Reading updates, scroll, opacity and theme changes do not decode or blur again.
 val result=remember(data,enabled) { mutableStateOf<ImageBitmap?>(null) }
 LaunchedEffect(data,enabled) { if(enabled)result.value=withContext(Dispatchers.Default) { frostedPanelImage325(data) } }
 return result.value
}

@Composable internal fun Modifier.cachedPanelGlass325(tint:Color):Modifier {
 val source=LocalPanelGlassImage325.current
 var tile by remember { mutableStateOf(Rect.Zero) }
 return this.onGloballyPositioned { tile=it.boundsInRoot() }.clip(RoundedCornerShape(12.dp)).drawWithCache {
  val image=source.image
  val frame=source.frame
  val factor=if(image!=null && frame.width>0 && frame.height>0) {
   val x=frame.width/image.width;val y=frame.height/image.height
   if(source.fit)minOf(x,y)else maxOf(x,y)
  }else 0f
  onDrawBehind {
   if(image!=null && factor>0f) {
    drawRect(Color.Black)
    val x=frame.left-tile.left+(frame.width-image.width*factor)/2
    val y=frame.top-tile.top+(frame.height-image.height*factor)/2
    translate(x,y) { scale(factor,factor,pivot=androidx.compose.ui.geometry.Offset.Zero) { drawImage(image) } }
    drawRect(Color.Black.copy(alpha=source.dim))
   }
   drawRect(tint)
  }
 }
}
