package br.com.frenchdiag.data

fun vehicleModuleName(category:Int):String=when(category){0->"Motor";8->"Câmbio";4->"Direção";1->"Climatização";2->"Display";9->"Pneus TPMS";else->"Central $category"}
data class ModuleReadings(val category:Int,val profile:PsaProfile?=null,val readings:Map<String,Reading> = emptyMap(),val faults:List<PsaFault>?=null,val checkedAt:Long=0,val notice:String?=null,val dtcError:String?=null)
fun combinedDtcCodes(state:DashboardState):List<String> = state.codes+state.modules.values.flatMap{m->m.faults.orEmpty().map{"${vehicleModuleName(m.category)} · ${it.fullCode}"}}
