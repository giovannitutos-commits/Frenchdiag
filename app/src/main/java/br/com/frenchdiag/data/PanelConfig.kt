package br.com.frenchdiag.data

import org.json.JSONObject

/** Values and thresholds are always stored in the ECU's original units. */
data class AlarmRule(val enabled:Boolean=false,val limit:Double=100.0,val below:Boolean=false,
    val hysteresis:Double=2.0,val sound:Boolean=true,val visual:Boolean=true,val repeatSeconds:Int=10,val vibration:Boolean=false,val soundUri:String="",val visualStyle:String="MESSAGE",val borderColor:String="#FF3B30",val borderBands:AlarmBorderBands?=null):java.io.Serializable
data class PanelConfig(val columns:Int=2,val fontSize:Int=16,val sizes:Map<String,Int> = emptyMap(),
    val alarms:Map<String,AlarmRule> = emptyMap(),val showUnits:Boolean=true,
    val showExtrema:Boolean=true,val styles:Map<String,String> = emptyMap(),val textSizes:Map<String,Int> = emptyMap(),
    val spans:Map<String,Int> = emptyMap(),val extremaVisible:Map<String,Boolean> = emptyMap(),val ranges:Map<String,PanelRange> = emptyMap(),val dense:Boolean=true,val shiftPosition:Int=-1,val shortLabels:Boolean=true,val widePanel:Boolean=false,val landscape:PanelConfig?=null,val landscapePinned:List<String>?=null,val landscapeFormats:Map<String,String>?=null,val unitOverrides:Map<String,String> = emptyMap(),val sizeLocks:Set<String> = emptySet(),val vacuumEnabled:Map<String,Boolean> = emptyMap(),val separateGrid:Boolean=false):java.io.Serializable
