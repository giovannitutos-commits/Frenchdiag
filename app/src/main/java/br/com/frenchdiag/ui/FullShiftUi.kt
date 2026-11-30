@file:OptIn(ExperimentalMaterial3Api::class,ExperimentalLayoutApi::class)
package br.com.frenchdiag.ui

import android.app.Activity
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.onClick
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.PI
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import br.com.frenchdiag.data.*
import kotlinx.coroutines.*

private fun color(hex:String):Color=try{Color(android.graphics.Color.parseColor(hex))}catch(_:Exception){Color.DarkGray}
@Composable fun FullShiftScreen(
    state: DashboardState,
    onBack: () -> Unit,
    onSave: (FullShiftSettings) -> Unit,
    onMeters: (MeterSettings) -> Unit = {},
    onOrientation: ((Boolean) -> Unit)? = null,
    onOpenFaults: () -> Unit = {},
    onDismissDtc: (Long) -> Unit = {}
) {
    val holder = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        DisposableEffect(landscape, onOrientation) {
            onOrientation?.invoke(landscape)
            onDispose { onOrientation?.invoke(false) }
        }
        holder.SaveableStateProvider(if (landscape) "cluster-landscape" else "cluster-portrait") {
            CompositionLocalProvider(LocalMeterOrientation324 provides landscape) {
                FullShiftContent324(
                    state.copy(meters = state.meters.forOrientation324(landscape)),
                    onBack,
                    onSave,
                    { onMeters(state.meters.withOrientation324(it, landscape)) }
                )
            }
        }
        if(state.connected)state.dtcNotice?.let { event ->
            DtcNotice(event,{onDismissDtc(event.id);onOpenFaults()},{onDismissDtc(event.id)},Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)).padding(12.dp))
        }
    }
}
@Composable private fun FullShiftContent324(state:DashboardState,onBack:()->Unit,onSave:(FullShiftSettings)->Unit,onMeters:(MeterSettings)->Unit) {
    val context=LocalContext.current
    var fullscreen by rememberSaveable{mutableStateOf(true)}
    val owner=remember(context){generateSequence(context){(it as? android.content.ContextWrapper)?.baseContext?.takeUnless{base->base===it}}.filterIsInstance<br.com.frenchdiag.MainActivity>().firstOrNull()}
    DisposableEffect(owner,fullscreen){
        if(fullscreen)owner?.systemBarsVisibility?.acquireFullscreen()
        onDispose{if(fullscreen)owner?.systemBarsVisibility?.releaseFullscreen()}
    }
    val current by rememberUpdatedState(state)
    var observedAt by remember{mutableLongStateOf(SystemClock.elapsedRealtime())}
    var stage by remember{mutableStateOf(ShiftStage.NO_SIGNAL)}
    var background by remember{mutableStateOf<String?>(null)}
    var showSettings by rememberSaveable{mutableStateOf(false)}
    var showMeterEditor by rememberSaveable{mutableStateOf(false)}
    var showShiftAlert by rememberSaveable{mutableStateOf(false)}
    var muted by remember{mutableStateOf(false)}
    var controlsVisible by rememberSaveable{mutableStateOf(false)}
    val experience = rememberExperience()
    var simulating by rememberSaveable{mutableStateOf(false)}
    var layoutEditing by rememberSaveable{mutableStateOf(false)}
    var draft by rememberSaveable{mutableStateOf(state.meters)}
    var undoDraft by rememberSaveable{mutableStateOf<MeterSettings?>(null)}
    var captureLayoutChange by remember{mutableStateOf(true)}
    var selected by rememberSaveable{mutableStateOf<Int?>(null)}
    var showBoardBackground by rememberSaveable{mutableStateOf(false)}
    var pendingFreeImage by rememberSaveable{mutableStateOf(false)}
    var showAddType by rememberSaveable{mutableStateOf(false)}
    var addType by rememberSaveable{mutableStateOf<String?>(null)}
    var editingSlot by rememberSaveable{mutableStateOf<Int?>(null)}
    var layoutMenu by remember{mutableStateOf(false)}
    val boardLandscape = checkNotNull(LocalMeterOrientation324.current)
    LaunchedEffect(state.meters){if(!layoutEditing)draft=state.meters}
    fun beginLayoutEdit(index:Int?=null){draft=state.meters.freezePlacements();undoDraft=null;selected=index;layoutEditing=true;controlsVisible=true}
    fun cancelLayoutEdit(){simulating=false;layoutEditing=false;draft=state.meters;selected=null;undoDraft=null}
    fun changeSlot(index:Int,change:(MeterSlot)->MeterSlot){if(index in draft.slots.indices){val next=draft.copy(slots=draft.slots.mapIndexed{i,slot->if(i==index)change(slot)else slot});if(next!=draft){if(captureLayoutChange){undoDraft=draft;captureLayoutChange=false};draft=next}}}
    BackHandler{if(layoutEditing)cancelLayoutEdit()else onBack()}
    LaunchedEffect(state.fullShift,showSettings,showShiftAlert,showMeterEditor,layoutEditing) {
        var previous=ShiftStage.NO_SIGNAL;var lastAlert=0L;var feedback:Job?=null
        while(isActive) {
            val s=current;val now=SystemClock.elapsedRealtime();observedAt=now
            val rpm=if(s.connected)s.values["0C"]else null
            stage=ShiftLight.evaluate(ShiftSettings(true,s.fullShift.target,0),rpm,s.rpmAt,now,previous)
            background=FullShift.color(s.fullShift,rpm,s.rpmAt,now,stage==ShiftStage.SHIFT)
            if(stage!=ShiftStage.SHIFT || showSettings || showShiftAlert || showMeterEditor || layoutEditing){feedback?.cancel();muted=false;lastAlert=0}
            else if(!muted && feedback?.isActive!=true && (lastAlert==0L || now-lastAlert>=3000)) {
                lastAlert=now;feedback=launch{AlarmFeedback.play(context,s.fullShift.sound,s.fullShift.vibration,s.fullShift.soundUri)}
            }
            if(muted)feedback?.cancel()
            previous=stage;delay(100)
        }
    }
    val zone=background?.let(::color)
    val base=Color.Black
    val bg=if(stage==ShiftStage.SHIFT && zone!=null)lerp(base,zone,.3f)else base
    val ink=contrastInk(bg)
    val ring=zone ?: MaterialTheme.colorScheme.primary
    val rpm=state.values["0C"]?.takeIf{state.connected && stage!=ShiftStage.NO_SIGNAL && it.isFinite() && it>=0}
    val shownSettings=if(layoutEditing)draft else state.meters
    val shownState=state.copy(meters=shownSettings).let{if(simulating)simulatedMeterState320(it,observedAt)else it}
    val readings=meterFrameReadings(shownState,observedAt,SystemClock.elapsedRealtime())
    AppSurface(Modifier.fillMaxSize(),color=bg,contentColor=ink) {
        Box(Modifier.fillMaxSize().testTag("shift_screen").pointerInput(layoutEditing) {
            detectTapGestures { if(!layoutEditing)controlsVisible=!controlsVisible }
        }.semantics {
            onClick(label=AppText.text(if(controlsVisible)"Ocultar controles dos instrumentos"else"Mostrar controles dos instrumentos")) {if(!layoutEditing)controlsVisible=!controlsVisible;true}
        }) {
            MeterBoardBackground(experience.forMeterBackground(boardLandscape),Modifier.fillMaxSize())
            Column(Modifier.fillMaxSize().windowInsetsPadding(if(fullscreen)WindowInsets.displayCutout else WindowInsets.safeDrawing).padding(8.dp)){
                FreeMeterCanvas(shownState,shownSettings,readings,boardLandscape,layoutEditing,selected,Modifier.weight(1f).fillMaxWidth().testTag(if(boardLandscape)"instruments_landscape"else"instruments_portrait"),
                    onSelect={selected=it;captureLayoutChange=true},
                    onPlace={i,position->changeSlot(i){it.withPlacement(position,boardLandscape)}},
                    onBeginEdit={beginLayoutEdit(it)},onTapControls={controlsVisible=!controlsVisible},
                    onMoveExtrema={i,minimum,position->changeSlot(i){it.withExtremaPosition(minimum,boardLandscape,position)}})
            }
            Column(Modifier.align(Alignment.BottomCenter)){if(!layoutEditing)ShiftReadout(stage,state.fullShift.target,ink,stage==ShiftStage.SHIFT && (state.fullShift.sound || state.fullShift.vibration),muted){muted=true};AlarmMonitor(state)}
            if(layoutEditing && !controlsVisible)IconButton({controlsVisible=true},Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.displayCutout).testTag("show_meter_tools")){Icon(AppMaterialIcons.ExpandMore,"Mostrar ferramentas")}
            PeripheralAlarm320(if(simulating)shownState else state,Modifier.fillMaxSize())
            if(controlsVisible){
                AppSurface(Modifier.align(Alignment.TopCenter).fillMaxWidth().windowInsetsPadding(WindowInsets.displayCutout),color=Color.Black.copy(alpha=.92f)){
                    Column{
                    Row(Modifier.fillMaxWidth().padding(horizontal=4.dp).heightIn(min=56.dp).testTag("shift_toolbar"),verticalAlignment=Alignment.CenterVertically){
                        IconButton(onClick={if(layoutEditing)cancelLayoutEdit()else onBack()}){Icon(AppMaterialIcons.ArrowBack,if(layoutEditing)"Cancelar edição"else"Voltar")}
                        Text(if(layoutEditing)(if(boardLandscape)"Paisagem"else"Retrato")else"Cluster",Modifier.weight(1f),color=Color.White,fontSize=14.sp,maxLines=1)
                        if(layoutEditing){
                            IconButton({controlsVisible=false},Modifier.testTag("hide_meter_tools")){Icon(AppMaterialIcons.ExpandLess,"Ocultar ferramentas")}
                            IconButton(onClick={showAddType=true},enabled=draft.slots.size<MAX_METER_WIDGETS,modifier=Modifier.testTag("add_free_meter")){Icon(AppMaterialIcons.Add,"Adicionar informação")}
                            IconButton(onClick={editingSlot=selected},enabled=selected!=null,modifier=Modifier.testTag("configure_free_meter")){Icon(AppMaterialIcons.Tune,"Personalizar instrumento selecionado")}
                            Box{
                                IconButton(onClick={layoutMenu=true}){Icon(AppMaterialIcons.MoreVert,"Mais opções do layout")}
                                DropdownMenu(layoutMenu,{layoutMenu=false}){
                                    LayoutPart.entries.forEach{part->DropdownMenuItem(text={Text(when(part){LayoutPart.POSITIONS->"Restaurar posições";LayoutPart.SIZES->"Restaurar tamanhos";LayoutPart.APPEARANCE->"Restaurar aparência"})},onClick={undoDraft=draft;draft=restoreMeterPart(draft,part,boardLandscape).forOrientation324(boardLandscape);layoutMenu=false})}
                                    DropdownMenuItem(text={Text("Remover selecionado")},enabled=selected?.let{it in draft.slots.indices}==true,onClick={val index=selected;undoDraft=draft;draft=draft.copy(slots=draft.slots.filterIndexed{i,_->i!=index});selected=null;layoutMenu=false})
                                    DropdownMenuItem(text={Text("Duplicar selecionado")},enabled=selected?.let{it in draft.slots.indices}==true && draft.slots.size<MAX_METER_WIDGETS,onClick={selected?.let{i->undoDraft=draft;val slot=draft.slots[i];val pos=slot.placement(i,draft.slots.size,boardLandscape);draft=draft.copy(slots=draft.slots+slot.withPlacement(pos.copy(x=(pos.x+.06f).coerceAtMost(1f),y=(pos.y+.06f).coerceAtMost(1f)),boardLandscape));selected=draft.slots.lastIndex};layoutMenu=false})
                                    DropdownMenuItem(text={Text("Trazer para frente")},enabled=selected?.let{it in draft.slots.indices}==true,onClick={selected?.let{i->undoDraft=draft;draft=draft.copy(slots=draft.slots.filterIndexed{j,_->j!=i}+draft.slots[i]);selected=draft.slots.lastIndex};layoutMenu=false})
                                    DropdownMenuItem(text={Text("Enviar para trás")},enabled=selected?.let{it in draft.slots.indices}==true,onClick={selected?.let{i->undoDraft=draft;draft=draft.copy(slots=listOf(draft.slots[i])+draft.slots.filterIndexed{j,_->j!=i});selected=0};layoutMenu=false})
                                    DropdownMenuItem(text={Text("Reorganizar esta orientação")},onClick={undoDraft=draft;draft=draft.copy(slots=draft.slots.mapIndexed{i,slot->slot.withPlacement(defaultMeterPlacement(i,draft.slots.size,boardLandscape),boardLandscape)});layoutMenu=false})
                                    DropdownMenuItem(text={Text("Desfazer último ajuste")},enabled=undoDraft!=null,onClick={undoDraft?.let{draft=it};undoDraft=null;selected=null;layoutMenu=false})
                                }
                            }
                            IconButton(onClick={onMeters(draft);simulating=false;layoutEditing=false;selected=null;controlsVisible=false},modifier=Modifier.testTag("save_free_layout")){Icon(AppMaterialIcons.Done,"Salvar layout")}
                        }else{
                            IconButton(onClick={beginLayoutEdit()},modifier=Modifier.testTag("edit_free_layout")){Icon(AppMaterialIcons.Edit,"Editar posições e informações")}
                            IconButton(onClick={showSettings=true},modifier=Modifier.testTag("shift_settings")){Icon(AppMaterialIcons.Settings,"Configurar medidores")}
                        }
                    }
                    if(layoutEditing){FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    TextButton({undoDraft?.let{draft=it};undoDraft=null;captureLayoutChange=true;selected=null},enabled=undoDraft!=null,modifier=Modifier.testTag("undo_cluster_change")){Text("Desfazer")}
                    TextButton({simulating=!simulating},modifier=Modifier.testTag("simulate_board_values")){Text(if(simulating)"Parar simulação"else"Simular valores")}
                    FilterChip(experience.grid,{context.getSharedPreferences("settings",0).edit().putString("experience320",ExperienceCodec.encode(experience.copy(grid=!experience.grid))).apply()},label={Text("Alinhar à grade")})
                    FilterChip(experience.guides,{context.getSharedPreferences("settings",0).edit().putString("experience320",ExperienceCodec.encode(experience.copy(guides=!experience.guides))).apply()},label={Text("Guias de centro")})
                }
                    if(simulating)Text("SIMULAÇÃO · apenas na prévia",color=Color(0xFFFFC857),fontSize=12.sp)
                    }
                    }
                }
            }
        }
    }
    if(showAddType)AddMeterTypeDialog({showAddType=false}){type->showAddType=false;if(type=="image")pendingFreeImage=true else addType=type}
    if(showBoardBackground)MeterBackgroundDialog(boardLandscape){showBoardBackground=false}
    if(pendingFreeImage)FreePanelImageEditor(newFreeImageSlot(),{pendingFreeImage=false}){slot->if(draft.slots.size<MAX_METER_WIDGETS){undoDraft=draft;draft=draft.copy(slots=draft.slots+slot);selected=draft.slots.lastIndex};pendingFreeImage=false}
    addType?.let{type->MeterParameterPicker(state,{addType=null},allowText=type=="text"){parameter->
        if(draft.slots.size<MAX_METER_WIDGETS){undoDraft=draft;draft=draft.copy(slots=draft.slots+newMeterSlot(parameter,type));selected=draft.slots.lastIndex}
        addType=null
    }}
    editingSlot?.takeIf{it in draft.slots.indices}?.let{i->MeterSlotEditor(state.copy(meters=draft),draft.slots[i],i,{editingSlot=null}){slot->undoDraft=draft;changeSlot(i){slot};editingSlot=null}}
    if(showSettings)InstrumentOptionsDialog({showSettings=false},onMeters={showSettings=false;showMeterEditor=true},onShift={showSettings=false;showShiftAlert=true},fullscreen=fullscreen,onFullscreen={fullscreen=it},onBackground={showSettings=false;showBoardBackground=true})
    if(showMeterEditor)MeterSettingsEditorContent324(state,{showMeterEditor=false},{onMeters(it);showMeterEditor=false})
    if(showShiftAlert)FullShiftEditor(state.fullShift,{showShiftAlert=false},{onSave(it);showShiftAlert=false})
}

