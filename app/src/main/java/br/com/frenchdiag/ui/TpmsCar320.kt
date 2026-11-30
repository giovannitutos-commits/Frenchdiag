package br.com.frenchdiag.ui
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*

@Composable internal fun TpmsCar320(state:DashboardState){
 val detector=remember{TpmsDrop320()};val now by produceState(android.os.SystemClock.elapsedRealtime()){while(true){value=android.os.SystemClock.elapsedRealtime();kotlinx.coroutines.delay(1000)}};val drops=remember{mutableStateMapOf<String,Boolean>()};val c=rememberExperience()
 LaunchedEffect(state.readings,state.connected,c.tpmsDropPsi){if(!state.connected){detector.reset();drops.clear()}else listOf("FL","FR","RL","RR").forEach{k->drops[k]=detector.sample(k,state.readings["P_${k}pressure"],android.os.SystemClock.elapsedRealtime(),c.tpmsDropPsi)}}
 val body=MaterialTheme.colorScheme.surfaceContainerHigh;val ink=MaterialTheme.colorScheme.outline;val danger=MaterialTheme.colorScheme.error
 Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
  Text("Estado dos pneus",style=MaterialTheme.typography.titleMedium)
  Box(Modifier.fillMaxWidth().height(310.dp)){
   Canvas(Modifier.width(130.dp).height(280.dp).align(Alignment.Center)){
    val w=size.width;val h=size.height;drawRoundRect(body,Offset(w*.15f,h*.03f),Size(w*.7f,h*.94f),CornerRadius(w*.24f,h*.16f));drawRoundRect(ink,Offset(w*.15f,h*.03f),Size(w*.7f,h*.94f),CornerRadius(w*.24f,h*.16f),style=androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
    drawRoundRect(ink.copy(alpha=.4f),Offset(w*.23f,h*.22f),Size(w*.54f,h*.52f),CornerRadius(12.dp.toPx()))
    listOf("FL" to Offset(0f,h*.19f),"FR" to Offset(w*.88f,h*.19f),"RL" to Offset(0f,h*.71f),"RR" to Offset(w*.88f,h*.71f)).forEach{(key,p)->drawRoundRect(if(drops[key]==true)danger else ink,p,Size(w*.12f,h*.14f),CornerRadius(4.dp.toPx()))}
   }
   listOf("FL" to Alignment.TopStart,"FR" to Alignment.TopEnd,"RL" to Alignment.BottomStart,"RR" to Alignment.BottomEnd).forEach{(key,align)->
    val pressure=state.readings["P_${key}pressure"]?.takeIf{state.connected && it.quality !in listOf("invalid","stale","unavailable") && now-it.time in 0..59999};val temp=state.readings["P_${key}temperature"]?.takeIf{state.connected && it.quality !in listOf("invalid","stale","unavailable") && now-it.time in 0..59999}
    AppSurface(Modifier.align(align).width(100.dp),shape=androidx.compose.foundation.shape.RoundedCornerShape(16.dp),color=if(drops[key]==true)MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainer){Column(Modifier.padding(8.dp)){
     Text(when(key){"FL"->"Dianteiro E";"FR"->"Dianteiro D";"RL"->"Traseiro E";else->"Traseiro D"},style=MaterialTheme.typography.labelSmall)
     Text((pressure?.value?.let{String.format(AppText.locale,"%.1f",it)} ?: "—")+" psi",style=MaterialTheme.typography.titleSmall)
     Text((temp?.value?.let{String.format(AppText.locale,"%.0f",it)} ?: "—")+" °C",style=MaterialTheme.typography.bodySmall)
     if(drops[key]==true)Text("Queda rápida",color=danger,style=MaterialTheme.typography.labelSmall)
    }}
   }
  }
  Text("Vermelho: queda de ${c.tpmsDropPsi} psi ou mais em até 30 s de observações. Sem dados, a roda mostra —. A avaliação só acompanha o período em que esta tela está aberta.",style=MaterialTheme.typography.bodySmall)
  TextButton({detector.reset();drops.clear()}){Text("Reavaliar perdas de pressão")}
 }
}
