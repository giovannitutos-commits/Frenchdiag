package br.com.frenchdiag.data
import android.content.SharedPreferences
import android.os.SystemClock
import org.json.JSONObject

data class LearningWorkflow(val profile:String,val action:String,val before:Map<String,String>,val after:Map<String,String> = emptyMap(),val phase:String="baseline",val acknowledgedAt:Long=0,val ignitionOffAt:Long=0,val offElapsed:Long=0) {
    fun canReconnect(now:Long=SystemClock.elapsedRealtime())=phase=="ignition_off" && now>=offElapsed && now-offElapsed>=30000
}
class LearningWorkflowStore(private val preferences:SharedPreferences) {
    fun load():LearningWorkflow?=try {
        preferences.getString("workflow",null)?.let{raw->val o=JSONObject(raw)
            fun map(key:String):Map<String,String> {val m=o.optJSONObject(key) ?: return emptyMap();return m.keys().asSequence().associateWith{m.getString(it)}}
            LearningWorkflow(o.getString("profile"),o.getString("action"),map("before"),map("after"),o.getString("phase"),o.optLong("acknowledgedAt"),o.optLong("ignitionOffAt"),o.optLong("offElapsed"))
        }
    }catch(_:Exception){null}
    fun save(w:LearningWorkflow) {check(preferences.edit().putString("workflow",JSONObject().put("profile",w.profile).put("action",w.action).put("before",JSONObject(w.before)).put("after",JSONObject(w.after)).put("phase",w.phase).put("acknowledgedAt",w.acknowledgedAt).put("ignitionOffAt",w.ignitionOffAt).put("offElapsed",w.offElapsed).toString()).commit()){"Não foi possível salvar o acompanhamento do aprendizado."}}
}
