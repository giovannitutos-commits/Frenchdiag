package br.com.frenchdiag.data
import org.json.JSONObject

data class AutoTarget(val kind:String,val name:String="",val address:String="",val host:String="",val port:Int=0) {
    fun valid()=when(kind){"bluetooth"->Regex("([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}").matches(address);"wifi"->host.isNotBlank() && port in 1..65535;else->false}
    fun label()=if(kind=="wifi")"Wi-Fi · $host:$port"else"Bluetooth · ${name.ifBlank{"ELM327"}}"
}
object AutoTargetCodec {
    fun encode(t:AutoTarget)=JSONObject().put("kind",t.kind).put("name",t.name).put("address",t.address).put("host",t.host).put("port",t.port).toString()
    fun decode(raw:String?):AutoTarget?=try{val j=JSONObject(raw ?: "{}");AutoTarget(j.getString("kind"),j.optString("name"),j.optString("address"),j.optString("host"),j.optInt("port")).takeIf{it.valid()}}catch(_:Exception){null}
}
/** One attempt per foreground opening; a disconnect and a configuration change aren't new openings. */
class AutoOpenGate {
    private var attempted=false
    fun take(enabled:Boolean,target:AutoTarget?,busy:Boolean):Boolean {
        if(attempted)return false
        attempted=true
        return enabled && target?.valid()==true && !busy
    }
    fun suppress(){attempted=true}
    fun background(){attempted=false}
}
