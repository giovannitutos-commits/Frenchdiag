@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
package br.com.frenchdiag.ui

import androidx.compose.animation.core.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import br.com.frenchdiag.R
import br.com.frenchdiag.data.*
import kotlin.math.roundToInt

/** The OFL licensed font is bundled; weight/width vary without changing the measured value. */
@Composable internal fun ExpressiveValue320(value:String,size:Int,modifier:Modifier=Modifier,load:Float=0f){
 val weight by animateFloatAsState(500f+load.coerceIn(0f,1f)*220f,tween(220),label="variable gauge weight")
 val step=(weight/25).roundToInt()*25
 val family=remember(step){if(android.os.Build.VERSION.SDK_INT>=26)FontFamily(Font(R.font.roboto_flex,weight=FontWeight(step),variationSettings=FontVariation.Settings(FontVariation.weight(step),FontVariation.width(100f-(step-500)/220f*4))))else FontFamily.SansSerif}
 androidx.compose.foundation.layout.BoxWithConstraints(modifier,contentAlignment=androidx.compose.ui.Alignment.Center){
  val fontScale=androidx.compose.ui.platform.LocalDensity.current.fontScale
  val fit=if(maxWidth.value.isFinite())minOf(size.toFloat(),maxWidth.value/(value.length.coerceAtLeast(1)*.65f*fontScale)).coerceAtLeast(6f)else size.toFloat()
  Text(value,Modifier,fontFamily=family,fontWeight=FontWeight(step),fontSize=fit.sp,lineHeight=(fit*1.1f).sp,maxLines=1,softWrap=false,textAlign=TextAlign.Center)
 }
}
@Composable internal fun ResponsiveFeedback320(state:DashboardState){
 val c=rememberExperience();val haptic=LocalHapticFeedback.current;var wasRunning by remember{mutableStateOf(false)};var last by remember{mutableLongStateOf(0)};val peaks=remember{mutableMapOf<String,Double>()}
 LaunchedEffect(state.actionRunning){if(wasRunning && !state.actionRunning && c.haptics)haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove);wasRunning=state.actionRunning}
 LaunchedEffect(state.extrema,c.peakHaptics,state.connected){
  if(!state.connected || !c.peakHaptics || state.demo){peaks.clear();return@LaunchedEffect}
  val now=android.os.SystemClock.elapsedRealtime();val keys=state.focusedGraph.ifEmpty{state.pinned.take(4).toSet()}
  for(key in keys){val value=state.extrema[key]?.second ?: continue;val p=panelParameters(state).firstOrNull{it.label==key} ?: continue;val r=state.readings[key] ?: continue
   if(!ReadingFreshness.fresh(key,r.time,now))continue
   val old=peaks[key];if(old==null)peaks[key]=value;val delta=maxOf(kotlin.math.abs(old ?: value)*.02,.01)
   if(old!=null && value>=old+delta && now-last>=5000){last=now;peaks[key]=value;haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)}
  }
 }
}
