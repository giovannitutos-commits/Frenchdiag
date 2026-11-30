package br.com.frenchdiag.data

private val correctionDisplayKey=Regex("""^Cyl\.\d+AdvCorr$""",RegexOption.IGNORE_CASE)
internal fun telemetryDisplayDecimals(key:String):Int?=when {
    key==UNIFIED_ADVANCE_KEY || correctionDisplayKey.matches(key)->0
    meterIsBoostPressure(key) || meterSupportsVacuum(key)->1
    else->null
}
internal fun formatTelemetryNumber(value:Double,decimals:Int):String {
    val normalized=if(kotlin.math.abs(value)<.5/Math.pow(10.0,decimals.toDouble()))0.0 else value
    return String.format(AppText.locale,"%.${decimals}f",normalized)
}
