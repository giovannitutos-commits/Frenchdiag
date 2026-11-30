package br.com.frenchdiag.data
object MeasurementUnits {
    val pressureOptions=listOf("ECU","mbar","bar","kPa","psi")
    private val pascals=mapOf("Pa" to 1.0,"mbar" to 100.0,"bar" to 100000.0,"kPa" to 1000.0,"MPa" to 1000000.0,"psi" to 6894.757293168)
    fun pressure(value:Double,source:String,target:String):Pair<Double,String> {
        val from=pascals[source] ?: return value to source
        val to=pascals[target] ?: return value to source
        return value*from/to to target
    }
}
