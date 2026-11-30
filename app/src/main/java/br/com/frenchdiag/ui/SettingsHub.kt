@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class,androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package br.com.frenchdiag.ui

import androidx.compose.animation.*
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import br.com.frenchdiag.data.*
import java.text.Normalizer

private data class SettingsDestination(val label:String,val subtitle:String,val icon:ImageVector,val action:()->Unit,val keywords:String="")
private fun searchKey(text:String)=Normalizer.normalize(text,Normalizer.Form.NFD).replace(Regex("\\p{M}+"),"").lowercase(java.util.Locale.ROOT)
internal fun settingsMatches(query:String,vararg texts:String):Boolean {
    val haystack=searchKey(texts.joinToString(" "))
    return searchKey(query).trim().split(Regex("\\s+")).all{it in haystack}
}
@Composable internal fun SettingsSheet(state:DashboardState,onDismiss:()->Unit,onConnection:()->Unit,onUnitsMenu:()->Unit,onHelp:()->Unit,onCustomize:()->Unit,onModules:()->Unit,onSave:(String,String,Long,Boolean,Boolean)->Unit,onModuleRecording:(Boolean)->Unit={},onIntro:()->Unit={},onPanel:()->Unit={},onMeters:()->Unit={},onShift:()->Unit={},onAdvancedShift:()->Unit={},onTrips:()->Unit={},onLayouts:()->Unit={},onDtc:()->Unit={},onEconomy:(Boolean)->Unit={},visible:Boolean=true,onRecordingScope:(Boolean)->Unit={},onExperience:(String)->Unit={},onTerminal:()->Unit={},onParameterAlarms:()->Unit=onPanel) {
    var advanced by rememberSaveable{mutableStateOf(false)}
    var carSensors by rememberSaveable{mutableStateOf(false)}
    var group by rememberSaveable{mutableIntStateOf(-1)}
    var query by rememberSaveable{mutableStateOf("")}
    var interval by rememberSaveable{mutableLongStateOf(state.interval)}
    var recording by rememberSaveable{mutableStateOf(state.recording)}
    var trace by rememberSaveable{mutableStateOf(state.traceEnabled)}
    var recordAll by rememberSaveable{mutableStateOf(state.recordAllParameters)}
    var modules by rememberSaveable{mutableStateOf(state.recordOtherModules)}
    val reducedSettings319=LocalReducedVisuals319.current
    val hyper=LocalAppVisualStyle.current=="HYPEROS"
    val expressive=LocalAppVisualStyle.current=="EXPRESSIVE"
    val density=LocalDensity.current
    val groupScrolls=List(8){rememberScrollState()}
    val bodyScroll=groupScrolls[group+1]
    val collapsed by remember(bodyScroll,density){derivedStateOf{bodyScroll.value>with(density){80.dp.roundToPx()}}}
    LaunchedEffect(query){bodyScroll.scrollTo(0)}
    fun goBack(){if(query.isNotBlank())query="" else if(group>=0)group=-1 else onDismiss()}
    val titles=listOf("Conexão & Adaptador","Veículo & Centrais","Painel & Aparência","Alarmes & Shift Light","Gravação & Viagens","Android Auto","Avançado & Backup")
    val subtitles=listOf(if(state.connected)"Conectado · adaptador e comunicação"else"Bluetooth, Wi-Fi e reconexão","Motor, câmbio, pneus e unidades","Manômetros, tema e navegação","Limites, voz e avisos periféricos",if(state.recording)"Gravando · CSV e histórico"else"CSV, gatilhos e viagens","Sensores na multimídia","Terminal, idioma, ajuda e layouts")
    val icons=listOf(AppMaterialIcons.Bluetooth,AppMaterialIcons.Memory,AppMaterialIcons.DashboardCustomize,AppMaterialIcons.NotificationsActive,AppMaterialIcons.History,AppMaterialIcons.DirectionsCar,AppMaterialIcons.Backup)
    val groups=titles.indices.map{i->SettingsDestination(titles[i],subtitles[i],icons[i],{group=i},when(i){4->"CSV intervalo comunicação câmbio direção todos parâmetros";6->"idioma suporte introdução backup Google Drive nuvem restaurar";else->""})}
    val connection=listOf(SettingsDestination("Conexão com o carro","Bluetooth clássico ou Wi-Fi",AppMaterialIcons.Bluetooth,onConnection,"adaptador protocolo ECU reconectar bip"),SettingsDestination("Centrais do veículo","Motor, câmbio, direção e pneus",AppMaterialIcons.Memory,onModules,"TPMS"))
    val panel=listOf(SettingsDestination("Parâmetros e layout","Seleção, colunas, tamanhos e alarmes",AppMaterialIcons.DashboardCustomize,onPanel),SettingsDestination("Personalizar manômetros","Estilo, tamanho, escala, ponteiro, barra, imagens e posição",AppMaterialIcons.Speed,onMeters,"pontos rpm elementos valor"),SettingsDestination("Salvar/carregar layout","Layouts e backup no Google Drive",AppMaterialIcons.Save,onLayouts,"backup Google Drive nuvem restaurar"),SettingsDestination("Unidades de medida","Temperatura, distância e pressão",AppMaterialIcons.Straighten,onUnitsMenu,"psi bar km mph"))
    val alerts=listOf(SettingsDestination("Alarmes por parâmetro","Limites, sons e vibração",AppMaterialIcons.NotificationsActive,onParameterAlarms),SettingsDestination("Shiftlight e aviso de troca","RPM, câmera, cores, som e simulação",AppMaterialIcons.Traffic,onShift,"retrato paisagem acima abaixo"),SettingsDestination("Novas falhas","Alertas de códigos DTC",AppMaterialIcons.WarningAmber,onDtc))
    val appearance=listOf(SettingsDestination("Temas e navegação","Tema, cores e barra inferior",AppMaterialIcons.Palette,onCustomize,"aparência dock personalização"))
    val trips=listOf(SettingsDestination("Viagens, mapa e consumo","Acompanhe e exporte suas viagens",AppMaterialIcons.Route,onTrips,"GPS"))
    val help=listOf(SettingsDestination("Ajuda e suporte","Diagnóstico e registro de comunicação",AppMaterialIcons.HelpOutline,onHelp),SettingsDestination("Rever introdução","Conheça as funções principais",AppMaterialIcons.School,onIntro))
    val multimedia=listOf(SettingsDestination("Sensores do Android Auto","Escolha e ordene até 6 sensores da multimídia",AppMaterialIcons.DirectionsCar,{carSensors=true}))
    val panelLookDestination=SettingsDestination("Fundo e glass do Painel","Imagem da galeria e opacidade dos parâmetros",AppMaterialIcons.Wallpaper,{onExperience("panelLook")},"foto transparência vidro blocos")
    val feedbackDestination=SettingsDestination("Feedback ao toque","Vibração leve e aviso de novo pico",AppMaterialIcons.Vibration,{onExperience("feedback")},"haptic tátil toque vibração")
    val extra=listOf(
        SettingsDestination("Modo noturno / AMOLED automático","Horário ou sensor de luminosidade",AppMaterialIcons.DarkMode,{onExperience("night")},"noite preto brilho luz"),
        SettingsDestination("Grid magnético e simulação","Alinhamento, guias e valores de demonstração",AppMaterialIcons.GridOn,{onExperience("grid")},"snap espaçamento painel"),
        SettingsDestination("Alarmes visuais e por voz","Contorno periférico, TTS e atenuação de áudio",AppMaterialIcons.NotificationsActive,{onExperience("alarms")},"âmbar vermelho crítico música ducking"),
        SettingsDestination("Gravação por gatilho","Pedal, turbo ou retardo · buffer de 5 segundos",AppMaterialIcons.History,{onExperience("logs")},"automática WOT acelerador"),
        SettingsDestination("Picture-in-Picture (PiP)","Duas ou três leituras sobre outros aplicativos",AppMaterialIcons.PictureInPicture,{onExperience("pip")},"janela Waze Maps PiP"),
        SettingsDestination("Alerta de queda de pressão TPMS","Sensibilidade por roda",AppMaterialIcons.TireRepair,{onExperience("tires")},"pneu psi temperatura"),
        SettingsDestination("Terminal OBD / CAN","Comandos manuais e monitoramento bruto",AppMaterialIcons.Terminal,onTerminal,"AT UDS ISO TP sniffer"),
        SettingsDestination("Fundo dos manômetros","Escolher imagem fixa, enquadramento e escurecimento",AppMaterialIcons.Image,{onExperience("background")},"foto galeria imagem painel"),feedbackDestination,panelLookDestination)
    val searchDestinations=groups+connection+panel.filter{it.label!="Parâmetros e layout"}+alerts+appearance+trips+help+multimedia+extra+listOf(
        SettingsDestination("Modo econômico","Reduz o ritmo em segundo plano",AppMaterialIcons.Eco,{group=0}),
        SettingsDestination("Gravar log de comunicação","Gravação & Viagens → Ajustes técnicos de gravação",AppMaterialIcons.Terminal,{advanced=true;group=4},"comandos respostas adaptador trace modo avançado"),
        SettingsDestination("Incluir câmbio e direção","Gravação & Viagens → Ajustes técnicos de gravação",AppMaterialIcons.Memory,{advanced=true;group=4},"outras centrais CSV"),
        SettingsDestination("Faixas de RPM personalizadas","Adicionar ou remover faixas e definir a rotação de cada cor",AppMaterialIcons.Traffic,onAdvancedShift))
    if(visible)ScreenDialog(onDismissRequest=::goBack,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        ImmersiveWindow()
        AppSurface(Modifier.fillMaxSize().stableDrawingPadding(),color=MaterialTheme.colorScheme.background){
            Column(Modifier.fillMaxSize().padding(horizontal=if(hyper)12.dp else 16.dp)){
                Row(Modifier.fillMaxWidth().heightIn(min=if(hyper)48.dp else 72.dp).testTag("settings_header"),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    ExpressiveBackButton(::goBack,Modifier.testTag("settings_back"))
                    Text(if(group<0)"Configurações"else titles[group],Modifier.weight(1f),style=if(hyper)MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,fontWeight=if(hyper)FontWeight.Normal else FontWeight.SemiBold)
                    if(group<0)IconButton(onHelp,Modifier.size(48.dp).testTag("settings_help")){Icon(AppMaterialIcons.HelpOutline,"Ajuda",tint=MaterialTheme.colorScheme.primary)}
                }
                TextField(query,{query=it},placeholder={Text(if(hyper)"Pesquisar nas Configurações"else"Pesquisar configurações",fontSize=if(hyper)18.sp else 16.sp)},leadingIcon={Icon(AppMaterialIcons.Search,null,tint=MaterialTheme.colorScheme.primary)},trailingIcon={if(query.isNotEmpty())IconButton({query=""}){Icon(AppMaterialIcons.Close,"Limpar pesquisa")}},singleLine=true,shape=if(hyper)CircleShape else appShape(RoundedCornerShape(32.dp)),textStyle=MaterialTheme.typography.bodyLarge,colors=TextFieldDefaults.colors(focusedContainerColor=MaterialTheme.colorScheme.surfaceContainerHigh,unfocusedContainerColor=MaterialTheme.colorScheme.surfaceContainerHigh,focusedIndicatorColor=Color.Transparent,unfocusedIndicatorColor=Color.Transparent),modifier=Modifier.fillMaxWidth().heightIn(min=52.dp).testTag("settings_search"))
                Spacer(Modifier.height(12.dp).testTag("settings_search_gap"))
                AnimatedContent(targetState=group,modifier=Modifier.weight(1f).fillMaxWidth().clipToBounds(),label="seção de configurações",transitionSpec={
                    if(reducedSettings319)EnterTransition.None togetherWith ExitTransition.None
                    else if(hyper)hyperOsScreenTransition(targetState>=0)
                    else if(expressive)expressiveScreenTransition(targetState>=0)
                    else EnterTransition.None togetherWith ExitTransition.None
                }) { selectedGroup ->
                    val pageScroll=groupScrolls[selectedGroup+1]
                Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).expressiveScrollbar(pageScroll).verticalScroll(pageScroll).testTag("settings_scroll").padding(bottom=16.dp),verticalArrangement=Arrangement.spacedBy(if(hyper)12.dp else 16.dp)){
                    if(query.isNotBlank()){
                        val matches=searchDestinations.filter{settingsMatches(query,it.label,it.subtitle,it.keywords)}.map{entry->entry.copy(action={query="";entry.action()})}
                        if(matches.isEmpty())Text("Nenhuma configuração encontrada.",Modifier.padding(16.dp))else SettingsGroup(matches)
                    }else if(selectedGroup<0){
                        SettingsStatus(state,onConnection,true)
                        Text("Acesso rápido",style=MaterialTheme.typography.titleSmall)
                        SettingsGroup(listOf(connection.first(),panel.first(),appearance.first(),SettingsDestination("Gravação CSV","Intervalo, parâmetros incluídos e arquivos de leitura",AppMaterialIcons.Description,{group=4})),"settings_quick_")
                        Text("Todas as configurações",style=MaterialTheme.typography.titleSmall)
                        SettingsGroup(groups,"settings_group_")
                        TextButton(onIntro,Modifier.align(Alignment.CenterHorizontally).testTag("settings_function_guide")){Icon(AppMaterialIcons.School,null,Modifier.size(18.dp));Spacer(Modifier.width(8.dp));Text("Guia das funções")}
                        VisualPerformanceSwitch319()
                        Text("FrenchDiag "+br.com.frenchdiag.BuildConfig.VERSION_NAME,Modifier.align(Alignment.CenterHorizontally),style=MaterialTheme.typography.bodySmall)
                    }else when(selectedGroup){
                        0->{SettingsGroup(connection.take(1))
                            SettingsCard{SettingsSwitch("Modo econômico","Ativo somente em segundo plano",AppMaterialIcons.Eco,state.economy,onEconomy)}
                            ConnectionQuality(state)}
                        1->SettingsGroup(connection.drop(1)+panel.filter{it.label=="Unidades de medida"}+listOf(extra[5]))
                        2->{SettingsGroup(panel.filter{it.label=="Personalizar manômetros"}+appearance+listOf(panelLookDestination,feedbackDestination,extra[7],extra[0],extra[1],extra[4]));Text("Use o lápis no topo do Painel para adicionar, remover e reordenar os cards.",style=MaterialTheme.typography.bodySmall)}
                        3->SettingsGroup(alerts+listOf(extra[2],extra[8],SettingsDestination("Faixas de RPM personalizadas","Quantidade de faixas, cores e rotação de início",AppMaterialIcons.Traffic,onAdvancedShift)))
                        4->{SettingsGroup(trips+listOf(extra[3]))
                            Text("Intervalo de gravação",style=MaterialTheme.typography.titleMedium)
                            ExpressiveChoices(listOf("0,5 s","1 s","2 s"),listOf(500L,1000L,2000L).indexOf(interval),{interval=listOf(500L,1000L,2000L)[it]},Modifier.fillMaxWidth())
                            SettingsCard {
                                SettingsSwitch("Gravar sessão em CSV","Leituras com horário e qualidade",AppMaterialIcons.Description,recording,{recording=it})
                                RecordingScopeControl(recordAll){recordAll=it}
                            }
                            TextButton({advanced=!advanced},Modifier.testTag("recording_advanced")){Text(if(advanced)"Recolher ajustes técnicos"else"Ajustes técnicos de gravação")}
                            if(advanced)SettingsCard{
                                SettingsSwitch("Gravar log de comunicação","Comandos e respostas do adaptador",AppMaterialIcons.Terminal,trace,{trace=it})
                                SettingsDivider()
                                SettingsSwitch("Incluir câmbio e direção","Consulta outras centrais durante a gravação",AppMaterialIcons.Memory,modules,{modules=it})
                            }
                            Text("Consultar outras centrais pode reduzir a velocidade da leitura. O log de comunicação sozinho não inicia consultas extras.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Exporte sessões pela aba Registros. O CSV informa o horário, a idade e a qualidade de cada leitura.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        5->SettingsGroup(multimedia)
                        6->{
                            Text("Idioma",style=MaterialTheme.typography.titleMedium)
                            val context=androidx.compose.ui.platform.LocalContext.current
                            var languageMenu by remember{mutableStateOf(false)}
                            val languageTags=listOf("system")+AppText.languages
                            val languageNames=listOf("Sistema","Português (Brasil)","English","Español","Français","Deutsch","Italiano")
                            Box {
                                OutlinedButton(onClick={languageMenu=true},modifier=Modifier.fillMaxWidth()){RawText(languageNames[languageTags.indexOf(AppText.choice).coerceAtLeast(0)])}
                                DropdownMenu(expanded=languageMenu,onDismissRequest={languageMenu=false}){
                                    languageTags.forEachIndexed{index,tag->DropdownMenuItem(text={RawText(languageNames[index])},onClick={AppText.choose(context,tag);languageMenu=false})}
                                }
                            }

                            SettingsGroup(help+panel.filter{it.label=="Salvar/carregar layout"}+listOf(extra[6]))
                            Text("Logs de comunicação e consulta de outras centrais ficam em Gravação & Viagens → Ajustes técnicos de gravação.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)

                        }
                    }
                }
                }
                if(group==4 && query.isBlank())Button({onRecordingScope(recordAll);onModuleRecording(modules);onSave(state.wifiHost,state.wifiPort,interval,recording,trace)},Modifier.fillMaxWidth().padding(vertical=8.dp).heightIn(min=52.dp).testTag("settings_save")){Text("Salvar preferências")}
            }
        }
    }
    if(carSensors)CarSensorsEditor(state,{carSensors=false})
}
@Composable private fun SettingsCard(content:@Composable ColumnScope.()->Unit){AppSurface(Modifier.fillMaxWidth(),shape=RoundedCornerShape(28.dp),color=MaterialTheme.colorScheme.surfaceContainerHigh,border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant.copy(alpha=.2f))){Column(content=content)}}
@Composable private fun SettingsDivider(){if(LocalAppVisualStyle.current!="HYPEROS")HorizontalDivider(Modifier.padding(horizontal=16.dp),color=MaterialTheme.colorScheme.outlineVariant.copy(alpha=.6f))}
@Composable private fun SettingsIcon(icon:ImageVector){
    if(LocalAppVisualStyle.current=="HYPEROS")HyperOsIconBadge(icon)
    else AppSurface(Modifier.size(44.dp),shape=if(LocalAppVisualStyle.current=="CLASSIC")RoundedCornerShape(4.dp)else CircleShape,color=MaterialTheme.colorScheme.primary.copy(alpha=.13f),contentColor=MaterialTheme.colorScheme.primary){Box(contentAlignment=Alignment.Center){Icon(icon,null,Modifier.size(25.dp))}}
}
@Composable private fun SettingsGroup(items:List<SettingsDestination>,tagPrefix:String="settings_entry_",offset:Int=0,showDescriptions:Boolean=true){
    val hyper=LocalAppVisualStyle.current=="HYPEROS"
    val expressive=LocalAppVisualStyle.current=="EXPRESSIVE"
    Column(verticalArrangement=Arrangement.spacedBy(2.dp)){items.forEachIndexed{i,item->
        val source=remember{androidx.compose.foundation.interaction.MutableInteractionSource()}
        val pressed by source.collectIsPressedAsState()
        val inside by androidx.compose.animation.core.animateDpAsState(if(pressed)16.dp else 4.dp,if(LocalReducedVisuals319.current)androidx.compose.animation.core.snap()else FrenchExpressiveMotion.fastSpatialSpec(),label="settings row corner")
        AppSurface(onClick=item.action,interactionSource=source,shape=RoundedCornerShape(topStart=if(i==0 && !pressed)20.dp else if(expressive)inside else 4.dp,topEnd=if(i==0 && !pressed)20.dp else if(expressive)inside else 4.dp,bottomStart=if(i==items.lastIndex && !pressed)20.dp else if(expressive)inside else 4.dp,bottomEnd=if(i==items.lastIndex && !pressed)20.dp else if(expressive)inside else 4.dp),color=MaterialTheme.colorScheme.surfaceContainerHigh,border=if(expressive)null else BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant.copy(alpha=.2f)),modifier=Modifier.fillMaxWidth().testTag("$tagPrefix${i+offset}")){
            Row(Modifier.fillMaxWidth().heightIn(min=72.dp).padding(horizontal=16.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(if(hyper)16.dp else 14.dp)){
                SettingsIcon(item.icon)
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
                    Text(item.label,style=MaterialTheme.typography.titleMedium,fontWeight=if(hyper)FontWeight.Normal else FontWeight.Medium)
                    if(showDescriptions)Text(item.subtitle,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(AppMaterialIcons.ChevronRight,null,Modifier.size(22.dp),tint=MaterialTheme.colorScheme.primary)
            }
        }

    }}
}
@Composable private fun SettingsStatus(state:DashboardState,onConnect:()->Unit,root:Boolean){
    val status=headerLink(state,android.os.SystemClock.elapsedRealtime());val disconnected=status==HeaderLink.OFFLINE
    val hyper=LocalAppVisualStyle.current=="HYPEROS"
    SettingsCard {
        AppSurface(color=Color.Transparent){
            Row(Modifier.fillMaxWidth().heightIn(min=if(hyper && root)104.dp else 80.dp).padding(16.dp).semantics(mergeDescendants=true){}.testTag("settings_vehicle_status"),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(if(hyper)16.dp else 14.dp)){
                SettingsIcon(if(disconnected)AppMaterialIcons.LinkOff else AppMaterialIcons.DirectionsCar)
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                    Text(if(root && disconnected)"Veículo desconectado"else status.label,style=MaterialTheme.typography.titleMedium)
                    Text(if(root && disconnected)"Sem sessão OBD2 ativa"else if(disconnected)"Pronto para conectar"else state.status,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                }

            }
        }
    }
}
@Composable private fun SettingsSwitch(label:String,subtitle:String,icon:ImageVector,checked:Boolean,onChange:(Boolean)->Unit){Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
    SettingsIcon(icon)
    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(label,style=MaterialTheme.typography.titleMedium);Text(subtitle,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
    Switch(checked,onChange,Modifier.semantics{contentDescription=AppText.text(label)})
}}
