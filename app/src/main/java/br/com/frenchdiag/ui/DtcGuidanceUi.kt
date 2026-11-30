package br.com.frenchdiag.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*

/** Cores de gravidade: o significado não depende só da cor; o texto e o símbolo sempre acompanham. */
@Composable private fun severityColors(severity:DtcSeverity):Pair<Color,Color>{
 val d=diagnosticPalette()
 return when(severity){
  DtcSeverity.INFO->d.success to d.successContainer
  DtcSeverity.ATTENTION->d.warning to d.warningContainer
  DtcSeverity.STOP->MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.errorContainer
 }
}

/** Etiqueta compacta de gravidade (símbolo + texto), para listas. */
@Composable internal fun DtcSeverityChip(severity:DtcSeverity?,modifier:Modifier=Modifier){
 if(severity==null)return
 val (fg,bg)=severityColors(severity)
 Surface(modifier.testTag("dtc_severity_chip").clearAndSetSemantics{contentDescription=AppText.text("Gravidade: ${severity.label}")},shape=RoundedCornerShape(50),color=bg,contentColor=fg){
  Row(Modifier.padding(horizontal=12.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
   RawText(severity.glyph,style=MaterialTheme.typography.labelLarge)
   Text(severity.label,fontWeight=FontWeight.SemiBold,style=MaterialTheme.typography.labelLarge)
  }
 }
}

@Composable private fun SeverityPanel(severity:DtcSeverity){
 val (fg,bg)=severityColors(severity)
 Surface(Modifier.fillMaxWidth().testTag("dtc_severity_panel"),shape=RoundedCornerShape(16.dp),color=bg,contentColor=fg){
  Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
   Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
    RawText(severity.glyph,style=MaterialTheme.typography.titleMedium)
    Text(severity.label,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium)
   }
   Text("Posso continuar dirigindo?",fontWeight=FontWeight.SemiBold,style=MaterialTheme.typography.labelLarge)
   Text(severity.drive,style=MaterialTheme.typography.bodyMedium)
  }
 }
}

@Composable internal fun DtcGuidanceContent(code:String,engine:Boolean,thpProfile:Boolean=false){
 val note=DtcGuide.lookup(code,engine,thpProfile)
 CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface){
 Column(Modifier.fillMaxWidth().testTag("dtc_explanation"),verticalArrangement=Arrangement.spacedBy(8.dp)){
  if(note!=null){
   note.severity?.let{SeverityPanel(it)}
   if(note.description.isNotBlank()){
    Text("Descrição completa",fontWeight=FontWeight.SemiBold)
    Text(note.description)
   }
   Text("O que significa",fontWeight=FontWeight.SemiBold)
   Text(note.meaning)
   Text("Possíveis causas",fontWeight=FontWeight.SemiBold)
   Text(note.causes)
   Text("O que verificar",fontWeight=FontWeight.SemiBold)
   Text(note.check)
   if(note.solutions.isNotEmpty()){
    Text("Possíveis soluções (em ordem sugerida)",fontWeight=FontWeight.SemiBold,modifier=Modifier.testTag("dtc_solutions"))
    note.solutions.forEachIndexed{i,step->Text("${i+1}. $step")}
   }
   Text("Orientação geral para motor. Confirme a definição e o subtipo na documentação da ECU; as causas e soluções são hipóteses para investigação, não peças condenadas.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
   val uri=LocalUriHandler.current
   TextButton({runCatching{uri.openUri(DtcGuide.source)}}){Text("Referência dos códigos THP · Mundo THP")}
  }else{
   DtcGuide.family(code)?.let{RawText(it,style=MaterialTheme.typography.labelLarge)}
   Text("Sem orientação complementar validada para este código e central. Use a descrição da ECU e o manual técnico do veículo.",style=MaterialTheme.typography.bodySmall)
  }
 }
}
}
