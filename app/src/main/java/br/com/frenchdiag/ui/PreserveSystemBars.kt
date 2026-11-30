package br.com.frenchdiag.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import br.com.frenchdiag.MainActivity

/** Clickable controls consume their press before the Final pass. Remember that
 * gesture at DOWN, so even controls that remove themselves at UP stay protected.
 * Scroll containers leave empty-space presses unconsumed; drags are rejected by
 * the window's tap tracker. This observer never consumes or delays input.
 */
internal fun Modifier.toggleBarsOnlyOnBlankSpace():Modifier=composed {
    val context=LocalContext.current
    val activity=generateSequence(context){(it as? android.content.ContextWrapper)?.baseContext?.takeUnless{base->base===it}}
        .filterIsInstance<MainActivity>().firstOrNull()
    pointerInput(activity){
        awaitPointerEventScope {
            while(true){
                val event=awaitPointerEvent(PointerEventPass.Final)
                event.changes.filter{!it.previousPressed && it.pressed && it.isConsumed}.forEach {
                    activity?.systemBarsVisibility?.preserveForInteraction(it.uptimeMillis)
                }
            }
        }
    }
}
