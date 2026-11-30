package br.com.frenchdiag.data

fun PanelConfig.valueSize(key:String):Int=textSizes[key] ?: (fontSize+when(sizes[key]){3->8;2->4;else->0})

/** Global sizing only controls parameters that have not been locked individually. */
fun PanelConfig.withGlobalValueSize(value:Int):PanelConfig=copy(
    fontSize=value.coerceIn(12,40),
    textSizes=sizeLocks.associateWith{valueSize(it)},
    sizes=sizes.filterKeys{it in sizeLocks},
)
fun PanelConfig.withSizeLocked(key:String,locked:Boolean):PanelConfig = if(locked)copy(
    sizeLocks=sizeLocks+key,
    textSizes=textSizes+(key to valueSize(key).coerceIn(12,48)),
    spans=spans+(key to (spans[key] ?: if(sizes[key]==3)2 else 1)),
)else copy(sizeLocks=sizeLocks-key,textSizes=textSizes-key,sizes=sizes-key,spans=spans-key)
fun PanelConfig.withIndividualValueSize(key:String,value:Int):PanelConfig=
    withSizeLocked(key,true).copy(textSizes=textSizes+(key to value.coerceIn(12,48)))
fun PanelConfig.withIndividualSpan(key:String,value:Int):PanelConfig=
    withSizeLocked(key,true).copy(spans=spans+(key to value.coerceIn(1,columns)))

/** Layout presets leave all locked sizes and widths intact. */
fun PanelConfig.preservingLockedSizes(previous:PanelConfig):PanelConfig {
    val keys=previous.sizeLocks
    return copy(sizeLocks=keys,textSizes=textSizes.filterKeys{it !in keys}+keys.associateWith{previous.valueSize(it)},
        sizes=sizes.filterKeys{it !in keys}+previous.sizes.filterKeys{it in keys},
        spans=spans.filterKeys{it !in keys}+keys.associateWith{previous.spans[it] ?: if(previous.sizes[it]==3)2 else 1})
}
fun PanelConfig.withWidePanel(enabled:Boolean,landscapeMode:Boolean)=copy(
    widePanel=enabled,columns=if(!landscapeMode)columns.coerceAtMost(if(enabled)14 else 6)else columns)
