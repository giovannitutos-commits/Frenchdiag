package br.com.frenchdiag.ui
import org.junit.Test
import org.junit.Assert.*
class AutomotiveIcons338Test {
 @Test fun symbolsFollowCanonicalParametersNotTranslatedLabels(){
  val expected=mapOf("Coolant" to AutomotiveSymbol.COOLANT,"05" to AutomotiveSymbol.COOLANT,"TurboPress" to AutomotiveSymbol.TURBO,"TurboWastegate" to AutomotiveSymbol.TURBO,"OilPress" to AutomotiveSymbol.OIL,"IgnitionCoil" to AutomotiveSymbol.IGNITION,"FuelPress" to AutomotiveSymbol.FUEL,"InjectorCorrection" to AutomotiveSymbol.INJECTOR,"42" to AutomotiveSymbol.BATTERY,"Revs" to AutomotiveSymbol.RPM,"Gear" to AutomotiveSymbol.GEAR,"AirFlow" to AutomotiveSymbol.INTAKE,"Errors" to AutomotiveSymbol.FAULT)
  expected.forEach{(key,symbol)->assertEquals(key,symbol,automotiveSymbol(key))}
  assertEquals(AutomotiveSymbol.TEMPERATURE,automotiveSymbol("OutsideTemp","°C"))
  assertNotEquals(automotiveIcon("TurboPress").name,automotiveIcon("Coolant").name)
 }
}
