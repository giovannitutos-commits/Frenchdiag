package br.com.frenchdiag.data

import org.json.JSONObject

data class DtcAlertSettings(val monitor:Boolean=true,val sound:Boolean=true,val vibration:Boolean=false,val tone:String="builtin:double",val volume:Float=.7f)
data class DtcEvent(val id:Long,val codes:List<String>,val at:Long)
object DtcSettingsCodec {
    fun encode(s:DtcAlertSettings)=JSONObject().put("monitor",s.monitor).put("sound",s.sound).put("vibration",s.vibration).put("tone",s.tone).put("volume",s.volume.toDouble()).toString()
    fun decode(raw:String?):DtcAlertSettings=try {
        val j=JSONObject(raw ?: "{}");val volume=j.optDouble("volume",.7)
        DtcAlertSettings(j.optBoolean("monitor",true),j.optBoolean("sound",true),j.optBoolean("vibration",false),j.optString("tone","builtin:double"),if(volume.isFinite())volume.toFloat().coerceIn(0f,1f)else .7f)
    }catch(_:Exception){DtcAlertSettings()}
}
/** Connection-local baseline: archived codes on arrival do not sound like new failures. */
internal class DtcMonitor(now:Long) {
    var nextAt=now+2000;private set
    private var failures=0
    private var initialized=false
    private val seen=mutableSetOf<String>()
    fun due(now:Long)=now>=nextAt
    fun success(codes:List<String>,now:Long):List<String> {
        val fresh=if(initialized)codes.distinct().filter{it !in seen}else emptyList()
        seen.addAll(codes);initialized=true;failures=0;nextAt=now+10000
        return fresh
    }
    fun failed(now:Long){failures=(failures+1).coerceAtMost(3);nextAt=now+minOf(60000L,10000L shl failures)}
    fun requestNow(now:Long){nextAt=now}
    fun cleared(now:Long,retainedCodes:List<String> = emptyList()){initialized=true;seen.clear();seen.addAll(retainedCodes);failures=0;nextAt=now+2000}
    companion object {
        fun command(profile:PsaProfile?,uds:Boolean):String=profile?.usable?.firstOrNull{it.command.startsWith("19") || it.command.startsWith("17")}?.command ?: if(profile==null)"03"else if(uds)"190226"else"17FF00"
    }
}
