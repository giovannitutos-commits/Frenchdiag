package br.com.frenchdiag.data

import org.json.JSONObject

data class AlarmBorderBands(val low:Double,val high:Double,val lowColor:String="#FFFFFF",val idealColor:String="#00C853",val highColor:String="#FF3B30"):java.io.Serializable
object AlarmBorderBandsCodec {
    fun valid(b:AlarmBorderBands)=b.low.isFinite() && b.high.isFinite() && b.low<b.high && listOf(b.lowColor,b.idealColor,b.highColor).all{FullShift.colorValid(it)}
    fun encode(b:AlarmBorderBands?):Any=b?.takeIf{valid(it)}?.let{JSONObject().put("low",it.low).put("high",it.high).put("lowColor",AppearanceCodec.normalizeHex(it.lowColor)).put("idealColor",AppearanceCodec.normalizeHex(it.idealColor)).put("highColor",AppearanceCodec.normalizeHex(it.highColor))} ?: JSONObject.NULL
    fun decode(j:JSONObject?):AlarmBorderBands?=j?.let{AlarmBorderBands(it.optDouble("low",Double.NaN),it.optDouble("high",Double.NaN),it.optString("lowColor","#FFFFFF"),it.optString("idealColor","#00C853"),it.optString("highColor","#FF3B30"))}?.takeIf{valid(it)}
}
/** Colors use original sensor units. Alarm sound/history retain their own threshold and hysteresis. */
fun parameterBorderColor(key:String,state:DashboardState,now:Long):String? {
    val rule=state.panel.alarms[key] ?: return null
    val reading=state.readings[key] ?: return null
    val value=reading.value?.takeIf{it.isFinite()} ?: return null
    if(!rule.enabled || !rule.visual || rule.visualStyle!="BORDER" || !state.connected || !ReadingFreshness.fresh(key,reading.time,now))return null
    rule.borderBands?.takeIf{AlarmBorderBandsCodec.valid(it)}?.let{b->return AppearanceCodec.normalizeHex(when{value<b.low->b.lowColor;value>b.high->b.highColor;else->b.idealColor})}
    val latched=state.alarmEvents.any{it.parameter==key && it.ended==null && it.profile==(state.activeProfile?.name ?: state.selectedProfile)}
    return if(AlarmEvaluator.active(rule,reading,true,now,latched,key))AppearanceCodec.normalizeHex(rule.borderColor) else null
}
fun parameterBorderAlarm(key:String,state:DashboardState,now:Long)=parameterBorderColor(key,state,now)!=null
