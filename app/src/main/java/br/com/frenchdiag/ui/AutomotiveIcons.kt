package br.com.frenchdiag.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import java.util.Locale

internal enum class AutomotiveSymbol { TURBO,COOLANT,OIL,FUEL,BATTERY,RPM,SPEED,GEAR,INTAKE,IGNITION,INJECTOR,EXHAUST,TEMPERATURE,PRESSURE,CLOCK,CONNECTION,ECU,FAULT,THROTTLE,GENERIC }
internal fun automotiveSymbol(key:String,unit:String=""):AutomotiveSymbol {
 val k=key.lowercase(Locale.ROOT)
 return when {
  k=="__clock__"->AutomotiveSymbol.CLOCK
  k=="__connection__"->AutomotiveSymbol.CONNECTION
  k in listOf("__ecu__","__profile__")->AutomotiveSymbol.ECU
  k=="errors" || k.contains("dtc") || k.contains("fault")->AutomotiveSymbol.FAULT
  k.contains("throttle") || k.contains("pedal")->AutomotiveSymbol.THROTTLE
  k.contains("turbo") || k.contains("boost") || k.contains("wastegate")->AutomotiveSymbol.TURBO
  k in listOf("05","coolant","watertemp") || k.contains("coolant") || k.contains("cooling")->AutomotiveSymbol.COOLANT
  k.contains("ign") || k.contains("knock") || k.contains("advance") || k.contains("coil")->AutomotiveSymbol.IGNITION
  k.contains("oil")->AutomotiveSymbol.OIL
  k.contains("inject")->AutomotiveSymbol.INJECTOR
  k.contains("fuel") || k.contains("rail") || k=="2f"->AutomotiveSymbol.FUEL
  k.contains("fap") || k.contains("dpf") || k.contains("exhaust") || k.contains("lambda") || k.startsWith("o2")->AutomotiveSymbol.EXHAUST
  k.contains("battery") || k.contains("voltage") || k.contains("alternator") || k=="42" || unit=="V"->AutomotiveSymbol.BATTERY
  k in listOf("revs","rpm","0c")->AutomotiveSymbol.RPM
  k in listOf("speed","0d","avgfrontwheels") || unit in listOf("km/h","mph")->AutomotiveSymbol.SPEED
  k.contains("gear") || k.contains("transmission")->AutomotiveSymbol.GEAR
  k.contains("temp") || k=="0f" || unit in listOf("°C","℃","°F")->AutomotiveSymbol.TEMPERATURE
  k.contains("air") || k.contains("manifold") || k in listOf("0b","10")->AutomotiveSymbol.INTAKE
  k.contains("press") || k.contains("vacuum") || unit in listOf("bar","mbar","kPa","MPa","Pa","psi")->AutomotiveSymbol.PRESSURE
  else->AutomotiveSymbol.GENERIC
 }
}
internal fun automotiveIcon(key:String,unit:String=""):ImageVector=when(automotiveSymbol(key,unit)) {
 AutomotiveSymbol.TURBO->AppMaterialIcons.Toys;AutomotiveSymbol.COOLANT->AppMaterialIcons.DeviceThermostat;AutomotiveSymbol.OIL->AppMaterialIcons.Opacity;AutomotiveSymbol.IGNITION->AppMaterialIcons.FlashOn
 AutomotiveSymbol.FUEL->AppMaterialIcons.LocalGasStation;AutomotiveSymbol.BATTERY->AppMaterialIcons.BatteryChargingFull
 AutomotiveSymbol.RPM,AutomotiveSymbol.SPEED->AppMaterialIcons.Speed;AutomotiveSymbol.GEAR->AppMaterialIcons.Settings
 AutomotiveSymbol.INTAKE->AppMaterialIcons.FilterList;AutomotiveSymbol.INJECTOR->AppMaterialIcons.Colorize
 AutomotiveSymbol.EXHAUST->AppMaterialIcons.FilterAlt;AutomotiveSymbol.TEMPERATURE->AppMaterialIcons.Thermostat
 AutomotiveSymbol.PRESSURE->AppMaterialIcons.Compress;AutomotiveSymbol.CLOCK->AppMaterialIcons.Schedule
 AutomotiveSymbol.CONNECTION->AppMaterialIcons.BluetoothConnected;AutomotiveSymbol.ECU->AppMaterialIcons.Memory
 AutomotiveSymbol.FAULT->AppMaterialIcons.Warning;AutomotiveSymbol.THROTTLE->AppMaterialIcons.Tune
 else->AppMaterialIcons.Tune
}
