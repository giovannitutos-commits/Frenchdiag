package br.com.frenchdiag.data

import kotlinx.coroutines.delay
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.util.Calendar

/** Commands reconstructed from the supplied APK. Never called by the sampling/connection path. */
object PsaOperations {
    fun oilCounterCommand(value:Int):String {
        require(value in 0..65535){"O valor precisa estar entre 0 e 65535."}
        return "3BCB%08X".format(value.toLong()*65535)
    }
    fun clearDateBlock(day:Int,month:Int,year:Int):String {
        require(day in 1..31 && month in 1..12 && year in 2000..2255)
        val bytes=byteArrayOf(0x34,0xCF.toByte(),0,0,0,9,0,0,0,day.toByte(),month.toByte(),(year-2000).toByte(),0,0,0)
        var crc=0xffff
        for(b in bytes) {crc=crc xor (b.toInt() and 255);repeat(8){crc=if(crc and 1!=0)(crc shr 1) xor 0x8408 else crc shr 1}}
        crc=crc xor 0xffff
        // Original routine swaps CRC then writes high byte, low byte.
        val swapped=((crc and 255) shl 8) or ((crc shr 8) and 255)
        return bytes.joinToString(""){"%02X".format(it.toInt() and 255)}+"%04X".format(swapped)
    }
    suspend fun clearPsa(session:PsaSession,elm:ElmClient,uds:Boolean,protocol:String):String {
        val cmd=if(uds)"14FFFFFF" else "14FF00"
        if(PsaDecoder.body(session.request(cmd,15000),cmd)?.startsWith("54")==true)return "A ECU confirmou o apagamento. Consulte as falhas novamente."
        if(uds)error("A ECU recusou o apagamento de falhas. Verifique as condições indicadas pelo fabricante.")
        // Legacy controllers require the date block before clearing. Preserve the original CRC and frame sequence.
        val calendar=Calendar.getInstance()
        val block=clearDateBlock(calendar.get(Calendar.DAY_OF_MONTH),calendar.get(Calendar.MONTH)+1,calendar.get(Calendar.YEAR))
        session.request("81");if(!protocol.startsWith("CAN"))session.request("10A4")
        elm.command("ATAL");session.request("21CF00")
        if(protocol.startsWith("CAN")) {
            check(elm.command("ATCAF0").contains("OK")){"Não foi possível preparar o transporte CAN."}
            try {
                val ff="1011"+block.take(12)
                val flow=elm.command(ff,6000)
                check(Obd.messages(flow).any{it.startsWith("30")}){"A ECU não autorizou o bloco de data. Nenhum quadro de continuação foi enviado."}
                check(elm.command("ATR0").contains("OK"))
                elm.command("21"+block.substring(12,26))
                check(elm.command("ATR1").contains("OK"))
                val response=elm.command("22"+block.drop(26),6000)
                check(Obd.messages(response).any{it.startsWith("74") || it.drop(2).startsWith("74")}){"O bloco de data não foi confirmado pela ECU."}
            } finally {elm.command("ATR1");elm.command("ATCAF1")}
        } else check(PsaDecoder.body(session.request(block,6000),block)?.startsWith("74")==true){"A ECU rejeitou o bloco de data."}
        check(PsaDecoder.body(session.request(cmd,15000),cmd)?.startsWith("54")==true){"A ECU não confirmou o apagamento de falhas."}
        return "A ECU confirmou o apagamento. Algumas centrais exigem desligar a ignição antes da nova leitura."
    }
    suspend fun run(action:PsaAction,session:PsaSession,oilValue:Int?,shouldStop:()->Boolean,progress:(String)->Unit):String=runWithProgress(action,session,oilValue,shouldStop,{},progress)
    suspend fun runWithProgress(action:PsaAction,session:PsaSession,oilValue:Int?,shouldStop:()->Boolean,onFraction:(Float?)->Unit={},progress:(String)->Unit):String {
        val first=session.request(action.start,6000)
        if(action.condition==3) {
            check(PsaDecoder.body(first,action.start,allowPsaLocalIdFF=true)?.startsWith(action.poll)==true){"A ECU não retornou os estados de aprendizado."}
            check(PsaDecoder.body(session.request(action.stop,8000),action.stop)?.startsWith(action.response)==true){"A ECU não confirmou a solicitação de reinicialização."}
            return "A ECU confirmou a solicitação de reset de aprendizado. Desligue a ignição por pelo menos 30 segundos, religue e reconecte para conferir os novos estados. Isso não comprova que a adaptação mecânica foi concluída."
        }
        fun validateStart(){
            check(PsaDecoder.body(first,action.start,allowPsaLocalIdFF=true)?.let{payload->
            payload.startsWith(action.response) && when {
                action.start.startsWith("30")->payload.length>=6
                action.start.startsWith("2F")->payload.length>=8 && payload.substring(2,8)==action.start.substring(2,8)
                else->true
            }
        }==true){"A ECU rejeitou o início de ${action.name}."}
        }
        if(action.poll=="GEAROILWRITE") {
            validateStart()
            val command=oilCounterCommand(requireNotNull(oilValue){"Informe o novo valor do contador AL4."})
            check(PsaDecoder.body(session.request(command,6000),command)?.startsWith("7B")==true){"A ECU não confirmou a gravação do contador."}
            return "A ECU confirmou a gravação do contador AL4."
        }
        if(action.poll=="GEAROILWRITEAM6") {
            validateStart()
            val response=session.request("11FF",8000)
            check(PsaDecoder.body(response,"11FF")?.startsWith("51")==true){"A ECU não confirmou a reinicialização do contador AM6."}
            return "A ECU confirmou 11FF. A conexão será encerrada; desligue/religue a ignição conforme o procedimento do fabricante e reconecte."
        }
        var result="Teste encerrado."
        try {
            validateStart()
            val timed=action.poll in listOf("--","-")
            val duration=if(action.poll=="--")28000L else 6000L
            val started=android.os.SystemClock.elapsedRealtime()
            var iteration=0
            while(!shouldStop()) {
                if(timed && android.os.SystemClock.elapsedRealtime()-started>=duration) {result="Tempo programado encerrado pelo aplicativo; parada confirmada pela ECU.";break}
                iteration++
                onFraction(if(timed)((android.os.SystemClock.elapsedRealtime()-started).toFloat()/duration).coerceIn(0f,.99f)else null)
                progress("${action.name} · consulta $iteration")
                session.maintainDuring(1000,shouldStop)
                if(shouldStop())break
                if(!timed && action.poll.isNotEmpty() && action.poll.all{it in "0123456789ABCDEF"}) {
                    val payload=PsaDecoder.body(session.request(action.poll,6000),action.poll)
                    check(payload!=null && payload.startsWith(action.response) && payload.length>=6){"Resposta de teste incompleta ou inválida. A conclusão não foi confirmada."}
                    val status=payload.substring(4,6)
                    if(status==action.stopped)return "ECU informou teste parado."
                    if(status!=action.running) {
                        check(status=="00"){"Status de rotina desconhecido: $status. Término não confirmado."}
                        check(payload.length>=8){"Resultado de rotina truncado; término não confirmado."}
                        val code=payload.substring(6,8).toIntOrNull(16)
                        return "ECU informou término: "+(code?.let{action.results.getOrNull(it)} ?: "status $status")
                    }
                }
            }
            if(shouldStop())result="Parada solicitada pelo usuário; comando de parada confirmado pela ECU."
        } finally {
            if(action.stop.isNotBlank() && action.stop.all{it in "0123456789ABCDEF"}) {
                withContext(NonCancellable) {
                    val raw=session.request(action.stop,6000)
                    check(PsaDecoder.body(raw,action.stop)?.let{payload->payload.startsWith(action.response) && when {
                        action.stop.startsWith("30")->payload.length>=6 && payload.substring(4,6)==action.stopped
                        action.stop.startsWith("2F")->payload.length>=8 && payload.substring(2,8)==action.stop.substring(2,8)
                        else->false
                    }}==true){"O comando de parada não foi confirmado. Desligue a ignição e confira o atuador."}
                }
            }
        }
        return result
    }
}
