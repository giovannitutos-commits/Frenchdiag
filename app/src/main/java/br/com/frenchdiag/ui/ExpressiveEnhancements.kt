@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package br.com.frenchdiag.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.*

/** Shared semantic motion; telemetry values never participate in animation state. */
internal val FrenchExpressiveMotion = MotionScheme.expressive()

@Composable internal fun expressiveControlShape(source:MutableInteractionSource,selected:Boolean=false):Shape {
    val pressed by source.collectIsPressedAsState()
    val corner by animateDpAsState(if(pressed)12.dp else if(selected)18.dp else 26.dp,
        if(LocalReducedVisuals319.current)androidx.compose.animation.core.snap()else FrenchExpressiveMotion.fastSpatialSpec(),label="control corner")
    return RoundedCornerShape(corner)
}

@Composable internal fun ExpressiveFilterChip(selected:Boolean,onClick:()->Unit,label:@Composable ()->Unit,
    modifier:Modifier=Modifier,enabled:Boolean=true,leadingIcon:(@Composable ()->Unit)?=null,
    trailingIcon:(@Composable ()->Unit)?=null) {
    val source=remember{MutableInteractionSource()}
    val shape=if(LocalAppVisualStyle.current=="EXPRESSIVE")expressiveControlShape(source,selected)else FilterChipDefaults.shape
    androidx.compose.material3.FilterChip(selected,onClick,label,modifier,enabled,leadingIcon,trailingIcon,
        shape=shape,interactionSource=source)
}

/** Keeps native slider gestures, keyboard controls and progress semantics. */
@Composable internal fun ExpressiveSlider(value:Float,onValueChange:(Float)->Unit,modifier:Modifier=Modifier,
    enabled:Boolean=true,valueRange:ClosedFloatingPointRange<Float> = 0f..1f,steps:Int=0,
    onValueChangeFinished:(()->Unit)?=null,colors:SliderColors=SliderDefaults.colors(),
    startIcon:ImageVector=AppMaterialIcons.Remove,endIcon:ImageVector=AppMaterialIcons.Add) {
    if(LocalAppVisualStyle.current!="EXPRESSIVE"){
        Slider(value,onValueChange,modifier,enabled,valueRange,steps,onValueChangeFinished,colors);return
    }
    val start=rememberVectorPainter(startIcon);val end=rememberVectorPainter(endIcon)
    val activeInk=MaterialTheme.colorScheme.onPrimary
    val inactiveInk=MaterialTheme.colorScheme.onSecondaryContainer
    Slider(value=value,onValueChange=onValueChange,modifier=modifier.heightIn(min=48.dp),enabled=enabled,
        valueRange=valueRange,steps=steps,onValueChangeFinished=onValueChangeFinished,colors=colors,
        track={state->SliderDefaults.Track(state,enabled=enabled,colors=colors,
            modifier=Modifier.height(28.dp).drawWithContent {
                drawContent()
                val fraction=((value-valueRange.start)/(valueRange.endInclusive-valueRange.start)).coerceIn(0f,1f)
                val icon=16.dp.toPx();val inset=10.dp.toPx();val gap=8.dp.toPx()
                val rtl=layoutDirection==LayoutDirection.Rtl
                fun drawIcon(left:Boolean,ink:androidx.compose.ui.graphics.Color){
                    val x=if(left)inset else size.width-inset-icon
                    translate(x,(size.height-icon)/2){with(if(left!=rtl)start else end){draw(Size(icon,icon),alpha=if(enabled)1f else .38f,colorFilter=ColorFilter.tint(ink))}}
                }
                // Hide icons near the thumb rather than drawing over it.
                if(size.width*fraction>icon+inset*2+gap)drawIcon(!rtl,activeInk)
                if(size.width*(1f-fraction)>icon+inset*2+gap)drawIcon(rtl,inactiveInk)
            })})
}

@Composable internal fun AppIconHint(text:String,enabled:Boolean=true,content:@Composable ()->Unit){
    if(enabled && LocalAppVisualStyle.current=="EXPRESSIVE"){
        TooltipBox(positionProvider=TooltipDefaults.rememberPlainTooltipPositionProvider(),
            tooltip={PlainTooltip{Text(text)}},state=rememberTooltipState(),content={content()})
    }else content()
}

/** Noninteractive scrollbar, drawn in viewport coordinates and mirrored for RTL. */
@Composable internal fun Modifier.expressiveScrollbar(state:ScrollState):Modifier {
    if(LocalAppVisualStyle.current!="EXPRESSIVE")return this
    val ink=MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha=.55f)
    return drawWithContent {
        drawContent()
        val max=state.maxValue
        if(max>0 && max<Int.MAX_VALUE && size.height>0){
            val width=3.dp.toPx()
            val (y,length)=scrollbarGeometry(size.height,size.height+max,state.value.toFloat(),24.dp.toPx()) ?: return@drawWithContent
            val x=if(layoutDirection==LayoutDirection.Rtl)0f else size.width-width
            drawRoundRect(ink,Offset(x,y),Size(width,length),CornerRadius(width/2))
        }
    }
}

@Composable internal fun Modifier.expressiveVerticalScroll():Modifier {
    val state=androidx.compose.foundation.rememberScrollState()
    return this.expressiveScrollbar(state).verticalScroll(state)
}

internal fun scrollbarGeometry(viewport:Float,content:Float,offset:Float,minThumb:Float):Pair<Float,Float>? {
    if(viewport<=0f || content<=viewport)return null
    val length=(viewport*viewport/content).coerceIn(minThumb.coerceIn(0f,viewport),viewport)
    val top=(viewport-length)*(offset/(content-viewport)).coerceIn(0f,1f)
    return top to length
}

@Composable internal fun Modifier.expressiveScrollbar(state:androidx.compose.foundation.lazy.LazyListState):Modifier {
    if(LocalAppVisualStyle.current!="EXPRESSIVE")return this
    val ink=MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha=.55f)
    return drawWithContent {
        drawContent()
        val info=state.layoutInfo
        val items=info.visibleItemsInfo
        val average=items.map{it.size}.average().toFloat()
        if(items.isNotEmpty() && average>0){
            val viewport=(info.viewportEndOffset-info.viewportStartOffset).toFloat()
            // Variable-height rows use an estimate, suitable for a noninteractive indicator.
            val content=average*info.totalItemsCount
            val offset=average*state.firstVisibleItemIndex+state.firstVisibleItemScrollOffset
            scrollbarGeometry(viewport,content,offset,24.dp.toPx())?.let{(top,length)->
                val width=3.dp.toPx();val x=if(layoutDirection==LayoutDirection.Rtl)0f else size.width-width
                drawRoundRect(ink,Offset(x,top*size.height/viewport),Size(width,length*size.height/viewport),CornerRadius(width/2))
            }
        }
    }
}
