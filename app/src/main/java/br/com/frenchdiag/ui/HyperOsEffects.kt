package br.com.frenchdiag.ui

import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*
import dev.chrisbanes.haze.*
import dev.chrisbanes.haze.blur.*
import dev.chrisbanes.haze.glass.*
import io.github.itshedimisawi.vitro.Glass
import io.github.itshedimisawi.vitro.GlassAppearance
import io.github.itshedimisawi.vitro.GlassBackdrop
import io.github.itshedimisawi.vitro.glassEffect

/** The source is the app content only; the dock and its controls never capture themselves. */
internal val LocalDockBackdrop=staticCompositionLocalOf<HazeState?>{null}
@Composable internal fun Modifier.hyperOsBackdrop():Modifier {
    val state=LocalDockBackdrop.current
    val body=MaterialTheme.colorScheme.surface
    val style=remember(body){HazeBlurStyle { backgroundColor(body); blurRadius(20.dp) }}
    return if(state!=null)hazeBlur(HazeInput.Sources(state),style)else background(body.copy(alpha=.94f))
}
internal fun expressiveDockTint(opacity:Float)=(.08f+opacity.coerceIn(.1f,.9f)*.32f)
internal val LocalVitroDockBackdrop = staticCompositionLocalOf<GlassBackdrop?> { null }

@Composable
internal fun Modifier.dockBackdrop(appearance: AppAppearance, shape: RoundedCornerShape): Modifier {
    val colors = MaterialTheme.colorScheme
    if(LocalReducedVisuals319.current)return background(colors.surfaceContainerHigh)
    if(appearance.effectiveDockStyle=="PHOTOS")return photosDockBackdrop322(appearance,shape)
    if (appearance.effectiveDockStyle == "COLOROS") {
        return if (appearance.dockTranslucent) colorOsDockBackdrop(appearance.dockOpacity, shape)
        else background(Color(0xFF303030))
    }
    if (!appearance.dockTranslucent) return background(colors.surfaceContainerHigh)

    val source = LocalVitroDockBackdrop.current
    val dark = colors.background.luminance() < .5f
    val tint = (if (dark) Color(0xFF202020) else Color(0xFFF7F7F7)).copy(
        alpha = expressiveDockTint(appearance.dockOpacity)
    )
    val glass = remember(dark, tint) {
        Glass.Clear.copy(
            appearance = if (dark) GlassAppearance.Dark else GlassAppearance.Light,
            tint = tint,
            shadowOpacity = 0f
        )
    }
    return if (source != null) glassEffect(source, glass, shape)
    else background(colors.surfaceContainerHigh.copy(alpha = .65f + appearance.dockOpacity * .25f))
}

/** Neutral, borderless Vitro material; the source contains only app content. */
@Composable
internal fun Modifier.colorOsDockBackdrop(opacity: Float, shape: RoundedCornerShape): Modifier {
    if(LocalReducedVisuals319.current)return background(Color(0xFF303030))
    val source = LocalVitroDockBackdrop.current
    val strength = opacity.coerceIn(.1f, .9f)
    val tint = Color(0xFF303030).copy(alpha = .10f + strength * .32f)
    val glass = remember(tint) {
        Glass.Clear.copy(
            appearance = GlassAppearance.Dark,
            blurRadius = 30.dp,
            tint = tint,
            highlightIntensity = 0f,
            refractionAmount = 0.dp,
            dispersion = 0f,
            shadowOpacity = 0f
        )
    }
    return if (source != null) glassEffect(source, glass, shape)
    else background(Color(0xFF303030).copy(alpha = .45f + strength * .35f))
}
/** 1.5 physical pixels, strongest at the center of the pill's upper edge. */
internal fun Modifier.expressiveDockHighlight():Modifier=drawWithContent {
    drawContent()
    val radius=size.height/2f
    if(size.width>radius*2)drawLine(Brush.horizontalGradient(listOf(Color.White.copy(alpha=0f),Color.White.copy(alpha=.38f),Color.White.copy(alpha=0f))),Offset(radius,.8f),Offset(size.width-radius,.8f),strokeWidth=1.5f,cap=StrokeCap.Round)
}
/** RGB stays black throughout the fade, including the fully transparent endpoint. */
@Composable internal fun hyperOsHeaderBrush():Brush {
    val c=MaterialTheme.colorScheme
    return if(c.background.luminance()<.5f)Brush.verticalGradient(0f to Color.Black,.35f to Color.Black.copy(alpha=.94f),.75f to Color.Black.copy(alpha=.5f),1f to Color.Black.copy(alpha=0f))
    else Brush.verticalGradient(0f to c.surfaceContainerHigh,.4f to c.surfaceContainerHigh.copy(alpha=.96f),1f to c.background.copy(alpha=0f))
}
internal fun headerScrollsBehind(state:DashboardState,visible:Boolean,now:Long):Boolean {
    if(!visible || !state.appearance.headerGradient || state.operationBusy)return false
    return state.panel.alarms.none{(key,rule)->
        rule.visual && rule.visualStyle!="BORDER" && AlarmEvaluator.active(rule,state.readings[key],state.connected,now,state.alarmEvents.any{it.parameter==key && it.ended==null},key)
    }
}
