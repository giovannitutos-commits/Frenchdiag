@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,ExperimentalMaterial3Api::class,ExperimentalLayoutApi::class)
package br.com.frenchdiag.ui

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import br.com.frenchdiag.data.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun n(v:Double)=String.format(br.com.frenchdiag.data.AppText.locale,"%.1f",v)
private fun age(time:Long,now:Long)=if(time<=0)"sem leitura"else "${n((now-time).coerceAtLeast(0)/1000.0)} s"
private fun parameterName(key:String)=if(key=="__shift__")"Troca de marcha"else metrics.firstOrNull{it.id==key}?.title ?: title(key)
@Composable fun ConnectionQuality(state:DashboardState) {
    var open by remember{mutableStateOf(false)}
    var now by remember{mutableLongStateOf(SystemClock.elapsedRealtime())}
    LaunchedEffect(Unit){while(true){now=SystemClock.elapsedRealtime();delay(1000)}}
    val last=state.readings.values.filter{it.value!=null}.maxOfOrNull{it.time}
    val status=if(state.demo)"Simulação"else headerLink(state,now).label
    TextButton(onClick={open=true},modifier=Modifier.fillMaxWidth()){Text("Conexão · $status · detalhes",style=MaterialTheme.typography.labelMedium)}
    if(open)ScreenDialog(onDismissRequest={open=false},properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        AppSurface(Modifier.fillMaxSize().stableDrawingPadding()) {
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                SettingsBackHeader("Qualidade da conexão",{open=false})
                Text("${state.adapter} · $status")
                if(state.demo)Text("Dados simulados; não medem o adaptador.",color=MaterialTheme.colorScheme.tertiary)
                else {
                    val recent=state.health.exchanges.filter{now-it.at in 0..30000}
                    val span=state.health.exchanges.firstOrNull()?.let{(now-it.at).coerceIn(1000,30000)/1000.0} ?: 30.0
                    Text("Respostas: ${n(recent.size/span)}/s nos últimos até 30 s")
                    Text("Latência média: ${recent.map{it.duration}.average().takeIf{it.isFinite()}?.let{n(it)+" ms"} ?: "—"}")
                    Text("Trocas: ${state.health.attempts} · sem dados/erro: ${state.health.failures} · timeouts: ${state.health.timeouts}")
                    Text("Grupos sem valor decodificado: ${state.health.invalidGroups}")
                }
                Text("Idade e intervalo de cada leitura",fontWeight=FontWeight.Bold)
                Text("Uma resposta do adaptador não garante dado válido da ECU. Idade cresce sem nova leitura; o intervalo usa as duas últimas amostras.",style=MaterialTheme.typography.bodySmall)
                LazyColumn(Modifier.weight(1f)) {
                    items(panelParameters(state).distinctBy{it.label},key={it.label}){p->
                        val r=state.readings[p.label];val points=state.series[p.label].orEmpty().filter{it.value!=null}.takeLast(2)
                        ListItem(headlineContent={Text(parameterTitle(p,state))},supportingContent={Text("${if(r?.value==null)"sem valor atual"else age(r.time,now)} · intervalo ${if(points.size==2)n((points[1].at-points[0].at)/1000.0)+" s"else"—"}")})
                    }
                }
            }
        }
    }
}

