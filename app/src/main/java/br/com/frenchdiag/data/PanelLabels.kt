package br.com.frenchdiag.data

/** Display aliases only: protocol keys, alarms, saved selections and CSV remain intact. */
fun panelTitle(p:PsaParam,state:DashboardState):String {
    val full=parameterTitle(p,state)
    val span=(state.panel.spans[p.label] ?: if(panelStyle(p,state.panel,state.formats)=="card" && state.panel.sizes[p.label]==3)2 else 1).coerceIn(1,state.panel.columns)
    if(!state.panel.shortLabels || span>1)return full
    Tpms.shortTitle(p.label)?.let{return it}
    val known=mapOf("Revs" to "Rotação","TurboInstr" to "Turbo sol.","TurboPress" to "Turbo",
        "OilPressInstr" to "Óleo sol.","OilPress" to "Press. óleo","AirCPress" to "A/C",
        "Coolant" to "Temp. água","Battery" to "Tensão","FuelLevel" to "Combust.",
        "ExternalTemp" to "Temp. ext.","AirFlowInstr" to "Ar sol.","AirFlow" to "Fluxo ar",
        "IntakeAirPressInstr" to "Adm. sol.","IntakeAirPress" to "Press. adm.",
        "ThrottleAngleInstr" to "Borb. sol.","ThrottleAngle" to "Borboleta",
        "InCamDephaserInstr" to "Com. adm. sol.","InCamDephaser" to "Com. adm.","InCamDephaserValve" to "Válv. adm.",
        "ExCamDephaserInstr" to "Com. esc. sol.","ExCamDephaser" to "Com. esc.","ExCamDephaserValve" to "Válv. esc.",
        "TorqIgnAdvInstr" to "Torque ign. sol.","TorqIgnAdv" to "Torque ign.","TorqAirFlowInstr" to "Torque ar sol.","TorqAirFlow" to "Torque ar",
        "TorqLost" to "Torque perda","AlternatorTemp" to "Temp. altern.","AlternatorCurrent" to "Corr. altern.",
        "AirManifold" to "Temp. colet.","AirTemp" to "Temp. ar","OilTemp" to "Temp. óleo", "GearOil" to "Temp. câmbio",
        "AtmosphPress" to "Press. atm.","TurboWastegate" to "Wastegate","TurboBlowOff" to "Blow-off",
        "FuelPressInstr" to "Comb. sol.","FuelPress" to "Press. comb.","FuelPressReg" to "Reg. comb.","AccelPedalPos" to "Acelerador",
        "AlternatorCharge" to "Carga altern.","OilPumpValve" to "Válv. óleo","ECUtemp" to "Temp. ECU",
        "KnockSensorThr" to "Deton. lim.","UpO2Volt" to "O₂ pré-cat.","DownO2Volt" to "O₂ pós-cat.",
        "UpO2Heat" to "Aquec. O₂ pré","DownO2Heat" to "Aquec. O₂ pós","UpMixCorr" to "Mist. pré-cat.","DownMixCorr" to "Mist. pós-cat.",
        "GearPos" to "Marcha eng.","GearLever" to "Alavanca","AvgFrontWheels" to "Rot. rod. diant.",
        "KmFrontWheels" to "Vel. diant.","RearLeftWheel" to "Roda tras. E","RearRightWheel" to "Roda tras. D",
        "EngTorque" to "Torque motor","ReqTorque" to "Torque ped.",
        "InputSpeed" to "Rot. entrada","OutputSpeed" to "Rot. saída","SteerTorque" to "Torque dir.","SteerAngle" to "Âng. direção",
        "PumpCurrent" to "Corr. bomba","PumpVolt" to "Tensão bomba","SteerStatus" to "Assist. dir.")
    return known[p.label] ?: full.replace("Temperatura","Temp.").replace("Pressão","Press.").replace("solicitado","sol.").replace("solicitada","sol.").replace("Injeção ","Inj. ").replace("Correção ","Corr. ").replace("Velocidade","Veloc.").replace("Combustível","Combust.")
}
