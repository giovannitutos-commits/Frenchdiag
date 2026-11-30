package br.com.frenchdiag.data

import org.json.JSONArray
import org.json.JSONObject

data class RpmColor(val rpm:Int,val color:String):java.io.Serializable
data class FullShiftSettings(val target:Int=6000,val zones:List<RpmColor> = listOf(RpmColor(0,"#00695C"),RpmColor(3000,"#1565C0"),RpmColor(4500,"#F9A825"),RpmColor(5500,"#EF6C00")),
    val maxColor:String="#C62828",val sound:Boolean=true,val vibration:Boolean=false,val soundUri:String=""):java.io.Serializable
object FullShift {
    /** Preserve ordered color bands proportionally when the shared shift target changes. */
    fun withTarget(s:FullShiftSettings,target:Int):FullShiftSettings {
        val bounded=target.coerceIn(500,12000)
        if(s.target==bounded)return s
        var previous=-1
        val zones=s.zones.mapIndexed{i,z->
            val scaled=if(i==0)0 else (z.rpm.toDouble()*bounded/s.target.coerceAtLeast(1)).toInt().coerceIn(previous+1,bounded-(s.zones.size-i))
            previous=scaled;z.copy(rpm=scaled)
        }
        return s.copy(target=bounded,zones=zones)
    }

    fun valid(s:FullShiftSettings):Boolean=s.target in 500..12000 && s.zones.isNotEmpty() && s.zones.size<=8 && s.zones.first().rpm==0 &&
        s.zones.all{it.rpm in 0 until s.target && colorValid(it.color)} && s.zones.zipWithNext().all{(a,b)->a.rpm<b.rpm} && colorValid(s.maxColor)
    fun colorValid(color:String)=Regex("#[0-9a-fA-F]{6}").matches(color)
    fun color(s:FullShiftSettings,rpm:Double?,time:Long,now:Long,latched:Boolean=false):String? {
        if(rpm==null || !rpm.isFinite() || rpm<0 || time<=0 || now-time !in 0..ShiftLight.MAX_AGE_MS)return null
        if(rpm>=s.target || latched && rpm>=s.target-100)return s.maxColor
        return s.zones.lastOrNull{rpm>=it.rpm}?.color
    }
    fun encode(s:FullShiftSettings)=JSONObject().apply {
        put("target",s.target);put("maxColor",s.maxColor);put("sound",s.sound);put("vibration",s.vibration);put("soundUri",s.soundUri)
        put("zones",JSONArray().apply{s.zones.forEach{put(JSONObject().put("rpm",it.rpm).put("color",it.color))}})
    }.toString()
    fun decode(raw:String?,fallbackTarget:Int=6000):FullShiftSettings {
        val fallback=FullShiftSettings(target=fallbackTarget.coerceIn(500,12000)).let{s->s.copy(zones=s.zones.filter{it.rpm<s.target})}
        return try {
            if(raw==null)return fallback
            val j=JSONObject(raw);val a=j.getJSONArray("zones")
            FullShiftSettings(j.getInt("target"),(0 until a.length()).map{val v=a.getJSONObject(it);RpmColor(v.getInt("rpm"),v.getString("color"))},j.getString("maxColor"),j.optBoolean("sound",true),j.optBoolean("vibration"),j.optString("soundUri")).takeIf(::valid) ?: fallback
        }catch(_:Exception){fallback}
    }
}
