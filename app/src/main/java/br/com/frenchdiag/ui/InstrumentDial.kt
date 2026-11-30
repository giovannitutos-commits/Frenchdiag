package br.com.frenchdiag.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.frenchdiag.data.*

internal data class InstrumentReading(val key:String,val title:String,val value:Double?,val text:String,val unit:String,val min:Double,val max:Double,val raw:Double?,val parameter:PsaParam?,val note:String="",val delayed:Boolean=false,val ageSeconds:Long?=null,val observedMin:Double?=null,val observedMax:Double?=null)
internal fun meterReading(state:DashboardState,slot:MeterSlot,now:Long):InstrumentReading {
    if(slot.parameter==FREE_IMAGE_KEY)return InstrumentReading(FREE_IMAGE_KEY,"Imagem livre",null,"","",0.0,1.0,null,FREE_IMAGE_PARAMETER)
    if(slot.parameter==G_FORCE_KEY)return InstrumentReading(G_FORCE_KEY,slot.label.ifBlank{"Força G"},null,"—","g",0.0,slot.max ?: 1.0,null,G_FORCE_PARAMETER)
    METER_INFO_PARAMETERS.firstOrNull{it.label==slot.parameter}?.let{info->
        val text=when(slot.parameter){"__connection__"->if(state.demo)"Demonstração"else if(state.reconnecting)"Reconectando…"else if(state.connected)"Conectado"else"Desconectado";"__clock__"->java.text.SimpleDateFormat("HH:mm",AppText.locale).format(java.util.Date());else->state.activeProfile?.name ?: state.selectedProfile}
        return InstrumentReading(slot.parameter,slot.label.ifBlank{info.description},null,text,"",0.0,1.0,null,info)
    }
    val p=meterParameter(slot,state)
    val sourceReading=if(slot.parameter==UNIFIED_ADVANCE_KEY)unifiedAdvanceReading(state,now)
        else meterVacuumReading(slot,state,now,p?.unit ?: "mbar") ?: p?.let{state.readings[it.label]}
    val r=sourceReading?.takeIf{state.connected && ReadingFreshness.fresh(p?.label ?: slot.parameter,it.time,now) && (it.value?.isFinite()==true || (slot.style in listOf("text","lcd") && it.display.isNotBlank() && it.display!="—"))}
    val rpm=slot.parameter in listOf("Revs","0C")
    val absoluteRaw=if(rpm && state.connected && state.rpmAt>0 && now-state.rpmAt in 0..ShiftLight.MAX_AGE_MS)state.values["0C"]?.takeIf{it.isFinite() && it>=0} ?: r?.value?.takeIf{it>=0} else if(rpm)null else r?.value?.takeIf{it.isFinite()}
    val range=meterRange(p,slot,state)
    val sourceUnit=p?.unit ?: when(slot.parameter){"Revs","0C"->"rpm";"Coolant","05"->"°C";"TurboPress"->"mbar";else->""}
    val relative=meterUsesRelativePressure(slot)
    val atmosphere=meterAtmosphereMbar(state,now,slot.vacuumReferenceMbar)
    val raw=absoluteRaw?.let{if(relative)meterRelativePressure(it,sourceUnit,atmosphere.first).let{adjusted->if(slot.showVacuum)adjusted else adjusted.coerceAtLeast(0.0)}else it}
    val referenceNote=""
    fun convert(v:Double):Pair<Double,String> = when {
        state.panel.unitOverrides[p?.label ?: slot.parameter] in ParameterUnits.options(sourceUnit)->ParameterUnits.convert(v,sourceUnit,state.panel.unitOverrides.getValue(p?.label ?: slot.parameter))
        !state.celsius && sourceUnit in listOf("°C","℃")->(v*1.8+32) to "°F"
        !state.km && sourceUnit in listOf("km/h","km")->(v*.621371192) to if(sourceUnit=="km/h")"mph"else"mi"
        else->MeasurementUnits.pressure(v,sourceUnit,Tpms.pressureDisplayUnit(p?.label ?: slot.parameter,state.pressureUnit))
    }
    val value=raw?.let{convert(it).first};val unit=convert(0.0).second
    val decimals=telemetryDisplayDecimals(slot.parameter) ?: when {
        rpm || slot.parameter=="05"->0
        sourceUnit!=unit && unit in listOf("mbar","Pa")->0
        sourceUnit!=unit && sourceUnit in listOf("bar","mbar","kPa","MPa","Pa","psi")->2
        p?.kind=="integer"->0
        p?.scale==.001->3
        p?.scale==.1->1
        else->2
    }
    val text=if(slot.style in listOf("text","lcd") && (p?.kind=="text" || p?.enums?.isNotEmpty()==true || value==null))r?.display?.takeIf{it.isNotBlank()} ?: "—" else value?.let{formatTelemetryNumber(it,decimals)} ?: "—"
    fun displayedExtreme(v:Double):Double {
        val adjusted=if(relative)meterRelativePressure(v,sourceUnit,atmosphere.first).let{if(slot.showVacuum)it else it.coerceAtLeast(0.0)}else v
        return convert(adjusted).first
    }
    val observed=state.extrema[p?.label ?: slot.parameter]
    val title=slot.label.ifBlank{p?.let{parameterTitle(it,state)} ?: when(slot.parameter){"Revs","0C"->"Rotação";"Coolant","05"->"Arrefecimento";"TurboPress"->"Turbo";else->Tpms.title(slot.parameter) ?: slot.parameter}}
    return InstrumentReading(slot.parameter,title,value,text,unit,convert(range.first).first,convert(range.second).first,raw,p,observedMin=observed?.first?.let{displayedExtreme(it)},observedMax=observed?.second?.let{displayedExtreme(it)},note=referenceNote,delayed=raw!=null && now-(if(rpm)state.rpmAt else r?.time ?: now)>3000,ageSeconds=(if(rpm)state.rpmAt.takeIf{it>0}else sourceReading?.takeIf{it.value?.isFinite()==true}?.time)?.let{((now-it).coerceAtLeast(0))/1000})
}
/** Timer ticks expire quiet readings; live packets are evaluated against the current render time. */
internal fun meterFrameReadings(state:DashboardState,timerAt:Long,frameAt:Long):List<InstrumentReading> =
    state.meters.slots.map{meterReading(state,it,maxOf(timerAt,frameAt))}
