package br.com.frenchdiag.data


const val UNIFIED_ADVANCE_KEY="__advance_correction__"
val UNIFIED_ADVANCE_PARAMETER=PsaParam(UNIFIED_ADVANCE_KEY,"Correção de avanço unificada","","°",0,0,"double","text",1.0,30,0,0,emptyMap(),0,0,1)
private val correctionLabel=Regex("^Cyl\\.(\\d+)AdvCorr$",RegexOption.IGNORE_CASE)
fun advanceCorrectionParameters(state:DashboardState)=panelParameters(state).filter{correctionLabel.matches(it.label) && meterSelectable(it)}.sortedBy{correctionLabel.matchEntire(it.label)!!.groupValues[1].toInt()}
fun syntheticMeterParameters(state:DashboardState)=listOf(G_FORCE_PARAMETER)+if(advanceCorrectionParameters(state).isNotEmpty())listOf(UNIFIED_ADVANCE_PARAMETER)else emptyList()
/** Positive values take priority; otherwise the most negative value. All channels must be current. */
fun unifiedAdvanceReading(state:DashboardState,now:Long):Reading? {
    if(!state.connected)return null
    val parameters=advanceCorrectionParameters(state)
    if(parameters.isEmpty())return null
    val channels=parameters.map{p->state.readings[p.label]?.takeIf{it.value?.isFinite()==true && ReadingFreshness.fresh(p.label,it.time,now)} ?: return null}
    val positive=channels.filter{it.value!!>0.0}
    val selected=if(positive.isNotEmpty())positive.maxBy{it.value!!}else channels.minBy{it.value!!}
    val value=selected.value!!.let{if(it==0.0)0.0 else it}
    return Reading(value,value.toString(),channels.minOf{it.time},channels.minOf{it.acquiredAt},"valid")
}
fun meterDependencies(slot:MeterSlot,state:DashboardState,now:Long?=null):Set<String> {
    val keys=if(slot.parameter==UNIFIED_ADVANCE_KEY)advanceCorrectionParameters(state).map{it.label}.toSet()
        else meterParameter(slot,state)?.takeIf{it.command.isNotBlank()}?.let{setOf(it.label)} ?: emptySet()
    val vacuum=meterVacuumParameter(slot,state)?.takeIf{it.command.isNotBlank()}?.let{setOf(it.label)} ?: emptySet()
    val source=if(now!=null && vacuum.isNotEmpty() && meterVacuumReading(slot,state,now,meterParameter(slot,state)?.unit ?: "mbar")!=null)vacuum else keys+vacuum
    return source+if(meterUsesRelativePressure(slot))panelParameters(state).filter{it.label=="AtmosphPress" || it.label=="33"}.map{it.label}.toSet()else emptySet()
}
