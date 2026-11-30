package br.com.frenchdiag.data

import org.json.JSONArray
import org.json.JSONObject

data class MeterColor(val start:Double,val color:String):java.io.Serializable
data class MeterSlot(val parameter:String,val min:Double?=null,val max:Double?=null,val colors:List<MeterColor> = emptyList(),val maxColor:String?=null,val style:String="arc",val size:Float=1f,val showTitle:Boolean=true,val showScale:Boolean=true,val valueSp:Int=0,val titleSp:Int=14,val unitSp:Int=13,val thickness:Float=1f,val showVacuum:Boolean=false,val vacuumReferenceMbar:Double=1013.25,val portraitPlacement:MeterPlacement?=null,val landscapePlacement:MeterPlacement?=null,val label:String="",val showUnit:Boolean=true,val showAge:Boolean=false,val showIcon:Boolean=true,val iconX:Float=.5f,val iconY:Float=.18f,val iconScale:Float=1f,val showExtrema:Boolean=true,val minX:Float=0f,val minY:Float=.94f,val maxX:Float=1f,val maxY:Float=.94f,val extremaSp:Int=10,val minPortrait:MeterExtremaPosition?=null,val maxPortrait:MeterExtremaPosition?=null,val minLandscape:MeterExtremaPosition?=null,val maxLandscape:MeterExtremaPosition?=null,val indicator:String="auto",val imageData:String="",val imageFront:Boolean=false,val imageScale:Float=1f,val imageX:Float=.5f,val imageY:Float=.5f,val imageAlpha:Float=1f,val scaleSize:Float=1f,val pointCount:Int=9,val minorTicks:Int=4,val segmentCount:Int=24,val scalePoints:List<Double> =emptyList(),val showTicks:Boolean=true,val showNumbers:Boolean=true,val showValue:Boolean=true,val showFace:Boolean=true,val showRim:Boolean=true,val showTrack:Boolean=true,val showStatus:Boolean=true,val showThemeLogo:Boolean=true,val valuePosition:MeterExtremaPosition?=null,val unitPosition:MeterExtremaPosition?=null,val custom:MeterCustom=MeterCustom()):java.io.Serializable
data class MeterSettings(val slots:List<MeterSlot> = listOf(MeterSlot("Revs"),MeterSlot("Coolant"),MeterSlot("TurboPress")),val landscapeSlots:List<MeterSlot>?=null):java.io.Serializable
object MeterCodec {
    fun valid(s:MeterSettings):Boolean=validSingle(s) && (s.landscapeSlots==null || validSingle(MeterSettings(s.landscapeSlots)))
    private fun validSingle(s:MeterSettings)=s.slots.size in 0..MAX_METER_WIDGETS && s.slots.sumOf{it.imageData.length.toLong()+it.custom.background.data.length+it.custom.needle.data.length+it.custom.overlay.data.length}<=36L*1024*1024 && s.slots.all { p ->
        p.custom.valid() && (p.valuePosition==null || p.valuePosition.valid()) && (p.unitPosition==null || p.unitPosition.valid()) && meterScaleValid(p) && p.indicator in listOf("auto","needle","fill","both","none") && p.imageData.length<=1400000 && listOf(p.imageScale,p.scaleSize,p.imageX,p.imageY,p.imageAlpha).all{it.isFinite()} && p.imageScale in .1f..2f && p.scaleSize in .5f..2f && p.imageX in 0f..1f && p.imageY in 0f..1f && p.imageAlpha in 0f..1f && listOf(p.minPortrait,p.maxPortrait,p.minLandscape,p.maxLandscape).all{it==null || it.valid()} && p.minX.isFinite() && p.minX in 0f..1f && p.minY.isFinite() && p.minY in 0f..1f && p.maxX.isFinite() && p.maxX in 0f..1f && p.maxY.isFinite() && p.maxY in 0f..1f && p.extremaSp in 8..24 && p.iconX.isFinite() && p.iconX in 0f..1f && p.iconY.isFinite() && p.iconY in 0f..1f && p.iconScale.isFinite() && p.iconScale in .6f..2f && p.label.length<=80 && (p.portraitPlacement==null || p.portraitPlacement.valid()) && (p.landscapePlacement==null || p.landscapePlacement.valid()) && (!p.showVacuum || meterSupportsVacuum(p.parameter)) && p.vacuumReferenceMbar.isFinite() && p.vacuumReferenceMbar in 300.0..1200.0 && p.valueSp in 0..160 && (p.valueSp==0 || p.valueSp>=12) && p.titleSp in 8..32 && p.unitSp in 8..32 && p.thickness.isFinite() && p.thickness in .5f..3f && p.style in METER_STYLES.map{it.first} && p.size.isFinite() && p.size in .6f..1.4f && p.parameter.isNotBlank() && (p.maxColor==null || FullShift.colorValid(p.maxColor)) &&
        if(p.min==null || p.max==null) p.min==null && p.max==null && p.colors.isEmpty()
        else p.min.isFinite() && p.max.isFinite() && p.max>p.min && p.colors.size in 1..8 && p.colors.first().start==p.min &&
            p.colors.all{it.start.isFinite() && it.start>=p.min && it.start<p.max && FullShift.colorValid(it.color)} && p.colors.zipWithNext().all{(a,b)->a.start<b.start}
    }
    fun encode(s:MeterSettings):String=if(s.landscapeSlots!=null)JSONObject().put("portrait",JSONArray(encode(s.copy(landscapeSlots=null)))).put("landscape",JSONArray(encode(MeterSettings(s.landscapeSlots)))).toString()else JSONArray().apply{s.slots.forEach{p->put(JSONObject().put("valuePosition",p.valuePosition?.json() ?: JSONObject.NULL).put("unitPosition",p.unitPosition?.json() ?: JSONObject.NULL).put("custom",p.custom.json()).put("pointCount",p.pointCount).put("minorTicks",p.minorTicks).put("segmentCount",p.segmentCount).put("scalePoints",JSONArray(p.scalePoints)).put("showTicks",p.showTicks).put("showNumbers",p.showNumbers).put("showValue",p.showValue).put("showFace",p.showFace).put("showRim",p.showRim).put("showTrack",p.showTrack).put("showStatus",p.showStatus).put("showThemeLogo",p.showThemeLogo).put("indicator",p.indicator).put("imageData",p.imageData).put("imageFront",p.imageFront).put("imageScale",p.imageScale).put("imageX",p.imageX).put("imageY",p.imageY).put("imageAlpha",p.imageAlpha).put("scaleSize",p.scaleSize).put("portraitPlacement",p.portraitPlacement?.json() ?: JSONObject.NULL).put("landscapePlacement",p.landscapePlacement?.json() ?: JSONObject.NULL).put("label",p.label).put("showUnit",p.showUnit).put("showAge",p.showAge).put("showIcon",p.showIcon).put("iconX",p.iconX).put("iconY",p.iconY).put("iconScale",p.iconScale).put("showExtrema",p.showExtrema).put("minX",p.minX).put("minY",p.minY).put("maxX",p.maxX).put("maxY",p.maxY).put("extremaSp",p.extremaSp).put("minPortrait",p.minPortrait?.json() ?: JSONObject.NULL).put("maxPortrait",p.maxPortrait?.json() ?: JSONObject.NULL).put("minLandscape",p.minLandscape?.json() ?: JSONObject.NULL).put("maxLandscape",p.maxLandscape?.json() ?: JSONObject.NULL).put("showVacuum",p.showVacuum).put("vacuumReferenceMbar",p.vacuumReferenceMbar).put("valueSp",p.valueSp).put("titleSp",p.titleSp).put("unitSp",p.unitSp).put("thickness",p.thickness).put("style",p.style).put("size",p.size).put("showTitle",p.showTitle).put("showScale",p.showScale).put("parameter",p.parameter).put("min",p.min).put("max",p.max).put("maxColor",p.maxColor).put("colors",JSONArray().apply{p.colors.forEach{put(JSONObject().put("start",it.start).put("color",it.color))}}))}}.toString()
    fun decodeStrict(raw:String):MeterSettings {
        val tokenizer=org.json.JSONTokener(raw);val parsed=tokenizer.nextValue();require((parsed is JSONArray || parsed is JSONObject) && tokenizer.nextClean()=='\u0000'){"Layout inválido"}
        return decode(raw,true)
    }
    fun decode(raw:String?,strict:Boolean=false):MeterSettings {
        if(raw==null)return MeterSettings()
        return try {
        if(raw.trimStart().startsWith("{")){val obj=JSONObject(raw);require(obj.length()==2);val p=decodeStrict(obj.getJSONArray("portrait").toString());val l=decodeStrict(obj.getJSONArray("landscape").toString());require(p.landscapeSlots==null && l.landscapeSlots==null);return p.copy(landscapeSlots=l.slots).also{require(valid(it))}}
        val a=JSONArray(raw ?: "[]");require(a.length() in 0..MAX_METER_WIDGETS)
        MeterSettings((0 until a.length()).map{i->val p=a.getJSONObject(i);val c=p.getJSONArray("colors");require(c.length()<=8)
            MeterSlot(p.getString("parameter"),if(p.isNull("min"))null else p.getDouble("min"),if(p.isNull("max"))null else p.getDouble("max"),(0 until c.length()).map{j->val v=c.getJSONObject(j);MeterColor(v.getDouble("start"),v.getString("color"))},if(p.isNull("maxColor"))null else p.getString("maxColor"),p.optString("style","arc"),p.optDouble("size",1.0).toFloat(),p.optBoolean("showTitle",true),p.optBoolean("showScale",true),p.optInt("valueSp",0),p.optInt("titleSp",14),p.optInt("unitSp",13),p.optDouble("thickness",1.0).toFloat(),p.optBoolean("showVacuum",false),p.optDouble("vacuumReferenceMbar",1013.25),MeterPlacement.decode(p.optJSONObject("portraitPlacement")),MeterPlacement.decode(p.optJSONObject("landscapePlacement")),p.optString("label",""),p.optBoolean("showUnit",true),p.optBoolean("showAge",false),p.optBoolean("showIcon",true),p.optDouble("iconX",.5).toFloat(),p.optDouble("iconY",.18).toFloat(),p.optDouble("iconScale",1.0).toFloat(),p.optBoolean("showExtrema",true),p.optDouble("minX",0.0).toFloat(),p.optDouble("minY",.94).toFloat(),p.optDouble("maxX",1.0).toFloat(),p.optDouble("maxY",.94).toFloat(),p.optInt("extremaSp",10),MeterExtremaPosition.decode(p.optJSONObject("minPortrait")),MeterExtremaPosition.decode(p.optJSONObject("maxPortrait")),MeterExtremaPosition.decode(p.optJSONObject("minLandscape")),MeterExtremaPosition.decode(p.optJSONObject("maxLandscape")),p.optString("indicator","auto"),p.optString("imageData",""),p.optBoolean("imageFront",false),p.optDouble("imageScale",1.0).toFloat(),p.optDouble("imageX",.5).toFloat(),p.optDouble("imageY",.5).toFloat(),p.optDouble("imageAlpha",1.0).toFloat(),p.optDouble("scaleSize",1.0).toFloat(),p.optInt("pointCount",9),p.optInt("minorTicks",4),p.optInt("segmentCount",24),p.optJSONArray("scalePoints")?.let{a->require(a.length()<=25);(0 until a.length()).map{a.getDouble(it)}} ?: emptyList(),p.optBoolean("showTicks",true),p.optBoolean("showNumbers",true),p.optBoolean("showValue",true),p.optBoolean("showFace",true),p.optBoolean("showRim",true),p.optBoolean("showTrack",true),p.optBoolean("showStatus",true),p.optBoolean("showThemeLogo",true),MeterExtremaPosition.decode(p.optJSONObject("valuePosition")),MeterExtremaPosition.decode(p.optJSONObject("unitPosition")),MeterCustom.decode(p.optJSONObject("custom")))
        }).also{require(valid(it)){"Configuração de manômetro inválida"}}
    }catch(e:Exception){if(strict)throw e else MeterSettings()}
    }
}
fun meterSelectable(p:PsaParam)=p.kind!="text" && p.enums.isEmpty() && p.style !in listOf("indicator","learning")
fun meterParameter(slot:MeterSlot,state:DashboardState):PsaParam? {
    if(slot.parameter==FREE_IMAGE_KEY)return FREE_IMAGE_PARAMETER
    if(slot.parameter==G_FORCE_KEY)return G_FORCE_PARAMETER
    if(slot.parameter==UNIFIED_ADVANCE_KEY)return UNIFIED_ADVANCE_PARAMETER
    METER_INFO_PARAMETERS.firstOrNull{it.label==slot.parameter}?.let{return it}
    val aliases=when(slot.parameter){"Revs","0C"->listOf("Revs","0C");"Coolant","05"->listOf("Coolant","05");else->listOf(slot.parameter)}
    return panelParameters(state).firstOrNull{(it.label in aliases || (meterIsBoostPressure(slot.parameter) && it.label.equals(slot.parameter,true))) && (slot.style in listOf("text","lcd") || meterSelectable(it))}
}
fun meterRange(p:PsaParam?,slot:MeterSlot,state:DashboardState):Pair<Double,Double> {
    if(slot.min!=null && slot.max!=null)return slot.min to slot.max
    if(slot.parameter==G_FORCE_KEY)return 0.0 to (if(slot.style=="g_force")1.0 else 2.0)
    if(slot.parameter==UNIFIED_ADVANCE_KEY)return -30.0 to 30.0
    if(meterUsesRelativePressure(slot)){
        val unit=p?.unit ?: "mbar"
        return MeasurementUnits.pressure(if(slot.showVacuum)-1000.0 else 0.0,"mbar",unit).first to MeasurementUnits.pressure(2000.0,"mbar",unit).first
    }
    val high=when {
        slot.parameter in listOf("Revs","0C")->state.fullShift.target.toDouble()
        slot.parameter in listOf("Coolant","05")->140.0
        slot.parameter=="TurboPress" && p==null->3000.0
        p?.unit in listOf("°C","℃")->150.0
        p?.label in listOf("Battery","42")->16.0
        p?.unit=="km/h"->240.0
        p?.unit in listOf("bar","mbar","kPa","MPa","Pa","psi")->when(p?.unit){"bar"->3.0;"mbar"->3000.0;"kPa"->300.0;"MPa"->.3;"Pa"->300000.0;else->43.51}
        p?.unit=="mV"->1000.0
        p!=null && p.limit>0->p.limit.toDouble()
        else->100.0
    }
    return 0.0 to high
}
fun meterBandColor(slot:MeterSlot,raw:Double?,maximum:Double?=slot.max):String? {
    if(raw==null || !raw.isFinite())return null
    if(maximum!=null && raw>=maximum && slot.maxColor!=null)return slot.maxColor
    return slot.colors.lastOrNull{raw>=it.start}?.color ?: slot.colors.firstOrNull()?.color
}
