package br.com.frenchdiag.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import br.com.frenchdiag.data.*
import kotlinx.coroutines.flow.collect

internal object ContextualHaptics {
    @Suppress("DEPRECATION") fun play(context:Context,event:UiFeedbackEvent){
        if(!context.getSharedPreferences("contextual_haptics",0).getBoolean("enabled",true))return
        if(Settings.System.getInt(context.contentResolver,Settings.System.HAPTIC_FEEDBACK_ENABLED,1)==0)return
        val vibrator=context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if(!vibrator.hasVibrator())return
        runCatching {
            if(event==UiFeedbackEvent.DTC_CLEAR_CONFIRMED && Build.VERSION.SDK_INT>=29)vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            else if(Build.VERSION.SDK_INT>=26){
                if(event==UiFeedbackEvent.BLUETOOTH_READY)vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0,15,25,30,20),intArrayOf(0,35,70,35,0),-1))
                else vibrator.vibrate(VibrationEffect.createOneShot(25,VibrationEffect.DEFAULT_AMPLITUDE))
            }else vibrator.vibrate(if(event==UiFeedbackEvent.BLUETOOTH_READY)longArrayOf(0,20,25,25)else longArrayOf(0,25),-1)
        }
    }
}
@Composable internal fun ContextualFeedback(model:DashboardModel,state:DashboardState,foreground:Boolean){
    val context=LocalContext.current
    val enabled by rememberUpdatedState(foreground && !state.demo && state.appearance.effectiveDockStyle=="EXPRESSIVE")
    LaunchedEffect(model,context){model.contextualFeedback.collect{event->if(enabled)ContextualHaptics.play(context,event)}}
}
