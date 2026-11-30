package br.com.frenchdiag.data

import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class TracePoint(val at:Long,val value:Double?)
data class ExchangeResult(val at:Long,val duration:Long,val usable:Boolean,val timeout:Boolean=false)
data class ConnectionHealth(val exchanges:List<ExchangeResult> = emptyList(),val attempts:Int=0,val failures:Int=0,val timeouts:Int=0,val invalidGroups:Int=0)
data class AlarmEvent(val id:String,val profile:String,val simulated:Boolean,val parameter:String,val unit:String,
    val below:Boolean,val limit:Double,val started:Long,val updated:Long,val durationMs:Long,val initial:Double,val extreme:Double,val last:Double,
    val ended:Long?=null,val reason:String="",val context:Map<String,Double> = emptyMap(),val contextUnits:Map<String,String> = emptyMap())

class AlarmHistoryStore(file:File) {
    private val atomic=AtomicFile(file)
    @Synchronized fun load():List<AlarmEvent> {
        if(!atomic.baseFile.exists() && !File(atomic.baseFile.path+".bak").exists())return emptyList()
        val a=JSONArray(atomic.openRead().bufferedReader().use{it.readText()})
        return (0 until a.length()).map{i->val j=a.getJSONObject(i);val c=j.optJSONObject("context")
            AlarmEvent(j.getString("id"),j.getString("profile"),j.getBoolean("simulated"),j.getString("parameter"),j.getString("unit"),j.getBoolean("below"),j.getDouble("limit"),j.getLong("started"),j.getLong("updated"),j.getLong("durationMs"),j.getDouble("initial"),j.getDouble("extreme"),j.getDouble("last"),if(j.isNull("ended"))null else j.getLong("ended"),j.optString("reason"),c?.keys()?.asSequence()?.associate{it to c.getDouble(it)}.orEmpty(),j.optJSONObject("contextUnits")?.let{u->u.keys().asSequence().associate{it to u.getString(it)}}.orEmpty())
        }.takeLast(500)
    }
    @Synchronized fun save(events:List<AlarmEvent>) {
        val a=JSONArray();events.takeLast(500).forEach{e->a.put(JSONObject().apply {
            put("id",e.id);put("profile",e.profile);put("simulated",e.simulated);put("parameter",e.parameter);put("unit",e.unit);put("below",e.below);put("limit",e.limit)
            put("started",e.started);put("updated",e.updated);put("durationMs",e.durationMs);put("initial",e.initial);put("extreme",e.extreme);put("last",e.last);put("ended",e.ended ?: JSONObject.NULL);put("reason",e.reason);put("context",JSONObject(e.context));put("contextUnits",JSONObject(e.contextUnits))
        })}
        val out=atomic.startWrite()
        try{out.write(a.toString().toByteArray(Charsets.UTF_8));atomic.finishWrite(out)}catch(e:Exception){atomic.failWrite(out);throw e}
    }
}

/** Monotonic timing for event duration; wall time only for the displayed date. */
class AlarmRecorder(previous:List<AlarmEvent> = emptyList()) {
    var events=previous.map{if(it.ended==null)it.copy(ended=it.updated,reason="Aplicativo interrompido")else it}.takeLast(500);private set
    private data class Active(val id:String,val mono:Long,val signature:String)
    private val active=mutableMapOf<String,Active>()
    fun update(profile:String,simulated:Boolean,rules:Map<String,AlarmRule>,readings:Map<String,Reading>,units:Map<String,String>,connected:Boolean,now:Long,wall:Long,shift:Boolean=false) {
        val work=events.toMutableList()
        for(key in (active.keys+rules.keys).toSet()) {
            val rule=rules[key];val old=active[key]
            val signature="$profile:$simulated:${rule?.limit}:${rule?.below}:${rule?.hysteresis}"
            val reading=readings[key];val shiftKey=key=="__shift__"
            val fresh=reading?.value?.let{it.isFinite() && now-reading.time in 0..(ReadingFreshness.limit(key))}==true
            val matches=old!=null && old.signature==signature
            val on=if(shiftKey)rule?.enabled==true && connected && shift && fresh && (reading!!.value!!>=rule.limit-(if(matches)100 else 0))
                else rule!=null && AlarmEvaluator.active(rule,reading,connected,now,matches,key)
            if(old!=null && (!on || !matches)) {
                val i=work.indexOfFirst{it.id==old.id}
                if(i>=0)work[i]=work[i].copy(ended=wall,updated=wall,durationMs=(now-old.mono).coerceAtLeast(0),reason=when{!connected->"Desconectado";rule==null || !rule.enabled->"Alarme desativado";!matches->"Configuração alterada";!fresh->"Leitura vencida/ausente";else->"Rearmado"})
                active.remove(key)
            }
            if(on) {
                val value=reading!!.value!!
                val current=active[key]
                if(current==null) {
                    val e=AlarmEvent(UUID.randomUUID().toString(),profile,simulated,key,units[key].orEmpty(),rule!!.below,rule.limit,wall,wall,0,value,value,value,
                        context=readings.filter{(k,r)->k!="__shift__" && r.value?.isFinite()==true && ReadingFreshness.fresh(k,r.time,now)}.entries.sortedBy{if(it.key==key)0 else 1}.take(16).associate{it.key to it.value.value!!}).let{event->event.copy(contextUnits=units.filterKeys{it in event.context})}
                    work+=e;active[key]=Active(e.id,now,signature)
                }else {
                    val i=work.indexOfFirst{it.id==current.id};if(i>=0){val e=work[i];work[i]=e.copy(updated=wall,durationMs=(now-current.mono).coerceAtLeast(0),last=value,extreme=if(e.below)minOf(e.extreme,value)else maxOf(e.extreme,value))}
                }
            }
        }
        val liveIds=active.values.map{it.id}.toSet()
        val live=work.filter{it.id in liveIds}
        events=(live+work.filter{it.id !in liveIds}.takeLast((500-live.size).coerceAtLeast(0))).sortedBy{it.started}
    }
    fun clear(){events=events.filter{it.ended==null}}
}

object PlotSeries {
    fun append(series:Map<String,List<TracePoint>>,readings:Map<String,Reading>):Map<String,List<TracePoint>> {
        val result=series.toMutableMap()
        readings.forEach{(key,r)->val old=result[key].orEmpty();if(old.lastOrNull()?.at!=r.time)result[key]=(old+TracePoint(r.time,r.value?.takeIf{it.isFinite()})).takeLast(600)}
        return result
    }
    fun segments(points:List<TracePoint>,start:Long,end:Long):List<List<TracePoint>> {
        val result=mutableListOf<MutableList<TracePoint>>();var previous:TracePoint?=null
        for(p in points.filter{it.at in start..end}) {
            if(p.value==null){previous=null;continue}
            if(previous==null || p.at-previous.at>15000)result+=mutableListOf<TracePoint>()
            result.last()+=p;previous=p
        }
        return result
    }
}
