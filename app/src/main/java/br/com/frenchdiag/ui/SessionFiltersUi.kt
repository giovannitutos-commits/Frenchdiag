@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package br.com.frenchdiag.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*
import kotlinx.coroutines.launch
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable internal fun SessionFilterControls(filter:SessionFilter,onChange:(SessionFilter)->Unit){
 var expanded by remember{mutableStateOf(false)};val context=LocalContext.current
 OutlinedTextField(filter.query,{onChange(filter.copy(query=it))},singleLine=true,label={Text("Buscar nome, nota ou arquivo")},modifier=Modifier.fillMaxWidth().testTag("records_search"))
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
  TextButton({expanded=!expanded},Modifier.testTag("records_filters_toggle")){Text(if(expanded)"Recolher filtros"else"Data, hora e tipo")}
  TextButton({onChange(SessionFilter())},Modifier.testTag("records_clear_filters")){Text("Limpar filtros")}
 }
 if(expanded){
  Text("Data e hora de início dos arquivos",style=MaterialTheme.typography.titleSmall)
  Text("Os filtros selecionam arquivos; não recortam o conteúdo do CSV.",style=MaterialTheme.typography.bodySmall)
  fun date(value:Long?,change:(Long)->Unit){val c=Calendar.getInstance().apply{if(value!=null)timeInMillis=value};android.app.DatePickerDialog(context,{_,y,m,d->val day=Calendar.getInstance().apply{clear();set(y,m,d)};change(day.timeInMillis)},c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH)).show()}
  fun hour(value:Int?,change:(Int)->Unit){val c=Calendar.getInstance();val m=value ?: (c.get(Calendar.HOUR_OF_DAY)*60+c.get(Calendar.MINUTE));android.app.TimePickerDialog(context,{_,h,min->change(h*60+min)},m/60,m%60,true).show()}
  fun dayLabel(v:Long?)=v?.let{SimpleDateFormat("dd/MM/yyyy",Locale.getDefault()).format(Date(it))} ?: "Qualquer data"
  fun timeLabel(v:Int?)=v?.let{String.format(Locale.getDefault(),"%02d:%02d",it/60,it%60)} ?: "Qualquer hora"
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
   OutlinedButton({date(filter.startDay){onChange(filter.copy(startDay=it))}},Modifier.weight(1f).testTag("records_date_from")){Text("De: ${dayLabel(filter.startDay)}")}
   OutlinedButton({date(filter.endDay){onChange(filter.copy(endDay=it))}},Modifier.weight(1f).testTag("records_date_to")){Text("Até: ${dayLabel(filter.endDay)}")}
  }
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
   OutlinedButton({hour(filter.startMinute){onChange(filter.copy(startMinute=it))}},Modifier.weight(1f).testTag("records_time_from")){Text("De: ${timeLabel(filter.startMinute)}")}
   OutlinedButton({hour(filter.endMinute){onChange(filter.copy(endMinute=it))}},Modifier.weight(1f).testTag("records_time_to")){Text("Até: ${timeLabel(filter.endMinute)}")}
  }
  Text("O horário é aplicado em cada dia. Ex.: 22:00 até 02:00 inclui a faixa da madrugada.",style=MaterialTheme.typography.bodySmall)
  if(!filter.valid())Text("A data final precisa ser igual ou posterior à inicial.",color=MaterialTheme.colorScheme.error)
  FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){
   listOf("all" to "Todos","real" to "Veículo","imported" to "Importados","simulated" to "Simulados").forEach{(key,label)->FilterChip(filter.kind==key,{onChange(filter.copy(kind=key))},label={Text(label)})}
  }
 }
}

@Composable internal fun SessionIdentityDialog(session:SessionInfo,onDismiss:()->Unit,onSave:suspend(String,String)->Unit){
 var title by remember(session.name){mutableStateOf(session.title)};var note by remember(session.name){mutableStateOf(session.note)}
 var busy by remember{mutableStateOf(false)};var error by remember{mutableStateOf<String?>(null)};val scope=rememberCoroutineScope()
 ScreenDialog(onDismissRequest={if(!busy)onDismiss()},properties=androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
  ImmersiveWindow()
  AppSurface(modifier=Modifier.fillMaxSize().stableDrawingPadding(),shape=androidx.compose.foundation.shape.RoundedCornerShape(28.dp),color=MaterialTheme.colorScheme.surfaceContainerHigh) {
   Column(Modifier.fillMaxSize().padding(24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
    Text("Identificar registro",style=MaterialTheme.typography.headlineSmall)
    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
     OutlinedTextField(title,{title=it.take(80)},label={Text("Nome do log")},placeholder={Text("Ex.: Motor frio · etanol")},singleLine=true,modifier=Modifier.fillMaxWidth().testTag("session_title"))
     OutlinedTextField(note,{note=it.take(2000)},label={Text("Condição / nota")},placeholder={Text("Combustível, temperatura, marcha, teste realizado…")},minLines=3,maxLines=6,modifier=Modifier.fillMaxWidth().testTag("session_note"))
     Text("O nome será usado na lista e na exportação. A data original e os dados do CSV são preservados.",style=MaterialTheme.typography.bodySmall)
     error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End) {
     TextButton(onDismiss,enabled=!busy){Text("Cancelar")}
     TextButton(onClick={busy=true;scope.launch{try{onSave(title,note);onDismiss()}catch(e:Exception){error=e.message;busy=false}}},enabled=!busy,modifier=Modifier.testTag("session_identify_save")){Text(if(busy)"Salvando…"else"Salvar")}
    }
   }
  }
 }
}
