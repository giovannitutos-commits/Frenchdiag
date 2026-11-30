package br.com.frenchdiag.ui

import android.os.SystemClock
import androidx.compose.runtime.*
import br.com.frenchdiag.data.*
import kotlinx.coroutines.delay
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.ui.unit.dp

/** Quiet streams must lose their colored border when the last sample expires. */
@Composable internal fun rememberAlarmBorderColor(key:String,state:DashboardState):String? {
    val rule=state.panel.alarms[key]
    val ticking=state.connected && rule?.enabled==true && rule.visual && rule.visualStyle=="BORDER"
    val now by produceState(SystemClock.elapsedRealtime(),key,ticking){
        if(ticking)while(true){value=SystemClock.elapsedRealtime();delay(500)}
    }
    return parameterBorderColor(key,state,maxOf(now,SystemClock.elapsedRealtime()))
}

/** An additive peripheral cue; individual borders and alarm messages keep their callbacks. */
@Composable internal fun PeripheralAlarm320(state:DashboardState,modifier:androidx.compose.ui.Modifier=androidx.compose.ui.Modifier){
 val config=rememberExperience();if(!config.edgeAlerts)return
 var now by remember{mutableLongStateOf(SystemClock.elapsedRealtime())}
 LaunchedEffect(state.connected){while(state.connected){now=SystemClock.elapsedRealtime();delay(250)}}
 val active=state.panel.alarms.filter{(key,rule)->rule.visual && AlarmEvaluator.active(rule,state.readings[key],state.connected,now,state.alarmEvents.any{it.parameter==key && it.ended==null},key)}
 if(active.isEmpty())return
 val critical=active.any{(key,rule)->val v=state.readings[key]?.value ?: return@any false;val margin=maxOf(rule.hysteresis,kotlin.math.abs(rule.limit)*.05,.01);if(rule.below)v<=rule.limit-margin else v>=rule.limit+margin}
 val transition=androidx.compose.animation.core.rememberInfiniteTransition(label="contorno de alarme")
 val alpha by transition.animateFloat(initialValue=if(critical).35f else .25f,targetValue=if(critical).95f else .6f,animationSpec=androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(if(critical)600 else 1200),androidx.compose.animation.core.RepeatMode.Reverse),label="intensidade")
 val color=if(critical)androidx.compose.ui.graphics.Color(0xFFFF4D3D)else androidx.compose.ui.graphics.Color(0xFFFFB547)
 androidx.compose.foundation.Canvas(modifier){val inset=4.dp.toPx();drawRoundRect(color.copy(alpha=alpha),topLeft=androidx.compose.ui.geometry.Offset(inset,inset),size=androidx.compose.ui.geometry.Size((size.width-2*inset).coerceAtLeast(0f),(size.height-2*inset).coerceAtLeast(0f)),cornerRadius=androidx.compose.ui.geometry.CornerRadius(24.dp.toPx()),style=androidx.compose.ui.graphics.drawscope.Stroke(5.dp.toPx()))}
}

private const val DTC_EDGE_DURATION_MS = 8000

@Composable
internal fun DtcEdgeAlert(state: DashboardState, modifier: Modifier = Modifier) {
    val codes = remember(state.codes, state.faults, state.modules) {
        buildSet {
            addAll(state.codes)
            state.faults.forEach { add(it.fullCode) }
            state.modules.values.forEach { module ->
                module.faults.orEmpty().forEach { add("${module.category}:${it.fullCode}") }
            }
        }
    }
    var previous by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(codes, state.connected) {
        val hasNewCode = state.connected && codes.any { it !in previous }
        if (state.connected || codes.isEmpty()) previous = ArrayList(codes)
        if (hasNewCode) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(DTC_EDGE_DURATION_MS, easing = LinearEasing))
        } else if (progress.value < 1f) {
            progress.animateTo(1f, tween(((1f - progress.value) * DTC_EDGE_DURATION_MS).toInt(), easing = LinearEasing))
        }
    }
    val visible by remember { derivedStateOf { progress.value < 1f } }
    if (visible) Canvas(modifier.testTag("dtc_edge_alert")) {
        val fraction = progress.value
        val envelope = minOf(1f, fraction / .07f, (1f - fraction) / .22f)
        val pulse = .78f + .22f * sin(6 * PI * fraction).toFloat()
        val strength = envelope * pulse
        val red = Color(0xFFFF253A)
        val inset = 6.dp.toPx()
        val topLeft = Offset(inset, inset)
        val outline = Size((size.width - 2 * inset).coerceAtLeast(0f), (size.height - 2 * inset).coerceAtLeast(0f))
        val corner = CornerRadius(23.dp.toPx())
        drawRoundRect(red.copy(alpha = strength * .18f), topLeft, outline, corner, style = Stroke(12.dp.toPx()))
        drawRoundRect(red.copy(alpha = strength * .35f), topLeft, outline, corner, style = Stroke(7.dp.toPx()))
        val sweep = Brush.linearGradient(
            listOf(red.copy(alpha = strength * .6f), Color(0xFFFF8A94).copy(alpha = strength), red.copy(alpha = strength * .6f)),
            start = Offset(0f, size.height * (2f * fraction - 1f)),
            end = Offset(size.width, size.height * (2f * fraction))
        )
        drawRoundRect(sweep, topLeft, outline, corner, style = Stroke(3.dp.toPx()))
    }
}
