@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package br.com.frenchdiag.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*
import kotlinx.coroutines.delay

internal fun headerRate320(points:List<Pair<Long,Long>>,now:Long):Double? {
 val recent=points.filter{now-it.first in 0..5000};if(recent.size<2)return if(recent.isEmpty())0.0 else null
 val span=now-recent.first().first;if(span<1000)return null
 return (recent.last().second-recent.first().second).coerceAtLeast(0)*1000.0/span
}
@Composable internal fun liveHeaderBackground322(scrolled:Boolean)=if(scrolled)MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer

@Composable internal fun LiveHeader320(title:String,state:DashboardState,organizing:Boolean,onStatus:()->Unit,onRecord:()->Unit,onEdit:()->Unit,scrolled:Boolean,canEdit:Boolean=title=="Painel",canRecord:Boolean=title in listOf("Painel","Registros"),gradient:Boolean=state.appearance.headerGradient,onDtc:(()->Unit)?=null){
 val context=LocalContext.current;val prefs=remember(context){context.getSharedPreferences("workshop-draft",0)}
 var vehicle by remember{mutableStateOf(prefs.getString("vehicle","").orEmpty())};var now by remember{mutableLongStateOf(android.os.SystemClock.elapsedRealtime())};val rate=remember{mutableStateListOf<Pair<Long,Long>>()}
 DisposableEffect(prefs){val listener=android.content.SharedPreferences.OnSharedPreferenceChangeListener{p,k->if(k=="vehicle")vehicle=p.getString(k,"").orEmpty()};prefs.registerOnSharedPreferenceChangeListener(listener);onDispose{prefs.unregisterOnSharedPreferenceChangeListener(listener)}}
 LaunchedEffect(Unit){while(true){now=android.os.SystemClock.elapsedRealtime();delay(500)}}
 LaunchedEffect(state.connected,state.telemetryCount){if(!state.connected)rate.clear()else{val at=android.os.SystemClock.elapsedRealtime();if(rate.lastOrNull()?.second!=state.telemetryCount)rate.add(at to state.telemetryCount);while(rate.isNotEmpty() && at-rate.first().first>5000)rate.removeAt(0)}}
 val name=vehicle.ifBlank{(state.activeProfile?.name ?: state.selectedProfile).takeUnless{it=="OBD-II"}?.replace('_','.') ?: "Meu carro"}
 val readingRate=if(state.connected && !state.demo)headerRate320(rate,now)else null
 val status=if(state.operationBusy && state.connected)HeaderLink.LIVE else headerLink(state,maxOf(now,android.os.SystemClock.elapsedRealtime()))
 val live=state.connected && status==HeaderLink.LIVE && !state.demo
 val statusLabel=when{state.demo->"Simulado";status==HeaderLink.RECONNECTING->"Reconectando…";status==HeaderLink.CONNECTING->if(state.adapterReady)"Conectando à central"else"Buscando adaptador";live->"Conectado";status==HeaderLink.NO_DATA->"Sem leitura";status==HeaderLink.FAILED->"Reconectar";else->"Conectar"}
 val container=when{live->androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surfaceContainer,Color(0xFF268C61),.3f);status==HeaderLink.FAILED || status==HeaderLink.NO_DATA->diagnosticPalette().warningContainer;state.connecting || state.reconnecting->MaterialTheme.colorScheme.primaryContainer;else->MaterialTheme.colorScheme.surfaceContainerHigh}
 val dtcCount = dockDtcCount321(state)
 val contextText=when(title){"Registros"->"${state.sessions.size} arquivos CSV"+(if(state.recording)" · gravando"else "");"Diagnóstico"->dtcCount.let{if(it>0)"$it códigos conhecidos"else"Falhas e centrais"};"Oficina"->"Testes e manutenção";else->name+(readingRate?.let{" · ${String.format(AppText.locale,"%.0f",it)}/s"} ?: "")}
 AppSurface(Modifier.fillMaxWidth().testTag("live_header"),color=if(gradient)Color.Transparent else liveHeaderBackground322(scrolled),contentColor=MaterialTheme.colorScheme.onSurface){
  Row(Modifier.fillMaxWidth().heightIn(min=64.dp).padding(horizontal=8.dp,vertical=6.dp),horizontalArrangement=Arrangement.spacedBy(4.dp),verticalAlignment=Alignment.CenterVertically){
   Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){
    Text("FrenchDiag",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onSurface,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.testTag("header_app_name"))
    Text(title,style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.testTag("header_screen_title"))
    Text(contextText,style=MaterialTheme.typography.labelSmall,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.testTag("header_vehicle_context"))
   }
   AppSurface(onClick=onStatus,shape=if(state.connecting || state.reconnecting)RoundedCornerShape(18.dp)else CircleShape,color=container,modifier=Modifier.testTag("header_status_pill")){
    AnimatedContent(statusLabel,label="connection status pill"){label->Row(Modifier.padding(horizontal=10.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
     if(state.connecting || state.reconnecting)AppLoadingIndicator(Modifier.size(18.dp))else Icon(if(label=="Conectado")AppMaterialIcons.FiberManualRecord else if(state.autoTarget?.kind=="wifi")AppMaterialIcons.Wifi else AppMaterialIcons.Bluetooth,null,Modifier.size(if(label=="Conectado")8.dp else 16.dp),tint=if(label=="Conectado")Color(0xFF72D5A6)else MaterialTheme.colorScheme.primary)
     Text(label,modifier=Modifier.widthIn(max=148.dp),style=MaterialTheme.typography.labelMedium)
    }}
   }
   if (onDtc != null && dtcCount > 0) {
    val description = AppText.text("Abrir falhas do veículo")
    IconButton(
     onClick = onDtc,
     modifier = Modifier.size(48.dp).testTag("header_dtc")
      .semantics { contentDescription = description; stateDescription = "$dtcCount DTC" },
     colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.error)
    ) {
     BadgedBox(badge = { Badge { Text(if (dtcCount > 99) "99+" else dtcCount.toString()) } }) {
      Icon(AppMaterialIcons.WarningAmber, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.error)
     }
    }
   }
   if(canRecord){if(state.recording){
    val pulse=rememberInfiniteTransition(label="header rec");val alpha by pulse.animateFloat(.4f,1f,infiniteRepeatable(tween(700),RepeatMode.Reverse),label="header rec point")
    IconButton(onRecord,Modifier.size(40.dp).testTag("header_record").semantics{stateDescription="Gravação ativada"}){
     Icon(AppMaterialIcons.StopCircle,"Parar gravação CSV",Modifier.size(24.dp).graphicsLayer{this.alpha=.7f+.3f*alpha}.testTag("header_recording_dot"),tint=Color(0xFFFF453A))
    }
   }else IconButton(onRecord,Modifier.size(40.dp).testTag("header_record")){Icon(AppMaterialIcons.RadioButtonChecked,"Iniciar gravação CSV",Modifier.size(24.dp),tint=MaterialTheme.colorScheme.onSurface)}
   }
   if(canEdit)IconButton(onEdit,Modifier.size(40.dp).testTag("header_edit")){Icon(if(organizing)AppMaterialIcons.Done else AppMaterialIcons.Edit,if(organizing)"Concluir organização"else"Editar painel")}
  }
 }
}
@Composable internal fun QuickConnectionSheet320(state:DashboardState,onDismiss:()->Unit,onChange:()->Unit,onDisconnect:()->Unit){
 ModalBottomSheet(onDismissRequest=onDismiss,containerColor=MaterialTheme.colorScheme.surfaceContainerLow){
  Column(Modifier.fillMaxWidth().heightIn(max=640.dp).verticalScroll(rememberScrollState()).padding(horizontal=24.dp).padding(bottom=32.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   Text("Conexão com o carro",style=MaterialTheme.typography.titleLarge)
   Text(if(state.connecting && !state.adapterReady)"Buscando adaptador…"else headerLink(state,android.os.SystemClock.elapsedRealtime()).label)
   Text(when{state.connecting && !state.adapterReady->"Confira se o scanner está ligado e se Bluetooth ou Wi-Fi estão disponíveis.";!state.connected->"Confira a ignição e o perfil da central. Use Configurar / reconectar para revisar a conexão.";else->"Leituras da central em andamento. Você pode conferir abaixo a qualidade das respostas."},style=MaterialTheme.typography.bodyMedium)
   val diagnosis=connectionDiagnosis(state)
   Text(diagnosis.stage,style=MaterialTheme.typography.titleMedium)
   Text(diagnosis.evidence)
   Text(diagnosis.action,style=MaterialTheme.typography.bodySmall)
   val exchanges=state.health.exchanges.takeLast(30);val valid=exchanges.count{it.usable}
   Text("Respostas válidas: $valid de ${exchanges.size}")
   Text("Latência média: ${exchanges.map{it.duration}.average().takeIf{it.isFinite()}?.let{"%.0f ms".format(it)} ?: "—"}")
   Text("Adaptador: ${state.adapter}")
   state.autoTarget?.address?.takeIf{it.isNotBlank()}?.let{Text("Endereço: $it")}
   Text("Protocolo: ${state.protocol}")
   Text("Perfil: ${state.activeProfile?.name ?: state.selectedProfile}")
   Text("O ELM não informa RSSI universal; a qualidade acima usa respostas reais.",style=MaterialTheme.typography.bodySmall)
   state.autoNotice?.let{Text(it,style=MaterialTheme.typography.bodySmall)}
   state.error?.let{Text(it,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.error)}
   Button(onChange,enabled=!state.operationBusy,modifier=Modifier.fillMaxWidth()){Text(if(state.connected)"Trocar adaptador"else"Configurar / reconectar")}
   OutlinedButton(onDisconnect,enabled=!state.actionRunning,modifier=Modifier.fillMaxWidth()){Text(if(state.connecting)"Cancelar conexão"else"Desconectar")}
  }
 }
}
