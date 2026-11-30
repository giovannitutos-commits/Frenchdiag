package br.com.frenchdiag.ui
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
internal val LocalReducedVisuals319=staticCompositionLocalOf{false}
@Composable internal fun rememberReducedVisuals319():Boolean {
 val context=LocalContext.current;val prefs=remember(context){context.getSharedPreferences("settings",0)}
 var reduced by remember{mutableStateOf(prefs.getBoolean("reducedVisuals319",false))}
 DisposableEffect(prefs){val listener=android.content.SharedPreferences.OnSharedPreferenceChangeListener{p,k->if(k=="reducedVisuals319")reduced=p.getBoolean(k,false)};prefs.registerOnSharedPreferenceChangeListener(listener);onDispose{prefs.unregisterOnSharedPreferenceChangeListener(listener)}}
 return reduced
}
@Composable internal fun VisualPerformanceSwitch319(){
 val context=LocalContext.current;val reduced=LocalReducedVisuals319.current
 Surface(Modifier.fillMaxWidth().testTag("visual_performance_card"),shape=RoundedCornerShape(24.dp),color=MaterialTheme.colorScheme.surfaceContainerHigh,contentColor=MaterialTheme.colorScheme.onSurface){
  Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
   Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)){
    Text("Desempenho visual",style=MaterialTheme.typography.titleMedium)
    Text("Reduz animações e desfoque. Mantém leituras, gravação e alarmes.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
   }
   Switch(reduced,{context.getSharedPreferences("settings",0).edit().putBoolean("reducedVisuals319",it).apply()},Modifier.testTag("reduced_visuals"))
  }
 }
}