@Composable private fun ShiftReadout(stage:ShiftStage,target:Int,ink:Color,canMute:Boolean,muted:Boolean,onMute:()->Unit) {
    if(stage!=ShiftStage.SHIFT)return
    Column(Modifier.fillMaxWidth().padding(vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text(if(stage==ShiftStage.SHIFT)"TROQUE A MARCHA"else if(stage==ShiftStage.NO_SIGNAL)"SEM ROTAÇÃO ATUAL"else"Troca em $target rpm",fontSize=if(stage==ShiftStage.SHIFT)26.sp else 18.sp,fontWeight=if(stage==ShiftStage.SHIFT)FontWeight.Bold else FontWeight.Medium,textAlign=TextAlign.Center)
        if(canMute)TextButton(onClick=onMute,enabled=!muted){Text(if(muted)"Alerta silenciado neste ciclo"else"Silenciar alerta",color=ink)}
    }
}

/** The track represents 0..target; missing/expired samples never look like zero RPM. */
@Composable internal fun RpmGauge(rpm:Double?,target:Int,ink:Color,active:Color,modifier:Modifier=Modifier,background:Color=Color.Black) {
    val valid=rpm?.takeIf{it.isFinite() && it>=0}
    val fraction=valid?.let{(it/target.coerceAtLeast(1)).coerceIn(0.0,1.0).toFloat()} ?: 0f
    val progress=fraction
    BoxWithConstraints(modifier,contentAlignment=Alignment.Center) {
        val fontScale=LocalDensity.current.fontScale.coerceAtLeast(1f)
        val diameter=minOf(maxWidth,maxHeight)
        Canvas(Modifier.fillMaxSize().testTag("rpm_gauge").semantics {
            contentDescription=AppText.text("Rotação do motor")
            if(valid!=null)progressBarRangeInfo=ProgressBarRangeInfo(fraction,0f..1f) else stateDescription=AppText.text("SEM ROTAÇÃO ATUAL")
        }) {
            val stroke=(size.minDimension*.022f).coerceIn(3.dp.toPx(),8.dp.toPx())
            val radius=(size.minDimension-stroke)/2f-4.dp.toPx()
            if(radius>0) {
                val corner=Offset(center.x-radius,center.y-radius)
                val arcSize=Size(radius*2,radius*2)
                drawArc(ink.copy(alpha=.16f),135f,270f,false,corner,arcSize,style=Stroke(stroke,cap=StrokeCap.Round))
                if(progress>0f){
                    // A fine contrast edge keeps black and white choices visible in either theme.
                    val needsEdge=(maxOf(active.luminance(),background.luminance())+.05f)/(minOf(active.luminance(),background.luminance())+.05f)<3f
                    if(needsEdge)drawArc(ink.copy(alpha=.65f),135f,270f*progress,false,corner,arcSize,style=Stroke(stroke+2.dp.toPx(),cap=StrokeCap.Round))
                    drawArc(active,135f,270f*progress,false,corner,arcSize,style=Stroke(stroke,cap=StrokeCap.Round))
                    val angle=(135f+270f*progress)*PI/180.0
                    val endpoint=Offset(center.x+radius*cos(angle).toFloat(),center.y+radius*sin(angle).toFloat())
                    if(needsEdge)drawCircle(ink.copy(alpha=.65f),stroke*.65f+1.dp.toPx(),endpoint)
                    drawCircle(active,stroke*.65f,endpoint)
                }
            }
        }
        Column(horizontalAlignment=Alignment.CenterHorizontally) {
            CompositionLocalProvider(LocalContentColor provides ink){ExpressiveValue320(valid?.toInt()?.toString() ?: "—",(diameter.value*.25f/fontScale).toInt().coerceIn(24,116),Modifier.fillMaxWidth(),((valid ?: 0.0)/target.coerceAtLeast(1)).toFloat())}
            Text("rpm",fontSize=(diameter.value*.06f/fontScale).coerceIn(12f,24f).sp,color=ink.copy(alpha=.8f))
        }
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth(.76f).padding(bottom=4.dp),horizontalArrangement=Arrangement.SpaceBetween) {
            Text("0",fontSize=12.sp,color=ink.copy(alpha=.65f));Text(target.toString(),fontSize=12.sp,color=ink.copy(alpha=.65f))
        }
    }
}

