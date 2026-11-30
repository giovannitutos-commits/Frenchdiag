package br.com.frenchdiag.data

import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.round

data class MeterBackground(val image: String, val fit: String, val dim: Float) {
    fun valid() = image.length <= 1400000 && fit in listOf("CROP", "FIT") && dim.isFinite() && dim in 0f..1f
}

/** Additive test preferences. Existing panel/layout/alarm settings keep their codecs. */
data class ExperienceConfig(val night:String="OFF",val nightStart:Int=19,val nightEnd:Int=6,val lux:Float=15f,
 val grid:Boolean=true,val guides:Boolean=true,val gridPercent:Int=5,val edgeAlerts:Boolean=true,val voice:Boolean=false,val duck:Boolean=true,
 val trigger:Boolean=false,val triggerKind:String="PEDAL",val pedal:Double=80.0,val boost:Double=1.0,val retard:Double=-3.0,val tailSeconds:Int=5,val maxSeconds:Int=120,
 val pipKeys:List<String> = emptyList(),val tpmsDropPsi:Double=3.0,val meterBackground:String="",val meterBackgroundFit:String="CROP",val meterBackgroundDim:Float=.35f,val haptics:Boolean=true,val peakHaptics:Boolean=false,val panelBackground:String="",val panelBackgroundFit:String="CROP",val panelBackgroundDim:Float=.35f,val panelGlass:Boolean=false,val panelOpacity:Float=.45f,val landscapeMeterBackground:MeterBackground?=null) {
 fun valid()=(landscapeMeterBackground?.valid() != false) && panelBackground.length<=1400000 && panelBackgroundFit in listOf("CROP","FIT") && panelBackgroundDim.isFinite() && panelBackgroundDim in 0f..1f && panelOpacity.isFinite() && panelOpacity in .05f..1f && meterBackground.length<=1400000 && meterBackgroundFit in listOf("CROP","FIT") && meterBackgroundDim.isFinite() && meterBackgroundDim in 0f..1f && night in listOf("OFF","ON","TIME","LIGHT") && nightStart in 0..23 && nightEnd in 0..23 && lux.isFinite() && lux in 1f..500f && gridPercent in 1..20 && pedal.isFinite() && pedal in 0.0..100.0 && boost.isFinite() && boost in -1.0..10.0 && retard.isFinite() && retard in -40.0..0.0 && tailSeconds in 1..60 && maxSeconds in 10..1800 && triggerKind in listOf("PEDAL","BOOST","RETARD","ANY") && pipKeys.size<=3 && tpmsDropPsi.isFinite() && tpmsDropPsi in .5..20.0
}
fun ExperienceConfig.forMeterBackground(landscape: Boolean): ExperienceConfig {
    val background = landscapeMeterBackground
    return if (landscape && background != null) copy(
        meterBackground = background.image, meterBackgroundFit = background.fit, meterBackgroundDim = background.dim
    ) else this
}

fun ExperienceConfig.withMeterBackground(edited: ExperienceConfig, landscape: Boolean): ExperienceConfig {
    val next = MeterBackground(edited.meterBackground, edited.meterBackgroundFit, edited.meterBackgroundDim)
    return if (landscape) copy(landscapeMeterBackground = next) else copy(
        meterBackground = next.image, meterBackgroundFit = next.fit, meterBackgroundDim = next.dim,
        landscapeMeterBackground = landscapeMeterBackground ?: MeterBackground(meterBackground, meterBackgroundFit, meterBackgroundDim)
    )
}