@Composable fun OverlayChart(state:DashboardState,onSelection:(List<String>)->Unit) {
    val available=panelParameters(state).filter{it.enums.isEmpty() && it.kind!="string"}.distinctBy{it.label}
    val defaults=(listOf("Revs","TurboInstr","TurboPress","Coolant","0C","05")+available.map{it.label}).distinct().filter{k->available.any{it.label==k}}.take(4)
    val keys=state.graphKeys.ifEmpty{defaults}.filter{k->available.any{it.label==k}}.take(4)
    var select by remember{mutableStateOf(false)}
    var seconds by remember{mutableIntStateOf(30)}
    var frozen by remember(state.activeProfile?.name,state.selectedProfile){mutableStateOf<Map<String,List<TracePoint>>?>(null)}
    var anchor by remember{mutableLongStateOf(0)}
    var now by remember{mutableLongStateOf(SystemClock.elapsedRealtime())}
    LaunchedEffect(Unit){while(true){now=SystemClock.elapsedRealtime();delay(500)}}
    val end=if(frozen!=null)anchor else now;val start=end-seconds*1000L;val series=frozen ?: state.series
    val colors=listOf(Color(0xFF82B1FF),Color(0xFFFFD180),Color(0xFF69F0AE),Color(0xFFFF80AB))
    AppSurface(shape=RoundedCornerShape(20.dp),color=MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text("Comparar leituras",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
            ExpressiveGraphActions(frozen!=null,{select=true},{if(frozen==null){frozen=state.series;anchor=now}else frozen=null})
            ExpressiveChoices(listOf("30 s","2 min","5 min"),listOf(30,120,300).indexOf(seconds).coerceAtLeast(0),{seconds=listOf(30,120,300)[it]},Modifier.fillMaxWidth())
            Text("Escala independente por curva: mínimo na base e máximo no topo. Até 600 amostras por canal; a janela usa somente o período disponível. Valores e unidades estão na legenda.",style=MaterialTheme.typography.bodySmall)
            val foreground=MaterialTheme.colorScheme.outlineVariant
            Canvas(Modifier.fillMaxWidth().height(200.dp).semantics{contentDescription=AppText.text("Gráfico temporal com ${keys.size} curvas, janela de $seconds segundos")}) {
                repeat(5){i->val y=size.height*i/4;drawLine(foreground,Offset(0f,y),Offset(size.width,y),1.dp.toPx())}
                keys.forEachIndexed{i,key->
                    val segments=PlotSeries.segments(series[key].orEmpty(),start,end);val values=segments.flatten().mapNotNull{it.value}
                    if(values.isNotEmpty()) {
                        val low=values.min();val high=values.max()
                        segments.forEach{part->
                            val path=Path()
                            part.forEachIndexed{j,p->val x=((p.at-start).toDouble()/(end-start)*size.width).toFloat();val y=if(high==low)size.height/2 else (size.height*(1-(p.value!!-low)/(high-low))).toFloat()
                                if(j==0)path.moveTo(x,y)else path.lineTo(x,y)
                                drawCircle(colors[i],2.dp.toPx(),Offset(x,y))
                            };if(part.size>1)drawPath(path,colors[i],style=Stroke(2.dp.toPx()))
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("−$seconds s",style=MaterialTheme.typography.labelSmall);Text(if(frozen!=null)"CONGELADO"else if(state.connected)"AGORA"else"DESCONECTADO",style=MaterialTheme.typography.labelSmall)}
            keys.forEachIndexed{i,key->val p=available.first{it.label==key};val points=series[key].orEmpty().filter{it.at in start..end && it.value!=null};val values=points.map{it.value!!}
                fun format(v:Double)=displayReading(p,Reading(v,v.toString(),SystemClock.elapsedRealtime()),state).let{"${it.first} ${it.second}"}
                Text("${parameterTitle(p,state)} · ${if(values.isEmpty())"aguardando amostras"else "mín ${format(values.min())} · máx ${format(values.max())}"}",color=colors[i],style=MaterialTheme.typography.bodySmall)
            }
            if(series.isEmpty())Text("Conecte ao carro nas configurações. O gráfico usa as amostras desta conexão.",style=MaterialTheme.typography.bodySmall)
            Text("Lacunas e respostas sem valor interrompem a curva. A amostragem dos parâmetros pode ocorrer em instantes diferentes.",style=MaterialTheme.typography.labelSmall)
        }
    }
    if(select) {
        var chosen by remember{mutableStateOf(keys)};var query by remember{mutableStateOf("")}
        ScreenDialog(onDismissRequest={select=false},properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
            AppSurface(Modifier.fillMaxSize().stableDrawingPadding()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Curvas sobrepostas",style=MaterialTheme.typography.titleLarge)
                    Row{TextButton(onClick={select=false}){Text("Cancelar")};TextButton(onClick={onSelection(chosen);select=false},enabled=chosen.isNotEmpty()){Text("Salvar curvas")}}
                    OutlinedTextField(query,{query=it},label={Text("Buscar leitura")},modifier=Modifier.fillMaxWidth())
                    LazyColumn(Modifier.weight(1f)) {
                        items(available.filter{(it.label+AppText.text(parameterTitle(it,state))).contains(query,true)},key={it.label}){p->
                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Checkbox(p.label in chosen,{checked->chosen=if(checked)(chosen+p.label).take(4)else chosen-p.label},enabled=p.label in chosen || chosen.size<4);Text(parameterTitle(p,state))}
                        }
                    }
                }
            }
        }
    }
}

@Composable fun AlarmHistory(state:DashboardState,onExport:()->Unit) {
    var open by remember{mutableStateOf(false)}
    OutlinedButton(onClick={open=true},modifier=Modifier.fillMaxWidth()){Text("Histórico de alarmes · ${state.alarmEvents.size}")}
    if(open)ScreenDialog(onDismissRequest={open=false},properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        var filter by remember{mutableStateOf("Todos")};var expanded by remember{mutableStateOf<String?>(null)}
        AppSurface(Modifier.fillMaxSize().stableDrawingPadding()) {
            Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically){Text("Histórico de alarmes",Modifier.weight(1f),style=MaterialTheme.typography.titleLarge);TextButton(onClick={open=false}){Text("Fechar")}}
                TextButton(onClick=onExport,enabled=state.alarmEvents.isNotEmpty()){Text("Exportar alarmes CSV")}
                FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("Todos","Reais","Simulados").forEach{v->ExpressiveFilterChip(filter==v,{filter=v},label={Text(v)})}}
                state.historyError?.let{Text(it,color=MaterialTheme.colorScheme.error)}
                val events=state.alarmEvents.asReversed().filter{filter=="Todos" || it.simulated==(filter=="Simulados")}
                if(events.isEmpty())Text("Nenhum alarme neste filtro. Os próximos disparos serão registrados automaticamente.")
                LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    items(events,key={it.id}){e->AppOutlinedCard(Modifier.fillMaxWidth().clickable{expanded=if(expanded==e.id)null else e.id}) {
                        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                            Text("${parameterName(e.parameter)} · ${if(e.simulated)"SIMULADO"else"REAL"}",fontWeight=FontWeight.Bold)
                            Text("${e.profile} · ${SimpleDateFormat("dd/MM HH:mm:ss",Locale.getDefault()).format(Date(e.started))}",style=MaterialTheme.typography.labelMedium)
                            Text("${if(e.below)"Abaixo de"else"Acima de"} ${n(e.limit)} ${e.unit} · extremo ${n(e.extreme)} ${e.unit}")
                            Text("Duração ${n(e.durationMs/1000.0)} s · ${if(e.ended==null)"EM ANDAMENTO"else e.reason}",style=MaterialTheme.typography.bodySmall)
                            if(expanded==e.id){Text("Início ${n(e.initial)} · última leitura ${n(e.last)} ${e.unit}");Text("Leituras no disparo (unidades originais da ECU):",fontWeight=FontWeight.Bold,style=MaterialTheme.typography.bodySmall);e.context.forEach{(key,v)->Text("${parameterName(key)}: ${n(v)} ${e.contextUnits[key].orEmpty()}",style=MaterialTheme.typography.bodySmall)}}
                        }
                    }}
                }
                Text("Até 500 eventos no aparelho; os mais antigos são substituídos. Alarmes interrompidos pelo encerramento do app ficam identificados.",style=MaterialTheme.typography.labelSmall)
            }
        }
    }
}
