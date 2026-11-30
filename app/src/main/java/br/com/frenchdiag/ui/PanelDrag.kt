package br.com.frenchdiag.ui
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
internal fun movePanelParameter(order:List<String>,source:String,target:String):List<String> {
    val from=order.indexOf(source);val to=order.indexOf(target)
    if(from<0 || to<0 || from==to)return order
    return order.toMutableList().apply{removeAt(from);add(to,source)}
}
internal fun panelDropTarget(bounds:Map<String,Rect>,point:Offset):String?=bounds.entries.firstOrNull{it.value.contains(point)}?.key
