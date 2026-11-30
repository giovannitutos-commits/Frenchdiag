@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package br.com.frenchdiag.ui

import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.frenchdiag.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable internal fun DtcHeaderIndicator(s:DashboardState,onClick:()->Unit) {
    if((!s.dtcRead && s.modules.values.none{it.faults!=null}) || combinedDtcCodes(s).isEmpty())return
    val amber=if(s.connected)Color(0xFFFFC44D)else MaterialTheme.colorScheme.onSurfaceVariant
    BadgedBox(modifier=Modifier.padding(horizontal=6.dp),badge={Badge(containerColor=amber,contentColor=Color.Black){RawText(if(combinedDtcCodes(s).size>99)"99+"else combinedDtcCodes(s).size.toString())}}) {
        AppSurface(onClick=onClick,modifier=Modifier.height(32.dp).widthIn(min=42.dp).testTag("header_dtc").semantics{contentDescription=AppText.text("DTC: ${combinedDtcCodes(s).size} códigos. Abrir falhas.")},shape=RoundedCornerShape(10.dp),color=amber.copy(alpha=.14f),contentColor=amber) {
            Box(contentAlignment=Alignment.Center,modifier=Modifier.padding(horizontal=6.dp)){RawText("DTC",style=MaterialTheme.typography.labelLarge.copy(fontSize=12.sp,fontWeight=FontWeight.Bold))}
        }
    }
}

@Composable internal fun DtcFeedback(model:DashboardModel,s:DashboardState) {
    val current by rememberUpdatedState(s)
    val context=LocalContext.current
    LaunchedEffect(s.connected,s.dtcSettings.monitor,s.dtcSettings.sound,s.dtcSettings.vibration) {
        while(isActive) {
            val state=current;val event=state.pendingDtcAlert
            if(event!=null && model.consumeDtcAlert(event.id) && state.connected && state.dtcSettings.monitor && SystemClock.elapsedRealtime()-event.at in 0..15000) {
                val config=state.dtcSettings
                AlarmFeedback.play(context,config.sound,config.vibration,config.tone,config.volume,queued=true)
            }
            delay(150)
        }
    }
}

internal const val DTC_POPUP_DURATION_MS=15000L

