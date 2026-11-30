package br.com.frenchdiag.ui

import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*
import kotlinx.coroutines.delay

internal enum class HeaderLink(val label:String) {
    RECONNECTING("Reconectando à ECU…"),LIVE("Conectado"),CONNECTING("Conectando à central…"),NO_DATA("Adaptador conectado, sem dados atuais da ECU"),FAILED("Falha na conexão"),OFFLINE("Desconectado")
}
internal fun headerLink(state:DashboardState,now:Long):HeaderLink=when {
    state.reconnecting->HeaderLink.RECONNECTING
    state.connecting->HeaderLink.CONNECTING
    state.connected && (if(state.ecuLastValidAt>0) (now-state.ecuLastValidAt).coerceAtLeast(0)<=3000 else state.readings.values.any{it.value?.isFinite()==true && it.time>0 && (now-it.time).coerceAtLeast(0)<=3000})->HeaderLink.LIVE
    state.connected->HeaderLink.NO_DATA
    !state.autoNotice.isNullOrBlank() || !state.error.isNullOrBlank()->HeaderLink.FAILED
    else->HeaderLink.OFFLINE
}
@Composable internal fun HeaderConnectionIcon(state:DashboardState,onClick:()->Unit) {
    var now by remember{mutableLongStateOf(SystemClock.elapsedRealtime())}
    LaunchedEffect(Unit){while(true){now=SystemClock.elapsedRealtime();delay(1000)}}
    val status=headerLink(state,maxOf(now,SystemClock.elapsedRealtime()))
    val warning=if(MaterialTheme.colorScheme.background.luminance()<.5f)Color(0xFFFFB74D)else Color(0xFF9C6500)
    val tint=when(status){HeaderLink.LIVE->Color(0xFF43A047);HeaderLink.RECONNECTING,HeaderLink.CONNECTING,HeaderLink.NO_DATA->warning;HeaderLink.FAILED->MaterialTheme.colorScheme.error;else->MaterialTheme.colorScheme.onSurfaceVariant}
    IconButton(onClick,modifier=Modifier.padding(start=2.dp).size(32.dp).testTag("header_connection")) {
        Icon(when(status){HeaderLink.LIVE->AppMaterialIcons.Link;HeaderLink.RECONNECTING,HeaderLink.CONNECTING->AppMaterialIcons.Sync;HeaderLink.NO_DATA->AppMaterialIcons.WarningAmber;HeaderLink.FAILED->AppMaterialIcons.ErrorOutline;HeaderLink.OFFLINE->AppMaterialIcons.LinkOff},AppText.text(status.label),Modifier.size(18.dp),tint=tint)
    }
}
@Composable internal fun ConnectionDetailsDialog(state:DashboardState,onDismiss:()->Unit,onOpen:()->Unit) {
    AlertDialog(onDismissRequest=onDismiss,title={Text("Conexão com o carro")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text(headerLink(state,SystemClock.elapsedRealtime()).label)
        Text(if(state.connecting && !state.adapterReady)"Buscando adaptador…"else state.status)
        Text(when{state.connecting && !state.adapterReady->"Mantenha o adaptador ligado e confira o Bluetooth ou a rede Wi-Fi.";state.connecting || !state.connected->"Confira a ignição e o perfil da central. Abra a conexão para escolher o adaptador ou tentar novamente.";else->"A conexão está ativa. Aqui você pode trocar o adaptador ou desconectar."},style=MaterialTheme.typography.bodySmall)
        Text("Adaptador: ${state.adapter}")
        state.autoNotice?.takeIf{it.isNotBlank()}?.let{Text(it)}
        state.error?.takeIf{it.isNotBlank() && it!=state.autoNotice}?.let{Text(it)}
        Text("Última atualização: ${state.lastUpdate}")
    }},confirmButton={TextButton(onClick=onOpen){Text(if(state.connected)"Gerenciar conexão"else"Configurar / reconectar")}},dismissButton={TextButton(onClick=onDismiss){Text("Fechar")}})
}