internal fun instrumentReading(state:DashboardState,turbo:Boolean,now:Long)=meterReading(state,MeterSlot(if(turbo)"TurboPress"else"Coolant"),now)

@Composable internal fun MeterIconLayer(r:InstrumentReading,index:Int,slot:MeterSlot,ink:Color,modifier:Modifier=Modifier,content:@Composable ()->Unit){
    BoxWithConstraints(modifier){
        if(!slot.imageFront && slot.style !in CONFIGURABLE_RADIAL_STYLES)MeterImageLayer(slot)
        content()
        MeterReadoutLayer(r,index,slot,ink)
        if(slot.style=="custom" && slot.showRim)CustomArtworkLayer(slot.custom.overlay)
        if(slot.imageFront && slot.style!="custom")MeterImageLayer(slot)
        if(slot.showIcon){
            val size=(minOf(maxWidth,maxHeight)*(.12f*slot.iconScale)).coerceIn(8.dp,64.dp)
            val tint=MaterialTheme.colorScheme.primary
            Icon(automotiveIcon(r.key,r.parameter?.unit ?: r.unit),null,
                Modifier.offset(x=(maxWidth-size)*slot.iconX,y=(maxHeight-size)*slot.iconY).size(size).testTag("meter_icon_$index"),tint=tint)
        }
        if(slot.showExtrema && r.parameter?.enums.isNullOrEmpty() && r.parameter?.kind!="text" && (!r.key.startsWith("__") || r.key==UNIFIED_ADVANCE_KEY)){
            val labelWidth=maxWidth*.48f
            val labelHeight=with(LocalDensity.current){(slot.extremaSp*1.5f).sp.toDp()}.coerceAtMost(maxHeight)
            @Composable fun ExtremeLabel(minimum:Boolean,x:Float,y:Float,value:Double?){
                Box(Modifier.offset((maxWidth-labelWidth)*x,(maxHeight-labelHeight)*y).width(labelWidth).height(labelHeight)
                    .padding(horizontal=2.dp)
                    .testTag(if(minimum)"meter_min_$index"else"meter_max_$index"),contentAlignment=Alignment.Center){
                    CompositionLocalProvider(LocalContentColor provides ink,LocalTextStyle provides LocalTextStyle.current.copy(shadow=androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha=.8f),Offset(0f,1f),3f))){
                        PanelValue((if(minimum)"Mín "else"Máx ")+(value?.let{formatMeterScale(it,r)} ?: "—"),slot.extremaSp,Modifier.fillMaxWidth())
                    }
                }
            }
            ExtremeLabel(true,slot.minX,slot.minY,r.observedMin)
            ExtremeLabel(false,slot.maxX,slot.maxY,r.observedMax)
        }
    }
}

