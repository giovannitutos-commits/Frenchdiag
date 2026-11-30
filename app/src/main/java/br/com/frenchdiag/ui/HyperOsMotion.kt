@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package br.com.frenchdiag.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import br.com.frenchdiag.R

// Keep live readings outside motion state; transitions run only when the destination changes.
internal val HyperOsMotionEasing = CubicBezierEasing(.2f, .8f, .2f, 1f)
internal const val HyperOsMotionDuration = 240
internal fun hyperOsForward(from:Int,to:Int)=to>from
internal fun <T> AnimatedContentTransitionScope<T>.hyperOsScreenTransition(forward:Boolean):ContentTransform {
    val direction=if(forward)1 else -1
    return ((slideInHorizontally(tween(HyperOsMotionDuration,easing=HyperOsMotionEasing)){direction*it} +
        fadeIn(tween(180))) togetherWith
        (slideOutHorizontally(tween(HyperOsMotionDuration,easing=HyperOsMotionEasing)){-direction*it/4} +
        fadeOut(tween(180)))).apply { targetContentZIndex=if(forward)1f else -1f }.using(null)
}

/** Spring only changes presentation; live telemetry is never interpolated. */
internal fun <T> AnimatedContentTransitionScope<T>.expressiveScreenTransition(forward:Boolean):ContentTransform {
    val direction=if(forward)1 else -1
    return ((slideInHorizontally(FrenchExpressiveMotion.defaultSpatialSpec()){direction*it/12}+
        scaleIn(FrenchExpressiveMotion.defaultSpatialSpec(),initialScale=.97f)+fadeIn(tween(120))) togetherWith
        fadeOut(tween(90))).using(null)
}

/** Native window motion keeps the outgoing screen alive until dismissal completes. */
@Composable internal fun ScreenDialog(onDismissRequest:()->Unit,properties:DialogProperties=DialogProperties(),content:@Composable ()->Unit) {
    val reduced=LocalReducedVisuals319.current
    val hyper=!reduced && LocalAppVisualStyle.current=="HYPEROS"
    val expressive=!reduced && LocalAppVisualStyle.current=="EXPRESSIVE"
    androidx.compose.ui.window.Dialog(onDismissRequest=onDismissRequest,properties=properties) {
        val view=LocalView.current
        val window=(view.parent as? DialogWindowProvider)?.window
        val originalAnimations=remember(window){window?.attributes?.windowAnimations ?: 0}
        SideEffect { window?.setWindowAnimations(if(hyper)R.style.HyperOsScreenMotion else originalAnimations) }
        if(expressive){
            val opening=remember{MutableTransitionState(false).apply{targetState=true}}
            AnimatedVisibility(visibleState=opening,enter=scaleIn(FrenchExpressiveMotion.defaultSpatialSpec(),initialScale=.97f)+fadeIn(tween(120)),exit=fadeOut(tween(90))){content()}
        }else content()
    }
}
