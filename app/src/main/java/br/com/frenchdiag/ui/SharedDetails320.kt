@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
package br.com.frenchdiag.ui

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.delay

internal val LocalDetailOrigin320=staticCompositionLocalOf{0}
internal val LocalDetailLauncher320=staticCompositionLocalOf<((String)->Unit)?>{null}
internal val LocalShared320=staticCompositionLocalOf<SharedTransitionScope?>{null}
internal val LocalSharedVisibility320=staticCompositionLocalOf<AnimatedVisibilityScope?>{null}
@Composable internal fun Modifier.detailBounds320(key:String):Modifier {
 val origin=LocalDetailOrigin320.current;val shared=LocalShared320.current;val visibility=LocalSharedVisibility320.current;val base=this
 return if(LocalReducedVisuals319.current || shared==null || visibility==null)base else with(shared){base.sharedBounds(rememberSharedContentState(if(key.startsWith("sensor|") && key.count{it=='|'}==1)"$key|$origin"else key),visibility)}
}
@Composable internal fun SharedDetail320(route:String,model:DashboardModel,state:DashboardState,onBack:()->Unit,onWorkshop:()->Unit){
 var back by remember{mutableFloatStateOf(0f)};val scale by animateFloatAsState(1f-back*.12f,label="predictive detail scale")
 PredictiveBackHandler { events->try{events.collect{back=it.progress};onBack()}catch(e:CancellationException){back=0f;throw e}}
 val parts=route.split('|');val sensor=parts.firstOrNull()=="sensor";val key=parts.getOrNull(1).orEmpty()
 DisposableEffect(route){model.setFocusedGraph(if(sensor)comparisonPair(key,panelParameters(state))?.let{setOf(it.requested,it.measured)} ?: setOf(key)else emptySet());onDispose{model.setFocusedGraph(emptySet())}}
 AppSurface(Modifier.fillMaxSize().stableDrawingPadding().graphicsLayer{scaleX=scale;scaleY=scale;shape=RoundedCornerShape((back*32).dp);clip=back>0},color=MaterialTheme.colorScheme.surfaceContainerLowest){
  Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   SettingsBackHeader(if(sensor)"Gráfico do sensor"else"Detalhes da falha",onBack)
   AppSurface(Modifier.weight(1f).fillMaxWidth().detailBounds320(route).testTag("shared_detail_card"),shape=RoundedCornerShape(24.dp),color=MaterialTheme.colorScheme.surfaceContainerHigh){
    Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(16.dp)){
     if(sensor){
      val p=panelParameters(state).firstOrNull{it.label==key};var seconds by remember{mutableIntStateOf(30)};var now by remember{mutableLongStateOf(android.os.SystemClock.elapsedRealtime())}
      LaunchedEffect(Unit){while(true){now=android.os.SystemClock.elapsedRealtime();delay(250)}}
      Text(p?.let{parameterTitle(it,state)} ?: key,style=MaterialTheme.typography.headlineMedium)
      Text("Identificador original: $key",style=MaterialTheme.typography.labelMedium)
      p?.description?.takeIf{it.isNotBlank() && it!=key}?.let{Text(it,style=MaterialTheme.typography.bodySmall)}
      p?.let{val r=panelRelativePressure(it,state.readings[key],state,now);val value=displayReading(it,r,state);ExpressiveValue320(value.first,48,Modifier.fillMaxWidth(),.5f);Text(value.second)}
      p?.let{SensorHelp319(it)}
      ComparisonChart319(state,key,seconds,now)
      ExpressiveChoices(listOf("30 s","2 min","5 min"),listOf(30,120,300).indexOf(seconds),{seconds=listOf(30,120,300)[it]},Modifier.fillMaxWidth())
      val segments=PlotSeries.segments(state.series[key].orEmpty(),now-seconds*1000L,now);val values=segments.flatten().mapNotNull{it.value};val ink=MaterialTheme.colorScheme.primary;val grid=MaterialTheme.colorScheme.outlineVariant
      Canvas(Modifier.fillMaxWidth().height(300.dp).testTag("sensor_full_graph")){
       repeat(5){i->drawLine(grid,Offset(0f,size.height*i/4),Offset(size.width,size.height*i/4))}
       if(values.isNotEmpty()){val low=values.min();val range=(values.max()-low).takeIf{it>0} ?: 1.0
        segments.forEach{part->val path=Path();part.forEachIndexed{i,point->val x=((point.at-(now-seconds*1000L)).toFloat()/(seconds*1000))*size.width;val y=(size.height*(1-(point.value!!-low)/range)).toFloat();if(i==0)path.moveTo(x,y)else path.lineTo(x,y)};drawPath(path,ink,style=Stroke(2.dp.toPx()))}
       }
      }
      Text("Janela disponível limitada às 600 amostras retidas por canal.",style=MaterialTheme.typography.bodySmall)
      Text("Mínimo: ${values.minOrNull() ?: "—"} · Máximo: ${values.maxOrNull() ?: "—"} ${p?.unit.orEmpty()}",style=MaterialTheme.typography.bodySmall)
      if(values.isEmpty())Text("Aguardando amostras desta conexão. Nenhum dado foi simulado.")
     }else{
      val selected=selectedDtcState(state,key.toIntOrNull() ?: state.category);val code=parts.getOrNull(2).orEmpty();val fault=selected.faults.firstOrNull{it.fullCode==code}
      Text(code,style=MaterialTheme.typography.headlineLarge)
      Text(vehicleModuleName(selected.activeProfile?.category ?: selected.category),style=MaterialTheme.typography.titleMedium)
      Text(fault?.description ?: "Consulte a definição aplicável à ECU do veículo.")
      Text(fault?.let{diagnosticStatus(it,usesUdsFaultStatus(selected.activeProfile)).label} ?: "Status não classificado")
      DtcSeverityChip(br.com.frenchdiag.data.DtcGuide.lookup(code,(selected.activeProfile?.category ?: selected.category)==0,selected.activeProfile?.name?.startsWith("MED17")==true)?.severity)
      fault?.detail?.takeIf{it.isNotBlank()}?.let{Text(it)}
      DtcGuidanceContent(code,(selected.activeProfile?.category ?: selected.category)==0,selected.activeProfile?.name?.startsWith("MED17")==true)
      Text("Código bruto: ${fault?.rawCode ?: code} · Status ECU: ${fault?.status ?: "—"}",style=MaterialTheme.typography.bodySmall)
      state.workshop.firstOrNull{it.source.startsWith("Freeze frame") && code in it.codes}?.let{capture->
       Text("Freeze frame salvo · ${java.util.Date(capture.at)}",style=MaterialTheme.typography.titleMedium)
       capture.values.forEach{v->Text("${v.title}: ${v.value} ${v.unit}")}
      }
      Button(onWorkshop){Text("Freeze frame e relatório")}
      Text("O freeze frame disponível é o quadro gravado pela ECU no modo OBD-II. Não é inventado um quadro individual para cada código.",style=MaterialTheme.typography.bodySmall)
     }
    }
   }
  }
 }
}
