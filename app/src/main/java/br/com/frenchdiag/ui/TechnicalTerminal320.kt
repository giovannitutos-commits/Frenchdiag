package br.com.frenchdiag.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import br.com.frenchdiag.data.*
import kotlinx.coroutines.launch

@Composable internal fun TechnicalTerminal320(model:DashboardModel,state:DashboardState,onDismiss:()->Unit,share:(java.io.File,String)->Unit){
 var command by remember{mutableStateOf("ATI")};var confirm by remember{mutableStateOf(false)};var monitor by remember{mutableStateOf(false)};var error by remember{mutableStateOf<String?>(null)};val scope=rememberCoroutineScope()
 fun send(){try{val normalized=TerminalPolicy.normalize(command);if(!TerminalPolicy.readOnly(normalized)){monitor=normalized=="ATMA";confirm=true}else model.terminalCommand(normalized)}catch(e:Exception){error=e.message}}
 ScreenDialog(onDismiss,DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)){ImmersiveWindow();AppSurface(Modifier.fillMaxSize().stableDrawingPadding()){
  Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   SettingsBackHeader("Terminal OBD / monitor CAN",onDismiss)
   Text("AT, consultas UDS e payloads ISO-TP pela conexão atual. A leitura normal é pausada durante cada operação; nunca é criada outra conexão paralela.",style=MaterialTheme.typography.bodySmall)
   OutlinedTextField(command,{command=it.take(128)},label={Text("Um comando por envio")},singleLine=true,modifier=Modifier.fillMaxWidth())
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(::send,enabled=state.connected && !state.demo && !state.operationBusy){Text("Enviar")};OutlinedButton({monitor=true;confirm=true},enabled=state.connected && !state.demo && !state.operationBusy){Text("Monitorar CAN · 3 s")}}
   Text("Monitor passivo ATMA: mantém os filtros/cabeçalhos atuais do adaptador. Nem todo adaptador suporta monitoramento. Não equivale a um sniffer de toda a rede sem a configuração apropriada.",style=MaterialTheme.typography.bodySmall)
   if(state.operationBusy)LinearProgressIndicator(Modifier.fillMaxWidth())
   error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
   SelectionContainer(Modifier.weight(1f)){Text(state.terminalLines.joinToString("\n").ifBlank{"As respostas brutas aparecerão aqui."},Modifier.fillMaxSize().verticalScroll(rememberScrollState()),style=MaterialTheme.typography.bodySmall,fontFamily=androidx.compose.ui.text.font.FontFamily.Monospace)}
   OutlinedButton({scope.launch{try{share(model.exportTerminal(),"text/plain")}catch(e:Exception){error=e.message}}},enabled=state.terminalLines.isNotEmpty()){Text("Exportar respostas")}
  }
 }}
 if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text(if(monitor)"Iniciar monitor passivo?"else"Confirmar comando técnico?")},text={Text(if(monitor)"Motor desligado e veículo parado. O monitor pausa as consultas por até 3 s e recupera o prompt antes de continuar."else"Motor desligado e veículo parado. Este comando pode alterar o estado da ECU/adaptador. A conexão será encerrada após a resposta para restaurar o perfil na próxima conexão.")},confirmButton={TextButton({confirm=false;model.terminalCommand(if(monitor)"ATMA"else command,true,monitor)}){Text("Confirmar")}},dismissButton={TextButton({confirm=false}){Text("Cancelar")}})
}
