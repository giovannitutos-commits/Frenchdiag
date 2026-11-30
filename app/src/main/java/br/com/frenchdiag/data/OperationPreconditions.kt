package br.com.frenchdiag.data

/** Missing telemetry is not zero. Only DTC clearing may defer unknown conditions to the ECU after user confirmation. */
object OperationPreconditions {
    fun stopped(rpm:Double?,speed:Double?,allowUnavailableForClear:Boolean=false,requireRpm:Boolean=true,requireSpeed:Boolean=true):Boolean {
        val revs=rpm?.takeIf{it.isFinite() && it>=0}
        val velocity=speed?.takeIf{it.isFinite() && it>=0}
        if(revs!=null)check(revs==0.0){"Motor em funcionamento (${format(revs)} rpm). Desligue o motor e mantenha a ignição ligada."}
        if(velocity!=null)check(velocity==0.0){"Veículo em movimento (${format(velocity)} km/h). Imobilize o veículo antes de continuar."}
        if(!allowUnavailableForClear) {
            check(!requireRpm || revs!=null){"Rotação indisponível. Não foi possível confirmar motor parado para esta operação."}
            check(!requireSpeed || velocity!=null){"Velocidade indisponível. Não foi possível confirmar veículo parado para esta operação."}
        }
        return (requireRpm && revs==null) || (requireSpeed && velocity==null)
    }
    private fun format(value:Double)=String.format(AppText.locale,if(value%1.0==0.0)"%.0f"else"%.2f",value)
}
