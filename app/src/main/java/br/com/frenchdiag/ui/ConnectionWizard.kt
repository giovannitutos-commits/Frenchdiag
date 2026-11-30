@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,ExperimentalMaterial3Api::class,ExperimentalLayoutApi::class)
package br.com.frenchdiag.ui
import androidx.compose.ui.Alignment

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*

@Composable fun ConnectionWizard(s:DashboardState,paired:List<PairedDevice>,deviceNotice:String?,onDismiss:()->Unit,
    onPermission:()->Unit,onRefresh:()->Unit,onBluetoothSettings:()->Unit,onWifiSettings:()->Unit,
    onProfile:()->Unit,onStop:()->Unit,onConnect:(PairedDevice?,Boolean,String,String)->Unit,
    onAuto:(Boolean)->Unit,onForget:()->Unit,firstRun:Boolean=false,onReconnect:(Boolean)->Unit={},onLossBeep:(Boolean)->Unit={},onFast:(Boolean)->Unit={}) {
    var advanced by rememberSaveable {mutableStateOf(false)}
    var wifi by rememberSaveable {mutableStateOf(s.autoTarget?.kind=="wifi")}
    var selected by rememberSaveable {mutableStateOf(s.autoTarget?.address)}
    var host by rememberSaveable {mutableStateOf(s.wifiHost)}
    var port by rememberSaveable {mutableStateOf(s.wifiPort)}
    val context=LocalContext.current
    val permission=Build.VERSION.SDK_INT<31 || ContextCompat.checkSelfPermission(context,Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED
    val busy=s.connected || s.connecting || s.reconnecting
    val canConnect=if(wifi)host.isNotBlank() && port.toIntOrNull()?.let{it in 1..65535}==true else permission && paired.any{it.address==selected}
    val connectBlocker=when {
        canConnect->null
        wifi && host.isBlank()->"Informe o endereço do adaptador para continuar."
        wifi->"Informe uma porta válida, entre 1 e 65535."
        !permission->"Permita o acesso ao Bluetooth para listar os adaptadores."
        paired.isEmpty()->"Pareie o adaptador no Android e atualize a lista."
        else->"Escolha o adaptador na lista para continuar."
    }
    StableModal(onDismiss=onDismiss,title="Conexão com o carro") {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text(if(s.reconnecting)s.status else if(s.connected)"Carro conectado. Você já pode voltar ao painel."else if(s.connecting)"Estamos procurando a central do carro. Aguarde…"else"Vamos conectar em 3 passos.")
            if(firstRun && !busy)OutlinedButton(onDismiss,Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("first_run_skip_connection")){Text("Conhecer o painel sem conectar")}
            if(s.connecting)Column(horizontalAlignment=Alignment.CenterHorizontally,modifier=Modifier.fillMaxWidth()){AppLoadingIndicator();LinearWavyProgressIndicator(Modifier.fillMaxWidth())}
            s.autoNotice?.let{Text(it,style=MaterialTheme.typography.bodySmall)}
            if(!busy)friendlyConnectionHint(s.status)?.let{hint->
                Text("O que tentar",style=MaterialTheme.typography.titleSmall)
                Text(hint,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.error)
            }
            if(busy) {
                RawText(s.adapter,style=MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick=onStop,modifier=Modifier.fillMaxWidth()){Text(if(s.reconnecting)"Parar reconexão"else if(s.connecting)"Cancelar conexão"else"Desconectar do carro")}
            } else {
                Text("1 · Prepare o carro",style=MaterialTheme.typography.titleMedium)
                Text("Com o carro estacionado, encaixe o adaptador na porta OBD2, normalmente abaixo do volante. Ligue a ignição. Não é necessário ligar o motor para conectar.",style=MaterialTheme.typography.bodyMedium)
                Text("2 · Como seu adaptador se conecta?",style=MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    ExpressiveFilterChip(selected=!wifi,onClick={wifi=false;if(permission)onRefresh()},label={Text("Bluetooth")})
                    ExpressiveFilterChip(selected=wifi,onClick={wifi=true},label={Text("Wi‑Fi")})
                }
                if(!wifi) {
                    Text("Escolha o adaptador OBD2, não o som do carro. Bluetooth clássico é suportado; adaptadores somente BLE não são compatíveis.",style=MaterialTheme.typography.bodySmall)
                    if(!permission)Button(onClick=onPermission,modifier=Modifier.fillMaxWidth()){Text("Permitir acesso ao Bluetooth")}
                    else {
                        paired.forEach { device->
                            AppOutlinedCard(onClick={selected=device.address},modifier=Modifier.fillMaxWidth()) {
                                ListItem(headlineContent={RawText(device.name)},supportingContent={Text(device.address)},leadingContent={RadioButton(selected==device.address,onClick={selected=device.address})})
                            }
                        }
                        if(paired.isEmpty())Text("Seu adaptador ainda não aparece? Primeiro pareie-o no Android. Use o PIN informado pelo fabricante, se solicitado.")
                    }
                    deviceNotice?.let{Text(it,color=MaterialTheme.colorScheme.error)}
                    TextButton(onClick=onBluetoothSettings){Text("Parear adaptador no Android")}
                    if(permission)TextButton(onClick=onRefresh){Text("Atualizar lista de adaptadores")}
                } else {
                    Text("Conecte o celular à rede Wi‑Fi do adaptador. Se o Android avisar que a rede não tem internet, mantenha a conexão.")
                    TextButton(onClick=onWifiSettings){Text("Escolher rede Wi‑Fi no Android")}
                    Text("Use o endereço e a porta do manual do adaptador.",style=MaterialTheme.typography.bodySmall)
                    OutlinedTextField(host,{host=it.trim()},label={Text("Endereço do adaptador")},singleLine=true,modifier=Modifier.fillMaxWidth())
                    OutlinedTextField(port,{port=it.filter(Char::isDigit).take(5)},label={Text("Porta")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),modifier=Modifier.fillMaxWidth())
                }
                Text("3 · Selecione a injeção / central",style=MaterialTheme.typography.titleMedium)
                Text(if(s.selectedProfile=="OBD-II")"Leitura padrão OBD2. Para começar, mantenha esta opção."else"Central selecionada: ${s.selectedProfile}",style=MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick=onProfile,modifier=Modifier.fillMaxWidth()){Text("Selecionar injeção / central")}
                Text("Escolha a central instalada no veículo. Se não souber, comece pela leitura padrão OBD2.",style=MaterialTheme.typography.bodySmall)
                ExpressiveConnectButton(enabled=canConnect,onClick={onConnect(paired.firstOrNull{it.address==selected},wifi,host,port)})
                connectBlocker?.let{Text(it,style=MaterialTheme.typography.bodySmall)}
            }
            HorizontalDivider()
            Row {Text("Conectar automaticamente ao abrir",Modifier.weight(1f));Switch(s.autoConnect,onAuto,modifier=Modifier)}
            TextButton({advanced=!advanced}){Text(if(advanced)"Ocultar modo avançado"else"Modo avançado · comunicação")}
            if(advanced){
            Row {Text("Reconectar se perder o adaptador",Modifier.weight(1f));Switch(s.reconnectOnLoss,onReconnect,modifier=Modifier.testTag("reconnect_switch"))}
            Row {Text("Bip por perda de leitura",Modifier.weight(1f));Switch(s.lossBeep,onLossBeep,modifier=Modifier.testTag("loss_beep_switch"))}
            Row {Text("Comunicação rápida · CAN",Modifier.weight(1f));Switch(s.fastCommunication,onFast,modifier=Modifier.testTag("fast_comm_switch"))}
            Text("Agrupa leituras OBD-II e PSA compatíveis após aprender as respostas. Se a central recusar, usa consultas individuais. Alterações valem na próxima conexão.",style=MaterialTheme.typography.bodySmall)
            Text(s.fastStatus,style=MaterialTheme.typography.bodySmall)
            Text(s.autoTarget?.label() ?: "Depois da primeira conexão bem-sucedida, vamos memorizar este adaptador.",style=MaterialTheme.typography.bodySmall)
            if(s.autoTarget!=null)TextButton(onClick=onForget){Text("Esquecer adaptador salvo")}
            Text("Detalhes técnicos",style=MaterialTheme.typography.titleMedium)
            ConnectionQuality(s)
            Text("Ao minimizar, a leitura continua em segundo plano. Se o adaptador sair de alcance, as tentativas de reconexão continuam com intervalos de até 15 s. Use Desconectar ou Parar reconexão para encerrar.",style=MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
