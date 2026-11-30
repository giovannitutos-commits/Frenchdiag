package br.com.frenchdiag.data

/** Legacy arrays seed both boards until the first orientation-specific save. */
fun MeterSettings.forOrientation324(landscape:Boolean)=MeterSettings(if(landscape)landscapeSlots ?: slots else slots)
fun MeterSettings.withOrientation324(edited:MeterSettings,landscape:Boolean)=if(landscape)copy(landscapeSlots=edited.slots)else copy(slots=edited.slots,landscapeSlots=landscapeSlots ?: slots)
