package br.com.frenchdiag.data

/** Exact eight definitions from the user's PID TPMS PSI.csv. No ECU writes or routines. */
object Tpms {
    const val PROFILE="TPMS_6AF"
    const val CATEGORY=9
    private data class Definition(val key:String,val did:String,val wheel:String,val short:String,val pressure:Boolean)
    private val definitions=listOf(
        Definition("P_FLpressure","22D610","dianteiro esquerdo","D.E.",true),
        Definition("P_FRpressure","22D60F","dianteiro direito","D.D.",true),
        Definition("P_RLpressure","22D612","traseiro esquerdo","T.E.",true),
        Definition("P_RRpressure","22D611","traseiro direito","T.D.",true),
        Definition("P_FLtemperature","22D60E","dianteiro esquerdo","D.E.",false),
        Definition("P_FRtemperature","22D60D","dianteiro direito","D.D.",false),
        Definition("P_RLtemperature","22D60C","traseiro esquerdo","T.E.",false),
        Definition("P_RRtemperature","22D60B","traseiro direito","T.D.",false))
    fun pressureDisplayUnit(key:String,selected:String)=if(definitions.any{it.key==key && it.pressure})"psi"else selected
    val keys:Set<String> = definitions.map{it.key}.toSet()
    val profile=PsaProfile(PROFILE,CATEGORY,definitions.map{d->PsaParam(d.key,
        "${if(d.pressure)"Pressão"else"Temperatura"} do pneu ${d.wheel}. PID ${d.did}; cabeçalho CAN 6AF.",d.did,
        if(d.pressure)"psi"else"°C",8,if(d.pressure)12 else 10,"double","text",1.0,if(d.pressure)50 else 100,0,0,emptyMap(),0,0,1)})
    fun title(key:String):String?=definitions.firstOrNull{it.key==key}?.let{"Pneu ${it.wheel} · ${if(it.pressure)"pressão"else"temperatura"}"}
    fun shortTitle(key:String):String?=definitions.firstOrNull{it.key==key}?.let{"${if(it.pressure)"Press."else"Temp."} ${it.short}"}
    fun compatible(state:DashboardState):Boolean = state.selectedProfile!="OBD-II" &&
        (state.activeProfile?.category ?: state.profiles.firstOrNull{it.name==state.selectedProfile}?.category ?: state.category)==0 && state.protocol.startsWith("CAN") && state.protocol!="CAN 250 kbps"
    class QueryException(message:String,cause:Exception):Exception(message,cause)
    data class Reply(val payload:String,val receiveId:String?)
    fun normalize(raw:String,command:String):Reply {
        val definition=definitions.firstOrNull{it.did==command} ?: return Reply("",null)
        val count=if(definition.pressure)5 else 4;val prefix="62"+command.drop(2)
        val valid=raw.uppercase().replace(">","\n").split('\r','\n').mapNotNull{line->
            val text=line.filterNot{it.isWhitespace()}
            if(text.isEmpty() || text.any{it !in "0123456789ABCDEF"})return@mapNotNull null
            val header=if(text.length%2==1 && text.length>=11 && text.take(3).toIntOrNull(16) in 0..0x7ff)text.take(3)else null
            val data=if(header!=null)text.drop(3)else text
            val body=when {
                data.length==count*2 && data.startsWith(prefix)->data
                data.length in (2+count*2)..16 && data.take(2).toIntOrNull(16)==count->data.drop(2).take(count*2)
                else->return@mapNotNull null
            }
            if(body.startsWith(prefix))header to body else null
        }
        val ids=valid.mapNotNull{it.first}.distinct();val values=valid.map{it.second}.distinct()
        check(ids.size<=1 && values.size<=1){"Mais de uma resposta TPMS para o mesmo PID. Confira o endereço da central."}
        return Reply(values.firstOrNull().orEmpty(),ids.firstOrNull())
    }
    fun decode(p:PsaParam,canonical:String,time:Long):Reading? {
        val d=definitions.firstOrNull{it.key==p.label && it.did==p.command} ?: return null
        val expected=if(d.pressure)12 else 10
        if(canonical.length!=expected || !canonical.startsWith((if(d.pressure)"05"else"04")+"62"+d.did.drop(2)))return null
        val data=canonical.drop(8)
        if(data.all{it=='F'})return null
        val a=data.take(2).toIntOrNull(16) ?: return null
        // Deliberately 255, as supplied, rather than silently changing the CSV to 256.
        val value=if(d.pressure)(a*255+(data.drop(2).toIntOrNull(16) ?: return null))/69.0 else a-50.0
        return Reading(value,String.format(AppText.locale,if(d.pressure)"%.2f"else"%.0f",value),time)
    }
}
