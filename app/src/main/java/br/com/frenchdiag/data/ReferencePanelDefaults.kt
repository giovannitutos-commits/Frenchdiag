package br.com.frenchdiag.data

/** Default selection and views in reading order.
 * Missing PIDs are omitted. No measurement or ECU capability is inferred by this preset.
 */
data class PanelPreset(val selected:List<String>,val config:PanelConfig)
object ReferencePanelDefaults {
    val cardRows=listOf(
        listOf("Gear","FuelLevel","ExternalTemp","IntakeAirPressInstr","IntakeAirPress"),
        listOf("FuelPressInstr","FuelPress","FuelPressReg","AlternatorTemp","AlternatorCurrent","ECUtemp"),
        listOf("UpO2Volt","DownO2Volt","UpO2Heat","DownO2Heat","UpMixCorr","DownMixCorr"))
    val pressureBars=listOf("Revs","TurboInstr","TurboPress","OilPressInstr","OilPress")
    val textRows=listOf("AirFlowInstr","AirFlow","ThrottleAngleInstr","ThrottleAngle","InCamDephaserInstr","InCamDephaser","InCamDephaserValve","TorqIgnAdvInstr","TorqIgnAdv","TorqAirFlowInstr","TorqAirFlow","TorqLost","TurboWastegate","TurboBlowOff")
    val lowerBars=listOf("AccelPedalPos","AlternatorCharge","OilPumpValve")
    val lowerText=listOf("KnockSensor","KnockSensorThr","Errors")
    val order=cardRows.flatten()+pressureBars+textRows+lowerBars+lowerText
    fun create(available:List<PsaParam>,landscape:Boolean=false):PanelPreset {
        val labels=available.map{it.label}.toSet()
        val reference="Revs" in labels
        val selected=if(reference)(order.filter{it in labels}+available.filter{it.label.startsWith("P_")}.map{it.label}).distinct() else available.map{it.label}.distinct()
        val columns=if(landscape)12 else 6
        val cards=if(reference)cardRows.flatten().toSet()+available.filter{it.label.startsWith("P_")}.map{it.label} else labels-setOf("0C")
        val styles=selected.associateWith{k->when {k in cards->"card";k in pressureBars || k in lowerBars || k=="0C"->"bar";else->"text"}}
        val spans=selected.associateWith{k->if(styles[k]!="card")columns else if(landscape)if(k in listOf("IntakeAirPressInstr","IntakeAirPress"))3 else 2 else if(k=="IntakeAirPress")2 else 1}
        return PanelPreset(selected,PanelConfig(columns=columns,fontSize=if(landscape)12 else 16,dense=true,showUnits=true,showExtrema=true,shortLabels=true,styles=styles,spans=spans,shiftPosition=-1))
    }
    fun bothOrientations(available:List<PsaParam>):PanelPreset {
        return create(available)
    }
}
