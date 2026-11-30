package br.com.frenchdiag.ui
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
@Composable internal fun RecordingScopeControl(all:Boolean,onChange:(Boolean)->Unit){
 Column(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=14.dp).testTag("recording_scope"),verticalArrangement=Arrangement.spacedBy(8.dp)){
  Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
   Icon(AppMaterialIcons.PlaylistAddCheck,null,Modifier.size(24.dp),tint=MaterialTheme.colorScheme.primary)
   Text("Gravar todos os parâmetros",Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
   Switch(all,onChange,Modifier.testTag("record_all_parameters"))
  }
  Text(if(all)"Inclui os parâmetros da ECU ativa, mesmo fora da tela. As leituras visíveis mantêm prioridade. Consultas extras podem reduzir a frequência; o CSV mantém a idade e a qualidade de cada amostra."else "Grava os parâmetros em uso e suas dependências. Ative para incluir também os que estão fora da tela.",modifier=Modifier.fillMaxWidth().testTag("recording_scope_description"),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
 }
}