object ExperienceCodec {
 fun encode(c:ExperienceConfig):String {require(c.valid());return JSONObject().apply{
  c.landscapeMeterBackground?.let { put("landscapeMeterBackground", JSONObject().put("image", it.image).put("fit", it.fit).put("dim", it.dim.toDouble())) }
  put("panelBackground",c.panelBackground);put("panelBackgroundFit",c.panelBackgroundFit);put("panelBackgroundDim",c.panelBackgroundDim.toDouble());put("panelGlass",c.panelGlass);put("panelOpacity",c.panelOpacity.toDouble());put("haptics",c.haptics);put("peakHaptics",c.peakHaptics);put("meterBackground",c.meterBackground);put("meterBackgroundFit",c.meterBackgroundFit);put("meterBackgroundDim",c.meterBackgroundDim.toDouble());put("night",c.night);put("nightStart",c.nightStart);put("nightEnd",c.nightEnd);put("lux",c.lux.toDouble());put("grid",c.grid);put("guides",c.guides);put("gridPercent",c.gridPercent);put("edgeAlerts",c.edgeAlerts);put("voice",c.voice);put("duck",c.duck);put("trigger",c.trigger);put("triggerKind",c.triggerKind);put("pedal",c.pedal);put("boost",c.boost);put("retard",c.retard);put("tailSeconds",c.tailSeconds);put("maxSeconds",c.maxSeconds);put("pipKeys",org.json.JSONArray(c.pipKeys));put("tpmsDropPsi",c.tpmsDropPsi)
 }.toString()}
 fun decode(raw:String?):ExperienceConfig=runCatching{val j=JSONObject(raw ?: "{}");ExperienceConfig(j.optString("night","OFF"),j.optInt("nightStart",19),j.optInt("nightEnd",6),j.optDouble("lux",15.0).toFloat(),j.optBoolean("grid",true),j.optBoolean("guides",true),j.optInt("gridPercent",5),j.optBoolean("edgeAlerts",true),j.optBoolean("voice"),j.optBoolean("duck",true),j.optBoolean("trigger"),j.optString("triggerKind","PEDAL"),j.optDouble("pedal",80.0),j.optDouble("boost",1.0),j.optDouble("retard",-3.0),j.optInt("tailSeconds",5),j.optInt("maxSeconds",120),j.optJSONArray("pipKeys")?.let{a->(0 until a.length()).map{a.getString(it)}}.orEmpty(),j.optDouble("tpmsDropPsi",3.0),j.optString("meterBackground",""),j.optString("meterBackgroundFit","CROP"),j.optDouble("meterBackgroundDim",.35).toFloat(),j.optBoolean("haptics",true),j.optBoolean("peakHaptics",false),j.optString("panelBackground",""),j.optString("panelBackgroundFit","CROP"),j.optDouble("panelBackgroundDim",.35).toFloat(),j.optBoolean("panelGlass",false),j.optDouble("panelOpacity",.45).toFloat(),j.optJSONObject("landscapeMeterBackground")?.let { MeterBackground(it.optString("image"),it.optString("fit","CROP"),it.optDouble("dim",.35).toFloat()) }).also{require(it.valid())}}.getOrDefault(ExperienceConfig())
}
fun nightHours(hour:Int,start:Int,end:Int)=if(start==end)true else if(start<end)hour in start until end else hour>=start || hour<end

fun nearestMeterGridLine(value: Float, step: Float): Float {
    val line = (round(value / step) * step).coerceIn(0f, 1f)
    return if (1f - value < abs(line - value)) 1f else line
}

fun ExperienceConfig.meterGridPosition(value: Float): Float =
    if (grid) nearestMeterGridLine(value, gridPercent / 100f) else value

/** Snap in board coordinates (not travel coordinates), with neighbor edges/centres taking priority. */
fun snapMeter(p:MeterPlacement,others:List<MeterPlacement>,step:Float=.05f,tolerance:Float=.012f):MeterPlacement {
 fun axis(position:Float,size:Float,neighbors:List<Pair<Float,Float>>):Float {
  val left=position*(1-size);val candidates=mutableListOf(nearestMeterGridLine(left,step))
  for((n,w) in neighbors){val x=n*(1-w);for(target in listOf(x,x+w/2,x+w))for(own in listOf(0f,size/2,size))candidates+=target-own}
  val nearest=candidates.filter{it in 0f..(1-size)}.minByOrNull{abs(it-left)}
  val value=if(nearest!=null && abs(nearest-left)<=tolerance)nearest else left
  return if(size>=1f)0f else (value/(1-size)).coerceIn(0f,1f)
 }
 return p.copy(x=axis(p.x,p.width,others.map{it.x to it.width}),y=axis(p.y,p.height,others.map{it.y to it.height}))
}

