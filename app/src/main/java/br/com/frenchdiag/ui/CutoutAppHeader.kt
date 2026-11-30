package br.com.frenchdiag.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import kotlin.math.*

internal data class HeaderSlots(val leftStart:Float,val leftEnd:Float,val rightStart:Float,val rightEnd:Float,val top:Float=0f)
internal fun headerSlots(width:Float,band:Float,cutouts:List<Rect>,minimumLeft:Float,minimumRight:Float):HeaderSlots {
 val relevant=cutouts.filter{it.bottom>0 && it.top<band && it.right>0 && it.left<width}
 if(relevant.isEmpty())return HeaderSlots(0f,width*.43f,width*.43f,width)
 val a=relevant.minOf{it.left}.coerceIn(0f,width);val b=relevant.maxOf{it.right}.coerceIn(0f,width)
 if(a>=minimumLeft && width-b>=minimumRight)return HeaderSlots(0f,a,b,width)
 val start=if(width-b>=a)b else 0f;val end=if(width-b>=a)width else a
 if(end-start>=minimumLeft+minimumRight){val split=start+(end-start)*.43f;return HeaderSlots(start,split,split,end)}
 // A wide notch cannot fit a usable toolbar beside it. Clear only its actual
 // physical bottom, rather than adding both a status and a camera margin.
 val top=relevant.maxOf{it.bottom}.coerceAtLeast(0f)
 return HeaderSlots(0f,width*.43f,width*.43f,width,top)
}
internal val LocalHeaderCutouts=staticCompositionLocalOf<List<Rect>?>{null}

/** In immersive mode, the camera band contains the toolbar instead of blank padding. */
@Composable internal fun CutoutAppHeader(barsVisible:Boolean,leading:@Composable ()->Unit,trailing:@Composable ()->Unit){
 val density=LocalDensity.current;val view=LocalView.current
 val cutoutTop=WindowInsets.displayCutout.getTop(density)
 val provided=LocalHeaderCutouts.current
 var origin by remember{mutableStateOf(Offset.Zero)}
 val raw=provided ?: ViewCompat.getRootWindowInsets(view)?.displayCutout?.boundingRects?.map{Rect(it.left.toFloat(),it.top.toFloat(),it.right.toFloat(),it.bottom.toFloat())}.orEmpty()
 val safe=if(barsVisible)WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top+WindowInsetsSides.Horizontal)else WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
 val base=with(density){48.dp.toPx()}
 val band=if(barsVisible)base else max(base,cutoutTop-with(density){8.dp.toPx()})
 Box(Modifier.fillMaxWidth().windowInsetsPadding(safe).testTag("app_header")){
  Layout(modifier=Modifier.fillMaxWidth().padding(horizontal=8.dp,vertical=4.dp).onGloballyPositioned{origin=it.positionInWindow()},content={
   Box(Modifier.testTag("header_left")){leading()}
   Box(Modifier.testTag("header_right")){trailing()}
  }){items,c->
   val width=c.maxWidth.toFloat()
   val local=if(barsVisible)emptyList()else if(raw.isNotEmpty())raw.map{it.translate(-origin.x,-origin.y)}else if(cutoutTop>0)listOf(Rect(width*.35f,0f,width*.65f,band))else emptyList()
   val slots=headerSlots(width,band,local,with(density){96.dp.toPx()},with(density){112.dp.toPx()})
   fun measure(index:Int,start:Float,end:Float)=items[index].measure(Constraints(minWidth=(end-start).roundToInt().coerceAtLeast(0),maxWidth=(end-start).roundToInt().coerceAtLeast(0),maxHeight=band.roundToInt().coerceAtLeast(0)))
   val left=measure(0,slots.leftStart,slots.leftEnd);val right=measure(1,slots.rightStart,slots.rightEnd)
   val body=max(band.roundToInt(),max(left.height,right.height));val top=slots.top.roundToInt()
   layout(c.maxWidth,top+body){left.place(slots.leftStart.roundToInt(),top+(body-left.height)/2);right.place(slots.rightStart.roundToInt(),top+(body-right.height)/2)}
  }
 }
}
