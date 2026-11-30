@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package br.com.frenchdiag.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import android.os.SystemClock
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable internal fun CsvRecordingCard(recording:Boolean,samples:Int,expanded:Boolean,onRecord:()->Unit,onMark:()->Unit,onExpand:()->Unit,startedAt:Long=0,lastSampleAt:Long=0,connected:Boolean=false,options:@Composable ()->Unit){
 val c=MaterialTheme.colorScheme
 val dark=c.background.luminance()<.5f
 val neutral=if(dark)Color(0xFF202124)else Color(0xFFF1F3F4)
 val ink=if(dark)Color(0xFFF1F3F4)else Color(0xFF202124)
 val muted=if(dark)Color(0xFFBDC1C6)else Color(0xFF5F6368)
 var now by remember{mutableLongStateOf(SystemClock.elapsedRealtime())}
 LaunchedEffect(recording,startedAt){while(recording && startedAt>0){now=SystemClock.elapsedRealtime();delay(1000)}}
 val duration=if(startedAt>0)((if(recording && connected)now else lastSampleAt)-startedAt).coerceAtLeast(0)/1000 else 0
 val elapsed=String.format(java.util.Locale.ROOT,"%02d:%02d:%02d",duration/3600,(duration/60)%60,duration%60)
 Surface(Modifier.fillMaxWidth().testTag("csv_recording_card"),shape=RoundedCornerShape(24.dp),color=neutral,contentColor=ink){
  Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
    Icon(if(recording)AppMaterialIcons.RadioButtonChecked else AppMaterialIcons.PauseCircle,null,Modifier.size(28.dp),tint=c.primary)
    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
     Text(if(recording && startedAt>0 && connected)"Gravando CSV"else if(recording)"Aguardando leituras"else"Gravação pausada",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
     Text("$samples amostras nesta conexão · $elapsed",style=MaterialTheme.typography.bodySmall,color=muted)
    }
   }
   FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
    androidx.compose.material3.Button(onRecord,Modifier.heightIn(min=48.dp).testTag("records_record_control"),colors=ButtonDefaults.buttonColors(containerColor=c.primary,contentColor=contrastInk(c.primary))){
     Icon(if(recording)AppMaterialIcons.Pause else AppMaterialIcons.RadioButtonChecked,null,Modifier.size(20.dp));Spacer(Modifier.width(8.dp));Text(if(recording)"Pausar"else"Gravar CSV")
    }
    OutlinedButton(onMark,Modifier.heightIn(min=48.dp).testTag("records_mark_event"),enabled=recording,colors=ButtonDefaults.outlinedButtonColors(contentColor=ink,disabledContentColor=muted)){Icon(AppMaterialIcons.Flag,null,Modifier.size(20.dp));Spacer(Modifier.width(8.dp));Text("Marcar evento")}
   }
   Text(if(recording)"O tempo começa com a primeira amostra. Os arquivos ficam salvos em Registros."else"Cada nova gravação cria um arquivo; o total de amostras se refere à conexão.",style=MaterialTheme.typography.bodySmall,color=muted)
   if(!recording)Text("Inicie a gravação para marcar eventos no CSV.",style=MaterialTheme.typography.bodySmall,color=muted)
   HorizontalDivider(color=muted.copy(alpha=.3f))
   androidx.compose.material3.TextButton(onExpand,Modifier.fillMaxWidth().testTag("records_recording_options"),colors=ButtonDefaults.textButtonColors(contentColor=ink)){
    Text(if(expanded)"Recolher opções"else"Opções de gravação",Modifier.weight(1f));Icon(if(expanded)AppMaterialIcons.ExpandLess else AppMaterialIcons.ExpandMore,null,Modifier.size(20.dp))
   }
   if(expanded)options()
  }
 }
}
