package br.com.frenchdiag.data

/** Complete recording adds background slots without promoting hidden screens to foreground. */
internal fun recordingAllTelemetry(state:DashboardState)=(state.recording || state.experience.trigger) && state.recordAllParameters
internal fun telemetryForegroundOnly(state:DashboardState,phone:Set<String>,car:Set<String>)=
    livePollingFocused(state,phone,car) && !recordingAllTelemetry(state)
internal fun recordingKeys(state:DashboardState,phone:Set<String>,car:Set<String>,now:Long):Set<String>? =
    if(state.recordAllParameters || !livePollingFocused(state,phone,car))null
    else pollingPriority(state,pollingVisible(state,phone,car),now)+setOf("Revs","0C")
/** A missing or old sample is never relabelled as a new valid measurement. */
internal fun recordingRows(state:DashboardState,parameters:List<Pair<PsaParam,String>>,keys:Set<String>?,now:Long):Map<PsaParam,Reading> =
    parameters.filter{keys==null || it.second in keys}.mapNotNull{(parameter,key)->
        val reading=state.readings[key]
        when {
            state.recordAllParameters -> parameter to (reading ?: Reading(null,"—",0,0,"unavailable"))
            reading!=null && now-reading.time in 0..59999 -> parameter to reading
            else -> null
        }
    }.toMap()
