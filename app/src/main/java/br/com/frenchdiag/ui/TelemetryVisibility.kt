package br.com.frenchdiag.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned

/** Uses clipped bounds so off-screen cards do not compete with the current viewport. */
@Composable
internal fun Modifier.telemetryVisible(label: String, report: (String, Boolean) -> Unit): Modifier {
    val currentReport = rememberUpdatedState(report)
    val reported=remember(label){booleanArrayOf(false)}
    DisposableEffect(label) {
        onDispose { if(reported[0]){reported[0]=false;currentReport.value(label,false)} }
    }
    return onGloballyPositioned { coordinates ->
        val bounds = coordinates.boundsInWindow()
        val visible=coordinates.isAttached && bounds.width>0f && bounds.height>0f
        if(visible!=reported[0]){reported[0]=visible;currentReport.value(label,visible)}
    }
}