@Composable internal fun MeterDial(r:InstrumentReading,index:Int,ink:Color,active:Color,diameter:Dp,style:String="arc",slot:MeterSlot=MeterSlot("Revs")) {
    if(slot.parameter==G_FORCE_KEY){GForceLiveMeter(index,ink,active,diameter,slot,r.note=="g_demo");return}
    PlainMeterDial(r,index,ink,active,diameter,style,slot)
}
@Composable internal fun PlainMeterDial(r:InstrumentReading,index:Int,ink:Color,active:Color,diameter:Dp,style:String,slot:MeterSlot){
    MeterIconLayer(r,index,slot,ink,Modifier.size(diameter)){BoxWithConstraints(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){MeterDialBody(r,index,ink,active,minOf(maxWidth,maxHeight).coerceAtLeast(1.dp),style,slot.copy(showValue=false,showUnit=false,showAge=false))}}
}
@Composable private fun MeterDialBody(r:InstrumentReading,index:Int,ink:Color,active:Color,diameter:Dp,style:String="arc",slot:MeterSlot=MeterSlot("Revs")) {
    if(style in CONFIGURABLE_RADIAL_STYLES){ConfigurableMeterDial(r,index,ink,active,diameter,slot);return}
    if(style in GAME_METER_STYLES){GameMeterDial(r,index,ink,active,diameter,style,slot);return}
    if(style=="sport"){
        SportMeterDial(r,index,active,diameter,slot)
        return
    }
    if(style=="classic") { ClassicMeterDial(r,index,active,diameter,slot);return }
    if(style in listOf("text","lcd")) { TextMeterDisplay(r,index,slot,ink,active,Modifier.size(diameter),style=="lcd");return }
    val scale=LocalDensity.current.fontScale.coerceAtLeast(1f)
    val numberPaint=remember(ink){android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.rgb((ink.red*255).toInt(),(ink.green*255).toInt(),(ink.blue*255).toInt());textAlign=android.graphics.Paint.Align.CENTER}}
    val fraction=r.value?.let{((it-r.min)/(r.max-r.min)).coerceIn(0.0,1.0).toFloat()}
    Box(Modifier.size(diameter).testTag("gauge_$index"),contentAlignment=Alignment.Center) {
        Canvas(Modifier.fillMaxSize().semantics {
            contentDescription=AppText.text(r.title);stateDescription=r.text+" "+r.unit
            if(fraction!=null)progressBarRangeInfo=ProgressBarRangeInfo(fraction,0f..1f)
        }) {
            val stroke=(size.minDimension*.025f).coerceIn(3.dp.toPx(),8.dp.toPx())*slot.thickness
            val radius=(size.minDimension-stroke)/2-4.dp.toPx()
            if(style=="segments" && radius>0){
                val origin=Offset(center.x-radius,center.y-radius);val area=Size(radius*2,radius*2)
                repeat(24){i->drawArc(if(fraction!=null && i<24*fraction)active else ink.copy(alpha=.16f),135f+i*11.25f,8f,false,origin,area,style=Stroke(stroke*2,cap=StrokeCap.Butt))}
            }
            if(style in listOf("needle","numbered") && radius>0){
                repeat(31){i->val a=(135+i*9)*kotlin.math.PI/180;val outer=Offset(center.x+radius*kotlin.math.cos(a).toFloat(),center.y+radius*kotlin.math.sin(a).toFloat());val inner=Offset(center.x+radius*.9f*kotlin.math.cos(a).toFloat(),center.y+radius*.9f*kotlin.math.sin(a).toFloat());drawLine(ink.copy(alpha=.5f),inner,outer,2.dp.toPx())}
                if(fraction!=null && slot.indicator!="fill"){val a=(135+270*fraction)*kotlin.math.PI/180;drawLine(active,center,Offset(center.x+radius*.8f*kotlin.math.cos(a).toFloat(),center.y+radius*.8f*kotlin.math.sin(a).toFloat()),3.dp.toPx());drawCircle(active,5.dp.toPx(),center)}
            }
            if(style=="neon" && radius>0){
                val origin=Offset(center.x-radius,center.y-radius);val area=Size(radius*2,radius*2)
                if(fraction!=null && fraction>0){drawArc(active.copy(alpha=.13f),135f,270*fraction,false,origin,area,style=Stroke(stroke*4,cap=StrokeCap.Round));drawArc(active.copy(alpha=.3f),135f,270*fraction,false,origin,area,style=Stroke(stroke*2,cap=StrokeCap.Round))}
            }
            if(style=="minimal" && fraction!=null && radius>0){
                val a=(135+270*fraction)*kotlin.math.PI/180
                drawCircle(active,stroke*1.4f,Offset(center.x+radius*kotlin.math.cos(a).toFloat(),center.y+radius*kotlin.math.sin(a).toFloat()))
            }
            if(style=="bar"){
                if(meterFillVisible(slot) && fraction!=null && fraction>0)drawRoundRect(active.copy(alpha=1f),Offset(8.dp.toPx(),size.height*.78f),Size((size.width-16.dp.toPx())*fraction,stroke*2))
            }
            if(style in listOf("needle","numbered") && slot.indicator in listOf("fill","both") && fraction!=null && radius>0)drawArc(active,135f,270f*fraction,false,center-Offset(radius,radius),Size(radius*2,radius*2),style=Stroke(stroke*2))
            if(style=="bar" && meterNeedleVisible(slot) && fraction!=null){val x=8.dp.toPx()+(size.width-16.dp.toPx())*fraction;drawLine(active,Offset(x,size.height*.78f-stroke),Offset(x,size.height*.78f+stroke*3),stroke/2)}
            if(style=="numbered" && radius>0){
                val paint=numberPaint.apply{textSize=size.minDimension*.055f*slot.scaleSize}
                repeat(7){i->val a=(135+i*45)*kotlin.math.PI/180;val n=r.min+(r.max-r.min)*i/6;drawContext.canvas.nativeCanvas.drawText(formatMeterScale(n,r),center.x+radius*.76f*kotlin.math.cos(a).toFloat(),center.y+radius*.76f*kotlin.math.sin(a).toFloat()+paint.textSize*.35f,paint)}
            }
            if(style in listOf("arc","semicircle","minimal","neon") && radius>0){val origin=Offset(center.x-radius,center.y-radius);val area=Size(radius*2,radius*2)
                drawArc(ink.copy(alpha=.16f),if(style=="semicircle")180f else 135f,if(style=="semicircle")180f else 270f,false,origin,area,style=Stroke(stroke,cap=StrokeCap.Round))
                if(fraction!=null && fraction>0){drawArc(ink.copy(alpha=.5f),if(style=="semicircle")180f else 135f,(if(style=="semicircle")180f else 270f)*fraction,false,origin,area,style=Stroke(stroke+1.dp.toPx(),cap=StrokeCap.Round));drawArc(active,if(style=="semicircle")180f else 135f,(if(style=="semicircle")180f else 270f)*fraction,false,origin,area,style=Stroke(stroke,cap=StrokeCap.Round))}
            }
        }
        CompositionLocalProvider(LocalContentColor provides (if(style=="digital")if(active.luminance()<.18f)androidx.compose.ui.graphics.lerp(active,ink,.45f)else active else ink)){Column(Modifier.fillMaxWidth(.72f),horizontalAlignment=Alignment.CenterHorizontally){
            if(slot.showValue)ExpressiveValue320(r.text,if(slot.valueSp>0)slot.valueSp else (diameter.value*.25f/scale).toInt().coerceIn(16,116),Modifier.widthIn(max=diameter*.72f).testTag("gauge_value_$index"),((r.value ?: r.min)-r.min).toFloat()/(r.max-r.min).toFloat().coerceAtLeast(.001f))
            if(slot.showUnit)Text(r.unit,color=ink.copy(alpha=.8f),fontSize=slot.unitSp.sp,lineHeight=(slot.unitSp+3).sp)
            if(slot.showAge)Text(r.ageSeconds?.let{if(r.delayed)"${it}s · leitura antiga"else"${it}s"} ?: "Sem leitura",fontSize=9.sp,lineHeight=12.sp,color=ink.copy(alpha=.6f))
        }}
    }
}
@Composable internal fun MeterGroup(indices:List<Int>,readings:List<InstrumentReading>,colors:List<Color>,ink:Color,diameter:Dp,modifier:Modifier=Modifier,slots:List<MeterSlot> = List(3){MeterSlot("Revs")},landscape:Boolean=false) {
    Column(modifier,verticalArrangement=Arrangement.spacedBy(8.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(12.dp)){indices.forEach{i->Box(Modifier.weight((if(landscape)if(i==1)1.85f else .75f else 1f)*slots[i].size).fillMaxHeight(),contentAlignment=Alignment.BottomCenter){Text(if(slots[i].showTitle)readings[i].title else "",Modifier.fillMaxWidth().testTag("gauge_title_$i"),color=ink,fontSize=slots[i].titleSp.sp,lineHeight=(slots[i].titleSp+4).sp,textAlign=TextAlign.Center)}}}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically){indices.forEach{i->Box(Modifier.weight((if(landscape)if(i==1)1.85f else .75f else 1f)*slots[i].size),contentAlignment=Alignment.Center){MeterDial(readings[i],i,ink,colors[i],diameter*slots[i].size*(if(landscape)if(i==1)1.85f else .75f else 1f),slots[i].style,slots[i])}}}
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){indices.forEach{i->val r=readings[i];Text(if(slots[i].showScale)"${formatMeterScale(r.min,r)} – ${formatMeterScale(r.max,r)} ${r.unit}"else "",Modifier.weight((if(landscape)if(i==1)1.85f else .75f else 1f)*slots[i].size),fontSize=11.sp,lineHeight=14.sp,color=ink.copy(alpha=.65f),textAlign=TextAlign.Center)}}
    }
}
internal fun formatMeterScale(v:Double,r:InstrumentReading?=null):String {
    r?.key?.let{telemetryDisplayDecimals(it)}?.let{return formatTelemetryNumber(v,it)}
    return if(v%1.0==0.0)v.toLong().toString()else String.format(AppText.locale,"%.2f",v).trimEnd('0').trimEnd(',', '.')
}

internal fun meterPreviewReading(state:DashboardState,slot:MeterSlot,timerAt:Long,frameAt:Long)=meterReading(state,slot,maxOf(timerAt,frameAt))
