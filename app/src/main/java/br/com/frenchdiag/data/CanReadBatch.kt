package br.com.frenchdiag.data

import kotlinx.coroutines.CancellationException

internal data class CanReadRequest(val command:String,val minimumCanonicalLength:Int=0)

/** Read-only CAN batching. Lengths are learned from two complete, unambiguous single reads.
 * One failed batch disables batching for this connection; individual reads remain available.
 * Never concatenate service 21 local-data blocks, identification, DTCs or write commands.
 */
internal class CanReadBatch(private val service:String,enabled:Boolean=true) {
    private data class Sample(val dataChars:Int,val count:Int)
    private val samples=mutableMapOf<String,Sample>()
    private val variable=mutableSetOf<String>()
    var disabled=!enabled;private set
    var active=false;private set
    var fallback=false;private set
    private val commandPattern=Regex(if(service=="01")"01[0-9A-F]{2}"else"22[0-9A-F]{4}")
    private val idChars=if(service=="01")2 else 4
    private val positive=if(service=="01")"41"else"62"
    private val obdDataBytes=mapOf("04" to 1,"05" to 1,"0B" to 1,"0C" to 2,"0D" to 1,
        "0F" to 1,"10" to 2,"11" to 1,"2F" to 1,"42" to 2,"5E" to 2)
    init { require(service=="01" || service=="22") }
    val available get()=!disabled
    private fun message(raw:String):String? {
        val text=raw.uppercase()
        if(listOf("NO DATA","ERROR","STOPPED","UNABLE TO CONNECT","BUFFER FULL","?").any{text.contains(it)})return null
        return Obd.messages(raw).singleOrNull()?.takeIf{it.startsWith(positive)}
    }
    fun observe(request:CanReadRequest,raw:String) {
        val command=request.command
        if(disabled || !commandPattern.matches(command) || command in variable)return
        val body=message(raw)?.takeIf{it.startsWith(positive+command.drop(2))} ?: return
        if(body.length+2<request.minimumCanonicalLength)return
        val length=body.length-2-idChars
        if(length<=0 || length%2!=0)return
        if(service=="01" && length!=obdDataBytes[command.drop(2)]?.times(2))return
        val previous=samples[command]
        if(previous!=null && previous.dataChars!=length){variable+=command;samples.remove(command);return}
        samples[command]=Sample(length,((previous?.count ?: 0)+1).coerceAtMost(2))
    }
    private fun learned(request:CanReadRequest):Boolean =
        !disabled && request.command !in variable && (samples[request.command]?.let{
            it.count>=2 && 2+idChars+it.dataChars+2>=request.minimumCanonicalLength
        }==true)

    fun canCombine(requests:List<CanReadRequest>):Boolean = requests.size in 2..3 &&
        requests.map{it.command}.distinct().size==requests.size && requests.all{learned(it)} &&
        2+requests.sumOf{idChars+samples.getValue(it.command).dataChars}<=480

    /** Strict all-or-nothing split: no partial publication, duplicate IDs, trailing data or ECU mixing. */
    private fun split(requests:List<CanReadRequest>,raw:String):Map<String,String>? {
        val body=message(raw) ?: return null
        var offset=2
        val result=linkedMapOf<String,String>()
        for(request in requests) {
            val id=request.command.drop(2)
            val size=samples[request.command]?.dataChars ?: return null
            if(offset+idChars+size>body.length || body.substring(offset,offset+idChars)!=id)return null
            val data=body.substring(offset+idChars,offset+idChars+size)
            result[request.command]=positive+id+data
            offset+=idChars+size
        }
        return result.takeIf{offset==body.length && it.size==requests.size}
    }
    suspend fun read(
        requests:List<CanReadRequest>,
        individual:suspend (String)->String,
        grouped:suspend (String)->String,
        onReply:(String,String)->Unit={_,_->}
    ):Map<String,String> {
        val pending=requests.distinctBy{it.command}.toMutableList()
        val result=linkedMapOf<String,String>()
        while(pending.isNotEmpty()) {
            // At most 7 request bytes for 22 and 240 response bytes for the existing PSA decoder.
            val group=pending.takeWhile{learned(it)}.take(3).let{list->
                var size=2
                list.takeWhile{size+=idChars+samples.getValue(it.command).dataChars;size<=480}
            }
            if(group.size>=2) {
                val wire=service+group.joinToString(""){it.command.drop(2)}
                val raw=try{grouped(wire)}catch(e:CancellationException){throw e}
                catch(e:Exception){disabled=true;active=false;fallback=true;throw e}
                // Transport errors propagate: only a synchronized ELM prompt permits a retry.
                val decoded=split(group,raw)
                if(decoded!=null){active=true;result.putAll(decoded);decoded.forEach{(command,reply)->onReply(command,reply)};repeat(group.size){pending.removeAt(0)};continue}
                disabled=true;active=false;fallback=true
            }
            val request=pending.removeAt(0)
            val raw=individual(request.command)
            observe(request,raw)
            result[request.command]=raw
            onReply(request.command,raw)
        }
        return result
    }
}