@Composable internal fun DtcNotice(event:DtcEvent,onOpen:()->Unit,onDismiss:()->Unit,modifier:Modifier=Modifier) {
    val remaining=remember(event.id,event.at){(DTC_POPUP_DURATION_MS-(SystemClock.elapsedRealtime()-event.at).coerceAtLeast(0)).coerceIn(0,DTC_POPUP_DURATION_MS)}
    var visible by remember(event.id,event.at){mutableStateOf(remaining>0)}
    var completed by remember(event.id,event.at){mutableStateOf(false)}
    val dismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(event.id,event.at){delay(remaining);if(!completed){visible=false;completed=true;dismiss()}}
    if(!visible)return
    AppSurface(onClick={visible=false;completed=true;onOpen()},modifier=modifier.widthIn(max=600.dp).testTag("new_dtc_notice"),shape=RoundedCornerShape(24.dp),color=MaterialTheme.colorScheme.errorContainer,contentColor=MaterialTheme.colorScheme.onErrorContainer,tonalElevation=6.dp) {
        Row(Modifier.padding(start=16.dp,end=4.dp,top=10.dp,bottom=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            RawText("DTC",style=MaterialTheme.typography.labelLarge.copy(fontWeight=FontWeight.Bold))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text("Falhas detectadas",fontWeight=FontWeight.Bold)
                Text(event.codes.distinct().joinToString("\n"),modifier=Modifier.heightIn(max=100.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()).testTag("dtc_popup_codes"),style=MaterialTheme.typography.bodyMedium)
                Text("Toque para abrir falhas e apagar · fecha em 15 s",style=MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick={visible=false;completed=true;onDismiss()},modifier=Modifier.testTag("dismiss_dtc_popup")){Icon(AppMaterialIcons.Close,"Fechar aviso")}
        }
    }
}

@Composable internal fun DtcSettingsCard(s:DashboardState,onChange:(DtcAlertSettings)->Unit,startExpanded:Boolean=false) {
    val config=s.dtcSettings
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    var previewing by remember{mutableStateOf(false)}
    var expanded by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(startExpanded)}
    AppOutlinedCard(Modifier.fillMaxWidth().testTag("dtc_settings")) {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically){Text("Alerta de novos DTCs",Modifier.weight(1f),style=MaterialTheme.typography.titleMedium);TextButton(onClick={expanded=!expanded}){Text(if(expanded)"Recolher"else"Configurar")}}
            Row(verticalAlignment=Alignment.CenterVertically){Text("Monitorar enquanto conectado",Modifier.weight(1f));Switch(config.monitor,{onChange(config.copy(monitor=it))},Modifier.semantics{contentDescription=AppText.text("Monitoramento automático de DTCs")})}
            Text("A lista é consultada periodicamente, em torno de 10 s, usando a central selecionada. A ECU precisa disponibilizar o código para ele aparecer.",style=MaterialTheme.typography.bodySmall)
            if(s.dtcUpdatedAt>0)RawText(AppText.text("Última consulta: ")+java.text.SimpleDateFormat("HH:mm:ss",AppText.locale).format(java.util.Date(s.dtcUpdatedAt)),style=MaterialTheme.typography.bodySmall)
            s.dtcPollError?.let{Text("Consulta automática indisponível: $it",color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)}
            if(expanded) {
            Row(verticalAlignment=Alignment.CenterVertically){Text("Alerta sonoro",Modifier.weight(1f));Switch(config.sound,{onChange(config.copy(sound=it))},Modifier.semantics{contentDescription=AppText.text("Som de novos DTCs")})}
            SoundPicker(config.tone,{onChange(config.copy(tone=it))})
            Text("Volume do alerta: ${(config.volume*100).toInt()}%",style=MaterialTheme.typography.bodyMedium)
            ExpressiveSlider(config.volume,{onChange(config.copy(volume=it))},modifier=Modifier.semantics{contentDescription=AppText.text("Volume do alerta de DTC")})
            Row(verticalAlignment=Alignment.CenterVertically){Text("Vibração",Modifier.weight(1f));Switch(config.vibration,{onChange(config.copy(vibration=it))},Modifier.semantics{contentDescription=AppText.text("Vibração de novos DTCs")})}
            FilledTonalButton(onClick={scope.launch{previewing=true;try{AlarmFeedback.play(context,true,config.vibration,config.tone,config.volume,queued=true)}finally{previewing=false}}},enabled=!previewing){Text("Ouvir prévia")}
            }
            Text("O pop-up mostra os códigos por 15 segundos no Painel e no Cluster. Toque para abrir a tela de falhas. A primeira consulta mostra os códigos já presentes sem emitir som; novos códigos avisam uma vez nesta conexão. Uma resposta inválida mantém a última lista válida.",style=MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable internal fun ClearDtcAction(s:DashboardState,onClick:()->Unit) {
    val enabled=s.connected && !s.demo && !s.operationBusy
    Column(Modifier.fillMaxWidth().testTag("clear_dtc_action"),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Button(onClick=onClick,enabled=enabled,
            modifier=Modifier.fillMaxWidth().heightIn(min=56.dp).testTag("clear_dtc_button"),
            colors=ButtonDefaults.buttonColors(containerColor=MaterialTheme.colorScheme.errorContainer,contentColor=MaterialTheme.colorScheme.onErrorContainer)) {
            Icon(AppMaterialIcons.DeleteSweep,null,Modifier.size(24.dp))
            Spacer(Modifier.width(10.dp))
            Text("Apagar falhas",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
        }
        Text(when {
            !s.connected -> "Conecte ao carro para apagar as falhas."
            s.operationBusy -> "Aguarde a operação em andamento terminar."
            s.demo -> "Disponível quando conectado ao carro."
            else -> "Motor desligado e ignição ligada. Você confirma na próxima etapa."
        },modifier=Modifier.padding(horizontal=12.dp),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable internal fun DtcPreferencesDialog(state:DashboardState,onBack:()->Unit,onChange:(DtcAlertSettings)->Unit){
    StableModal(onDismiss=onBack,title="Alertas de falhas"){
        Column(Modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(16.dp)) {DtcSettingsCard(state,onChange,true)}
    }
}
