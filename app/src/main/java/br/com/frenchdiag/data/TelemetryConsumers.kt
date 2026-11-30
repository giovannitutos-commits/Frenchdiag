package br.com.frenchdiag.data

/** Multiple screens coexist briefly during navigation; one disposal must not remove another owner. */
internal class TelemetryConsumers {
    private val owners=java.util.concurrent.ConcurrentHashMap<String,Int>()
    fun report(key:String,visible:Boolean){owners.compute(key){_,count->
        if(visible)(count ?: 0)+1 else count?.takeIf{it>1}?.minus(1)
    }}
    fun snapshot():Set<String> = owners.keys.toSet()
}
