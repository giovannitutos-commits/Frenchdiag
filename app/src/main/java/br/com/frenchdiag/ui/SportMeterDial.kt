package br.com.frenchdiag.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.frenchdiag.data.MeterSlot
import kotlin.math.*

/** All artwork is drawn locally; unknown readings have neither pointer nor progress. */
@Composable internal fun SportMeterDial(r:InstrumentReading,index:Int,accent:Color,diameter:Dp,slot:MeterSlot){
    val fraction=r.value?.takeIf{it.isFinite() && r.max>r.min}?.let{((it-r.min)/(r.max-r.min)).coerceIn(0.0,1.0).toFloat()}
    val progress=fraction ?: 0f
    val paint=remember{android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{textAlign=android.graphics.Paint.Align.CENTER}}
    Box(Modifier.size(diameter).testTag("gauge_$index"),contentAlignment=Alignment.Center){
        Canvas(Modifier.fillMaxSize().semantics{
            contentDescription=r.title;stateDescription="${r.text} ${r.unit}"
            fraction?.let{progressBarRangeInfo=ProgressBarRangeInfo(it,0f..1f)}
        }){
            val radius=size.minDimension*.48f
            fun polar(degrees:Float,distance:Float):Offset{
                val a=degrees*PI/180;return center+Offset(cos(a).toFloat()*distance,sin(a).toFloat()*distance)
            }
            drawCircle(Brush.linearGradient(listOf(Color(0xFFEEEEEE),Color(0xFF46484B),Color(0xFFCACDD0),Color(0xFF303236)),Offset.Zero,Offset(size.width,size.height)),radius)
            drawCircle(Color(0xFF08090B),radius*.965f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF34363B),Color(0xFF08090C)),center,radius),radius*.93f)
            // Subtle carbon-like weave kept inside the dial.
            for(i in -12..12){
                val y=i*radius/14
                val half=sqrt((radius*.89f).pow(2)-y*y).takeIf{it.isFinite()} ?: continue
                drawLine(Color.White.copy(alpha=.035f),center+Offset(-half,y),center+Offset(half,y),radius*.008f)
            }
            drawCircle(Color(0xFF76797E),radius*.91f,style=Stroke(radius*.012f))
            val scaleRadius=radius*.83f
            val origin=center-Offset(scaleRadius,scaleRadius);val area=Size(scaleRadius*2,scaleRadius*2)
            val bandWidth=radius*.04f*slot.thickness
            drawArc(Color.White.copy(alpha=.1f),135f,270f,false,origin,area,style=Stroke(bandWidth))
            if(slot.colors.isNotEmpty() && slot.min!=null && slot.max!=null){
                slot.colors.forEachIndexed{i,band->
                    val start=((band.start-slot.min)/(slot.max-slot.min)).toFloat().coerceIn(0f,1f)
                    val end=((slot.colors.getOrNull(i+1)?.start ?: slot.max)-slot.min).toFloat()/(slot.max-slot.min).toFloat()
                    val color=runCatching{Color(android.graphics.Color.parseColor(band.color))}.getOrDefault(accent)
                    drawArc(color,135+270*start,270*(end-start),false,origin,area,style=Stroke(bandWidth))
                }
            }else drawArc(Color(0xFFF32738),351f,54f,false,origin,area,style=Stroke(bandWidth))
            repeat(41){i->val a=135f+i*6.75f
                drawLine(if(i>=32)Color(0xFFFF4754)else Color(0xFFD0D1D4),polar(a,radius*.87f),polar(a,radius*(if(i%5==0).77f else .82f)),radius*(if(i%5==0).009f else .004f))
            }
            paint.color=android.graphics.Color.LTGRAY;paint.textSize=radius*.115f*slot.scaleSize
            repeat(9){i->val pt=polar(135f+i*33.75f,radius*.68f)
                drawContext.canvas.nativeCanvas.drawText(formatMeterScale(r.min+(r.max-r.min)*i/8,r),pt.x,pt.y+paint.textSize*.35f,paint)
            }
            drawCircle(Color(0xFF75777A),radius*.51f,style=Stroke(radius*.014f))
            drawCircle(Brush.radialGradient(listOf(Color(0xFF17181C),Color(0xFF07080A)),center,radius*.49f),radius*.49f)
            if(fraction!=null && slot.indicator in listOf("fill","both"))drawArc(accent,135f,270f*progress,false,origin,area,style=Stroke(bandWidth*2))
            if(fraction!=null && slot.indicator!="fill"){
                val angle=135f+270*progress
                val tip=polar(angle,radius*.79f)
                val left=polar(angle+90,radius*.025f);val right=polar(angle-90,radius*.025f)
                val tail=polar(angle+180,radius*.16f)
                drawPath(Path().apply{moveTo(tip.x,tip.y);lineTo(left.x,left.y);lineTo(tail.x,tail.y);lineTo(right.x,right.y);close()},Color(0xFFFF283C))
                drawCircle(Color(0xFFB7BABD),radius*.055f);drawCircle(Color(0xFF25262A),radius*.032f)
            }
        }
        Column(Modifier.fillMaxWidth(.48f).offset(y=diameter*.13f),horizontalAlignment=Alignment.CenterHorizontally){
            CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides Color.White,androidx.compose.material3.LocalTextStyle provides androidx.compose.material3.LocalTextStyle.current.copy(fontFamily=FontFamily.Monospace)){PanelValue(r.text,if(slot.valueSp>0)slot.valueSp else (diameter.value*.145f).toInt().coerceIn(14,72),Modifier.widthIn(max=diameter*.48f).testTag("gauge_value_$index"))}
            if(slot.showUnit)Text(r.unit,color=Color.LightGray,fontSize=minOf(slot.unitSp.toFloat(),diameter.value*.055f).coerceAtLeast(8f).sp,maxLines=1,fontFamily=FontFamily.Monospace)
        }
        Text(if(r.value==null)"SEM LEITURA"else if(r.delayed)"LEITURA ANTIGA"else"FRENCHDIAG",Modifier.align(Alignment.TopCenter).padding(top=diameter*.28f).fillMaxWidth(.5f),color=if(r.value==null || r.delayed)Color(0xFFFFB74D)else Color(0xFFB8B9BC),fontSize=(diameter.value*.035f).coerceIn(7f,14f).sp,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center,maxLines=1)
    }
}
