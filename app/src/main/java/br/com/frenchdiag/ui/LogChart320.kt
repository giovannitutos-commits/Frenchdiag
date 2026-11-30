package br.com.frenchdiag.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun LogChart320(model:DashboardModel,name:String,share:(java.io.File,String)->Unit){
 var catalog by remember(name){mutableStateOf<LogCatalog320?>(null)};var selected by remember(name){mutableStateOf(emptyList<String>())};var series by remember(name){mutableStateOf(emptyList<LogSeries320>())}
 var error by remember(name){mutableStateOf<String?>(null)};var loading by remember{mutableStateOf(false)};var expanded by remember{mutableStateOf(false)}
 var from by remember(name){mutableLongStateOf(0)};var until by remember(name){mutableLongStateOf(1)};var zoom by remember(name){mutableFloatStateOf(1f)};var pan by remember(name){mutableFloatStateOf(0f)}
 val scope=rememberCoroutineScope();val colors=listOf(Color(0xFF00B8D4),Color(0xFFFFB300),Color(0xFFAB87FF),Color(0xFFFF6170))
 LaunchedEffect(name){try{catalog=model.logCatalog(name);from=catalog!!.start;until=catalog!!.end;selected=catalog!!.channels.sortedBy{c->if(listOf("Revs","0C","TurboPress","FuelPress","__advance_correction__").any{c.label.endsWith(" · $it")})0 else 1}.take(4).map{it.key}}catch(e:Exception){error=e.message}}
 LaunchedEffect(name,selected,from,until){val c=catalog ?: return@LaunchedEffect;loading=true;try{series=model.logSeries(name,c.channels.filter{it.key in selected},from,until);error=null}catch(e:Exception){error=e.message}finally{loading=false}}
 fun export(excel:Boolean){scope.launch{try{share(model.exportWide(name,excel),"text/csv")}catch(e:Exception){error=e.message}}}
 Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)){
  Text("Comparar canais · eixos independentes",style=MaterialTheme.typography.titleMedium)
  Text("Pinça para ampliar e arraste para navegar. Cada cor usa sua própria escala e unidade original do arquivo. Lacunas inválidas não são ligadas.",style=MaterialTheme.typography.bodySmall)
  TextButton({expanded=!expanded}){Text(if(expanded)"Recolher canais"else"Escolher até 4 canais")}
  if(expanded)FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){catalog?.channels?.forEach{c->FilterChip(c.key in selected,{selected=if(c.key in selected)selected-c.key else (selected+c.key).takeLast(4)},label={Text(c.label+" · "+c.unit)})}}
  if(loading)LinearProgressIndicator(Modifier.fillMaxWidth())
  error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
  val min=from.toDouble();val span=(until-from).toDouble().coerceAtLeast(1.0);val width=span/zoom;val start=min+span*pan;val end=start+width
  val ink=MaterialTheme.colorScheme.onSurface;val grid=MaterialTheme.colorScheme.outlineVariant
  series.forEachIndexed{i,s->val values=s.points.filter{it.at.toDouble() in start..end}.mapNotNull{it.value};Text("${i+1}. ${s.channel.label} · ${values.minOrNull()?.let{String.format(java.util.Locale.ROOT,"%.2f",it)} ?: "—"} … ${values.maxOrNull()?.let{String.format(java.util.Locale.ROOT,"%.2f",it)} ?: "—"} ${s.channel.unit}",color=colors[i],style=MaterialTheme.typography.labelMedium)}
  Canvas(Modifier.fillMaxWidth().height(280.dp).testTag("multi_axis_log_chart").pointerInput(span){detectTransformGestures{centroid,delta,factor,_->val old=zoom;val new=(old*factor).coerceIn(1f,100f);val anchor=(centroid.x/size.width).coerceIn(0f,1f);pan=(pan+anchor/old-anchor/new-delta.x/size.width/new).coerceIn(0f,1f-1f/new);zoom=new}}){
   val pad=56.dp.toPx();val w=(size.width-pad*2).coerceAtLeast(1f);val h=size.height-24.dp.toPx()
   repeat(5){i->val y=i*h/4;drawLine(grid,Offset(pad,y),Offset(pad+w,y),1f)}
   series.forEachIndexed{i,s->val visible=s.points.filter{it.at.toDouble() in start..end};val ys=visible.mapNotNull{it.value};val lo=ys.minOrNull() ?: return@forEachIndexed;val hi=ys.maxOrNull() ?: return@forEachIndexed;val dy=(hi-lo).takeIf{it>0} ?: 1.0
    fun point(p:LogPoint320)=Offset(pad+((p.at-start)/width*w).toFloat(),h-((p.value!!-lo)/dy*h).toFloat())
    visible.zipWithNext().forEach{(a,b)->if(a.value!=null && b.value!=null)drawLine(colors[i],point(a),point(b),2.dp.toPx())}
    val paint=android.graphics.Paint().apply{color=colors[i].toArgb();textSize=9.dp.toPx();isAntiAlias=true};val x=if(i%2==0)(i/2)*26.dp.toPx()else size.width-pad+(i/2)*26.dp.toPx()
    drawContext.canvas.nativeCanvas.drawText(String.format(java.util.Locale.ROOT,"%.1f",hi),x,12.dp.toPx(),paint);drawContext.canvas.nativeCanvas.drawText(String.format(java.util.Locale.ROOT,"%.1f",lo),x,h,paint)
   }
  }
  Text("${java.util.Date(start.toLong())} até ${java.util.Date(end.toLong())}",style=MaterialTheme.typography.labelSmall)
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
   TextButton({catalog?.let{from=it.start;until=it.end};zoom=1f;pan=0f}){Text("Visão completa")}
   TextButton({from=start.toLong();until=end.toLong();zoom=1f;pan=0f},enabled=zoom>1){Text("Detalhar intervalo")}
  }
  Text("Até 3.000 pontos por canal, preservando extremos. Detalhar intervalo recarrega os dados da região ampliada.",style=MaterialTheme.typography.bodySmall)
  FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton({export(true)},enabled=catalog!=null){Text("CSV Excel")};OutlinedButton({export(false)},enabled=catalog!=null){Text("CSV MegaLogViewer")}}
 }
}
