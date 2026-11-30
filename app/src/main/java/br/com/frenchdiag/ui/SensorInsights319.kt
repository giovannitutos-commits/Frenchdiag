package br.com.frenchdiag.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*

@Composable internal fun SensorHelp319(p:PsaParam){
 val help=sensorHelp(p)
 Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
  Text("O que mede",style=MaterialTheme.typography.titleSmall);Text(help.measures)
  Text("Unidade original da ECU: ${p.unit.ifBlank{"Sem unidade / estado"}}",style=MaterialTheme.typography.bodySmall)
  Text("Como interpretar",style=MaterialTheme.typography.titleSmall);Text(help.interpretation)
  Text("Faixa de referência: não validada para esta ECU. Limites configurados pelo usuário não representam uma faixa normal de fábrica.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
 }
}
@Composable internal fun ComparisonChart319(state:DashboardState,key:String,seconds:Int,now:Long){
 val pair=comparisonPair(key,panelParameters(state)) ?: return
 var visible by remember(key){mutableStateOf(false)}
 TextButton({visible=!visible},modifier=Modifier.testTag("toggle_comparison")){Text(if(visible)"Ocultar comparação"else"Comparar solicitado × medido")}
 if(!visible)return
 val a=PlotSeries.segments(state.series[pair.requested].orEmpty(),now-seconds*1000L,now)
 val b=PlotSeries.segments(state.series[pair.measured].orEmpty(),now-seconds*1000L,now)
 val values=(a+b).flatten().mapNotNull{it.value};val low=values.minOrNull() ?: 0.0;val high=values.maxOrNull() ?: 1.0;val range=(high-low).takeIf{it>0} ?: 1.0
 val requested=MaterialTheme.colorScheme.primary;val measured=MaterialTheme.colorScheme.tertiary;val grid=MaterialTheme.colorScheme.outlineVariant
 val unit=panelParameters(state).first{it.label==pair.measured}.unit
 Text("${pair.name} · $unit · escala compartilhada",style=MaterialTheme.typography.titleMedium)
 Text("● Solicitado",color=requested);Text("● Medido",color=measured)
 if(pair.name=="Turbo")Text("Pressões na referência original da ECU, sem subtrair a atmosfera.",style=MaterialTheme.typography.bodySmall)
 Text("${formatTelemetryNumber(low,2)} a ${formatTelemetryNumber(high,2)} $unit",style=MaterialTheme.typography.labelSmall)
 Canvas(Modifier.fillMaxWidth().height(220.dp).testTag("comparison_graph")){
  repeat(5){i->drawLine(grid,Offset(0f,size.height*i/4f),Offset(size.width,size.height*i/4f))}
  listOf(a to requested,b to measured).forEach{(segments,color)->segments.forEach{part->
   if(part.size==1){val point=part.first();drawCircle(color,3.dp.toPx(),Offset(((point.at-(now-seconds*1000L)).toFloat()/(seconds*1000L))*size.width,(size.height*(1-(point.value!!-low)/range)).toFloat()))}
   else {val path=Path();part.forEachIndexed{i,point->val x=((point.at-(now-seconds*1000L)).toFloat()/(seconds*1000L))*size.width;val y=(size.height*(1-(point.value!!-low)/range)).toFloat();if(i==0)path.moveTo(x,y)else path.lineTo(x,y)};drawPath(path,color,style=Stroke(2.dp.toPx()))}
  }}
 }
 if(a.isEmpty() || b.isEmpty())Text("Aguardando amostras dos dois canais. Lacunas não são preenchidas com valores simulados.",style=MaterialTheme.typography.bodySmall)
}
