package br.com.frenchdiag.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.frenchdiag.data.*
import kotlin.math.*

@Composable internal fun TextMeterDisplay(r:InstrumentReading,index:Int,slot:MeterSlot,ink:Color,accent:Color,modifier:Modifier=Modifier,lcd:Boolean=false){
    val textColor=if(lcd)Color(0xFF172A19)else ink
    BoxWithConstraints(modifier.then(if(lcd)Modifier.background(Color(0xFFB8C7A4),RoundedCornerShape(10.dp)).padding(8.dp)else Modifier).testTag("gauge_$index"),contentAlignment=Alignment.Center){
        val availableWidth=maxWidth
        val automatic=minOf(maxHeight.value*.58f,maxWidth.value*.22f).toInt().coerceIn(12,140)
        CompositionLocalProvider(LocalContentColor provides textColor,LocalTextStyle provides LocalTextStyle.current.copy(fontFamily=if(lcd)FontFamily.Monospace else FontFamily.Default)){
            Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally){
                if(slot.showValue)PanelValue(r.text,if(slot.valueSp>0)slot.valueSp else automatic,Modifier.widthIn(max=availableWidth).testTag("gauge_value_$index"))
                if(slot.showUnit)Text(r.unit,color=textColor.copy(alpha=.8f),fontSize=slot.unitSp.sp,maxLines=1)
                if(slot.showAge)Text(r.ageSeconds?.let{"${it}s"} ?: "Sem leitura",fontSize=9.sp,color=textColor.copy(alpha=.65f))
            }
        }
    }
}
@Composable internal fun ClassicMeterDial(r:InstrumentReading,index:Int,accent:Color,diameter:Dp,slot:MeterSlot){
    val paint=remember{android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.DKGRAY;textAlign=android.graphics.Paint.Align.CENTER}}
    Box(Modifier.size(diameter).testTag("gauge_$index"),contentAlignment=Alignment.Center){
        Canvas(Modifier.fillMaxSize()){
            val radius=size.minDimension*.48f
            fun point(angle:Double,d:Float)=center+Offset(cos(angle*PI/180).toFloat()*d,sin(angle*PI/180).toFloat()*d)
            drawCircle(Color(0xFF777572),radius);drawCircle(Color(0xFFF2EAD7),radius*.94f)
            drawCircle(Color(0xFFB5AD9C),radius*.89f,style=Stroke(radius*.01f))
            repeat(41){i->drawLine(if(i>=32)Color(0xFFB32426)else Color(0xFF302F2B),point(135.0+i*6.75,radius*.85f),point(135.0+i*6.75,radius*(if(i%5==0).74f else .8f)),radius*(if(i%5==0).012f else .005f))}
            paint.textSize=radius*.105f*slot.scaleSize
            repeat(9){i->val pt=point(135.0+i*33.75,radius*.63f);drawContext.canvas.nativeCanvas.drawText(formatMeterScale(r.min+(r.max-r.min)*i/8,r),pt.x,pt.y+paint.textSize*.3f,paint)}
            r.value?.takeIf{it.isFinite() && r.max>r.min}?.let{value->
                val fraction=((value-r.min)/(r.max-r.min)).coerceIn(0.0,1.0)
                if(slot.indicator in listOf("fill","both"))drawArc(accent,135f,(270*fraction).toFloat(),false,center-Offset(radius*.85f,radius*.85f),androidx.compose.ui.geometry.Size(radius*1.7f,radius*1.7f),style=Stroke(radius*.06f*slot.thickness))
                if(slot.indicator!="fill"){drawLine(Color(0xFFB52027),point(135+270*fraction+180,radius*.12f),point(135+270*fraction,radius*.74f),radius*.025f,StrokeCap.Round)
                drawCircle(Color(0xFF393630),radius*.05f)}
            }
        }
        CompositionLocalProvider(LocalContentColor provides Color(0xFF282824)){
            Column(Modifier.width(diameter*.48f).offset(y=diameter*.15f),horizontalAlignment=Alignment.CenterHorizontally){
                if(slot.showValue)PanelValue(r.text,if(slot.valueSp>0)slot.valueSp else (diameter.value*.12f).toInt().coerceIn(12,64),Modifier.widthIn(max=diameter*.48f).testTag("gauge_value_$index"))
                if(slot.showUnit)Text(r.unit,fontSize=slot.unitSp.sp,color=Color.DarkGray,maxLines=1)
            }
        }
    }
}
