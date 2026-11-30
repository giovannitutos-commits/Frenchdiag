package br.com.frenchdiag.data

/** One validity rule shared by display, alarms, merge and exported quality. */
object ReadingFreshness {
    const val NORMAL_MS=8000L
    const val TPMS_MS=60000L
    fun limit(key:String)=when {key in setOf("0C","Revs","__shift__")->ShiftLight.MAX_AGE_MS;key.startsWith("P_")->TPMS_MS;else->NORMAL_MS}
    fun fresh(key:String,time:Long,now:Long)=time>0 && now-time in 0..limit(key)
}
internal fun pollingPause(economy:Boolean,phone:Boolean,car:Boolean,hasAlarms:Boolean)=if(economy && !phone && !car && !hasAlarms)250L else 1L
