package br.com.frenchdiag.ui
import br.com.frenchdiag.data.*
import kotlin.math.sin
/** UI-only values. This state is never published to DashboardModel, history or CAN. */
internal fun simulatedMeterState320(state:DashboardState,now:Long):DashboardState {
 val fraction=(.5+.48*sin(now/1800.0))
 val all=panelParameters(state)
 val readings=all.associate{p->val slot=state.meters.slots.firstOrNull{it.parameter==p.label} ?: MeterSlot(p.label);val range=meterRange(p,slot,state);var value=range.first+(range.second-range.first)*fraction
  state.panel.alarms[p.label]?.takeIf{it.enabled}?.let{rule->value=if(fraction>.7)rule.limit+(if(rule.below)-1 else 1)*maxOf(kotlin.math.abs(rule.limit)*.1,rule.hysteresis*2,.1)else value}
  p.label to Reading(value,value.toString(),now,now,"valid")}
 val rpm=readings["Revs"]?.value ?: readings["0C"]?.value ?: fraction*6000
 return state.copy(connected=true,demo=true,readings=readings,values=state.values+("0C" to rpm),rpmAt=now)
}