internal val shiftSwatches=listOf(
    "Preto" to "#000000","Branco" to "#FFFFFF","Vermelho" to "#FF0000","Verde" to "#00FF00",
    "Azul" to "#0000FF","Amarelo" to "#FFFF00","Laranja" to "#FF9800","Roxo" to "#7C4DFF",
    "Rosa" to "#FF4081","Ciano" to "#00BCD4","Verde-lima" to "#C4EB84","Cinza" to "#9E9E9E",
    "Verde-petróleo" to "#00695C","Âmbar" to "#F9A825","Vermelho-escuro" to "#C62828","Violeta" to "#6A1B9A","Azul-escuro" to "#1565C0","Laranja-escuro" to "#EF6C00")

@Composable internal fun ColorChoice(label:String,value:String,onChange:(String)->Unit) {
    Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(value,onChange,label={Text(label)},singleLine=true,modifier=Modifier.fillMaxWidth(),isError=!FullShift.colorValid(value),leadingIcon={Box(Modifier.size(24.dp).background(color(value),CircleShape))})
        FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            shiftSwatches.forEach{(name,hex)->
                val selected=value.equals(hex,ignoreCase=true)
                AppSurface(onClick={onChange(hex)},shape=CircleShape,color=color(hex),border=androidx.compose.foundation.BorderStroke(if(selected)3.dp else 1.dp,if(selected)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),modifier=Modifier.size(44.dp).semantics{contentDescription=AppText.text(name)+" · "+hex;this.selected=selected}.testTag("shift_color_"+hex.removePrefix("#"))) {
                    if(selected)Box(contentAlignment=Alignment.Center){Icon(AppMaterialIcons.Check,null,tint=contrastInk(color(hex)),modifier=Modifier.size(20.dp))}
                }
            }
        }
    }
}

