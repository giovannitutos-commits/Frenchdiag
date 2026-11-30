package br.com.frenchdiag.data

enum class ShiftStage { DISABLED, NO_SIGNAL, NORMAL, PREPARE, SHIFT }
data class RpmPlacement(val alignment:String="center",val below:Boolean=false):java.io.Serializable {
    fun normalized()=copy(alignment=alignment.takeIf{it in listOf("left","center","right")} ?: "center")
}
data class ShiftSettings(val enabled:Boolean=false,val target:Int=6000,val lead:Int=500,val hysteresis:Int=100,val scale:Float=1f,val widthPercent:Int=100,val compact:Boolean=false,
    val portraitRpm:RpmPlacement=RpmPlacement(),val landscapeRpm:RpmPlacement=RpmPlacement(),val cameraContour:Boolean=false) {
    fun rpmPlacement(landscape:Boolean)=if(landscape)landscapeRpm.normalized()else portraitRpm.normalized()
}
object RpmPlacementCodec {
    fun encode(value:RpmPlacement)=org.json.JSONObject().put("alignment",value.normalized().alignment).put("below",value.below).toString()
    fun decode(raw:String?):RpmPlacement=try{val j=org.json.JSONObject(raw ?: "{}");RpmPlacement(j.optString("alignment","center"),j.optBoolean("below",false)).normalized()}catch(_:Exception){RpmPlacement()}
}
object ShiftLight {
    const val MAX_AGE_MS=1500L
    fun evaluate(settings:ShiftSettings,rpm:Double?,sampleTime:Long,now:Long,previous:ShiftStage=ShiftStage.NORMAL):ShiftStage {
        if(!settings.enabled)return ShiftStage.DISABLED
        if(rpm==null || !rpm.isFinite() || rpm<0 || sampleTime<=0 || now<sampleTime || now-sampleTime>MAX_AGE_MS)return ShiftStage.NO_SIGNAL
        val target=settings.target.coerceIn(500,12000)
        val lead=settings.lead.coerceIn(0,target-100)
        val hysteresis=settings.hysteresis.coerceIn(0,300)
        return when {
            rpm>=target || previous==ShiftStage.SHIFT && rpm>=target-hysteresis->ShiftStage.SHIFT
            rpm>=target-lead || previous==ShiftStage.PREPARE && rpm>=target-lead-hysteresis->ShiftStage.PREPARE
            else->ShiftStage.NORMAL
        }
    }
}
