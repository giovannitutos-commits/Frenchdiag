package br.com.frenchdiag.data

/** Learns complete fixed-size CAN replies; it never guesses a frame count from a partial descriptor. */
internal class FastReadPlanner {
    private data class Sample(val length:Int,val consecutive:Int)
    private val samples=mutableMapOf<String,Sample>()
    private val blocked=mutableSetOf<String>()
    var disabled=false;private set
    fun wire(command:String,minCanonicalLength:Int):String {
        if(disabled || command in blocked || !Regex("(?:21[0-9A-F]{2}(?:[0-9A-F]{2}){0,6}|22[0-9A-F]{4})").matches(command))return command
        val s=samples[command] ?: return command
        if(s.consecutive<2 || s.length+2<minCanonicalLength)return command
        val bytes=s.length/2
        val frames=if(bytes<=7)1 else 1+(bytes-6+6)/7
        return if(frames in 1..15)command+" "+frames.toString(16).uppercase()else command
    }
    fun observe(command:String,body:String?,pending:Boolean=false){
        if(pending){blocked+=command;samples.remove(command);return}
        if(body==null || body.isEmpty() || body.length%2!=0){samples.remove(command);return}
        val old=samples[command]
        samples[command]=Sample(body.length,if(old?.length==body.length)(old.consecutive+1).coerceAtMost(2)else 1)
    }
    fun matches(command:String,body:String?)=body!=null && body.length==samples[command]?.length
    fun disable(){disabled=true}
}
internal object ReconnectBackoff {
    fun delayMillis(attempt:Int)=when(attempt){0,1->1000L;2->2000L;3->4000L;4->8000L;else->15000L}
}
/** One warning per loss episode. Only a NEW successful sample re-arms it. */
internal class CommunicationLossWatch(private val staleAfter:Long=7500) {
    private var last=0L;private var warned=false
    @Synchronized fun reset(){last=0;warned=false}
    @Synchronized fun poll(connected:Boolean,validAt:Long,now:Long):Boolean {
        if(validAt>last){last=validAt;warned=false}
        return connected && last>0 && now-last>=staleAfter && mark()
    }
    @Synchronized fun disconnected(validAt:Long):Boolean {
        if(validAt>last){last=validAt;warned=false}
        return last>0 && mark()
    }
    private fun mark():Boolean {if(warned)return false;warned=true;return true}
}
internal class ConnectionConfigurationException(message:String):IllegalStateException(message)

internal object EcuRecovery {
    const val WARN_MS=3000L
    const val RECOVER_MS=8000L
    fun expired(now:Long,lastValid:Long,baseline:Long,busy:Boolean=false)=!busy && now-maxOf(lastValid,baseline)>=RECOVER_MS
}
internal class EcuUnavailableException:java.io.IOException("Adaptador conectado, ECU sem resposta. Reiniciando a comunicação…")
