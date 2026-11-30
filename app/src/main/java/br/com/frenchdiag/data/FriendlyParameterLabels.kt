package br.com.frenchdiag.data

/** Presentation only. Never changes PIDs, CSV keys, alarms or saved selections. */
fun friendlyParameterTitle(key:String):String? = mapOf(
 "InCamDephaserInstr" to "Comando de admissão solicitado",
 "InCamDephaser" to "Posição do comando de admissão",
 "InCamDephaserValve" to "Controle do comando de admissão",
 "ExCamDephaserInstr" to "Comando de escape solicitado",
 "ExCamDephaser" to "Posição do comando de escape",
 "ExCamDephaserValve" to "Controle do comando de escape",
 "TorqIgnAdvInstr" to "Torque por ignição solicitado",
 "TorqIgnAdv" to "Torque por ignição",
 "TorqAirFlowInstr" to "Torque por ar solicitado",
 "TorqAirFlow" to "Torque por ar",
 "TorqLost" to "Perdas de torque",
 "AirFlowInstr" to "Fluxo de ar solicitado", "AirFlow" to "Fluxo de ar",
 "ThrottleAngleInstr" to "Borboleta solicitada", "ThrottleAngle" to "Ângulo da borboleta",
 "TurboWastegate" to "Controle da wastegate", "TurboBlowOff" to "Válvula de alívio do turbo",
 "AlternatorCharge" to "Carga do alternador", "OilPumpValve" to "Controle da bomba de óleo",
 "Errors" to "Estado de falhas"
)[key]
