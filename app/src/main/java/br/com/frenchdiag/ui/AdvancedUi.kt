@file:OptIn(ExperimentalMaterial3Api::class,ExperimentalMaterial3ExpressiveApi::class)
package br.com.frenchdiag.ui

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag
import kotlin.math.roundToInt
import br.com.frenchdiag.data.*
import kotlinx.coroutines.delay
import java.util.Locale

@Composable fun ShiftLightBar(state:DashboardState,previewLandscape:Boolean?=null,previewColor:Color?=null) {
    if(!state.shift.enabled)return
    var now by remember{mutableLongStateOf(SystemClock.elapsedRealtime())}
    var stage by remember{mutableStateOf(ShiftStage.NO_SIGNAL)}
    LaunchedEffect(state.connected,state.shift,state.rpmAt,state.values["0C"]) {
        while(true) {now=SystemClock.elapsedRealtime();stage=ShiftLight.evaluate(state.shift,if(state.connected)state.values["0C"]else null,state.rpmAt,now,stage);delay(100)}
    }
    val color=when(stage){ShiftStage.SHIFT->previewColor ?: Color(0xFFFFB4AB);ShiftStage.PREPARE->Color(0xFFFFD981);else->MaterialTheme.colorScheme.primary}
    val surface=if(stage==ShiftStage.SHIFT)MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainer
    val scale=state.shift.scale.takeIf{it.isFinite()}?.coerceIn(.6f,1.6f) ?: 1f
    val rpm=state.values["0C"]?.takeIf{state.connected && stage!=ShiftStage.NO_SIGNAL && it.isFinite() && it>=0}
    val landscape=landscapeWindow()
    val placement=state.shift.rpmPlacement(previewLandscape ?: landscape)
    val density=LocalDensity.current
    val cutouts=cameraCutouts()
    var barOrigin by remember{mutableStateOf(Offset.Unspecified)}
    var barWidth by remember{mutableFloatStateOf(0f)}
    val stroke=with(density){(8*scale).dp.toPx()}
    val horizontal=with(density){(12*scale).dp.toPx()}
    val vertical=with(density){(8*scale).dp.toPx()}
    val widthFraction=state.shift.widthPercent.coerceIn(25,100)/100f
    val track=remember(state.shift.cameraContour,landscape,previewLandscape,barOrigin,barWidth,scale,widthFraction,cutouts,density.density) {
        cameraTrack(state.shift.cameraContour,landscape || previewLandscape==true,
            Offset(barOrigin.x+barWidth*(1-widthFraction)/2+horizontal,barOrigin.y+vertical),
            (barWidth*widthFraction-2*horizontal).coerceAtLeast(0f),stroke,cutouts,density.density)
    }
    @Composable fun RpmValue(){
        Box(Modifier.fillMaxWidth().testTag("shift_rpm_row"),contentAlignment=when(placement.alignment){"left"->Alignment.CenterStart;"right"->Alignment.CenterEnd;else->Alignment.Center}){
            PanelValue(rpm?.let{"${it.roundToInt()} rpm"} ?: "— rpm",(20*scale).roundToInt(),Modifier.testTag("shift_live_rpm"))
        }
    }
    @Composable fun Segments(){
        val active=if(rpm==null)0 else ((rpm/state.shift.target)*8).toInt().coerceIn(0,8)
        if(track!=null)CameraShiftSegments(track,stroke,with(density){(3*scale).dp.toPx()},active,stage==ShiftStage.SHIFT,color,MaterialTheme.colorScheme.outlineVariant)
        else Row(Modifier.fillMaxWidth().testTag("shift_segments"),horizontalArrangement=Arrangement.spacedBy((3*scale).dp)){repeat(8){i->Box(Modifier.weight(1f).height((8*scale).dp).background(if(i<active || stage==ShiftStage.SHIFT)color else MaterialTheme.colorScheme.outlineVariant,RoundedCornerShape(8.dp)))}}
    }
    Box(Modifier.fillMaxWidth().onGloballyPositioned{barOrigin=it.positionInWindow();barWidth=it.size.width.toFloat()},contentAlignment=Alignment.Center) {
      AppSurface(color=surface,shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth(state.shift.widthPercent.coerceIn(25,100)/100f)) {
        Column(Modifier.fillMaxWidth().padding(horizontal=(12*scale).dp,vertical=(8*scale).dp),verticalArrangement=Arrangement.spacedBy((6*scale).dp)) {
            if(placement.below || track!=null){Segments();RpmValue()}else{RpmValue();Segments()}
        }
      }
    }
}