data class BufferedTelemetry(val wall:Long,val mono:Long,val profile:String,val rows:Map<PsaParam,Reading>)
data class TriggerDecision(val start:List<BufferedTelemetry> = emptyList(),val stop:Boolean=false)
/** A monotonic five-second pre-roll; never relabels an old sensor reading as newly acquired. */
class AutoLogTrigger {
 private val buffer=ArrayDeque<BufferedTelemetry>();private var active=false;private var started=0L;private var lastHit=0L;private var blockedUntilClear=false
 fun reset(){buffer.clear();active=false;blockedUntilClear=false}
 fun accept(frame:BufferedTelemetry,hit:Boolean,c:ExperienceConfig):TriggerDecision {
  if(!c.trigger){reset();return TriggerDecision()}
  while(buffer.isNotEmpty() && frame.mono-buffer.first().mono>5000)buffer.removeFirst()
  if(!active){buffer.addLast(frame);while(buffer.size>100)buffer.removeFirst()
   if(!hit){blockedUntilClear=false;return TriggerDecision()}
   if(blockedUntilClear)return TriggerDecision()
   active=true;started=frame.mono;lastHit=frame.mono;val pre=buffer.toList();buffer.clear();return TriggerDecision(start=pre)
  }
  if(hit)lastHit=frame.mono
  if(frame.mono-lastHit>=c.tailSeconds*1000L || frame.mono-started>=c.maxSeconds*1000L){active=false;blockedUntilClear=hit;return TriggerDecision(stop=true)}
  return TriggerDecision()
 }
}
fun triggerDependencies(s:DashboardState):Set<String> {
 if(!s.experience.trigger)return emptySet()
 val available=panelParameters(s).map{it.label}.toSet()
 val keys=when(s.experience.triggerKind){"PEDAL"->setOf("AccelPedalPos","49","4A","5A");"BOOST"->setOf("TurboPress","0B","AtmosphPress","33");"RETARD"->advanceCorrectionParameters(s).map{it.label}.toSet();else->setOf("AccelPedalPos","49","4A","5A","TurboPress","0B","AtmosphPress","33")+advanceCorrectionParameters(s).map{it.label}}
 return keys.intersect(available)
}
fun autoTriggerHit(s:DashboardState,now:Long):Boolean {
 fun fresh(k:String)=s.readings[k]?.takeIf{s.connected && it.quality !in listOf("stale","invalid","unavailable") && ReadingFreshness.fresh(k,it.time,now)}?.value
 val c=s.experience
 val pedal=listOf("AccelPedalPos","49","4A","5A").firstNotNullOfOrNull(::fresh)?.let{it>c.pedal} ?: false
 val p=panelParameters(s).firstOrNull{it.label in listOf("TurboPress","0B")}
 val boost=p?.let{a->fresh(a.label)?.let{v->MeasurementUnits.pressure(meterRelativePressure(v,a.unit,meterAtmosphereMbar(s,now,1013.25).first),a.unit,"bar").first>c.boost}} ?: false
 val retard=advanceCorrectionParameters(s).mapNotNull{fresh(it.label)}.minOrNull()?.let{it<c.retard} ?: false
 return when(c.triggerKind){"PEDAL"->pedal;"BOOST"->boost;"RETARD"->retard;else->pedal || boost || retard}
}
object TerminalPolicy {
 fun normalize(raw:String):String {require(raw.length in 1..128 && raw.none{it=='\r' || it=='\n'}){"Envie um único comando, sem quebras de linha."};val c=raw.uppercase(java.util.Locale.ROOT).replace(" ","");require(c.matches(Regex("AT[A-Z0-9@]+|[0-9A-F]+"))){"Comando inválido."};require(c.startsWith("AT") || c.length%2==0);return c}
 fun readOnly(c:String)=c in setOf("ATI","ATRV","ATDP","ATDPN","AT@1","ATCS") || !c.startsWith("AT") && c.take(2) in setOf("01","02","03","07","09","0A","19","21","22","23")
}

/** Monotonic observations only. A single low first reading never counts as a rapid drop. */
class TpmsDrop320 {
 private val observations=mutableMapOf<String,ArrayDeque<Pair<Long,Double>>>();private val last=mutableMapOf<String,Long>()
 fun reset(){observations.clear();last.clear()}
 fun sample(key:String,r:Reading?,now:Long,threshold:Double):Boolean {
  val value=r?.value?.takeIf{it.isFinite() && it>0 && r.quality !in listOf("stale","invalid","unavailable") && now-r.time in 0..59999} ?: return false
  if(r.time<(last[key] ?: Long.MIN_VALUE))return false
  val q=observations.getOrPut(key){ArrayDeque()}
  while(q.isNotEmpty() && now-q.first().first>30000)q.removeFirst()
  if(r.time>(last[key] ?: Long.MIN_VALUE)){q.addLast(r.time to value);last[key]=r.time}
  return q.size>1 && q.maxOf{it.second}-value>=threshold
 }
}

fun triggerSettingsChanged(a:ExperienceConfig,b:ExperienceConfig)=a.trigger!=b.trigger || a.triggerKind!=b.triggerKind || a.pedal!=b.pedal || a.boost!=b.boost || a.retard!=b.retard || a.tailSeconds!=b.tailSeconds || a.maxSeconds!=b.maxSeconds
