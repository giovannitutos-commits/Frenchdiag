package br.com.frenchdiag.data
object ParameterUnits {
 fun options(unit:String):List<String> = when(unit){"°C","℃","°F"->listOf("°C","°F");"km/h","mph"->listOf("km/h","mph");"km","mi"->listOf("km","mi");"bar","mbar","kPa","Pa","MPa","psi"->MeasurementUnits.pressureOptions.filter{it!="ECU"};else->emptyList()}
 fun convert(value:Double,source:String,target:String):Pair<Double,String> {
  if(target !in options(source))return value to source
  return when {
   source in listOf("°C","℃") && target=="°F"->value*1.8+32 to target
   source=="°F" && target=="°C"->(value-32)/1.8 to target
   source in listOf("km","km/h") && target in listOf("mi","mph")->value*.621371192 to target
   source in listOf("mi","mph") && target in listOf("km","km/h")->value/.621371192 to target
   else->MeasurementUnits.pressure(value,source,target)
  }
 }
}
