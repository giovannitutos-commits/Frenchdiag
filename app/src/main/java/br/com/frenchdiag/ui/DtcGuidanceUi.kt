package br.com.frenchdiag.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*

@Composable internal fun DtcGuidanceContent(code:String,engine:Boolean,thpProfile:Boolean=false){
 val note=DtcGuide.lookup(code,engine,thpProfile)
 CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface){
 Column(Modifier.fillMaxWidth().testTag("dtc_explanation"),verticalArrangement=Arrangement.spacedBy(8.dp)){
  if(note!=null){
   Text("O que significa",fontWeight=FontWeight.SemiBold)
   Text(note.meaning)
   Text("Possíveis causas",fontWeight=FontWeight.SemiBold)
   Text(note.causes)
   Text("O que verificar",fontWeight=FontWeight.SemiBold)
   Text(note.check)
   Text("Orientação geral para motor. Confirme a definição e o subtipo na documentação da ECU; as causas são hipóteses, não peças condenadas.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
   val uri=LocalUriHandler.current
   TextButton({runCatching{uri.openUri(DtcGuide.source)}}){Text("Referência dos códigos THP · Mundo THP")}
  }else{
   Text("Sem orientação complementar validada para este código e central. Use a descrição da ECU e o manual técnico do veículo.",style=MaterialTheme.typography.bodySmall)
  }
 }
}
}
