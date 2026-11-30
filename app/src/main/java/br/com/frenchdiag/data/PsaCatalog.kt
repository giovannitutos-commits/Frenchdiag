package br.com.frenchdiag.data

import android.content.Context
import org.json.JSONArray
import java.util.zip.GZIPInputStream

data class PsaParam(val label:String,val description:String,val command:String,val unit:String,
    val start:Int,val end:Int,val kind:String,val style:String,val scale:Double,val limit:Int,val offset:Int,
    val transform:Int,val enums:Map<Int,String>,val shift:Int,val mask:Int,val frequency:Int)
data class PsaProfile(val name:String,val category:Int,val parameters:List<PsaParam>) {
    val usable:List<PsaParam> by lazy { parameters.filter { it.label!="ECU" } }
}
data class Reading(val value:Double?,val display:String,val time:Long,val acquiredAt:Long=System.currentTimeMillis(),val quality:String=if(value!=null)"valid"else if(display.isNotBlank() && display!="—")"text"else"unavailable")
data class PsaAction(val name:String,val tip:String,val start:String,val stop:String,val poll:String,
    val response:String,val running:String,val stopped:String,val results:List<String>,val condition:Int)
data class PsaFault(val code:String,val status:String,val description:String,val detail:String,val rawCode:String="",val subtype:String="") {
    val fullCode:String get()=if(subtype.isBlank())code else "$code-$subtype"
}

class PsaCatalog(private val context:Context) {
    private fun text(name:String)=GZIPInputStream(context.assets.open("psa/$name.bin")).bufferedReader().use{it.readText()}
    val profiles:List<PsaProfile> by lazy {
        val array=JSONArray(text("profiles.json"))
        (0 until array.length()).map { i->
            val p=array.getJSONObject(i);val items=p.getJSONArray("parameters")
            PsaProfile(p.getString("name"),p.getInt("category"),(0 until items.length()).map { j->
                val a=items.getJSONObject(j);val enums=a.optJSONObject("enum")
                PsaParam(a.getString("label"),a.getString("description"),a.getString("command"),a.getString("unit"),
                    a.getInt("start"),a.getInt("end"),a.getString("kind"),a.getString("style"),a.getDouble("scale"),
                    a.getInt("limit"),a.getInt("offset"),a.getInt("transform"),
                    enums?.keys()?.asSequence()?.associate { it.toInt() to enums.getString(it) } ?: emptyMap(),
                    a.getInt("shift"),a.getInt("mask"),a.getInt("frequency"))
            })
        } + Tpms.profile
    }
    val actions:Map<String,List<PsaAction>> by lazy {
        val rows=JSONArray(text("actions.json"))
        (0 until rows.length()).associate { index->
            val row=rows.getJSONObject(index);val a=row.getJSONArray("actions")
            row.getString("profile") to (0 until a.length()).map { j->
                val v=a.getJSONObject(j);val results=v.getJSONArray("results")
                PsaAction(v.getString("name"),v.getString("tip"),v.getString("start"),v.getString("stop"),v.getString("poll"),
                    v.getString("response"),v.getString("running"),v.getString("stopped"),
                    (0 until results.length()).map{results.getString(it)},v.getInt("condition"))
            }
        }
    }
    fun withLearning(profile:PsaProfile):PsaProfile {
        if(profile.name!="EDC17C10_BR2")return profile
        val a=JSONArray(text("learning.json"))
        val params=(0 until a.length()).map{j->val p=a.getJSONObject(j)
            PsaParam(p.getString("label"),p.getString("description"),p.getString("command"),p.getString("unit"),
                p.getInt("start"),p.getInt("end"),p.getString("kind"),p.getString("style"),p.getDouble("scale"),p.getInt("limit"),
                p.getInt("offset"),0,emptyMap(),0,0,10)
        }
        return profile.copy(parameters=profile.parameters+params)
    }
    private val ids by lazy {
        val a=JSONArray(text("identification.json"))
        (0 until a.length()).groupBy({a.getJSONArray(it).getString(0)},{a.getJSONArray(it).getString(1)}).mapValues{it.value.toSet()}
    }
    fun identify(candidates:List<String>,category:Int):PsaProfile? {
        val valid=profiles.filter {it.category==category}.map{it.name}.toSet()
        val matches=candidates.filter{it.isNotBlank() && it.any{c->c!='F'}}.flatMap {ids[it.uppercase().trimStart('0').ifEmpty{"0"}].orEmpty()}.filter{it in valid}.distinct()
        check(matches.size<=1){"Identificação ambígua: ${matches.joinToString()}. Escolha o perfil manualmente."}
        return profiles.firstOrNull{it.name==matches.firstOrNull()}
    }
    fun faultDefinitions(profile:String):Map<Int,Pair<String,String>> = try {
        text("$profile.dtc").lineSequence().mapNotNull { line->
            val a=line.split(';');if(a.size<4)null else a[1].trim().toIntOrNull(16)?.let {it to (a[2] to a[3])}
        }.toMap()
    } catch(_:Exception){emptyMap()}
}

