package br.com.frenchdiag.data

/** Only the active display owns phone telemetry. Recording never reactivates a hidden screen. */
internal fun gaugesFocused(state:DashboardState)=state.fullShiftVisible
internal fun livePollingFocused(state:DashboardState,phone:Set<String>,car:Set<String>)=
    state.phonePollingManaged || state.fullShiftVisible || phone.isNotEmpty() || car.isNotEmpty()
internal fun tripPollingDependencies(state:DashboardState):Set<String> {
    if(state.currentTrip==null)return emptySet()
    if(state.activeProfile==null)return setOf("0D","5E")
    val fuel=panelParameters(state).firstOrNull{it.unit.lowercase() in listOf("l/h","l/hr") && it.label.contains("fuel",true)}?.label
    return setOf("Speed","AvgFrontWheels")+listOfNotNull(fuel)
}
internal fun pollingVisible(state:DashboardState,phone:Set<String>,car:Set<String>)=(if(gaugesFocused(state))emptySet()else phone)+car+state.pipParameters+state.focusedGraph
internal fun telemetryPollingCommands(commands:Collection<String>,rpm:String?,selector:String?)=commands.filter{command->
    command!=selector
}
internal fun telemetryBackgroundExclusions(commands:Collection<String>)=commands.filter{it.startsWith("17",true) || it.startsWith("19",true)}.toSet()
/** A reference-only atmosphere PID is refreshed once per second, not once per boost sample.
 * If it shares a CAN block with turbo, the block still updates both values together. */
internal fun gaugePollingDependencies(state:DashboardState,now:Long?):Set<String> {
    val slots=state.meters.forOrientation324(state.meterLandscape).slots
    val all=slots.flatMap{meterDependencies(it,state,now)}.toSet()
    if(now==null || !gaugesFocused(state))return all
    val direct=slots.flatMap{slot->
        if(slot.parameter==UNIFIED_ADVANCE_KEY)advanceCorrectionParameters(state).map{it.label}
        else listOfNotNull(meterParameter(slot,state)?.label)
    }.toSet()
    return all.filterNot{key->
        key in setOf("AtmosphPress","33") && key !in direct && state.readings[key]?.let{reading->
            val source=panelParameters(state).firstOrNull{it.label==key}?.unit ?: if(key=="33")"kPa"else"mbar"
            val mbar=reading.value?.takeIf{it.isFinite()}?.let{MeasurementUnits.pressure(it,source,"mbar").first}
            state.connected && mbar!=null && mbar in 300.0..1200.0 && reading.time>0 && now-reading.time in 0L..999L
        }==true
    }.toSet()
}

/** Outgoing animated Motor content can still be composed; it owns no queries after exit. */
internal fun phonePollingConsumers(state:DashboardState,panel:Set<String>,motor:Set<String>)=panel+(if(state.motorScreenVisible)motor else emptySet())