data class PanelRange(val min:Double=0.0,val max:Double=100.0):java.io.Serializable
object PanelCodec {
    fun encode(config:PanelConfig):String=JSONObject().apply {
        if(config.separateGrid)put("separateGrid",true)
        put("vacuumEnabled",JSONObject(config.vacuumEnabled));put("sizeLocks",org.json.JSONArray(config.sizeLocks.sorted()));put("unitOverrides",JSONObject(config.unitOverrides));put("landscape",config.landscape?.let{JSONObject(encode(it.copy(landscape=null,landscapePinned=null,landscapeFormats=null)))})
        put("landscapePinned",config.landscapePinned?.let{org.json.JSONArray(it)});put("landscapeFormats",config.landscapeFormats?.let{JSONObject(it)})
        put("shortLabels",config.shortLabels);put("widePanel",config.widePanel);put("columns",config.columns);put("fontSize",config.fontSize);put("showUnits",config.showUnits)
        put("shiftPosition",config.shiftPosition);put("dense",config.dense);put("showExtrema",config.showExtrema)
        put("styles",JSONObject(config.styles));put("textSizes",JSONObject(config.textSizes));put("spans",JSONObject(config.spans));put("extremaVisible",JSONObject(config.extremaVisible))
        put("ranges",JSONObject().apply{config.ranges.forEach{(k,v)->put(k,JSONObject().put("min",v.min).put("max",v.max))}})
        put("sizes",JSONObject().apply{config.sizes.forEach{(key,value)->put(key,value)}})
        put("alarms",JSONObject().apply{config.alarms.forEach{(key,r)->put(key,JSONObject().apply {
            put("enabled",r.enabled);put("limit",r.limit);put("below",r.below);put("hysteresis",r.hysteresis)
            put("borderColor",AppearanceCodec.normalizeHex(r.borderColor) ?: "#FF3B30");put("borderBands",AlarmBorderBandsCodec.encode(r.borderBands));put("visualStyle",r.visualStyle.takeIf{it in setOf("MESSAGE","BORDER")} ?: "MESSAGE");put("sound",r.sound);put("visual",r.visual);put("repeatSeconds",r.repeatSeconds);put("vibration",r.vibration);put("soundUri",r.soundUri)
        })}})
    }.toString()
    fun decode(raw:String?):PanelConfig=decodeInternal(raw,false)
    internal fun decodeWithoutSizeMigration(raw:String?):PanelConfig=decodeInternal(raw,false,false)
    private fun decodeInternal(raw:String?,nested:Boolean,migrate:Boolean=true):PanelConfig=try {
        val j=JSONObject(raw ?: "{}");val sizes=j.optJSONObject("sizes");val alarms=j.optJSONObject("alarms")
        fun ints(name:String,low:Int,high:Int):Map<String,Int> {val o=j.optJSONObject(name) ?: return emptyMap();return o.keys().asSequence().associate{it to o.optInt(it,low).coerceIn(low,high)}}
        val styles=j.optJSONObject("styles");val visible=j.optJSONObject("extremaVisible");val ranges=j.optJSONObject("ranges")
        PanelConfig(j.optInt("columns",2).coerceIn(2,16),j.optInt("fontSize",16).coerceIn(12,40),
            sizes?.keys()?.asSequence()?.associate{it to sizes.optInt(it,1).coerceIn(1,3)}.orEmpty(),
            alarms?.keys()?.asSequence()?.mapNotNull {key->val r=alarms.getJSONObject(key);val limit=r.optDouble("limit",Double.NaN)
                if(!limit.isFinite())null else key to AlarmRule(r.optBoolean("enabled"),limit,r.optBoolean("below"),
                    r.optDouble("hysteresis",2.0).takeIf{it.isFinite() && it>=0} ?: 2.0,r.optBoolean("sound",true),
                    r.optBoolean("visual",true),r.optInt("repeatSeconds",10).coerceIn(3,60),r.optBoolean("vibration"),r.optString("soundUri"),r.optString("visualStyle","MESSAGE").takeIf{it in setOf("MESSAGE","BORDER")} ?: "MESSAGE",AppearanceCodec.normalizeHex(r.optString("borderColor","#FF3B30")) ?: "#FF3B30",AlarmBorderBandsCodec.decode(r.optJSONObject("borderBands")))
            }?.toMap().orEmpty(),j.optBoolean("showUnits",true),j.optBoolean("showExtrema",true),
            styles?.keys()?.asSequence()?.mapNotNull{k->styles.optString(k).takeIf{it in listOf("card","bar","text")}?.let{k to it}}?.toMap().orEmpty(),
            ints("textSizes",12,48),ints("spans",1,16),visible?.keys()?.asSequence()?.associate{it to visible.optBoolean(it,true)}.orEmpty(),
            ranges?.keys()?.asSequence()?.mapNotNull{k->val o=ranges.optJSONObject(k);val a=o?.optDouble("min",Double.NaN) ?: Double.NaN;val b=o?.optDouble("max",Double.NaN) ?: Double.NaN;if(a.isFinite() && b.isFinite() && b>a)k to PanelRange(a,b) else null}?.toMap().orEmpty(),j.optBoolean("dense",true),j.optInt("shiftPosition",-1).coerceIn(-1,10000),j.optBoolean("shortLabels",true),j.optBoolean("widePanel",false),
            if(nested)null else j.optJSONObject("landscape")?.let{decodeInternal(it.toString(),true,migrate)},
            j.optJSONArray("landscapePinned")?.let{a->(0 until a.length()).map{a.getString(it)}},
            j.optJSONObject("landscapeFormats")?.let{o->o.keys().asSequence().associateWith{o.getString(it)}},j.optJSONObject("unitOverrides")?.let{o->o.keys().asSequence().associateWith{o.getString(it)}}.orEmpty()).let{config->
            // Existing individually customized parameters are protected on upgrade.
            val locks=if(j.has("sizeLocks"))j.optJSONArray("sizeLocks")?.let{a->(0 until a.length()).map{a.optString(it)}.filter{it.isNotBlank()}.toSet()}.orEmpty()
                else if(migrate)config.textSizes.keys+config.sizes.keys else emptySet()
            locks.fold(config.copy(vacuumEnabled=j.optJSONObject("vacuumEnabled")?.let{o->o.keys().asSequence().associateWith{o.getBoolean(it)}}.orEmpty(),separateGrid=j.optBoolean("separateGrid"))){next,key->next.withSizeLocked(key,true)}
        }
    }catch(_:Exception){PanelConfig()}
}
object AlarmEvaluator {
    const val FRESH_MS=ReadingFreshness.NORMAL_MS
    fun active(rule:AlarmRule,reading:Reading?,connected:Boolean,now:Long,wasActive:Boolean,key:String=""):Boolean {
        val v=reading?.value ?: return false
        if(!rule.enabled || !connected || !v.isFinite() || !ReadingFreshness.fresh(key,reading.time,now))return false
        return if(rule.below) {if(wasActive)v<rule.limit+rule.hysteresis else v<rule.limit}
        else {if(wasActive)v>rule.limit-rule.hysteresis else v>rule.limit}
    }
}
fun panelParameters(state:DashboardState):List<PsaParam> {
    val base=(state.activeProfile ?: state.profiles.firstOrNull{it.name==state.selectedProfile})?.usable
        ?: if(state.selectedProfile=="OBD-II")metrics.map{PsaParam(it.id,it.hint,"01${it.id}",it.unit,0,0,"double","text",1.0,it.max.toInt(),0,0,emptyMap(),0,0,1)} else emptyList()
    return base
}
fun parameterTitle(p:PsaParam):String {
    if(p.label==FREE_IMAGE_KEY || p.label==G_FORCE_KEY || p.label==UNIFIED_ADVANCE_KEY || METER_INFO_PARAMETERS.any{it.label==p.label})return p.description
    friendlyParameterTitle(p.label)?.let{return it}
    Tpms.title(p.label)?.let{return it}
    if(p.enums.values.containsAll(setOf("P","R","N","D")))return "Seletor P/R/N/D"
    Regex("Inj\\.([1-4])Time").matchEntire(p.label)?.let{return "Injeção ${it.groupValues[1]}"}
    Regex("Cyl\\.([1-4])Adv(Corr)?").matchEntire(p.label)?.let{return if(it.groupValues[2].isBlank())"Avanço ${it.groupValues[1]}"else"Correção ${it.groupValues[1]}"}
    return mapOf("KnockSensor" to "Detonação", "KnockSensorThr" to "Limite detonação", "AirCPress" to "Pressão A/C", "OilPressInstr" to "Óleo solicitado", "IntakeAirPressInstr" to "Admissão solicitada")[p.label]
        ?: metrics.firstOrNull{it.id==p.label}?.title ?: title(p.label)
}