fun title(label:String):String=mapOf(
    "TurboInstr" to "Turbo solicitado", "OilPressInstr" to "Óleo: pressão solicitada", "OilPress" to "Pressão do óleo",
    "AirCPress" to "Pressão do ar-condicionado", "Gear" to "Marcha", "FuelLevel" to "Combustível",
    "ExternalTemp" to "Temperatura externa", "AirFlowInstr" to "Fluxo de ar solicitado",
    "IntakeAirPressInstr" to "Admissão: pressão solicitada", "IntakeAirPress" to "Pressão de admissão",
    "ThrottleAngleInstr" to "Borboleta solicitada", "ThrottleAngle" to "Ângulo da borboleta",
    "AirManifold" to "Temperatura do coletor", "FuelTemp" to "Temperatura do combustível",
    "LowFuelPress" to "Baixa pressão combustível", "InjFlow" to "Quantidade injetada",
    "FuelFlowReg" to "Regulador combustível", "Turbopress" to "Pressão do turbo",
    "AlternatorLoad" to "Carga do alternador", "Revs" to "Rotação", "Coolant" to "Arrefecimento", "Speed" to "Velocidade", "Battery" to "Tensão",
    "FAPpressure" to "Pressão diferencial FAP", "FAPtemp" to "Temperatura do FAP", "FAPsoot" to "Fuligem no FAP",
    "LastRegen" to "Desde a regeneração", "Avg10regen" to "Média de regenerações", "FAPlifeLeft" to "Vida estimada do FAP",
    "FAPcinder" to "Cinzas no FAP", "FAPAdditiveRemain" to "Aditivo restante", "FAPAdditiveVol" to "Volume de aditivo",
    "FAPdeposits" to "Depósitos no FAP", "FAP life" to "Distância com o FAP", "REGEN" to "Regeneração ativa",
    "GearA" to "Seletor P/R/N/D", "GearB" to "Marcha engatada", "AutoSelector" to "Seletor P/R/N/D", "GearPos" to "Marcha engatada", "GearOil" to "Óleo do câmbio", "GearLever" to "Posição da alavanca",
    "OilTemp" to "Temperatura do óleo", "FuelPress" to "Pressão de combustível", "FuelPressInstr" to "Pressão solicitada",
    "AirFlow" to "Fluxo de ar", "AirTemp" to "Temperatura de admissão", "EGRpos" to "Posição da EGR",
    "EGRposInstr" to "EGR solicitada", "TurboPress" to "Pressão do turbo", "TurboPressInstr" to "Turbo solicitado",
    "Throttle" to "Borboleta", "CL" to "Embreagem", "BR" to "Freio", "OIL" to "Indicador de óleo",
    "EQUIP" to "Consumidores de regeneração"
)[label] ?: label
