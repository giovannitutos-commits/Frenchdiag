package br.com.frenchdiag.car

import androidx.car.app.CarContext
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarIcon
import androidx.core.graphics.drawable.IconCompat
import br.com.frenchdiag.R
import br.com.frenchdiag.data.*

/** Latest state is read on each tick; no queue of intermediate CAN frames. */
internal class CarRefreshGate {
    private var last=Long.MIN_VALUE
    fun shouldRefresh(now:Long,critical:Boolean=false):Boolean {
        if(last==Long.MIN_VALUE || critical || now-last>=250){last=now;return true}
        return false
    }
}
internal class CarCriticalEvents {
    private var previous:Any?=null
    fun changed(s:DashboardState,alarms:Set<String>):Boolean {
        val gears=panelParameters(s).filter{it.label.contains("gear",true) || it.label.contains("selector",true)}.associate{it.label to s.readings[it.label]?.let{r->r.value to r.display}}
        val next=listOf(s.connected,s.connecting,s.codes,gears,alarms)
        val changed=previous!=null && previous!=next
        previous=next
        return changed
    }
}
internal enum class CarAlarmLevel { NORMAL, WARNING, CRITICAL }
internal object CarAlarmStatus {
    fun level(key:String,s:DashboardState,now:Long):CarAlarmLevel {
        val rule=s.panel.alarms[key] ?: return CarAlarmLevel.NORMAL
        val reading=s.readings[key] ?: return CarAlarmLevel.NORMAL
        val value=reading.value?.takeIf{it.isFinite()} ?: return CarAlarmLevel.NORMAL
        if(!s.connected || !rule.enabled || !rule.visual || !ReadingFreshness.fresh(key,reading.time,now))return CarAlarmLevel.NORMAL
        if(AlarmEvaluator.active(rule,reading,true,now,false,key))return CarAlarmLevel.CRITICAL
        // Use the configured rearm band as caution; no invented engine-specific limits.
        val margin=rule.hysteresis.coerceAtLeast(0.0)
        return if(if(rule.below)value<=rule.limit+margin else value>=rule.limit-margin)CarAlarmLevel.WARNING else CarAlarmLevel.NORMAL
    }
    fun criticalKeys(s:DashboardState,now:Long)=s.panel.alarms.keys.filter{level(it,s,now)==CarAlarmLevel.CRITICAL}.toSet()
}
internal fun carStatusIcon(context:CarContext,res:Int,level:CarAlarmLevel):CarIcon =
    CarIcon.Builder(IconCompat.createWithResource(context,res)).setTint(when(level){CarAlarmLevel.NORMAL->CarColor.PRIMARY;CarAlarmLevel.WARNING->CarColor.YELLOW;CarAlarmLevel.CRITICAL->CarColor.RED}).build()

internal fun carCanClear(s:DashboardState,now:Long):Boolean {
    if(!s.connected || s.demo || s.operationBusy)return false
    val params=panelParameters(s)
    val rpmKey=params.firstOrNull{it.label in listOf("0C","Revs") || it.unit=="rpm"}?.label ?: return false
    val speedKey=params.firstOrNull{it.label in listOf("0D","Speed","AvgFrontWheels") || it.unit in listOf("km/h","mph")}?.label ?: return false
    fun fresh(key:String)=s.readings[key]?.takeIf{ReadingFreshness.fresh(key,it.time,now)}?.value
    return runCatching{OperationPreconditions.stopped(fresh(rpmKey),fresh(speedKey));true}.getOrDefault(false)
}
