package br.com.frenchdiag.data

fun meterIsBoostPressure(parameter:String)=parameter.lowercase(java.util.Locale.ROOT) in setOf("turbopress","turboinstr")
fun meterUsesRelativePressure(slot:MeterSlot)=meterIsBoostPressure(slot.parameter) || slot.parameter.equals("IntakeAirPressInstr",true) || (slot.showVacuum && meterSupportsVacuum(slot.parameter))
fun meterSupportsVacuum(parameter:String)=parameter.lowercase(java.util.Locale.ROOT) in setOf("turbopress","turboinstr","intakeairpress","intakeairpressinstr","0b")
/** Absolute pressure minus the atmosphere, retaining the sensor's original unit. */
fun meterAtmosphereMbar(state:DashboardState,now:Long,fallback:Double):Pair<Double,Boolean> {
    val available=panelParameters(state)
    for(key in listOf("AtmosphPress","33")){
        val reading=state.readings[key] ?: continue
        val value=reading.value?.takeIf{state.connected && it.isFinite() && ReadingFreshness.fresh(key,reading.time,now)} ?: continue
        val unit=available.firstOrNull{it.label==key}?.unit ?: if(key=="33")"kPa"else"mbar"
        val mbar=MeasurementUnits.pressure(value,unit,"mbar").first
        if(mbar in 300.0..1200.0)return mbar to true
    }
    return fallback to false
}
fun meterRelativePressure(absolute:Double,unit:String,atmosphereMbar:Double)=
    MeasurementUnits.pressure(MeasurementUnits.pressure(absolute,unit,"mbar").first-atmosphereMbar,"mbar",unit).first

/** A turbo sensor can be upstream of the throttle. Vacuum requires the actual manifold pressure. */
fun meterVacuumParameter(slot:MeterSlot,state:DashboardState):PsaParam? {
    if(!slot.showVacuum || !meterIsBoostPressure(slot.parameter))return null
    return panelParameters(state).firstOrNull{p->
        (if(slot.parameter.equals("TurboInstr",true))p.label.equals("IntakeAirPressInstr",true)else p.label.equals("IntakeAirPress",true) || p.label=="0B") && meterSelectable(p) &&
            p.unit in setOf("bar","mbar","kPa","MPa","Pa","psi")
    }
}
/** Derived copy in the gauge's source unit; the recorded ECU sample retains its original value. */
fun meterVacuumReading(slot:MeterSlot,state:DashboardState,now:Long,unit:String):Reading? {
    val parameter=meterVacuumParameter(slot,state) ?: return null
    val reading=state.readings[parameter.label]?.takeIf{
        state.connected && ReadingFreshness.fresh(parameter.label,it.time,now) &&
            it.value?.let{v->v.isFinite() && v>0.0}==true
    } ?: return null
    return reading.copy(value=MeasurementUnits.pressure(reading.value!!,parameter.unit,unit).first)
}

/** Signed home pressure: negative values indicate vacuum, without changing ECU samples. */
fun panelRelativePressure(p:PsaParam,r:Reading?,state:DashboardState,now:Long,useManifold:Boolean=true):Reading? {
    if(!meterIsBoostPressure(p.label) && !meterSupportsVacuum(p.label))return r
    val source=if(useManifold && meterIsBoostPressure(p.label) && (p.label.equals("TurboPress",true) || panelVacuumEnabled(p.label,state.panel)))meterVacuumReading(MeterSlot(p.label,showVacuum=true),state,now,p.unit) ?: r else r
    val value=source?.value?.takeIf{it.isFinite() && state.connected && ReadingFreshness.fresh(p.label,source.time,now)} ?: return null
    val relative=meterRelativePressure(value,p.unit,meterAtmosphereMbar(state,now,1013.25).first)
    val shown=if(panelVacuumEnabled(p.label,state.panel))relative else relative.coerceAtLeast(0.0)
    return source.copy(value=shown,display=shown.toString())
}
internal fun panelPressureDependencies(state:DashboardState,visible:Set<String>,now:Long?):Set<String> {
    if(visible.none{meterIsBoostPressure(it) || meterSupportsVacuum(it)})return emptySet()
    val all=panelParameters(state).filter{it.label in setOf("AtmosphPress","33")}.map{it.label}.toSet()
    val manifold=visible.filter{meterIsBoostPressure(it) && (it.equals("TurboPress",true) || panelVacuumEnabled(it,state.panel))}.mapNotNull{meterVacuumParameter(MeterSlot(it,showVacuum=true),state)?.label}.toSet()
    return manifold + all.filterNot{key->now!=null && meterAtmosphereMbar(state,now,1013.25).second &&
        state.readings[key]?.let{now-it.time in 0L..999L}==true}.toSet()
}

/** Historical values must use the same sensor as the current home turbo reading. */
fun panelPressureExtrema(p:PsaParam,state:DashboardState,now:Long):Pair<Double,Double>? {
    if(meterIsBoostPressure(p.label) && (p.label.equals("TurboPress",true) || panelVacuumEnabled(p.label,state.panel))){
        val slot=MeterSlot(p.label,showVacuum=true)
        val source=meterVacuumParameter(slot,state)
        if(source!=null && meterVacuumReading(slot,state,now,p.unit)!=null){
            return state.extrema[source.label]?.let{values->
                MeasurementUnits.pressure(values.first,source.unit,p.unit).first to MeasurementUnits.pressure(values.second,source.unit,p.unit).first
            }
        }
    }
    return state.extrema[p.label]
}

fun panelSupportsVacuum(key:String)=meterIsBoostPressure(key) || meterSupportsVacuum(key)
fun panelVacuumEnabled(key:String,config:PanelConfig)=config.vacuumEnabled[key] ?: true
fun panelPressureDefaultRange(p:PsaParam,config:PanelConfig):PanelRange? = if(panelSupportsVacuum(p.label))
    PanelRange(MeasurementUnits.pressure(if(panelVacuumEnabled(p.label,config))-1000.0 else 0.0,"mbar",p.unit).first,MeasurementUnits.pressure(2000.0,"mbar",p.unit).first)else null
