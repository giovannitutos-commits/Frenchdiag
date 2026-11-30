package br.com.frenchdiag.data

val DTC_TARGET_CATEGORIES=listOf(0,8,4,1,2)
fun primaryDtcCategory(s:DashboardState)=s.activeProfile?.category ?: s.category
fun dtcTargetSupported(s:DashboardState,category:Int):Boolean {
    if(category==Tpms.CATEGORY || category !in DTC_TARGET_CATEGORIES)return false
    if(s.activeProfile==null)return category==0 && s.category==0
    return category==primaryDtcCategory(s) || (s.activeProfile?.category==0 && s.protocol.startsWith("CAN"))
}
/** Present only one ECU's cached result; unknown/failed reads never become a clean bill of health. */
fun selectedDtcState(s:DashboardState,category:Int):DashboardState {
    if(category==primaryDtcCategory(s))return s.copy(modules=emptyMap(),connected=s.connected && dtcTargetSupported(s,category))
    val m=s.modules[category]
    return s.copy(category=category,activeProfile=m?.profile,selectedProfile=m?.profile?.name ?: "Não identificada",
        connected=s.connected && dtcTargetSupported(s,category),codes=m?.faults.orEmpty().map{it.fullCode},faults=m?.faults.orEmpty(),modules=emptyMap(),
        dtcRead=m?.faults!=null,dtcUpdatedAt=m?.checkedAt ?: 0,dtcPollError=m?.dtcError ?: m?.notice,actions=emptyList())
}
/** Secondary ECUs use a targeted 14 request only. Never fall back to OBD broadcast or engine date writes. */
internal suspend fun clearRoutedDtc(uds:Boolean,request:suspend (String,Long)->String) {
    val command=if(uds)"14FFFFFF"else"14FF00"
    check(PsaDecoder.body(request(command,15000),command)?.startsWith("54")==true){"A central selecionada não confirmou o apagamento."}
}

fun dtcTargetName(s:DashboardState,category:Int)=if(category==0 && s.activeProfile==null && s.selectedProfile=="OBD-II")"Motor/emissões · OBD-II"else vehicleModuleName(category)
fun invalidateDtcTarget(s:DashboardState,category:Int,identified:PsaProfile?=null,at:Long=System.currentTimeMillis()):DashboardState {
    if(category==primaryDtcCategory(s))return s.copy(codes=emptyList(),faults=emptyList(),dtcRead=false,dtcPollError=null)
    val previous=s.modules[category] ?: ModuleReadings(category)
    return s.copy(modules=s.modules+(category to previous.copy(profile=identified ?: previous.profile,faults=null,checkedAt=at,notice=null,dtcError=null)))
}
