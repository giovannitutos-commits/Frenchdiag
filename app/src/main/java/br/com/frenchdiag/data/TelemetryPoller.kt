package br.com.frenchdiag.data

/** Commands are atomic: one response updates every parameter in its block.
 * Three foreground turns and one background turn keep hidden readings moving too.
 * RPM participates in the active queue; no parallel ECU requests are issued.
 */
internal class TelemetryPoller(commands: Collection<String>,private val backgroundExcluded:Set<String> = emptySet()) {
    private val commands = commands.distinct()
    private var foregroundCursor = 0
    private var backgroundCursor = 0
    private var turn = 0

    private val failures=mutableMapOf<String,Int>()
    private val retryAt=mutableMapOf<String,Long>()
    fun complete(command:String,usable:Boolean,now:Long,minInterval:Long=0) {
        val misses=if(usable)0 else ((failures[command] ?: 0)+1).coerceAtMost(8)
        failures[command]=misses
        val backoff=if(misses<3)0L else minOf(30000L,1000L shl (misses-3))
        retryAt[command]=now+maxOf(minInterval,backoff)
    }
    fun nextBatch(priority:Set<String>,now:Long=0,limit:Int=1,foregroundOnly:Boolean=false,accept:(List<String>)->Boolean={true}):List<String> {
        val selected=mutableListOf<String>()
        repeat(limit.coerceIn(1,3)) {
            val savedForeground=foregroundCursor;val savedBackground=backgroundCursor;val savedTurn=turn
            val command=next(priority,now,selected.toSet(),foregroundOnly) ?: run {
                foregroundCursor=savedForeground;backgroundCursor=savedBackground;turn=savedTurn
                return selected
            }
            if(selected.isNotEmpty() && !accept(selected+command)) {
                foregroundCursor=savedForeground;backgroundCursor=savedBackground;turn=savedTurn
                return selected
            }
            selected+=command
        }
        return selected
    }
    fun next(priority: Set<String>,now:Long=0,foregroundOnly:Boolean=false): String? = next(priority,now,emptySet(),foregroundOnly)
    private fun next(priority:Set<String>,now:Long,excluded:Set<String>,foregroundOnly:Boolean):String? {
        val eligible=commands.filter{now>=(retryAt[it] ?: 0)}
        val foreground = eligible.filter { it in priority }
        val background = eligible.filter { it !in priority && it !in backgroundExcluded }
        val backgroundTurn = !foregroundOnly && turn == 3
        if(!foregroundOnly)turn = (turn + 1) % 4
        fun pick(items:List<String>,cursor:Int):Pair<String,Int> {
            val index=(0 until items.size).map{(cursor+it).mod(items.size)}.first{items[it] !in excluded}
            return items[index] to (index+1).mod(items.size)
        }
        return if (!foregroundOnly && background.isNotEmpty() && (foreground.isEmpty() || backgroundTurn)) {
            if(background.none{it !in excluded})return null
            val (command,next)=pick(background,backgroundCursor)
            backgroundCursor=next;command
        } else if (foreground.isNotEmpty()) {
            if(foreground.none{it !in excluded})return null
            val (command,next)=pick(foreground,foregroundCursor)
            foregroundCursor=next;command
        } else null
    }
}

internal fun pollingPriority(state: DashboardState, visible: Set<String>,now:Long?=null): Set<String> =
    triggerDependencies(state) +     visible + panelPressureDependencies(state,visible,now) + tripPollingDependencies(state) + state.panel.alarms.filterValues { it.enabled }.keys +
        (if(gaugesFocused(state))emptySet()else (if(!state.phonePollingManaged || state.motorScreenVisible && state.motorGraphsVisible)state.graphKeys.toSet()else emptySet())+setOf("Coolant","05")) +
        if(state.fullShiftVisible)gaugePollingDependencies(state,now)else emptySet()

internal fun hasUsableTelemetry(readings:Map<String,Reading>):Boolean=readings.values.any{
    it.value?.isFinite()==true || it.quality=="text" && it.display.isNotBlank() && it.display!="—"
}
