package br.com.frenchdiag.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import br.com.frenchdiag.R
import br.com.frenchdiag.data.*
import kotlin.math.*

internal val CONFIGURABLE_RADIAL_STYLES=setOf("custom","arc","needle","segments","semicircle","numbered","sport","minimal","neon","classic","race_tacho","rally","dual_arc","torque_rs")
@Composable internal fun ConfigurableMeterDial(r:InstrumentReading,index:Int,ink:Color,active:Color,diameter:Dp,slot:MeterSlot){
    val style=slot.style
    val theme=style=="torque_rs"
    val customNeedle=if(style=="custom")rememberMeterArtwork(slot.custom.needle.data)else null
    val face=if(theme)ImageBitmap.imageResource(if(slot.showThemeLogo)R.drawable.rs_face else R.drawable.rs_face_plain)else null
    val rim=if(theme)ImageBitmap.imageResource(R.drawable.rs_rim)else null
    val light=style in listOf("classic","rally")
    val foreground=if(light)Color(0xFF252A2E)else ink
    val fraction=r.value?.takeIf{it.isFinite() && r.max>r.min}?.let{((it-r.min)/(r.max-r.min)).toFloat().coerceIn(0f,1f)}
    val sourceLow=slot.min ?: r.min;val sourceHigh=slot.max ?: r.max
    val marks=meterScaleValues(slot,sourceLow,sourceHigh)
    val fontScale=LocalDensity.current.fontScale
    val paint=remember{android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{textAlign=android.graphics.Paint.Align.CENTER}}
    val start=if(style=="custom")slot.custom.startAngle else if(style=="semicircle")180f else 135f;val sweep=if(style=="custom")slot.custom.sweep else if(style=="semicircle")180f else 270f
    val needleOn=meterNeedleVisible(slot);val fillOn=meterFillVisible(slot)
    Box(Modifier.size(diameter).testTag("gauge_$index"),contentAlignment=Alignment.Center){
        Canvas(Modifier.fillMaxSize()){
            val radius=size.minDimension*.49f
            if(theme){
                if(slot.showFace && face!=null)drawImage(face,dstSize=IntSize(size.width.toInt(),size.height.toInt()))
                if(slot.showRim && rim!=null)drawImage(rim,dstSize=IntSize(size.width.toInt(),size.height.toInt()))
            }else{
                if(slot.showFace && style in listOf("sport","classic","rally","race_tacho","dual_arc"))drawCircle(if(light)Color(0xFFF2EAD7)else Color(0xFF0C1823),radius)
                if(slot.showRim && style in listOf("sport","classic","rally")){
                    drawCircle(Brush.linearGradient(listOf(Color.DarkGray,Color.White,Color.Gray,Color.White,Color.DarkGray)),radius,style=Stroke(radius*.045f))
                    drawCircle(foreground.copy(alpha=.2f),radius*.91f,style=Stroke(radius*.012f))
                }
            }
        }
        if(style=="custom" && slot.showFace)CustomArtworkLayer(slot.custom.background)
        // The imported picture is above the face, below the live scale and indicator.
        if(!slot.imageFront && style!="custom")MeterImageLayer(slot)
        Canvas(Modifier.fillMaxSize().semantics{
            contentDescription=r.title;stateDescription=r.text+" "+r.unit
            if(fraction!=null)progressBarRangeInfo=ProgressBarRangeInfo(fraction,0f..1f)
        }){
            val radius=size.minDimension*.49f;val scaleRadius=radius*.84f
            val stroke=radius*.045f*slot.thickness
            fun point(f:Float,d:Float):Offset {val angle=(start+sweep*f)*PI/180;return center+Offset(cos(angle).toFloat()*d,sin(angle).toFloat()*d)}
            fun arc(f:Float,color:Color,width:Float=stroke){if(f>0)drawArc(color,start,sweep*f,false,center-Offset(scaleRadius,scaleRadius),Size(scaleRadius*2,scaleRadius*2),style=Stroke(width,cap=StrokeCap.Butt))}
            val segmented=style in listOf("segments","race_tacho")
            if(segmented){
                val total=slot.segmentCount
                repeat(total){i->
                    val on=fillOn && fraction!=null && (i+.5f)/total<=fraction
                    if(on)drawArc(active.copy(alpha=1f),start+sweep*i/total,sweep/total*.72f,false,center-Offset(scaleRadius,scaleRadius),Size(scaleRadius*2,scaleRadius*2),style=Stroke(stroke*2))
                }
            }else{
                if(fillOn && fraction!=null)arc(fraction,active.copy(alpha=1f),stroke*1.5f)
            }
            if(slot.showTicks){
                marks.forEachIndexed{i,value->
                    val f=((value-sourceLow)/(sourceHigh-sourceLow)).toFloat()
                    drawLine(foreground.copy(alpha=.85f),point(f,scaleRadius*1.04f),point(f,scaleRadius*.91f),radius*.009f)
                    if(i<marks.lastIndex){repeat(slot.minorTicks){j->val v=value+(marks[i+1]-value)*(j+1)/(slot.minorTicks+1);val m=((v-sourceLow)/(sourceHigh-sourceLow)).toFloat();drawLine(foreground.copy(alpha=.5f),point(m,scaleRadius*1.03f),point(m,scaleRadius*.97f),radius*.004f)}}
                }
            }
            if(slot.showNumbers){
                paint.color=foreground.toArgb();paint.textSize=radius*.115f*slot.scaleSize
                marks.forEach{v->val f=((v-sourceLow)/(sourceHigh-sourceLow)).toFloat();val p=point(f,scaleRadius*.80f);val displayed=r.min+(r.max-r.min)*f;drawContext.canvas.nativeCanvas.drawText(formatMeterScale(displayed,r),p.x,p.y+paint.textSize*.35f,paint)}
            }
            if(needleOn && fraction!=null){
                if(style=="custom" && customNeedle!=null){
                    val t=meterNeedleTransform(size.width,size.height,customNeedle.width,customNeedle.height,slot.custom,fraction)
                    rotate(t.rotation,Offset(t.pivotX,t.pivotY)){drawImage(customNeedle,dstOffset=IntOffset(t.left.toInt(),t.top.toInt()),dstSize=IntSize(t.width.toInt().coerceAtLeast(1),t.height.toInt().coerceAtLeast(1)),alpha=slot.custom.needle.alpha)}
                }else if(theme){
                    rotate(start+sweep*fraction+90f){
                        val half=radius*.025f*slot.thickness
                        val tip=center.y-radius*.97f;val base=center.y-radius*.52f
                        val pointer=Path().apply{moveTo(center.x,tip);lineTo(center.x+half*.72f,tip+radius*.035f);lineTo(center.x+half,base);lineTo(center.x-half,base);lineTo(center.x-half*.72f,tip+radius*.035f);close()}
                        drawPath(pointer,Brush.horizontalGradient(listOf(Color(0xFF650000),Color(0xFFFF2929),Color(0xFFDA0000),Color(0xFF650000)),center.x-half,center.x+half))
                        drawPath(pointer,Color(0xFF400000),style=Stroke(radius*.005f))
                    }
                }
                else {drawLine(active,center,point(fraction,scaleRadius*.94f),radius*.026f*slot.thickness,StrokeCap.Round);drawCircle(active,radius*.045f)}
            }
        }
        Column(Modifier.width(diameter*.48f).offset(y=if(theme || style in listOf("sport","classic","rally"))diameter*.13f else 0.dp),horizontalAlignment=Alignment.CenterHorizontally){
            CompositionLocalProvider(LocalContentColor provides foreground){
                if(slot.showValue)PanelValue(r.text,if(slot.valueSp>0)slot.valueSp else (diameter.value*.19f/fontScale).toInt().coerceIn(12,100),Modifier.fillMaxWidth().testTag("gauge_value_$index"))
                if(slot.showUnit)Text(r.unit,color=foreground.copy(alpha=.8f),fontSize=slot.unitSp.sp,maxLines=1)
                if(slot.showAge)Text(r.ageSeconds?.let{"${it}s"} ?: "Sem leitura",fontSize=9.sp,color=foreground.copy(alpha=.65f))
            }
        }
        if(slot.showStatus && r.value==null)Text("SEM LEITURA",Modifier.align(Alignment.TopCenter).padding(top=diameter*.31f),color=Color(0xFFFFBC70),fontSize=(diameter.value*.035f).coerceIn(6f,12f).sp,maxLines=1)
    }
}
