@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package br.com.frenchdiag.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable fun RecordsPage(model:DashboardModel,state:DashboardState,listState:LazyListState,onTrips:()->Unit,onImport:()->Unit,share:(File,String)->Unit,onDelete:(String)->Unit,topInset:androidx.compose.ui.unit.Dp=0.dp,bottomInset:androidx.compose.ui.unit.Dp=112.dp){
 val context=androidx.compose.ui.platform.LocalContext.current
 val scope=rememberCoroutineScope();var filter by rememberSaveable{mutableStateOf(SessionFilter())}
 var selected by rememberSaveable{mutableStateOf(emptyList<String>())};var confirm by remember{mutableStateOf(false)}
 var edit by remember{mutableStateOf<SessionInfo?>(null)};var exportMenu by remember{mutableStateOf(false)};var exporting by remember{mutableStateOf(false)}
 var markerNote by rememberSaveable{mutableStateOf<String?>(null)}
 var options by rememberSaveable{mutableStateOf(false)};var tools by rememberSaveable{mutableStateOf(false)};var communication by rememberSaveable{mutableStateOf(false)}
 val visible=remember(state.sessions,filter){filter.apply(state.sessions)}
 val groups=remember(visible){val df=SimpleDateFormat("dd/MM/yyyy",Locale.getDefault());visible.groupBy{df.format(Date(it.created))}}
 LaunchedEffect(visible.map{it.name}){selected=selected.filter{key->visible.any{it.name==key}}}
 fun archive(names:List<String>){exportMenu=false;exporting=true;scope.launch{try{share(model.exportSessions(names),"application/zip")}catch(e:Exception){model.error(e.message ?: "Falha na exportação.")}finally{exporting=false}}}
 fun csv(name:String){scope.launch{try{share(model.exportCsv(name),"text/csv")}catch(e:Exception){model.error(e.message ?: "Falha na exportação.")}}}
 markerNote?.let{note->AlertDialog(onDismissRequest={markerNote=null},title={Text("Marcar evento no log")},text={OutlinedTextField(note,{markerNote=it.take(200)},label={Text("O que aconteceu?")})},confirmButton={TextButton({scope.launch{val saved=model.markLogEvent(note.ifBlank{"Evento"});android.widget.Toast.makeText(context,if(saved)"Evento registrado"else"Aguarde o início de uma gravação",android.widget.Toast.LENGTH_SHORT).show()};markerNote=null},enabled=state.recording){Text("Marcar")}},dismissButton={TextButton({markerNote=null}){Text("Cancelar")}})}
 LazyColumn(state=listState,modifier=Modifier.fillMaxSize().testTag("page_scroll_3").padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(top=topInset,bottom=bottomInset)){
  item("header"){
   Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
    Text("Registros",Modifier.testTag("page_title_3"),style=MaterialTheme.typography.headlineLarge)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
     OutlinedButton(onImport,Modifier.weight(1f)){Icon(AppMaterialIcons.FileOpen,null);Spacer(Modifier.width(6.dp));Text("Importar")}
     Box(Modifier.weight(1f)){
      FilledTonalButton({exportMenu=true},Modifier.fillMaxWidth().testTag("records_export"),enabled=!exporting){Icon(AppMaterialIcons.IosShare,null);Spacer(Modifier.width(6.dp));Text(if(exporting)"Exportando…"else"Exportar")}
      DropdownMenu(exportMenu,{exportMenu=false}){
       DropdownMenuItem(text={Text("Todos os CSV (${state.sessions.size})")},onClick={archive(state.sessions.map{it.name})},enabled=state.sessions.isNotEmpty(),modifier=Modifier.testTag("export_all_csv"))
       DropdownMenuItem(text={Text("Resultados do filtro (${visible.size})")},onClick={archive(visible.map{it.name})},enabled=visible.isNotEmpty(),modifier=Modifier.testTag("export_filtered_csv"))
       DropdownMenuItem(text={Text("Selecionados (${selected.size})")},onClick={archive(selected)},enabled=selected.isNotEmpty(),modifier=Modifier.testTag("export_selected_csv"))
      }
     }
    }
    CsvRecordingCard(state.recording,state.samples,options,{model.setRecording(!state.recording)},{markerNote=""},{options=!options},startedAt=state.recordingStartedAt,lastSampleAt=state.recordingLastSampleAt,connected=state.connected){
     RecordingScopeControl(state.recordAllParameters,model::setRecordAllParameters)
     Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){Text("Log de comunicação",Modifier.weight(1f));Switch(state.traceEnabled,model::setTraceEnabled,modifier=Modifier.semantics{contentDescription="Gravar log de comunicação"})}
    }
    SessionFilterControls(filter){filter=it}
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text("${visible.size} de ${state.sessions.size} registros",Modifier.weight(1f),style=MaterialTheme.typography.titleMedium);TextButton({filter=filter.copy(oldestFirst=!filter.oldestFirst)}){Text(if(filter.oldestFirst)"Mais antigos"else"Mais recentes")}}
    if(selected.isNotEmpty())FlowRow{TextButton({selected=visible.map{it.name}}){Text("Selecionar resultados")};TextButton({confirm=true}){Text("Excluir (${selected.size})")};TextButton({selected=emptyList()}){Text("Cancelar seleção")}}
   }
  }
  if(visible.isEmpty())item("empty"){Note(if(state.sessions.isEmpty())"Nenhum registro salvo"else"Nenhum resultado","Inicie uma gravação, importe um arquivo ou ajuste os filtros.")}
  groups.forEach{(day,logs)->
   item("day_$day"){Text(day,style=MaterialTheme.typography.titleSmall,color=MaterialTheme.colorScheme.primary)}
   items(logs,key={it.name}){session->
    AppOutlinedCard(Modifier.fillMaxWidth().testTag("session_${session.name}")){
     Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
      Row(verticalAlignment=Alignment.CenterVertically){Checkbox(session.name in selected,{checked->selected=if(checked)(selected+session.name).distinct()else selected-session.name});Column(Modifier.weight(1f)){
       RawText(session.title.ifBlank{session.name.removeSuffix(".csv")},style=MaterialTheme.typography.titleSmall)
       RawText(SimpleDateFormat("HH:mm:ss",Locale.getDefault()).format(Date(session.created))+" · ${session.bytes/1024} KB · "+(if(session.name.startsWith("IMPORTADO-"))"Importado"else if(session.name.startsWith("SIMULADO-"))"Simulado"else"Veículo"),style=MaterialTheme.typography.bodySmall)
       if(model.activeSessionName==session.name)Text("Em gravação",color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.labelSmall)
      }}
      if(session.note.isNotBlank())Text(session.note,maxLines=3,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.bodyMedium)
      FlowRow(horizontalArrangement=Arrangement.spacedBy(4.dp)){
       TextButton({edit=session},Modifier.testTag("identify_${session.name}")){Text("Nome / nota")}
       TextButton({model.openStats(session.name)}){Text("Analisar")}
       TextButton({csv(session.name)}){Text("CSV")}
       var more by remember{mutableStateOf(false)}
       Box{IconButton({more=true}){Icon(AppMaterialIcons.MoreVert,"Mais opções")};DropdownMenu(more,{more=false}){
        if(session.name.startsWith("IMPORTADO-"))DropdownMenuItem(text={Text("Exportar arquivo original")},onClick={more=false;scope.launch{try{share(model.exportOriginal(session.name),"text/csv")}catch(e:Exception){model.error(e.message ?: "Falha ao exportar.")}}})
        DropdownMenuItem(text={Text("Excluir registro")},onClick={more=false;onDelete(session.name)})
       }}
      }
     }
    }
   }
  }
  item("tools"){
   TextButton({tools=!tools}){Text(if(tools)"Recolher ferramentas"else"Viagens e histórico de alarmes")}
   if(tools){OutlinedButton(onTrips,Modifier.fillMaxWidth()){Text("Viagens, mapa e consumo")};AlarmHistory(state){scope.launch{try{share(model.exportAlarms(),"text/csv")}catch(e:Exception){model.error(e.message ?: "Falha ao exportar.")}}}}
  }
  item("communication"){
   TextButton({communication=!communication}){Text("Comunicação · ${state.trace.size} linhas")}
   if(communication){TextButton({try{share(model.exportTrace(),"text/plain")}catch(e:Exception){model.error("Não foi possível compartilhar.")}}){Text("Compartilhar comunicação")};if(state.trace.isEmpty())Text("Sem tráfego registrado.")else RawText(state.trace.takeLast(36).joinToString("\n"),fontFamily=FontFamily.Monospace,style=MaterialTheme.typography.bodySmall)}
  }
 }
 edit?.let{session->SessionIdentityDialog(session,{edit=null}){title,note->model.identifySession(session.name,title,note)}}
 if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text("Excluir registros selecionados?")},text={Text("${selected.size} sessões serão excluídas deste aparelho.")},confirmButton={TextButton({model.deleteSessions(selected);selected=emptyList();confirm=false}){Text("Excluir")}},dismissButton={TextButton({confirm=false}){Text("Cancelar")}})
}
