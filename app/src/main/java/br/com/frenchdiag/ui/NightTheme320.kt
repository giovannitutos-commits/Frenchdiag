@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package br.com.frenchdiag.ui

import android.content.Context
import android.hardware.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import br.com.frenchdiag.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job

@Composable internal fun rememberExperience():ExperienceConfig {
 val context=LocalContext.current;val prefs=remember(context){context.getSharedPreferences("settings",0)}
 var value by remember(prefs){mutableStateOf(ExperienceCodec.decode(prefs.getString("experience320",null)))}
 DisposableEffect(prefs){val listener=android.content.SharedPreferences.OnSharedPreferenceChangeListener{p,k->if(k=="experience320")value=ExperienceCodec.decode(p.getString(k,null))};prefs.registerOnSharedPreferenceChangeListener(listener);onDispose{prefs.unregisterOnSharedPreferenceChangeListener(listener)}}
 return value
}
@Composable internal fun rememberNightMode():Boolean {
 val c=rememberExperience();val context=LocalContext.current;val owner=LocalLifecycleOwner.current;val scope=rememberCoroutineScope()
 var hour by remember{mutableIntStateOf(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY))}
 var dark by remember{mutableStateOf<Boolean?>(null)}
 LaunchedEffect(c.night){if(c.night in listOf("TIME","LIGHT"))while(true){hour=java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);delay(30000)}}
 DisposableEffect(c.night,c.lux,owner){
  val manager=context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager;val sensor=manager?.getDefaultSensor(Sensor.TYPE_LIGHT)
  var registered=false;var candidate:Boolean?=null;var pending:Job?=null;dark=null
  val listener=object:SensorEventListener {
   override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int){}
   override fun onSensorChanged(event:SensorEvent){val lux=event.values.firstOrNull() ?: return;if(!lux.isFinite() || lux<0)return;val wanted=if(dark==true)lux<c.lux*1.6f else lux<c.lux
    if(wanted!=candidate){candidate=wanted;pending?.cancel();pending=scope.launch{delay(3000);if(candidate==wanted && registered)dark=wanted}}}
  }
  fun update(){val active=c.night=="LIGHT" && owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
   if(active && !registered && sensor!=null)registered=manager?.registerListener(listener,sensor,SensorManager.SENSOR_DELAY_NORMAL)==true
   else if(!active && registered){manager?.unregisterListener(listener);registered=false;pending?.cancel();candidate=null}}
  val observer=LifecycleEventObserver{_,_->update()};owner.lifecycle.addObserver(observer);update()
  onDispose{pending?.cancel();owner.lifecycle.removeObserver(observer);manager?.unregisterListener(listener)}
 }
 return when(c.night){"ON"->true;"TIME"->nightHours(hour,c.nightStart,c.nightEnd);"LIGHT"->dark ?: nightHours(hour,c.nightStart,c.nightEnd);else->false}
}
internal fun nightPalette(c:ColorScheme)=c.copy(
 background=Color.Black,surface=Color.Black,surfaceDim=Color.Black,surfaceBright=Color(0xFF151C25),
 surfaceContainerLowest=Color.Black,surfaceContainerLow=Color(0xFF080C12),surfaceContainer=Color(0xFF0D131C),surfaceContainerHigh=Color(0xFF141D29),surfaceContainerHighest=Color(0xFF1D2938),surfaceVariant=Color(0xFF1D2938),
 onBackground=Color(0xFFBEC8D5),onSurface=Color(0xFFBEC8D5),onSurfaceVariant=Color(0xFF8E9DB0),
 outline=Color(0xFF4E6178),outlineVariant=Color(0xFF253345),inverseSurface=Color(0xFFBEC8D5),inverseOnSurface=Color(0xFF111B27),
 error=Color(0xFFFF6B5A),onError=Color(0xFF37120B),errorContainer=Color(0xFF351A16),onErrorContainer=Color(0xFFE5BBB4))
