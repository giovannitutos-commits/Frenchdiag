package br.com.frenchdiag.ui

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.*

internal fun columnStepTarget(offset:Int,direction:Int,stride:Float,maximum:Int):Int {
 if(stride<=0f)return 0
 val index=if(direction>0)floor(offset/stride+.01f)+1 else ceil(offset/stride-.01f)-1
 return (index*stride).roundToInt().coerceIn(0,maximum.coerceAtLeast(0))
}
internal fun columnSnapTarget(offset:Int,velocity:Float,stride:Float,maximum:Int):Int =
 if(abs(velocity)>250f)columnStepTarget(offset,if(velocity>0)1 else -1,stride,maximum)
 else if(stride>0)(round(offset/stride)*stride).roundToInt().coerceIn(0,maximum.coerceAtLeast(0))else 0

private class ColumnFling(private val state:ScrollState,private val stride:Float):FlingBehavior {
 override suspend fun ScrollScope.performFling(initialVelocity:Float):Float {
  val delta=columnSnapTarget(state.value,initialVelocity,stride,state.maxValue)-state.value
  var previous=0f
  animate(0f,delta.toFloat(),animationSpec=tween(180)){value,_->scrollBy(value-previous);previous=value}
  return 0f
 }
}
/** Each metric row owns its offset; dragging it never moves the other rows. */
@Composable internal fun ColumnScrollPanel(enabled:Boolean,width:Float,columns:Int,dense:Boolean,rowKey:String,content:@Composable ()->Unit){
 if(!enabled){Box(Modifier.fillMaxWidth()){content()};return}
 key(rowKey){
  val scroll=rememberScrollState()
  val stride=with(LocalDensity.current){(panelCellWidth(width,columns,dense=dense)+(if(dense)2f else 5f)).dp.toPx()}
  val fling=remember(scroll,stride){ColumnFling(scroll,stride)}
  Box(Modifier.fillMaxWidth().horizontalScroll(scroll,flingBehavior=fling).testTag("panel_row_scroll_$rowKey")){content()}
 }
}
