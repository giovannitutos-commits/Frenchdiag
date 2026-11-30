@file:OptIn(ExperimentalMaterial3Api::class,ExperimentalLayoutApi::class)
package br.com.frenchdiag.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import br.com.frenchdiag.data.*
import kotlinx.coroutines.launch
import java.io.File

@Composable fun WorkshopDialog(model:DashboardModel,s:DashboardState,onDismiss:()->Unit,share:(File,String)->Unit) {
    val context=androidx.compose.ui.platform.LocalContext.current
    val prefs=remember{context.getSharedPreferences("workshop-draft",android.content.Context.MODE_PRIVATE)}
    var vehicle by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(prefs.getString("vehicle",s.workshop.firstOrNull()?.vehicle ?: "").orEmpty())}
    var stage by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(prefs.getString("stage","Antes").orEmpty())}
    var beforeId by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(prefs.getString("before",null))}
    LaunchedEffect(vehicle,stage,beforeId){prefs.edit().putString("vehicle",vehicle).putString("stage",stage).putString("before",beforeId).apply()}
    val before=s.workshop.firstOrNull{it.id==beforeId}
    var exporting by remember{mutableStateOf(false)}
    val scope=rememberCoroutineScope()
    ScreenDialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        AppSurface(Modifier.fillMaxSize().stableDrawingPadding()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                SettingsBackHeader("Relatório para oficina",onDismiss)
                Text("Salve capturas antes e depois do serviço. São mantidas as 100 mais recentes neste aparelho.")
                OutlinedTextField(vehicle,{vehicle=it.take(80)},label={Text("Nome ou placa do veículo")},singleLine=true,modifier=Modifier.fillMaxWidth())
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("Antes","Depois").forEach{v->ExpressiveFilterChip(stage==v,{stage=v},label={Text(v)})}}
                Button(onClick={model.captureWorkshop(vehicle,stage,false)},enabled=s.connected && !s.operationBusy && vehicle.isNotBlank(),modifier=Modifier.fillMaxWidth()){Text("Capturar falhas e leituras ao vivo")}
                OutlinedButton(onClick={model.captureWorkshop(vehicle,stage,true)},enabled=s.connected && !s.operationBusy && vehicle.isNotBlank() && s.activeProfile==null,modifier=Modifier.fillMaxWidth()){Text("Ler freeze frame da ECU")}
                Text("Freeze frame é o estado gravado pela ECU quando uma falha ocorreu. Nesta versão, leitura padrão OBD-II, quadro 0, apenas quando disponível. Para usá-la, selecione OBD-II em Selecionar injeção / central, na tela de conexão. Não é substituído por leituras atuais.",style=MaterialTheme.typography.bodySmall)
                if(s.operationBusy)LinearProgressIndicator(Modifier.fillMaxWidth())
                before?.let{Text("Base da comparação: ${it.vehicle} • ${java.util.Date(it.at)}");TextButton(onClick={beforeId=null}){Text("Remover comparação")}}
                s.workshop.forEach{c->AppOutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        RawText("${c.vehicle} • ${AppText.text(c.stage)}",style=MaterialTheme.typography.titleMedium)
                        Text("${c.profile} • ${java.util.Date(c.at)}",style=MaterialTheme.typography.bodySmall)
                        Text(c.source,style=MaterialTheme.typography.labelMedium)
                        Text(c.codes.joinToString("\n"){WorkshopDescriptions.line(c,it)}.ifEmpty{"Nenhum código retornado"})
                        c.values.forEach{v->Text("${metrics.firstOrNull{it.id==v.title}?.title ?: title(v.title)}: ${"%.1f".format(v.value)} ${v.unit}",style=MaterialTheme.typography.bodySmall)}
                        FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            ExpressiveReportAction(if(before==null)"Exportar PDF"else"PDF comparativo",!exporting && (before==null || WorkshopPdf.compatible(before!!,c)),{scope.launch{exporting=true;try{share(model.exportWorkshop(c,before),"application/pdf")}catch(e:Exception){model.error(e.message ?: "Falha ao gerar PDF.")}finally{exporting=false}}},{beforeId=c.id},compareEnabled=!exporting)
                        }
                    }
                }}
                if(s.workshop.isEmpty())Text("Nenhuma captura salva. Conecte ao carro para começar.")
                if(exporting)ExpressiveExportProgress()
            }
        }
    }
}
