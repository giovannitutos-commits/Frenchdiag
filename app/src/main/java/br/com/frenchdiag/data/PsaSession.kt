package br.com.frenchdiag.data

import android.os.SystemClock

class PsaSession(private val elm:ElmClient,private val catalog:PsaCatalog,private val host:PsaSession?=null) {
    fun belongsTo(client:ElmClient?)=elm===client
    var softwareVersion:Int?=null;private set
    var keepAlive="3E";private set
    private var lastRequest=0L
    private var engineAddress:Pair<String,String>?=null
    private var moduleAddress:Pair<String,String>?=null
    private var fastAllowed=false
    private var fastRequested=false
    private val fastPlanner=FastReadPlanner()
    private var canBatch=CanReadBatch("22",false)
    internal val batchAvailable get()=canBatch.available
    internal fun canCombine(groups:Map<String,List<PsaParam>>)=canBatch.canCombine(groups.map{(command,params)->CanReadRequest(command,params.maxOfOrNull{it.end} ?: Int.MAX_VALUE)})
    private var fastFallback:(String)->Unit={}
    var fastStatus="Modo normal";private set
    fun configureFast(enabled:Boolean,onFallback:(String)->Unit={}){fastRequested=enabled;canBatch=CanReadBatch("22",enabled && fastAllowed);fastFallback=onFallback;fastStatus=if(enabled && fastAllowed)"Aprendendo respostas para comunicação rápida"else"Modo normal"}
    internal suspend fun telemetryBatch(groups:Map<String,List<PsaParam>>,onReply:(String,String)->Unit={_,_->}):Map<String,String> {
        val wasFallback=canBatch.fallback
        val replies=canBatch.read(groups.map{(command,params)->CanReadRequest(command,params.maxOfOrNull{it.end} ?: Int.MAX_VALUE)},
            individual={command->telemetrySingle(command,groups.getValue(command))},
            grouped={wire->
                try{requestWire(wire,wire,1500,recoverTimeout=true)}
                catch(e:kotlinx.coroutines.CancellationException){throw e}
                catch(e:Exception){
                    fastStatus="Modo normal após perda de transporte em consulta agrupada"
                    fastFallback(fastStatus);throw e
                }
            },onReply=onReply)
        if(canBatch.fallback && !wasFallback)elm.noteOptimization("Agrupamento CAN recusado ou incompleto; consultas individuais nesta conexão")
        if(canBatch.active)fastStatus="Comunicação rápida · consultas CAN agrupadas"
        return replies
    }
    suspend fun telemetry(command:String,params:List<PsaParam>):String {
        val raw=telemetrySingle(command,params)
        canBatch.observe(CanReadRequest(command,params.maxOfOrNull{it.end} ?: Int.MAX_VALUE),raw)
        return raw
    }
    private suspend fun telemetrySingle(command:String,params:List<PsaParam>):String {
        if(!fastRequested || !fastAllowed || fastPlanner.disabled)return request(command)
        val wire=fastPlanner.wire(command,params.maxOfOrNull{it.end} ?: Int.MAX_VALUE)
        if(wire==command){
            val raw=request(command)
            val body=PsaDecoder.body(raw,command,allowPsaLocalIdFF=true)?.takeIf{!it.startsWith("7F") && Obd.messages(raw).count{m->m.startsWith("61") || m.startsWith("62")}==1}
            fastPlanner.observe(command,body,Obd.messages(raw).any{it.startsWith("7F") && it.endsWith("78")})
            return raw
        }
        try {
            val raw=requestWire(command,wire,5000)
            val body=PsaDecoder.body(raw,command,allowPsaLocalIdFF=true)?.takeIf{!it.startsWith("7F") && Obd.messages(raw).count{m->m.startsWith("61") || m.startsWith("62")}==1}
            if(fastPlanner.matches(command,body) && !Obd.messages(raw).any{it.startsWith("7F")}){fastStatus="Comunicação rápida ativa";return raw}
            fastPlanner.disable();fastStatus="Modo normal: resposta rápida recusada ou incompleta";fastFallback(fastStatus)
            return request(command)
        }catch(e:kotlinx.coroutines.CancellationException){throw e}
        catch(e:Exception){fastPlanner.disable();fastStatus="Modo normal após falha de comunicação rápida";fastFallback(fastStatus);throw e}
    }
    private var tpms=false;private var tpmsReceiveId:String?=null
    suspend fun setup(category:Int,protocol:String) {
        fastAllowed=protocol=="CAN" && category!=Tpms.CATEGORY
        tpms=false;tpmsReceiveId=null;engineAddress=null;keepAlive="3E"
        elm.command("ATZ",5000)
        for(cmd in listOf("ATE0","ATL0","ATS0","ATH0")) requireOk(cmd)
        if(category==Tpms.CATEGORY) {
            require(protocol.startsWith("CAN")){"TPMS requer CAN de 11 bits: 500 ou 250 kbps."}
            tpms=true;tpmsReceiveId=null
            for(cmd in listOf(if(protocol=="CAN 250 kbps")"ATSP8"else"ATSP6","ATCAF1","ATSH6AF","ATCRA","ATCF000","ATCM000","ATH1"))requireOk(cmd)
            keepAlive="";lastRequest=SystemClock.elapsedRealtime();return
        }
        if(protocol.startsWith("CAN")) {
            val addresses=mapOf(0 to ("6A8" to "688"),1 to ("76D" to "66D"),2 to ("765" to "665"),3 to ("6AD" to "68D"),4 to ("6B5" to "695"),5 to ("6C1" to "601"),6 to ("75F" to "65F"),7 to ("760" to "660"),8 to ("6A9" to "689"))
            val address=addresses[category] ?: error("Categoria de ECU não suportada.")
            if(category==0)engineAddress=address
            // V0 and AL are optional optimizations; all addressing and flow-control settings are mandatory.
            elm.command(if(protocol=="CAN variável")"ATV1"else"ATV0");elm.command("ATAL")
            for(cmd in listOf("ATSP6","ATCAF1","ATSH${address.first}","ATCRA${address.second}","ATFCSH${address.first}","ATFCSD300000","ATFCSM1"))requireOk(cmd)
        } else {
            requireOk(if(protocol=="KWP rápido")"ATSP5" else "ATSP4")
            requireOk("ATSH8110F1");requireOk("ATSW00")
            if(protocol=="KWP rápido")elm.command("ATFI",6000)
        }
        for(cmd in listOf("81","1003","10C0") + if(protocol.startsWith("CAN"))emptyList() else listOf("10A4")) {
            val raw=elm.command(cmd,6000)
            if(PsaDecoder.body(raw,cmd)!=null)keepAlive=if(cmd=="1003")"3E00" else "3E"
        }
        lastRequest=SystemClock.elapsedRealtime()
    }
    private suspend fun route(address:Pair<String,String>) {
        for(cmd in listOf("ATH0","ATCAF1","ATSH${address.first}","ATCRA${address.second}","ATFCSH${address.first}","ATFCSD300000","ATFCSM1"))requireOk(cmd)
    }
    private suspend fun restoreEngine() {
        route(checkNotNull(engineAddress))
        if(SystemClock.elapsedRealtime()-lastRequest>=1000)request(keepAlive,3500)
    }
    /** All callers run in the one serial polling coroutine. No adapter or bus reset. */
    suspend fun requestTpms(command:String):String {
        checkNotNull(engineAddress);require(Tpms.profile.usable.any{it.command==command})
        if(SystemClock.elapsedRealtime()-lastRequest>=1000)request(keepAlive,3500)
        var cancelled=false
        elm.noteTpms("TX=6AF PID=$command RX=${tpmsReceiveId ?: "automático"}")
        try {
            requireOk("ATSH6AF",true)
            if(tpmsReceiveId==null)for(cmd in listOf("ATCF000","ATCM000"))requireOk(cmd,true)else requireOk("ATCRA${tpmsReceiveId}",true)
            requireOk("ATH1",true)
            val raw=elm.command(command,1200,recoverTimeout=true)
            elm.noteTpms("PID=$command bruto="+raw.take(8192))
            val response=Tpms.normalize(raw,command)
            elm.noteTpms("PID=$command RX=${response.receiveId ?: "—"} dados=${response.payload.ifEmpty{"—"}} interrompida=${raw.contains("STOPPED",true)}")
            check(response.payload.isNotEmpty() || !raw.contains("STOPPED",true) && !raw.contains("BUFFER FULL",true)){"TPMS sem resposta válida; canal OBD recuperado. Confira o log de comunicação."}
            if(response.receiveId!=null)tpmsReceiveId=response.receiveId
            return response.payload
        }catch(e:kotlinx.coroutines.CancellationException){cancelled=true;throw e}
        catch(e:Exception){throw Tpms.QueryException(e.message ?: "TPMS indisponível.",e)}
        finally{if(!cancelled)kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable){
            val address=checkNotNull(engineAddress)
            // TPMS changed only headers and reception. Preserve the engine's CAN/flow-control settings.
            for(cmd in listOf("ATH0","ATSH${address.first}","ATCRA${address.second}"))requireOk(cmd)
            if(SystemClock.elapsedRealtime()-lastRequest>=1000)request(keepAlive,3500)
        }}
    }
    /** Read a known secondary PSA address, then restore the engine even after NO DATA/errors. */
    suspend fun <T> withModule(category:Int,block:suspend (PsaSession)->T):T {
        checkNotNull(engineAddress)
        val address=mapOf(8 to ("6A9" to "689"),4 to ("6B5" to "695"),1 to ("76D" to "66D"),2 to ("765" to "665"))[category] ?: error("Central não suportada.")
        request(keepAlive,3500)
        val child=PsaSession(elm,catalog,this);child.moduleAddress=address
        var cancelled=false
        try {
            route(address);child.lastRequest=SystemClock.elapsedRealtime()
            for(cmd in listOf("81","1003","10C0")) {
                val raw=child.request(cmd,5000)
                if(PsaDecoder.body(raw,cmd)!=null)child.keepAlive=if(cmd=="1003")"3E00"else"3E"
            }
            return block(child)
        }catch(e:kotlinx.coroutines.CancellationException){cancelled=true;throw e}
        catch(e:Exception){throw Tpms.QueryException(e.message ?: "Central indisponível.",e)}
        finally{if(!cancelled)kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable){restoreEngine()}}
    }
    private suspend fun maintainHost() {
        val parent=host ?: return
        if(SystemClock.elapsedRealtime()-parent.lastRequest>=1000) {
            parent.restoreEngine();parent.request(parent.keepAlive,3500);route(checkNotNull(moduleAddress))
        }
    }
    private suspend fun requireOk(command:String,optional:Boolean=false) {
        val raw=elm.command(command,if(optional)1200 else 5000,recoverTimeout=optional)
        check(raw.contains("OK",ignoreCase=true)){"O ELM rejeitou $command. Este adaptador pode não suportar o protocolo PSA selecionado."}
    }
    var identificationResponded=false;private set
    suspend fun identify(category:Int):PsaProfile? {
        identificationResponded=false
        val candidates=mutableListOf<String>()
        for(cmd in listOf("2180","21FE","22F080","22F0FE","22F1A0")) {
            val canonical=PsaDecoder.canonical(request(cmd),cmd) ?: continue
            if(canonical.startsWith("7F"))continue
            identificationResponded=true
            val ranges=when(cmd){"2180"->listOf(20 to 30,6 to 16);"21FE"->listOf(48 to 54);"22F080"->listOf(22 to 32,8 to 18);"22F0FE"->listOf(50 to 56);else->listOf(126 to 136)}
            for((start,end) in ranges) if(canonical.length>=end)candidates+=canonical.substring(start,end)
            if(cmd=="2180" && canonical.length>=34)softwareVersion=canonical.substring(30,34).toIntOrNull(16)
            val found=catalog.identify(candidates,category)
            if(found!=null)return found
        }
        return catalog.identify(candidates,category)
    }
    suspend fun maintainDuring(milliseconds:Long,shouldStop:()->Boolean={false}) {
        var remaining=milliseconds
        while(remaining>0 && !shouldStop()) {
            val step=minOf(remaining,500L);kotlinx.coroutines.delay(step);remaining-=step
            if(android.os.SystemClock.elapsedRealtime()-lastRequest>=1500) {
                val raw=request(keepAlive,3500)
                check(PsaDecoder.body(raw,keepAlive)?.startsWith("7E")==true){"A ECU não confirmou a manutenção da sessão diagnóstica."}
            }
        }
    }
    suspend fun request(command:String,timeout:Long=5000):String=requestWire(command,command,timeout)
    private suspend fun requestWire(command:String,wire:String,timeout:Long,recoverTimeout:Boolean=false):String {
        if(keepAlive.isNotEmpty() && command!=keepAlive && SystemClock.elapsedRealtime()-lastRequest>1800)elm.command(keepAlive,3500)
        val raw=elm.command(wire,timeout,recoverTimeout)
        lastRequest=SystemClock.elapsedRealtime()
        maintainHost()
        if(tpms) {
            val response=Tpms.normalize(raw,command)
            if(tpmsReceiveId==null && response.receiveId!=null){requireOk("ATCRA${response.receiveId}");requireOk("ATH0");tpmsReceiveId=response.receiveId}
            return response.payload
        }
        return raw
    }
}