/** A selector title identifies a live, confirmed signal rather than the capabilities of an offline profile. */
fun parameterTitle(p:PsaParam,state:DashboardState):String =
    if(p.enums.values.containsAll(setOf("P","R","N","D"))) {
        if(state.connected && state.transmissionAutomatic)"Seletor P/R/N/D" else "Marcha"
    } else parameterTitle(p)

/** Only valid numeric samples participate; a missing sample is never interpreted as zero. */
object PanelExtrema {
    fun update(previous:Map<String,Pair<Double,Double>>,samples:Map<String,Reading>):Map<String,Pair<Double,Double>> {
        val result=previous.toMutableMap()
        samples.forEach{(key,r)->r.value?.takeIf{it.isFinite()}?.let{v->val old=result[key];result[key]=minOf(old?.first ?: v,v) to maxOf(old?.second ?: v,v)}}
        return result
    }
}
fun panelStyle(p:PsaParam,config:PanelConfig,formats:Map<String,String>):String=config.styles[p.label] ?: when {
    formats[p.label]=="progress"->"bar"
    p.label in listOf("Revs","0C","TurboInstr","TurboPress","OilPressInstr","OilPress")->"bar"
    p.label in listOf("Battery","Coolant","AirCPress","Speed","AirManifold","AirTemp","OilTemp","AtmosphPress","FuelPress","42","05","0D","0F")->"card"
    else->"text"
}

/** An explicit layout preset; measurements, chosen views and alarms stay unchanged. */
fun PanelConfig.moreReadings()=withGlobalValueSize(16).copy(dense=true,columns=columns.coerceIn(2,16))

const val PANEL_SHIFTLIGHT="__panel_shiftlight__"
fun referencePanelOrder(available:List<PsaParam>,selected:List<String>):List<String> {
    if(selected.isEmpty())return emptyList()
    val front=listOf("Battery","42","Coolant","05","AirCPress","Speed","0D","AirManifold","AirTemp","0F","OilTemp","AtmosphPress","FuelPress")
    return (front.filter{k->available.any{it.label==k}}+available.filter{it.label in selected && it.label !in front}.map{it.label}).distinct()
}
fun PanelConfig.referenceCompact(available:List<PsaParam>)=moreReadings().copy(showExtrema=false,styles=available.associate{it.label to panelStyle(it,PanelConfig(),emptyMap())})

/** Apply the new starting layout once; later manual choices are never overwritten. */
internal fun migrateCompactPanelLayout(prefs:android.content.SharedPreferences) {
    if(prefs.getBoolean("compact_layout_v5_applied",false))return
    val edit=prefs.edit()
    prefs.all.forEach{(key,value)->
        if(key.startsWith("panel_") && value is String)edit.putString(key,PanelCodec.encode(PanelCodec.decode(value).copy(columns=2).moreReadings()))
    }
    edit.putBoolean("compact_layout_v5_applied",true).apply()
}