@Composable fun ShiftSettingsSheet(state:DashboardState,onDismiss:()->Unit,onSave:(ShiftSettings)->Unit,onFullShift:((FullShiftSettings)->Unit)?=null) {
    var simulate by remember{mutableStateOf(false)}
    var colors by remember{mutableStateOf(false)}
    var fullConfig by rememberSaveable{mutableStateOf(state.fullShift)}
    var enabled by rememberSaveable{mutableStateOf(state.shift.enabled)}
    var target by rememberSaveable{mutableStateOf(state.shift.target.toString())}
    var lead by rememberSaveable{mutableStateOf(state.shift.lead.toString())}
    var scale by rememberSaveable{mutableFloatStateOf(state.shift.scale)}
    var width by rememberSaveable{mutableIntStateOf(state.shift.widthPercent)}
    var compact by rememberSaveable{mutableStateOf(state.shift.compact)}
    var cameraContour by rememberSaveable{mutableStateOf(state.shift.cameraContour)}
    val physicalLandscape=landscapeWindow()
    var editLandscape by rememberSaveable{mutableStateOf(physicalLandscape)}
    var portraitRpm by rememberSaveable{mutableStateOf(state.shift.portraitRpm)}
    var landscapeRpm by rememberSaveable{mutableStateOf(state.shift.landscapeRpm)}
    val currentPlacement=if(editLandscape)landscapeRpm else portraitRpm
    fun updatePlacement(value:RpmPlacement){if(editLandscape)landscapeRpm=value else portraitRpm=value}
    val rpm=target.toIntOrNull();val margin=lead.toIntOrNull()
    val fullCandidate=FullShift.withTarget(fullConfig,rpm ?: fullConfig.target)
    StableModal(onDismiss=onDismiss,title="Sua hora de trocar") {
        Column(Modifier.fillMaxWidth().imePadding().expressiveVerticalScroll().padding(24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
            Text("Um sinal visual por rotação, disponível em todas as abas.")
            Row(verticalAlignment=Alignment.CenterVertically){Text("Ativar shiftlight",Modifier.weight(1f));Switch(enabled,{enabled=it})}
            OutlinedTextField(target,{target=it.filter(Char::isDigit).take(5)},label={Text("Rotação de troca · rpm")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true,modifier=Modifier.fillMaxWidth(),supportingText={Text("De 500 a 12000 rpm. Ajuste ao motor e ao uso desejado.")})
            ExpressiveSlider((rpm ?: 500).toFloat().coerceIn(500f,12000f),{target=it.roundToInt().toString()},startIcon=AppMaterialIcons.Speed,valueRange=500f..12000f,steps=114)
            Button({simulate=true},Modifier.fillMaxWidth()){Text("Simular Shift Light Agora")}
            if(onFullShift!=null){
                OutlinedButton({colors=!colors},Modifier.fillMaxWidth()){Text("Cores e som do aviso de troca")}
                if(colors){
                    Text("A rotação de troca acima vale para o painel e os medidores. As faixas de cor acompanham esse valor.",style=MaterialTheme.typography.bodySmall)
                    fullCandidate.zones.forEachIndexed{i,zone->
                        ColorChoice("Faixa ${i+1} · ${zone.rpm} rpm",zone.color){hex->fullConfig=fullCandidate.copy(zones=fullCandidate.zones.mapIndexed{j,z->if(j==i)z.copy(color=hex)else z})}
                    }
                    ColorChoice("Cor na troca",fullConfig.maxColor){fullConfig=fullConfig.copy(maxColor=it)}
                    Row(verticalAlignment=Alignment.CenterVertically){Text("Alerta sonoro na troca",Modifier.weight(1f));Switch(fullConfig.sound,{fullConfig=fullConfig.copy(sound=it)})}
                    Row(verticalAlignment=Alignment.CenterVertically){Text("Vibração na troca",Modifier.weight(1f));Switch(fullConfig.vibration,{fullConfig=fullConfig.copy(vibration=it)})}
                    SoundPicker(fullConfig.soundUri,{fullConfig=fullConfig.copy(soundUri=it)})
                }
            }
            OutlinedTextField(lead,{lead=it.filter(Char::isDigit).take(4)},label={Text("Pré-aviso · rpm antes da troca")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true,modifier=Modifier.fillMaxWidth())
            Row(verticalAlignment=Alignment.CenterVertically){
                Text("Contornar câmera · somente retrato",Modifier.weight(1f))
                Switch(cameraContour,{cameraContour=it},modifier=Modifier.testTag("shift_camera_contour_switch"))
            }
            Text("Usa o recorte informado pelo Android quando a faixa estiver junto à câmera. O RPM fica abaixo da curva. Em paisagem, mantém a barra normal.",style=MaterialTheme.typography.bodySmall)
            Text("Tamanho da barra",style=MaterialTheme.typography.titleMedium)
            Text("Altura e rotação · ${(scale*100).roundToInt()}%")
            ExpressiveSlider(scale,{scale=it;compact=true},valueRange=.6f..1.6f,modifier=Modifier.testTag("shift_scale"))
            Text("Largura · $width%")
            ExpressiveSlider(width.toFloat(),{width=it.roundToInt();compact=true},valueRange=25f..100f,modifier=Modifier.testTag("shift_width"))
            Text("No painel aparecem apenas a barra e a rotação atual.",style=MaterialTheme.typography.bodySmall)
            TextButton(onClick={scale=1f;width=100;compact=false}){Text("Restaurar tamanho padrão")}
            Text("Posição da rotação",style=MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                ExpressiveFilterChip(!editLandscape,{editLandscape=false},label={Text("Retrato")},modifier=Modifier.testTag("shift_edit_portrait"))
                ExpressiveFilterChip(editLandscape,{editLandscape=true},label={Text("Paisagem")},modifier=Modifier.testTag("shift_edit_landscape"))
            }
            Text("Alinhamento do RPM",style=MaterialTheme.typography.labelLarge)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                listOf("left" to "Esquerda","center" to "Centro","right" to "Direita").forEach{(key,label)->ExpressiveFilterChip(currentPlacement.alignment==key,{updatePlacement(currentPlacement.copy(alignment=key))},label={Text(label)},modifier=Modifier.weight(1f).testTag("shift_align_$key"))}
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                ExpressiveFilterChip(!currentPlacement.below,{updatePlacement(currentPlacement.copy(below=false))},label={Text("Acima da barra")},modifier=Modifier.weight(1f).testTag("shift_rpm_above"))
                ExpressiveFilterChip(currentPlacement.below,{updatePlacement(currentPlacement.copy(below=true))},label={Text("Abaixo da barra")},modifier=Modifier.weight(1f).testTag("shift_rpm_below"))
            }
            Text("Retrato e paisagem guardam posições independentes. A prévia mostra a orientação selecionada.",style=MaterialTheme.typography.bodySmall)
            TextButton({updatePlacement(RpmPlacement())}){Text("Restaurar posição nesta orientação")}
            ShiftLightBar(state.copy(shift=state.shift.copy(enabled=true,scale=scale,widthPercent=width,compact=compact,cameraContour=cameraContour,portraitRpm=portraitRpm,landscapeRpm=landscapeRpm)),previewLandscape=editLandscape)
            Text("O aviso usa a última rotação da ECU, sem previsão de marcha. Se a leitura passar de 1,5 s, o sinal apaga. Atrasos do ELM podem atrasar o aviso. Não é um limitador de giro.",style=MaterialTheme.typography.bodySmall)
            Button(onClick={onFullShift?.invoke(fullCandidate);onSave(state.shift.copy(enabled=enabled,target=rpm!!,lead=margin!!,scale=scale,widthPercent=width,compact=compact,cameraContour=cameraContour,portraitRpm=portraitRpm,landscapeRpm=landscapeRpm))},enabled=rpm!=null && rpm in 500..12000 && margin!=null && margin in 0..rpm-100 && (onFullShift==null || FullShift.valid(fullCandidate)),modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text("Salvar shiftlight")}
            Spacer(Modifier.height(24.dp))
        }
    }
    if(simulate)ShiftSimulation(state.copy(fullShift=fullCandidate),state.shift.copy(enabled=true,target=rpm ?: 6000,lead=margin ?: 300,scale=scale,widthPercent=width,cameraContour=cameraContour,portraitRpm=portraitRpm,landscapeRpm=landscapeRpm),{simulate=false})
}

@Composable fun ProfileSheet(state:DashboardState,onDismiss:()->Unit,onSave:(String,Int,String)->Unit,initialCategory:Int?=null) {
    var query by rememberSaveable{mutableStateOf("")}
    var selected by rememberSaveable{mutableStateOf(if(initialCategory==Tpms.CATEGORY)Tpms.PROFILE else if(initialCategory==null)state.selectedProfile else "Automático PSA")}
    var category by rememberSaveable{mutableIntStateOf(initialCategory ?: state.category)}
    var protocol by rememberSaveable{mutableStateOf(if(initialCategory==Tpms.CATEGORY || (initialCategory!=null && initialCategory!=Tpms.CATEGORY && state.protocol=="CAN 250 kbps"))"CAN"else state.protocol)}
    val categories=mapOf(0 to "Motor",8 to "Câmbio",4 to "Direção",9 to "Pneus")
    androidx.compose.ui.window.Dialog(onDismissRequest=onDismiss,properties=androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
      AppSurface(Modifier.fillMaxSize().stableDrawingPadding(),color=MaterialTheme.colorScheme.background) {
        ImmersiveWindow()
        Column(Modifier.fillMaxWidth().fillMaxHeight().imePadding().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            SettingsBackHeader("Sua central",onDismiss)
            Column(Modifier.weight(1f).expressiveVerticalScroll()) {
            Text("Selecione a ECU exata. O nome do carro não determina o perfil.",style=MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                ExpressiveFilterChip(selected=="OBD-II",{selected="OBD-II";category=0;protocol="CAN"},label={Text("OBD-II")})
                if(category!=Tpms.CATEGORY)ExpressiveFilterChip(selected=="Automático PSA",{selected="Automático PSA"},label={Text("Identificar PSA")})
            }
            if(selected!="OBD-II") {
                FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {categories.forEach{(id,name)->ExpressiveFilterChip(category==id,{category=id;if(id==Tpms.CATEGORY || protocol=="CAN 250 kbps")protocol="CAN";selected=if(id==Tpms.CATEGORY)Tpms.PROFILE else "Automático PSA"},label={Text(name)})}}
                FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {(if(category==Tpms.CATEGORY)listOf("CAN","CAN 250 kbps")else listOf("CAN","CAN variável","KWP rápido","KWP lento")).forEach{p->ExpressiveFilterChip(protocol==p,{protocol=p},label={Text(p)})}}
            }
            if(category==Tpms.CATEGORY)Text("PIDs enviados: pressão e temperatura dos quatro pneus. CAN 6AF; padrão 500 kbps. Use 250 kbps somente se a rede do veículo exigir.",style=MaterialTheme.typography.bodySmall)
            OutlinedTextField(query,{query=it},label={Text("Buscar perfil · EDC, MED, AM6…")},singleLine=true,modifier=Modifier.fillMaxWidth())
            Column {
                state.profiles.filter{it.name.contains(query,ignoreCase=true) && (query.isNotBlank() || it.category==category)}.forEach{profile->
                    TextButton(onClick={selected=profile.name;category=profile.category;if(profile.category==Tpms.CATEGORY || protocol=="CAN 250 kbps")protocol="CAN"},modifier=Modifier.fillMaxWidth()) {
                        if(selected==profile.name)Icon(AppMaterialIcons.Check,null)
                        Text(profile.name,Modifier.weight(1f));Text("${profile.usable.size}",style=MaterialTheme.typography.labelSmall)
                    }
                }
            }
            }
            Text("Escolhido: $selected",style=MaterialTheme.typography.titleSmall)
            Button(onClick={onSave(selected,category,protocol)},enabled=!state.operationBusy && !state.connecting,modifier=Modifier.fillMaxWidth()){Text(if(category==Tpms.CATEGORY)"Consultar pneus"else if(state.connected)"Desconectar e trocar"else"Usar este perfil")}
            Spacer(Modifier.height(12.dp))
        }
    }
}
}

fun displayReading(p:PsaParam,r:Reading?,state:DashboardState):Pair<String,String> {
    val pressureUnit=Tpms.pressureDisplayUnit(p.label,state.pressureUnit)
    state.panel.unitOverrides[p.label]?.takeIf{it in ParameterUnits.options(p.unit)}?.let{target->
        val fresh=r?.takeIf{state.connected && ReadingFreshness.fresh(p.label,it.time,SystemClock.elapsedRealtime())}
        val v=fresh?.value
        if(v==null)return (fresh?.display ?: "—") to target
        val converted=ParameterUnits.convert(v,p.unit,target)
        return formatTelemetryNumber(converted.first,telemetryDisplayDecimals(p.label) ?: 2) to converted.second
    }

    val outputUnit=when {
        !state.celsius && p.unit in listOf("℃","°C")->"°F"
        !state.km && p.unit=="km"->"mi"
        !state.km && p.unit=="km/h"->"mph"
        else->MeasurementUnits.pressure(0.0,p.unit,pressureUnit).second
    }
    val reading=r?.takeIf{state.connected && ReadingFreshness.fresh(p.label,it.time,SystemClock.elapsedRealtime())} ?: return "—" to outputUnit
    var value=reading.value ?: return reading.display to outputUnit
    var unit=p.unit
    if(!state.celsius && unit in listOf("℃","°C")){value=value*1.8+32;unit="°F"}
    if(!state.km && unit in listOf("km","km/h")){value*=.621371192;unit=if(unit=="km")"mi"else"mph"}
    val pressure=MeasurementUnits.pressure(value,unit,pressureUnit);value=pressure.first;unit=pressure.second
    if(p.enums.isNotEmpty() || p.style in listOf("indicator","learning"))return reading.display to unit
    val decimals=telemetryDisplayDecimals(p.label) ?: if(unit!=p.unit && unit in listOf("psi","bar","kPa","mbar"))2 else if(p.kind=="integer")0 else if(p.scale==.1)1 else if(p.scale==.001)3 else 2
    return formatTelemetryNumber(value,decimals) to unit
}

@Composable fun PsaGrid(state:DashboardState,panel:Boolean=false,onVisible:(String,Boolean)->Unit={_,_->},onPin:((String)->Unit)?=null) {
    val graphLauncher=LocalDetailLauncher320.current;val graphOrigin=LocalDetailOrigin320.current
    val available=state.activeProfile?.usable ?: panelParameters(state)
    var compact by rememberSaveable{mutableStateOf(false)}
    val pinned=if(state.selectionSaved)state.pinned else ReferencePanelDefaults.create(available).selected
    var query by rememberSaveable{mutableStateOf("")}
    if(!panel)OutlinedTextField(query,{query=it},singleLine=true,label={Text("Buscar parâmetro")},modifier=Modifier.fillMaxWidth())
    val selected=if(panel && state.pinned.isNotEmpty())state.pinned.mapNotNull{name->available.firstOrNull{it.label==name}}else if(panel)available.take(8) else available
    val parameters=selected.filter{it.label.contains(query,true) || AppText.text(parameterTitle(it,state)).contains(query,true)}
    if(!panel)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        FilterChip(!compact,{compact=false},label={Text("Cartões")})
        FilterChip(compact,{compact=true},label={Text("Lista compacta")},modifier=Modifier.testTag("motor_compact"))
    }
    BoxWithConstraints {
        val columns=if(compact)1 else if(maxWidth<320.dp)1 else if(maxWidth>700.dp)3 else 2
        Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
            parameters.chunked(columns).forEach {chunk->Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                chunk.forEach{p->val reading=state.readings[p.label];val (value,unit)=displayReading(p,reading,state)
                    AppSurface(onClick={if(meterSelectable(p))graphLauncher?.invoke("sensor|${p.label}|$graphOrigin")},enabled=true,modifier=Modifier.weight(1f).detailBounds320("sensor|${p.label}").telemetryVisible(p.label,onVisible),color=MaterialTheme.colorScheme.surfaceContainer,shape=RoundedCornerShape(28.dp)) {
                        if(compact)Row(Modifier.padding(horizontal=12.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
                            Column(Modifier.weight(1f)){Text(parameterTitle(p,state),style=MaterialTheme.typography.bodyMedium);state.extrema[p.label]?.let{Text("Mín ${formatStat(it.first)} · Máx ${formatStat(it.second)}",style=MaterialTheme.typography.labelSmall)}}
                            Column(horizontalAlignment=Alignment.End){Text(value,style=MaterialTheme.typography.titleMedium);Text(unit,style=MaterialTheme.typography.labelSmall)}
                            if(onPin!=null)IconButton({onPin(p.label)},Modifier.testTag("motor_pin_${p.label}")){Icon(AppMaterialIcons.PushPin,if(p.label in pinned)"Remover do painel"else"Fixar no painel",tint=if(p.label in pinned)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)}
                        }else Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){Icon(parameterIcon(p),null,Modifier.size(18.dp),tint=MaterialTheme.colorScheme.primary);Text(parameterTitle(p,state),Modifier.weight(1f),style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.onSurfaceVariant)}
                            if(onPin!=null)TextButton({onPin(p.label)},Modifier.testTag("motor_pin_${p.label}")){Text(if(p.label in pinned)"No painel ✓"else"Fixar no painel")}
                            Text(value,style=MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings="tnum"),fontWeight=FontWeight.ExtraBold)
                            Text(unit,style=MaterialTheme.typography.labelMedium.copy(fontWeight=FontWeight.Normal),color=MaterialTheme.colorScheme.primary)
                            if((state.formats[p.label] ?: p.style) in listOf("progress","temp","injector") && p.limit>0 && reading?.value!=null) {
                                LinearProgressIndicator(progress={(reading.value/p.limit).toFloat().coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(),gapSize=0.dp,drawStopIndicator={})
                            }
                            state.extrema[p.label]?.let{(min,max)->
                                Text("Mín ${formatStat(min)} · Máx ${formatStat(max)}",style=MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                repeat(columns-chunk.size){Spacer(Modifier.weight(1f))}
            }}
        }
    }
    if(parameters.isEmpty())Text("Nenhum parâmetro selecionado para este perfil.")
}
private fun formatStat(value:Double)=String.format(br.com.frenchdiag.data.AppText.locale,"%.1f",value)

@Composable fun PsaDpfHero(state:DashboardState) {
    val profile=state.activeProfile
    val soot=profile?.usable?.firstOrNull{it.label=="FAPsoot"}
    val pressure=profile?.usable?.firstOrNull{it.label=="FAPpressure"}
    val temperature=profile?.usable?.firstOrNull{it.label=="FAPtemp"}
    AppSurface(shape=RoundedCornerShape(topStart=40.dp,topEnd=16.dp,bottomEnd=40.dp,bottomStart=16.dp),color=MaterialTheme.colorScheme.primaryContainer) {
        Column(Modifier.fillMaxWidth().padding(24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("FILTRO DE PARTÍCULAS",style=MaterialTheme.typography.labelLarge)
            if(soot==null && pressure==null && temperature==null) {
                Text(if(profile==null)"Escolha uma ECU PSA"else"Sem parâmetros disponíveis neste perfil",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
                Text(if(profile==null)"Use a seleção de central para ler os dados específicos do veículo."else"O catálogo original não declara esses sensores para ${profile.name}.",style=MaterialTheme.typography.bodySmall)
            }else {
                val sootReading=soot?.let{displayReading(it,state.readings[it.label],state)}
                Text(if(sootReading!=null)"${sootReading.first} ${sootReading.second}"else"—",style=MaterialTheme.typography.displaySmall,fontWeight=FontWeight.Bold)
                Text("Fuligem estimada pela ECU",style=MaterialTheme.typography.bodyMedium)
                val regen=state.readings["REGEN"]?.takeIf{SystemClock.elapsedRealtime()-it.time<60000}?.value
                Text(when{regen==null->"Regeneração: sem leitura";regen!=0.0->"Regeneração em andamento";else->"Regeneração não indicada"},style=MaterialTheme.typography.titleSmall)
                HorizontalDivider()
                listOfNotNull(pressure,temperature).forEach{p->val (v,u)=displayReading(p,state.readings[p.label],state);Text("${title(p.label)}: $v $u",style=MaterialTheme.typography.bodyMedium)}
                Text("Sem limite universal de normalidade. Compare com a especificação da ECU.",style=MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable fun PanelSheet(state:DashboardState,onDismiss:()->Unit,onSave:(List<String>,Map<String,String>)->Unit) {
    val available=state.activeProfile?.usable ?: state.profiles.firstOrNull{it.name==state.selectedProfile}?.usable.orEmpty()
    var selected by rememberSaveable{mutableStateOf(if(state.pinned.isEmpty())available.take(8).map{it.label}else state.pinned)}
    var formats by rememberSaveable{mutableStateOf(state.formats)}
    StableModal(onDismiss=onDismiss) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.94f).imePadding().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("Seu painel",style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
            Text("Marque os sensores e ajuste a ordem com as setas.",style=MaterialTheme.typography.bodySmall)
            Column {
                (selected.mapNotNull{label->available.firstOrNull{it.label==label}}+available.filter{it.label !in selected}).forEach{p->
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Checkbox(p.label in selected,{checked->selected=if(checked)selected+p.label else selected-p.label})
                        Text(parameterTitle(p,state),Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium)
                        val index=selected.indexOf(p.label)
                        if(index>=0) {
                            TextButton(onClick={formats=formats+(p.label to if((formats[p.label] ?: p.style)=="text")"progress"else"text")}){Text(if((formats[p.label] ?: p.style)=="text")"Número"else"Barra",style=MaterialTheme.typography.labelSmall)}
                            IconButton(onClick={selected=selected.toMutableList().apply{if(index>0){removeAt(index);add(index-1,p.label)}}},enabled=index>0){Icon(AppMaterialIcons.ArrowUpward,"Mover para cima")}
                            IconButton(onClick={selected=selected.toMutableList().apply{if(index<lastIndex){removeAt(index);add(index+1,p.label)}}},enabled=index<selected.lastIndex){Icon(AppMaterialIcons.ArrowDownward,"Mover para baixo")}
                        }
                    }
                }
            }
            Button(onClick={onSave(selected,formats)},enabled=available.isNotEmpty() && selected.isNotEmpty(),modifier=Modifier.fillMaxWidth()){Text("Salvar painel")}
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable fun OperationsSheet(state:DashboardState,onDismiss:()->Unit,onIgnitionOff:()->Unit={},onReadLearning:()->Unit={},onReconnect:()->Unit={},onStop:()->Unit={},onSelect:(PsaAction)->Unit) {
    StableModal(onDismiss=onDismiss,title="Atuadores e manutenção") {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.94f).imePadding().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("${state.activeProfile?.name ?: "Escolha e conecte uma ECU PSA"} · rotinas do catálogo original",style=MaterialTheme.typography.bodySmall)
            Text("Testes disponíveis para a ECU conectada. Os testes da imagem exigem motor parado.",style=MaterialTheme.typography.bodySmall)
            OperationProgress320(state)
            if(state.operationBusy){
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){AppLoadingIndicator(Modifier.size(32.dp));Text(state.operationStatus.ifBlank{"Executando teste…"},color=MaterialTheme.colorScheme.primary)}
                if(state.actionRunning)Button(onClick=onStop){Text("PARAR TESTE")}
            }
            if(state.actions.isEmpty())Text("Não há testes de atuadores disponíveis para este perfil.")
            Column(Modifier.weight(1f).expressiveVerticalScroll()) {
                LearningWorkflowCard(state,onIgnitionOff,onReadLearning,onReconnect)
                state.actions.forEachIndexed{i,action->GroupedAction320(index=i,count=state.actions.size,onClick={onSelect(action)},enabled=state.connected && !state.demo && !state.operationBusy,modifier=Modifier.fillMaxWidth().padding(vertical=1.dp)) {
                    Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                        Text(action.name,fontWeight=FontWeight.Bold)
                        if(action.tip.isNotBlank())Text(action.tip,style=MaterialTheme.typography.bodySmall)
                        Text(if(action.condition==3)"Reset de aprendizado · exige ciclo de ignição"else if(action.condition==2)"Procedimento de manutenção"else"Teste com motor parado",style=MaterialTheme.typography.labelSmall)
                    }
                }}
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable fun MaintenanceConfirmation(action:PsaAction?,onDismiss:()->Unit,onConfirm:(Int?)->Unit){MaintenanceConfirmationForTarget(action,onDismiss,null,onConfirm)}
@Composable internal fun MaintenanceConfirmationForTarget(action:PsaAction?,onDismiss:()->Unit,targetName:String?,onConfirm:(Int?)->Unit) {
    var confirmed by remember{mutableStateOf(false)}
    var oil by rememberSaveable{mutableStateOf("0")}
    val isAl4=action?.poll=="GEAROILWRITE"
    val validOil=!isAl4 || oil.toIntOrNull()?.let{it in 0..65535}==true
    AlertDialog(onDismissRequest=onDismiss,title={Text(action?.name ?: targetName?.let{"Apagar falhas de $it?"} ?: "Apagar falhas?")},text={
        Column(Modifier.expressiveVerticalScroll(),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text(if(action==null)"Isso apaga informações de diagnóstico e pode reiniciar monitores de emissões. Não corrige a causa da falha."
                else if(action.condition==3)"Reinicializa o aprendizado do componente. Após a confirmação da ECU, desligue a ignição por pelo menos 30 segundos e reconecte para conferir os estados. Não substitui o procedimento de adaptação do fabricante."
                else if(action.condition==2)"Execute apenas após o serviço correspondente. O reset AM6 também solicita reinicialização da central e pode programar pressão do óleo, como no procedimento original."
                else "Este teste aciona componentes físicos. Mantenha pessoas e objetos afastados das peças móveis. Pode registrar falhas temporárias.")
            if(action==null && targetName!=null)Text("Central escolhida: $targetName. O comando será enviado somente a ela.",style=MaterialTheme.typography.titleMedium)
            if(action==null)Text("Desligue o motor e mantenha a ignição ligada. Se rotação ou velocidade não estiverem disponíveis, a ECU decidirá se autoriza o apagamento.",style=MaterialTheme.typography.bodySmall)
            if(isAl4)OutlinedTextField(oil,{oil=it.filter(Char::isDigit).take(5)},label={Text("Novo contador AL4 · 0 a 65535")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            Row(verticalAlignment=Alignment.CenterVertically){Checkbox(confirmed,{confirmed=it});Text("Confirmo: veículo imobilizado, motor parado, ignição ligada; câmbio em P/N quando aplicável.",style=MaterialTheme.typography.bodySmall)}
        }
    },confirmButton={Button(onClick={onConfirm(if(isAl4)oil.toInt()else null)},enabled=confirmed && validOil,colors=if(action==null)ButtonDefaults.buttonColors(containerColor=MaterialTheme.colorScheme.error,contentColor=MaterialTheme.colorScheme.onError)else ButtonDefaults.buttonColors()){Text(if(action==null)"Sim, apagar falhas"else"Confirmar operação")}},dismissButton={TextButton(onClick=onDismiss){Text("Cancelar")}})
}

@Composable fun StatisticsSheet(state:DashboardState,onDismiss:()->Unit,onLoad:(Long,Long?,Long?,String?)->Unit,model:DashboardModel?=null,share:(java.io.File,String)->Unit={_,_->}) {
    var from by androidx.compose.runtime.saveable.rememberSaveable(state.statsName){mutableStateOf("")}
    var to by androidx.compose.runtime.saveable.rememberSaveable(state.statsName){mutableStateOf("")}
    var compare by rememberSaveable(state.statsName){mutableStateOf<String?>(null)}
    var comparisonMenu by rememberSaveable{mutableStateOf(false)}
    var channel by rememberSaveable(state.statsName){mutableStateOf("")}
    var channelUnit by rememberSaveable(state.statsName){mutableStateOf<String?>(null)}
    var channelProfile by rememberSaveable(state.statsName){mutableStateOf<String?>(null)}
    var previous by rememberSaveable(state.statsName){mutableStateOf(listOf<Long>())}
    fun bound(text:String):Long?=text.toLongOrNull() ?: try{java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",java.util.Locale.US).apply{isLenient=false}.parse(text)?.time}catch(_:Exception){null}
    val validFrom=from.isBlank() || bound(from)!=null
    val validTo=to.isBlank() || bound(to)!=null
    StableModal(onDismiss=onDismiss) {
        androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().heightIn(max=750.dp).padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            if(model!=null)item{LogChart320(model,state.statsName,share)}
            item {Text("Histórico e análise",style=MaterialTheme.typography.headlineSmall);RawText(state.statsName,style=MaterialTheme.typography.bodySmall)}
            item {
                Text("Período: yyyy-MM-dd HH:mm:ss ou timestamp em ms",style=MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(from,{from=it},label={Text("De")},isError=!validFrom,modifier=Modifier.weight(1f))
                    OutlinedTextField(to,{to=it},label={Text("Até")},isError=!validTo,modifier=Modifier.weight(1f))
                }
                Button(onClick={previous=emptyList();onLoad(0,bound(from),bound(to),compare)},enabled=validFrom && validTo && !state.historyBusy){Text("Aplicar período")}
                Box {
                    TextButton(onClick={comparisonMenu=true}){Text(compare ?: "Comparar com outra sessão")}
                    DropdownMenu(comparisonMenu,{comparisonMenu=false}) {
                        DropdownMenuItem(text={Text("Sem comparação")},onClick={compare=null;comparisonMenu=false;onLoad(0,bound(from),bound(to),null)})
                        state.sessions.filter{it.name!=state.statsName}.take(100).forEach{session->DropdownMenuItem(text={RawText(session.name)},onClick={compare=session.name;comparisonMenu=false;onLoad(0,bound(from),bound(to),compare)})}
                    }
                }
                if(state.historyBusy)LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            items(state.stats.size,key={state.stats[it].parameter+"|"+state.stats[it].unit}) {i->
                val stat=state.stats[i]
                AppSurface(color=MaterialTheme.colorScheme.surfaceContainer,shape=RoundedCornerShape(20.dp),onClick={channel=stat.parameter.substringAfter(" · ");channelUnit=stat.unit;channelProfile=stat.parameter.substringBefore(" · ")}) {
                    Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                        Text(stat.parameter,fontWeight=FontWeight.Bold)
                        Text("Mín ${formatStat(stat.min)} · Máx ${formatStat(stat.max)} ${stat.unit}")
                        Text("Média ${formatStat(stat.average)} · ${stat.count} registros",style=MaterialTheme.typography.bodySmall)
                        state.comparison.firstOrNull{it.parameter==stat.parameter && it.unit==stat.unit}?.let{old->Text("Outra sessão: ${formatStat(old.min)} / ${formatStat(old.average)} / ${formatStat(old.max)} ${old.unit}",style=MaterialTheme.typography.bodySmall)}
                    }
                }
            }
            item {
                Text("Gráfico das amostras desta página · ${channel.ifBlank{"selecione um parâmetro acima"}}",style=MaterialTheme.typography.titleSmall)
                val rows=state.historyRows.filter{it.getOrNull(3)==channel && it.getOrNull(5)==channelUnit && it.getOrNull(2)==channelProfile}
                val timestamps=rows.map{SessionStore.timestamp(it.getOrNull(7)) ?: SessionStore.timestamp(it.getOrNull(0))}
                val useTime=timestamps.all{it!=null}
                val points=rows.mapIndexed{index,row->row.getOrNull(4)?.toDoubleOrNull()?.takeIf{it.isFinite() && row.getOrNull(10) !in listOf("unavailable","stale","invalid")}?.let{value->(if(useTime)timestamps[index]!!.toDouble() else index.toDouble()) to value}}
                Text(if(useTime)"Eixo horizontal: horário da aquisição"else"Eixo horizontal: sequência dos registros; horário não informado",style=MaterialTheme.typography.bodySmall)
                val color=MaterialTheme.colorScheme.primary
                androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(140.dp)) {
                    val valid=points.filterNotNull()
                    if(valid.size>1){val x0=valid.minOf{it.first};val dx=(valid.maxOf{it.first}-x0).coerceAtLeast(1.0);val y0=valid.minOf{it.second};val dy=(valid.maxOf{it.second}-y0).coerceAtLeast(1.0)
                        points.zipWithNext().forEach{(a,b)->if(a!=null && b!=null)drawLine(color,androidx.compose.ui.geometry.Offset(((a.first-x0)/dx*size.width).toFloat(),(size.height-(a.second-y0)/dy*size.height).toFloat()),androidx.compose.ui.geometry.Offset(((b.first-x0)/dx*size.width).toFloat(),(size.height-(b.second-y0)/dy*size.height).toFloat()),3.dp.toPx())}
                    }
                }
                Text("Tabela de amostras · horário de aquisição, valor, unidade, idade e qualidade",style=MaterialTheme.typography.titleSmall)
            }
            items(state.historyRows.size) {i->val row=state.historyRows[i]
                Column(Modifier.fillMaxWidth().padding(vertical=4.dp)) {
                    RawText("${row.getOrNull(3)} · ${row.getOrNull(6)} ${row.getOrNull(5)}",style=MaterialTheme.typography.bodyMedium)
                    RawText("${row.getOrNull(7)?.takeIf{it.isNotBlank()} ?: row.getOrNull(0)} · ${row.getOrNull(9).orEmpty()} ms · ${AppText.text(row.getOrNull(10).orEmpty())}",style=MaterialTheme.typography.bodySmall)
                }
            }
            item {Row {
                TextButton(onClick={val target=previous.lastOrNull() ?: 0;previous=previous.dropLast(1);onLoad(target,bound(from),bound(to),compare)},enabled=previous.isNotEmpty() && !state.historyBusy){Text("Anterior")}
                TextButton(onClick={previous=previous+state.historyOffset;onLoad(state.historyNextOffset,bound(from),bound(to),compare)},enabled=state.historyHasMore && !state.historyBusy){Text("Próxima")}
            };Spacer(Modifier.height(32.dp))}
        }
    }
}
