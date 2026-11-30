@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package br.com.frenchdiag.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*

@Composable internal fun MotorTelemetryPage(state:DashboardState,onModule:(Int)->Unit,onConnect:()->Unit,onVisible:(String,Boolean)->Unit,onGraphsVisible:(Boolean)->Unit,onGraphSelection:(List<String>)->Unit,onPin:((String)->Unit)?=null){
    var graphs by rememberSaveable{mutableStateOf(false)}
    var query by rememberSaveable{mutableStateOf("")}
    DisposableEffect(graphs){onGraphsVisible(graphs);onDispose{onGraphsVisible(false)}}
    AppSurface(Modifier.fillMaxWidth().testTag("motor_summary"),shape=RoundedCornerShape(topStart=28.dp,topEnd=28.dp,bottomStart=12.dp,bottomEnd=28.dp),color=MaterialTheme.colorScheme.surfaceContainerHigh){
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                Icon(AppMaterialIcons.Speed,null,tint=if(state.connected)diagnosticPalette().success else MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f)){
                    Text((state.activeProfile?.name ?: state.selectedProfile).replace('_','.'),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
                    Text(if(state.connected)"Leitura ao vivo"else"Sem conexão",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(if(state.connected)"Atualizado · ${state.lastUpdate}"else"Conecte o adaptador para consultar os sensores.",style=MaterialTheme.typography.bodySmall)
            if(!state.connected)Button(onConnect,Modifier.fillMaxWidth(),enabled=!state.connecting){Text(if(state.connecting)"Conectando…"else"Conectar ao adaptador")}
        }
    }
    val parameters=panelParameters(state);val now=android.os.SystemClock.elapsedRealtime()
    val fresh=parameters.count{p->state.connected && state.readings[p.label]?.let{it.value?.isFinite()==true && ReadingFreshness.fresh(p.label,it.time,now)}==true}
    Text("$fresh de ${parameters.size} parâmetros com leitura atual",style=MaterialTheme.typography.bodySmall)
    ModuleCarousel320(state,onModule)
    AppSurface(onClick={graphs=!graphs},modifier=Modifier.fillMaxWidth().testTag("motor_graph_toggle"),shape=RoundedCornerShape(16.dp),color=MaterialTheme.colorScheme.surfaceContainer){
        Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
            Icon(AppMaterialIcons.ShowChart,null,tint=MaterialTheme.colorScheme.primary)
            Text("Gráficos",Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
            Icon(if(graphs)AppMaterialIcons.ExpandLess else AppMaterialIcons.ExpandMore,if(graphs)"Recolher gráficos"else"Abrir gráficos")
        }
    }
    AnimatedVisibility(graphs){Column(Modifier.animateContentSize(androidx.compose.animation.core.spring(dampingRatio=.7f,stiffness=400f))){OverlayChart(state,onGraphSelection)}}
    Text("Sensores da central",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
    PsaGrid(state,onVisible=onVisible,onPin=onPin)
    Text("As consultas desta aba são pausadas ao sair. Leituras exigidas pelo painel, alarmes, viagens ou Android Auto permanecem independentes.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable private fun FaultsPageContent(state:DashboardState,onRead:()->Unit,onModules:()->Unit,onWorkshop:()->Unit,onClear:()->Unit,onOperations:()->Unit,onDtcSettings:(DtcAlertSettings)->Unit,allowPrimaryActions:Boolean=true,readControl:(@Composable ()->Unit)?=null,clearControl:(@Composable ()->Unit)?=null){
    val detailLauncher=LocalDetailLauncher320.current
    var details by rememberSaveable{mutableStateOf<Set<String>>(emptySet())}
    var faultFilter by rememberSaveable{mutableIntStateOf(0)}
    var scopeInfo by rememberSaveable{mutableStateOf(false)}
    if(state.activeProfile?.category==Tpms.CATEGORY){
        Note("TPMS · somente leituras","Os PIDs fornecidos abrangem pressão e temperatura. Para consultar falhas, escolha outra central em Motor e centrais.")
        Button(onModules,Modifier.fillMaxWidth()){Text("Escolher central")};return
    }
    val codes=combinedDtcCodes(state)
    AppSurface(Modifier.fillMaxWidth().testTag("faults_summary"),shape=RoundedCornerShape(topStart=28.dp,topEnd=28.dp,bottomStart=12.dp,bottomEnd=28.dp),color=MaterialTheme.colorScheme.surfaceContainerHigh){
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                Icon(AppMaterialIcons.Search,null,tint=MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f)){
                    Text(if(state.dtcRead)(if(codes.size==1)"1 código retornado"else"${codes.size} códigos retornados")else"Consultar diagnóstico",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
                    Text(if(state.connected)"Central selecionada: ${vehicleModuleName(state.activeProfile?.category ?: state.category)}"else"Conecte ao carro para consultar",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if(readControl!=null)readControl()else Button(onRead,enabled=state.connected && !state.dtcLoading && !state.operationBusy,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp).testTag("read_faults")){
                if(state.dtcLoading){AppLoadingIndicator(Modifier.size(22.dp));Spacer(Modifier.width(8.dp))}
                Text(if(state.dtcLoading)"Consultando…"else"Ler falhas armazenadas")
            }
        }
    }
    if(showDtcSuccess320(state,codes.isEmpty())){DtcSuccessBadge320();Text("Nenhum código foi informado nesta consulta. Isso não descarta problemas mecânicos ou falhas em outras centrais. Se houver sintomas, consulte também as demais centrais disponíveis.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
    if(state.faults.isNotEmpty() || state.codes.isNotEmpty()){
        val uds=usesUdsFaultStatus(state.activeProfile)
        val hasActive=state.faults.any{diagnosticStatus(it,uds)==DiagnosticStatus.ACTIVE} || state.modules.values.any{module->module.faults.orEmpty().any{diagnosticStatus(it,usesUdsFaultStatus(module.profile))==DiagnosticStatus.ACTIVE}}
        ExpressiveChoices(listOf("Todas","Ativas","Pendentes","Histórico"),faultFilter,{faultFilter=it},Modifier.fillMaxWidth().testTag("fault_filters"))
        if(faultFilter==3)Text("Histórico reúne as confirmadas sem status ativo ou pendente nesta leitura. Status não classificado permanece em Todas.",style=MaterialTheme.typography.bodySmall)
        if(faultFilter==1 && !hasActive)Text("Nenhuma falha com status ativo identificado nesta consulta.",style=MaterialTheme.typography.bodySmall)

        Text("${vehicleModuleName(state.activeProfile?.category ?: state.category)} · ${(state.activeProfile?.name ?: state.selectedProfile).replace('_','.')}",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
        val rows=if(state.faults.isNotEmpty())state.faults.map{it.fullCode to it}else state.codes.map{it to null}
        Column(verticalArrangement=Arrangement.spacedBy(2.dp)){
            val filtered=rows.filter{(_,fault)->val status=fault?.let{diagnosticStatus(it,uds)} ?: DiagnosticStatus.UNKNOWN;diagnosticFilterMatches320(faultFilter,status)}
            filtered.forEachIndexed{i,(code,fault)->
                val status=fault?.let{diagnosticStatus(it,uds)} ?: DiagnosticStatus.UNKNOWN
                val diagnostics=diagnosticPalette()
                val tint=when(status){DiagnosticStatus.ACTIVE->MaterialTheme.colorScheme.error;DiagnosticStatus.PENDING,DiagnosticStatus.STORED->diagnostics.warning;else->MaterialTheme.colorScheme.onSurfaceVariant}
                val cardColor=when(status){DiagnosticStatus.ACTIVE->MaterialTheme.colorScheme.errorContainer;DiagnosticStatus.PENDING->diagnostics.warningContainer;else->MaterialTheme.colorScheme.surfaceContainerHigh}
                GroupedAction320(index=i,count=filtered.size,onClick={if(detailLauncher!=null)detailLauncher("dtc|${state.activeProfile?.category ?: state.category}|$code")else details=if(code in details)details-code else details+code},color=cardColor,modifier=Modifier.fillMaxWidth().detailBounds320("dtc|${state.activeProfile?.category ?: state.category}|$code").animateContentSize().testTag("fault_$code")){
                    Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        Row(verticalAlignment=Alignment.CenterVertically){
                            RawText(code,Modifier.weight(1f),style=MaterialTheme.typography.titleLarge.copy(fontWeight=FontWeight.Bold))
                            Icon(if(code in details)AppMaterialIcons.ExpandLess else AppMaterialIcons.ExpandMore,"Detalhes da falha")
                        }
                        Text(status.label,style=MaterialTheme.typography.labelMedium,color=tint)
                        DtcSeverityChip(DtcGuide.lookup(code,(state.activeProfile?.category ?: state.category)==0,state.activeProfile?.name?.startsWith("MED17")==true)?.severity)
                        Text(fault?.description ?: DtcGuide.lookup(code,(state.activeProfile?.category ?: state.category)==0)?.meaning ?: "Consulte a definição aplicável à ECU do veículo",style=MaterialTheme.typography.bodyMedium)
                        AnimatedVisibility(code in details){Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                            if(fault?.detail?.isNotBlank()==true)Text(fault.detail,style=MaterialTheme.typography.bodySmall)
                            DtcGuidanceContent(code,(state.activeProfile?.category ?: state.category)==0,state.activeProfile?.name?.startsWith("MED17")==true)
                            Text("Código bruto: ${fault?.rawCode ?: code} · Status ECU: ${fault?.status ?: "—"}",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        }}
                    }
                }
            }
        }
    }
    SecondaryModuleFaults(state,faultFilter)
    if(allowPrimaryActions)OutlinedButton(onWorkshop,Modifier.fillMaxWidth()){Icon(AppMaterialIcons.Description,null);Spacer(Modifier.width(8.dp));Text("Freeze frame e relatório para oficina")}
    AppSurface(Modifier.fillMaxWidth(),shape=RoundedCornerShape(28.dp),color=MaterialTheme.colorScheme.surfaceContainer){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        Text("Manutenção",style=MaterialTheme.typography.titleSmall)
        if(clearControl!=null)clearControl()else ClearDtcAction(state,onClear)
        if(allowPrimaryActions)OutlinedButton(onOperations,Modifier.fillMaxWidth(),enabled=state.activeProfile!=null){Text("Atuadores e manutenção")}
    }}
    DtcSettingsCard(state,onDtcSettings)
    TextButton({scopeInfo=!scopeInfo}){Text(if(scopeInfo)"Ocultar escopo da consulta"else"Sobre esta consulta")}
    AnimatedVisibility(scopeInfo){Note("Escopo desta consulta",if(state.activeProfile==null && state.selectedProfile=="OBD-II")"Modo 03: falhas armazenadas de emissões. Outras centrais são consultadas escolhendo o perfil PSA correspondente."else"A lista mostra apenas a central selecionada. Sem resposta não significa ausência de falhas. O apagamento atua somente nessa central.")}
}

@Composable internal fun FaultsPage(state:DashboardState,onRead:()->Unit,onModules:()->Unit,onWorkshop:()->Unit,onClear:()->Unit,onOperations:()->Unit,onDtcSettings:(DtcAlertSettings)->Unit,onReadModule:((Int)->Unit)?=null,onClearModule:((Int)->Unit)?=null){
    var target by rememberSaveable(state.activeProfile?.name,state.selectedProfile){mutableIntStateOf(primaryDtcCategory(state))}
    AppOutlinedCard(Modifier.fillMaxWidth().testTag("dtc_target_selector")){
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text("Central do diagnóstico",style=MaterialTheme.typography.titleMedium)
            Text("Escolha onde ler ou apagar as falhas.",style=MaterialTheme.typography.bodySmall)
            Text(dtcTargetName(state,target),style=MaterialTheme.typography.titleMedium)
            Text("A seta de Ler / Apagar permite escolher outra central.",style=MaterialTheme.typography.bodySmall)
            if(!dtcTargetSupported(state,target))Text("Esta conexão não acessa a central escolhida. Conecte ao motor com um perfil PSA CAN compatível, ou escolha o perfil específico em Motor e centrais.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.error)
            TextButton(onModules,enabled=!state.operationBusy){Text("Escolher outro perfil de central")}
        }
    }
    val selected=selectedDtcState(state,target)
    if(selected.dtcPollError!=null)Note("Consulta de ${vehicleModuleName(target)}",selected.dtcPollError)
    FaultsPageContent(selected,onRead={if(onReadModule!=null)onReadModule(target)else onRead()},onModules=onModules,onWorkshop=onWorkshop,onClear={if(onClearModule!=null)onClearModule(target)else onClear()},onOperations=onOperations,onDtcSettings=onDtcSettings,allowPrimaryActions=target==primaryDtcCategory(state),readControl={SplitDtc320(state,target,{target=it},false){if(onReadModule!=null)onReadModule(target)else onRead()}},clearControl={SplitDtc320(state,target,{target=it},true){if(onClearModule!=null)onClearModule(target)else onClear()};Text(if(!selected.connected)"Conecte ao carro para apagar falhas."else if(state.operationBusy)"Aguarde a operação em andamento."else"Motor desligado e ignição ligada. Você confirma na próxima etapa.",style=MaterialTheme.typography.bodySmall)})
}
