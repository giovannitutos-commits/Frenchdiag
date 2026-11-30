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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.frenchdiag.data.MeterSlot
import br.com.frenchdiag.data.meterFillVisible
import kotlin.math.*

internal val GAME_METER_STYLES=setOf("race_hud","race_tacho","race_led","rally","vertical","dual_arc")

/** Each style uses the same current sample, scale, alarm colour and stale-data rules. */
@Composable internal fun GameMeterDial(r:InstrumentReading,index:Int,ink:Color,accent:Color,diameter:Dp,style:String,slot:MeterSlot){
    val fraction=r.value?.takeIf{it.isFinite() && r.max>r.min}?.let{((it-r.min)/(r.max-r.min)).coerceIn(0.0,1.0).toFloat()}
    val foreground=if(style=="rally")Color(0xFF152023)else Color(0xFFE8F8FF)
    val track=if(style=="rally")Color(0xFF26343A).copy(alpha=.17f)else Color(0xFF334953)
    val primary=if(style=="race_led")Color(0xFF74FBC2)else if(accent.luminance()<.15f)lerp(accent,Color.White,.55f)else accent
    val solidPrimary=primary.copy(alpha=1f)
    Box(Modifier.size(diameter).testTag("gauge_$index"),contentAlignment=Alignment.Center){
        Canvas(Modifier.fillMaxSize().semantics{
            contentDescription=r.title;stateDescription=r.text+" "+r.unit
            if(fraction!=null)progressBarRangeInfo=ProgressBarRangeInfo(fraction,0f..1f)
        }){
            val d=size.minDimension;val w=size.width;val h=size.height
            val thick=(d*.018f*slot.thickness).coerceAtLeast(1f)
            fun point(angle:Float,radius:Float)=center+Offset(cos(angle*PI/180).toFloat()*radius,sin(angle*PI/180).toFloat()*radius)
            fun bandColor(i:Int,total:Int)=if(i>=total*.84f)Color(0xFFFF5466)else if(i>=total*.67f)Color(0xFFFFD56A)else solidPrimary
            fun ring(radius:Float,start:Float,sweep:Float,color:Color,width:Float){drawArc(color,start,sweep,false,center-Offset(radius,radius),Size(radius*2,radius*2),style=Stroke(width,cap=StrokeCap.Butt))}
            when(style){
                "race_hud"->{
                    val panel=Path().apply{moveTo(w*.08f,h*.18f);lineTo(w*.82f,h*.18f);lineTo(w*.95f,h*.32f);lineTo(w*.95f,h*.78f);lineTo(w*.18f,h*.78f);lineTo(w*.05f,h*.66f);close()}
                    drawPath(panel,Color(0xFF0B1822));drawPath(panel,primary.copy(alpha=.65f),style=Stroke(thick))
                    repeat(slot.segmentCount){i->
                        val x=w*(.11f+i*(.78f/slot.segmentCount));val y=h*(.30f-((i*4)/slot.segmentCount)*.018f)
                        val block=Path().apply{moveTo(x,y);lineTo(x+w*(.6f/slot.segmentCount),y);lineTo(x+w*(.34f/slot.segmentCount),y+h*.12f*slot.thickness);lineTo(x-w*.013f,y+h*.12f*slot.thickness);close()}
                        if(meterFillVisible(slot) && fraction!=null && (i+.5f)/slot.segmentCount<=fraction)drawPath(block,bandColor(i,slot.segmentCount))
                    }
                    drawLine(primary,Offset(w*.11f,h*.69f),Offset(w*.27f,h*.69f),thick)
                    drawLine(primary.copy(alpha=.3f),Offset(w*.73f,h*.69f),Offset(w*.87f,h*.69f),thick)
                }
                "race_tacho"->{
                    drawCircle(Color(0xFF0B1520),d*.47f)
                    ring(d*.45f,130f,280f,primary.copy(alpha=.15f),thick)
                    repeat(40){i->ring(d*.405f,130f+i*7f,4.8f,if(slot.indicator!="needle" && fraction!=null && (i+.5f)/40<=fraction)bandColor(i,40)else track,thick*3)}
                    repeat(9){i->drawLine(foreground.copy(alpha=.7f),point(130f+i*35f,d*.342f),point(130f+i*35f,d*.365f),thick*.65f)}
                    fraction?.takeIf{slot.indicator!="fill"}?.let{f->val a=130+280*f;drawLine(Color.White,point(a,d*.29f),point(a,d*.37f),thick*2,StrokeCap.Round)}
                }
                "race_led"->{
                    drawRoundRect(Color(0xFF0C1D1C),Offset(w*.06f,h*.2f),Size(w*.88f,h*.58f),androidx.compose.ui.geometry.CornerRadius(d*.025f))
                    repeat(slot.segmentCount){i->repeat(3){row->
                        val on=meterFillVisible(slot) && fraction!=null && (i+.5f)/slot.segmentCount<=fraction
                        if(on)drawRect(bandColor(i,slot.segmentCount),Offset(w*(.105f+i*(.8f/slot.segmentCount)),h*(.27f+row*(.56f/slot.segmentCount))),Size(w*(.56f/slot.segmentCount),h*.022f*slot.thickness))
                    }}
                    drawLine(primary.copy(alpha=.55f),Offset(w*.1f,h*.71f),Offset(w*.27f,h*.71f),thick)
                    drawLine(primary.copy(alpha=.55f),Offset(w*.73f,h*.71f),Offset(w*.9f,h*.71f),thick)
                }
                "rally"->{
                    drawCircle(Color(0xFFF2F2E9),d*.47f);ring(d*.456f,0f,360f,Color(0xFF334047),thick*2)
                    repeat(41){i->val a=135+i*6.75f;drawLine(if(i>=32)Color(0xFFE03E42)else foreground,point(a,d*(if(i%5==0).355f else .385f)),point(a,d*.425f),thick*(if(i%5==0)1.5f else .6f))}
                    if(slot.indicator in listOf("fill","both"))fraction?.let{ring(d*.4f,135f,270f*it,primary,thick*3)}
                    fraction?.takeIf{slot.indicator!="fill"}?.let{val a=135+270*it;drawLine(Color(0xFFE03E42),point(a+180,d*.07f),point(a,d*.34f),thick*2.5f,StrokeCap.Round);drawCircle(foreground,d*.028f)}
                }
                "vertical"->{
                    drawRoundRect(Color(0xFF101D26),Offset(w*.06f,h*.08f),Size(w*.88f,h*.76f),androidx.compose.ui.geometry.CornerRadius(d*.06f))
                    repeat(slot.segmentCount){i->
                        val y=h*(.76f-i*(.624f/slot.segmentCount))
                        if(meterFillVisible(slot) && fraction!=null && (i+.5f)/slot.segmentCount<=fraction)drawRect(bandColor(i,slot.segmentCount),Offset(w*.14f,y),Size(w*.15f*slot.thickness,h*(.408f/slot.segmentCount)))
                        if(i%4==0)drawLine(foreground.copy(alpha=.4f),Offset(w*.31f,y),Offset(w*.35f,y),thick*.7f)
                    }
                }
                "dual_arc"->{
                    drawCircle(Color(0xFF0C1823),d*.47f)
                    ring(d*.43f,135f,270f,track,thick*2)
                    ring(d*.35f,135f,270f,primary.copy(alpha=.12f),thick)
                    fraction?.let{f->
                        if(f>0)ring(d*.43f,135f,270*f,primary,thick*2)
                        val head=point(135+270*f,d*.35f);drawCircle(primary,thick*2,head)
                    }
                    repeat(19){i->drawLine(foreground.copy(alpha=.25f),point(135+i*15f,d*.455f),point(135+i*15f,d*.47f),thick*.7f)}
                }
            }
        }
        val numberWidth=if(style=="vertical")diameter*.48f else diameter*.64f
        val y=when(style){"race_hud","race_led"->diameter*.055f;"rally"->diameter*.22f;else->0.dp}
        Column(Modifier.width(numberWidth).offset(x=if(style=="vertical")diameter*.17f else 0.dp,y=y),horizontalAlignment=Alignment.CenterHorizontally){
            CompositionLocalProvider(LocalContentColor provides foreground,LocalTextStyle provides LocalTextStyle.current.copy(fontFamily=if(style in listOf("race_hud","race_led"))FontFamily.Monospace else FontFamily.Default)){
                if(slot.showValue)PanelValue(r.text,if(slot.valueSp>0)slot.valueSp else (diameter.value*(if(style=="rally").14f else .23f)).toInt().coerceIn(12,100),Modifier.widthIn(max=numberWidth).testTag("gauge_value_$index"))
                if(slot.showUnit)Text(r.unit,fontSize=minOf(slot.unitSp,(diameter.value*.08f).toInt().coerceAtLeast(8)).sp,color=foreground.copy(alpha=.75f),maxLines=1)
                if(slot.showAge)Text(r.ageSeconds?.let{"${it}s"} ?: "Sem leitura",fontSize=9.sp,color=foreground.copy(alpha=.65f),maxLines=1)
            }
        }
    }
}