@Composable fun FullShiftEditor(initial:FullShiftSettings,onDismiss:()->Unit,onSave:(FullShiftSettings)->Unit) {
    var config by rememberSaveable{mutableStateOf(initial)}
    var target by rememberSaveable{mutableStateOf(initial.target.toString())}
    var starts by rememberSaveable{mutableStateOf(initial.zones.map{it.rpm.toString()})}
    var playing by remember{mutableStateOf(false)}
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    val candidate=config.copy(target=target.toIntOrNull() ?: -1,zones=config.zones.mapIndexed{i,z->z.copy(rpm=starts.getOrNull(i)?.toIntOrNull() ?: -1)})
    ScreenDialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        AppSurface(Modifier.fillMaxSize().stableDrawingPadding()) {
            Column(Modifier.padding(12.dp)) {
                SettingsBackHeader("Cores e rotações",onDismiss)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End) {
                    TextButton(onClick=onDismiss){Text("Cancelar")}
                    TextButton(onClick={onSave(candidate)},enabled=FullShift.valid(candidate)){Text("Salvar shiftlight")}
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(target,{target=it.filter(Char::isDigit).take(5)},label={Text("Rotação máxima · rpm")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true,modifier=Modifier.fillMaxWidth())
                    Text("Cada cor começa na rotação indicada e segue até a próxima faixa. Comece em 0 e use faixas crescentes abaixo da rotação máxima.",style=MaterialTheme.typography.bodySmall)
                    config.zones.forEachIndexed{i,z->
                        AppOutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    Text("Faixa ${i+1}",Modifier.weight(1f),fontWeight=FontWeight.Bold)
                                    if(i>0)IconButton(onClick={config=config.copy(zones=config.zones.filterIndexed{j,_->j!=i});starts=starts.filterIndexed{j,_->j!=i}}){Icon(AppMaterialIcons.Delete,"Excluir faixa ${i+1}")}
                                }
                                OutlinedTextField(starts[i],{text->starts=starts.toMutableList().apply{set(i,text.filter(Char::isDigit).take(5))}},label={Text("A partir de · rpm")},enabled=i!=0,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true,modifier=Modifier.fillMaxWidth())
                                ColorChoice("Cor · #RRGGBB",z.color){hex->config=config.copy(zones=config.zones.toMutableList().apply{set(i,z.copy(color=hex))})}
                            }
                        }
                    }
                    OutlinedButton(onClick={config=config.copy(zones=config.zones+RpmColor(0,"#1565C0"));starts=starts+""},enabled=config.zones.size<8){Text("Adicionar faixa")}
                    ColorChoice("Cor na rotação máxima",config.maxColor){config=config.copy(maxColor=it)}
                    Row(verticalAlignment=Alignment.CenterVertically){Text("Alerta sonoro na troca",Modifier.weight(1f));Switch(config.sound,{config=config.copy(sound=it)})}
                    Row(verticalAlignment=Alignment.CenterVertically){Text("Vibração na troca",Modifier.weight(1f));Switch(config.vibration,{config=config.copy(vibration=it)})}
                    SoundPicker(config.soundUri,{config=config.copy(soundUri=it)})
                    TextButton(onClick={scope.launch{playing=true;try{AlarmFeedback.play(context,config.sound,config.vibration,config.soundUri)}finally{playing=false}}},enabled=!playing){Text("Testar alerta")}
                    Text("Na rotação máxima: aviso de troca, cor escolhida e alerta a cada 3 s. Rearme após cair 100 rpm. Ajuste conforme seu motor.",style=MaterialTheme.typography.bodySmall)
                    if(!FullShift.valid(candidate))Text("Confira: máximo 500–12000 rpm, faixas crescentes começando em 0 e cores #RRGGBB válidas.",color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
