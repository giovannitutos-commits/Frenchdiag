@file:OptIn(ExperimentalMaterial3Api::class,androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,ExperimentalLayoutApi::class,androidx.compose.foundation.ExperimentalFoundationApi::class)
package br.com.frenchdiag.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.border
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import br.com.frenchdiag.data.*
import kotlinx.coroutines.*
import kotlin.math.*

/** Original two-note chime inspired by service warnings; not a manufacturer recording. */
object ServiceChime {
    suspend fun play(volume:Float=1f)=withContext(Dispatchers.IO) {
        val rate=22050
        val samples=ShortArray((rate*.72).toInt()){i->
            val t=i.toDouble()/rate
            val start=if(t<.33)0.0 else .36
            val dt=t-start
            val freq=if(start==0.0)1046.5 else 784.0
            val envelope=if(dt in 0.0.. .29)min(1.0,dt/.012)*exp(-dt*9.0) else 0.0
            (sin(2*PI*freq*dt)*envelope*16000).toInt().toShort()
        }
        var track:AudioTrack?=null
        try {
            track=AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(samples.size*2).build()
            track.write(samples,0,samples.size);track.setVolume(volume.coerceIn(0f,1f));track.play();delay(760)
        }catch(_:IllegalStateException){}finally{track?.release()}
    }
}

@Composable fun AlarmMonitor(state:DashboardState) {
    val context=LocalContext.current
    val current by rememberUpdatedState(state)
    var active by remember{mutableStateOf(emptyList<String>())}
    var muted by remember{mutableStateOf(emptySet<String>())}
    var phase by remember{mutableStateOf(false)}
    LaunchedEffect(state.activeProfile?.name,state.selectedProfile,state.panel.alarms) {
        active=emptyList();muted=emptySet()
        val latched=mutableSetOf<String>();val lastSound=mutableMapOf<String,Long>();var feedback:Job?=null
        while(isActive) {
            val s=current;val now=SystemClock.elapsedRealtime()
            val next=s.panel.alarms.filter{(key,rule)->AlarmEvaluator.active(rule,s.readings[key],s.connected,now,key in latched,key)}.keys
            latched.retainAll(next);latched.addAll(next)
            active=next.toList();muted=muted.intersect(next);lastSound.keys.retainAll(next)
            val audible=next.filter{key->val r=s.panel.alarms.getValue(key);(r.sound || r.vibration) && key !in muted && (lastSound[key]?.let{now-it>=r.repeatSeconds*1000L} ?: true)}
            if(next.isEmpty() || next.all{it in muted})feedback?.cancel()
            if(audible.isNotEmpty() && feedback?.isActive!=true){
                audible.forEach{lastSound[it]=now}
                val rules=audible.map{s.panel.alarms.getValue(it)}
                feedback=launch{AlarmFeedback.play(context,rules.any{it.sound},rules.any{it.vibration},rules.firstOrNull{it.sound}?.soundUri.orEmpty())}
            }
            phase=!phase;delay(500)
        }
    }
    val visible=active.filter{state.panel.alarms[it]?.let{r->r.visual && r.visualStyle!="BORDER"}==true}
    if(visible.isNotEmpty())AppSurface(color=if(phase && visible.isNotEmpty())MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=6.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Icon(AppMaterialIcons.Warning,null,Modifier.size(20.dp),tint=MaterialTheme.colorScheme.error)
                Text(if(state.demo)"ALARME · SIMULAÇÃO"else"ALARME",Modifier.weight(1f),fontWeight=FontWeight.Bold)
                TextButton(onClick={muted=active.toSet()},enabled=active.any{it !in muted && (state.panel.alarms[it]?.sound==true || state.panel.alarms[it]?.vibration==true)}){Text("Silenciar ciclo")}
            }
            visible.forEach{key->val p=panelParameters(state).firstOrNull{it.label==key};val rule=state.panel.alarms.getValue(key)
                val value=p?.let{displayReading(it,state.readings[key],state)}
                Text("${p?.let{parameterTitle(it,state)} ?: key}: ${value?.first ?: "—"} ${value?.second.orEmpty()} · ${if(rule.below)"abaixo de"else"acima de"} ${rule.limit} ${p?.unit.orEmpty()}",style=MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable private fun panelInk318(muted:Boolean=false):Color {
    val photo=LocalPanelGlass324.current.panelBackground.isNotBlank()
    return if(photo)Color.White.copy(alpha=if(muted).75f else 1f) else if(muted)MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
}
@Composable private fun UniformPanelTitle(label:String,compact:Boolean=false,micro:Boolean=false) {
    Text(label,Modifier.fillMaxWidth().semantics{contentDescription=AppText.text(label)},
        fontSize=if(micro)8.sp else if(compact)10.sp else 12.sp,lineHeight=if(micro)10.sp else if(compact)12.sp else 14.sp,letterSpacing=0.sp,minLines=if(compact)1 else 2,color=panelInk318(true))
}

@Composable internal fun PanelValue(value:String,font:Int,modifier:Modifier=Modifier) {
    val measurer=rememberTextMeasurer()
    val style=LocalTextStyle.current.copy(fontWeight=if(LocalAppVisualStyle.current=="EXPRESSIVE")FontWeight.ExtraBold else FontWeight.Bold,fontFeatureSettings="tnum",letterSpacing=0.sp)
    BoxWithConstraints(modifier) {
        val width=with(LocalDensity.current){maxWidth.toPx().toInt().coerceAtLeast(1)}
        val size=remember(value,font,width,style,measurer) {
            fun fits(candidate:Float)=!measurer.measure(value,style.copy(fontSize=candidate.sp,lineHeight=candidate.sp),
                maxLines=1,softWrap=false,constraints=androidx.compose.ui.unit.Constraints(maxWidth=width)).hasVisualOverflow
            if(fits(font.toFloat()))font.toFloat()else {
                var low=1f;var high=font.toFloat()
                repeat(10){val mid=(low+high)/2;if(fits(mid))low=mid else high=mid}
                low
            }
        }.sp
        Text(value,style=style.copy(fontSize=size,lineHeight=size),maxLines=1,softWrap=false)
    }
}
internal fun panelExtremaText(p:PsaParam,state:DashboardState):Pair<String,String>? {
    if(!state.panel.showExtrema || state.panel.extremaVisible[p.label]==false || p.enums.isNotEmpty() || p.style in listOf("indicator","learning"))return null
    val values=panelPressureExtrema(p,state,SystemClock.elapsedRealtime())
    fun format(v:Double?)=v?.takeIf{it.isFinite()}?.let{displayReading(p,panelRelativePressure(p,Reading(it,it.toString(),SystemClock.elapsedRealtime()),state,SystemClock.elapsedRealtime(),useManifold=false),state).first} ?: "—"
    return format(values?.first) to format(values?.second)
}
@Composable private fun CompactExtrema(p:PsaParam,state:DashboardState) {
    panelExtremaText(p,state)?.let{(low,high)->FlowRow(
        horizontalArrangement=Arrangement.spacedBy(4.dp),verticalArrangement=Arrangement.spacedBy(1.dp)) {
        Text("↓ $low",Modifier.semantics{contentDescription=AppText.text("Mín $low")},fontSize=9.sp,lineHeight=11.sp,letterSpacing=0.sp,color=panelInk318(true))
        Text("↑ $high",Modifier.semantics{contentDescription=AppText.text("Máx $high")},fontSize=9.sp,lineHeight=11.sp,letterSpacing=0.sp,color=panelInk318(true))
    }}
}
@Composable private fun ExtremaLine(p:PsaParam,state:DashboardState,stacked:Boolean=false) {
    if(state.panel.dense){CompactExtrema(p,state);return}
    panelExtremaText(p,state)?.let{(low,high)->
        if(stacked)Column {Text("Mín $low",fontSize=11.sp,lineHeight=14.sp,color=panelInk318(true));Text("Máx $high",fontSize=11.sp,lineHeight=14.sp,color=panelInk318(true))}
        else Text("Mín $low · Máx $high",fontSize=12.sp,lineHeight=14.sp,color=panelInk318(true))
    }
}
internal fun parameterIcon(p:PsaParam):ImageVector=automotiveIcon(p.label,p.unit)
@Composable private fun PanelBar(p:PsaParam,state:DashboardState) {
    val reading=panelRelativePressure(p,state.readings[p.label],state,SystemClock.elapsedRealtime())
    val range=state.panel.ranges[p.label] ?: panelPressureDefaultRange(p,state.panel) ?: p.limit.takeIf{it>0}?.let{PanelRange(0.0,it.toDouble())}
    val raw=reading?.value?.takeIf{it.isFinite() && SystemClock.elapsedRealtime()-reading.time in 0..59999 && p.enums.isEmpty()}
    val track=Modifier.fillMaxWidth().height(if(state.panel.dense)2.dp else 4.dp).testTag("panel_${p.label}_progress")
    if(range!=null && raw!=null)LinearProgressIndicator(progress={((raw-range.min)/(range.max-range.min)).toFloat().coerceIn(0f,1f)},modifier=track,gapSize=0.dp,drawStopIndicator={})
    else Box(track.background(MaterialTheme.colorScheme.surfaceVariant,androidx.compose.foundation.shape.CircleShape).semantics{contentDescription=AppText.text("Barra sem leitura atual")})
}
@Composable private fun CompactPanelContent(p:PsaParam,state:DashboardState,kind:String,value:String,unit:String,font:Int) {
    BoxWithConstraints(Modifier.padding(horizontal=3.dp,vertical=2.dp)) {
        val width=maxWidth
        val inline=kind!="card" && width.value/LocalDensity.current.fontScale>=160f
        val valueWidth=width*.30f
        val dataWidth=width*.46f
        Column(verticalArrangement=Arrangement.spacedBy(1.dp)) {
            if(inline)Row(verticalAlignment=Alignment.Top,horizontalArrangement=Arrangement.spacedBy(2.dp)) {
                Icon(parameterIcon(p),null,Modifier.size(10.dp),tint=MaterialTheme.colorScheme.primary)
                Box(Modifier.weight(1f)){UniformPanelTitle(panelTitle(p,state),true,font<16)}
                Row(Modifier.widthIn(max=dataWidth),verticalAlignment=Alignment.Bottom,horizontalArrangement=Arrangement.spacedBy(2.dp)) {
                    PanelValue(value,font,Modifier.widthIn(max=valueWidth))
                    if(state.panel.showUnits && unit.isNotBlank())Text(unit,fontSize=11.sp,lineHeight=14.sp,letterSpacing=0.sp,fontWeight=FontWeight.SemiBold,color=panelInk318())
                }
            } else {
                Row(verticalAlignment=Alignment.Top,horizontalArrangement=Arrangement.spacedBy(2.dp)) {
                    Icon(parameterIcon(p),null,Modifier.size(10.dp),tint=MaterialTheme.colorScheme.primary)
                    Box(Modifier.weight(1f)){UniformPanelTitle(panelTitle(p,state),true,font<16)}
                }
                Row(verticalAlignment=Alignment.Bottom,horizontalArrangement=Arrangement.spacedBy(2.dp)) {
                    PanelValue(value,font,Modifier.weight(1f))
                    if(state.panel.showUnits && unit.isNotBlank())Text(unit,fontSize=11.sp,lineHeight=14.sp,letterSpacing=0.sp,fontWeight=FontWeight.SemiBold,color=panelInk318())
                }
            }
            CompactExtrema(p,state)
            if(kind=="bar")PanelBar(p,state)
        }
    }
}
@Composable private fun PanelTile(p:PsaParam,state:DashboardState,kind:String,modifier:Modifier,onVisible:(String,Boolean)->Unit) {
    val reading=state.readings[p.label];val(v,u)=if(!state.connected && !state.connecting && state.lastPanelProfile==(state.activeProfile?.name ?: state.selectedProfile))state.lastPanelValues[p.label] ?: ("—" to p.unit)else displayReading(p,panelRelativePressure(p,reading,state,SystemClock.elapsedRealtime()),state)
    val font=state.panel.valueSize(p.label)
    val borderHex=rememberAlarmBorderColor(p.label,state)
    val appearance = LocalPanelGlass324.current
    val shape = RoundedCornerShape(if(state.panel.dense)12.dp else 20.dp)
    val opacity = if (appearance.panelBackground.isNotBlank()) appearance.panelOpacity else 1f
    val background = if (appearance.panelGlass) Color.Transparent else if(appearance.panelBackground.isNotBlank()) Color.Black.copy(alpha=opacity) else androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.colorScheme.primary, .08f).copy(alpha = opacity)
    androidx.compose.material3.Surface(modifier.clip(shape).panelGlass324().detailBounds320("sensor|${p.label}").semantics{contentDescription=AppText.text(parameterTitle(p,state))}.telemetryVisible(p.label,onVisible).testTag("panel_${p.label}_$kind").semantics{if(borderHex!=null)stateDescription="Contorno: $borderHex"},shape=shape,color=background,contentColor=panelInk318(),border=borderHex?.let{androidx.compose.foundation.BorderStroke(2.dp,Color(android.graphics.Color.parseColor(it)))}) {
        if(state.panel.dense)CompactPanelContent(p,state,kind,v,u,font)
        else if(kind=="card")Column(Modifier.padding(8.dp),verticalArrangement=Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment=Alignment.Top,horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                Icon(parameterIcon(p),null,Modifier.size(14.dp),tint=MaterialTheme.colorScheme.primary)
                Box(Modifier.weight(1f)){UniformPanelTitle(panelTitle(p,state))}
            }
            PanelValue(v,font,Modifier.fillMaxWidth())
            if(state.panel.showUnits)Text(u.ifBlank{" "},fontSize=13.sp,lineHeight=16.sp,fontWeight=FontWeight.SemiBold,color=panelInk318())
            ExtremaLine(p,state,true)
        } else Column(Modifier.padding(8.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment=Alignment.Top,horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                Icon(parameterIcon(p),null,Modifier.size(14.dp),tint=MaterialTheme.colorScheme.primary)
                Box(Modifier.weight(1f)){UniformPanelTitle(panelTitle(p,state))}
            }
            Row(verticalAlignment=Alignment.Bottom,horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                PanelValue(v,font,Modifier.weight(1f))
                if(state.panel.showUnits && u.isNotBlank())Text(u,fontSize=13.sp,lineHeight=16.sp,fontWeight=FontWeight.SemiBold,color=panelInk318())
            }
            ExtremaLine(p,state)
            if(kind=="bar")PanelBar(p,state)
        }
    }
}
@Composable private fun PanelGridRow(cells:List<PanelGridCell>,state:DashboardState,widthDp:Float,
    onCustomize:((String)->Unit)?=null,onVisible:(String,Boolean)->Unit={_,_->},previewKey:String?=null,dragEnabled:Boolean=false,dragKey:String?=null,dropKey:String?=null,onBounds:(String,Rect)->Unit={_,_->},rowWidthDp:Float=widthDp,onRemove:((String)->Unit)?=null) {
    val density=LocalDensity.current
    var heightPx by remember(cells,state.panel,state.formats,widthDp,density.fontScale,state.celsius,state.km,state.pressureUnit){mutableIntStateOf(0)}
    val panelPressDurations=remember{mutableMapOf<String,Long>()}
    val panelActivity=androidx.compose.ui.platform.LocalContext.current as? br.com.frenchdiag.MainActivity
    val detailOrigin=LocalDetailOrigin320.current
    val launchDetail=LocalDetailLauncher320.current
    fun editable(p:PsaParam,modifier:Modifier)=if(onCustomize==null)modifier else modifier.pointerInput(p.label){
        awaitPointerEventScope {
            var downAt=0L
            while(true){
                val event=awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                event.changes.forEach{change->
                    if(change.pressed && !change.previousPressed){downAt=change.uptimeMillis;panelPressDurations[p.label]=0L}
                    if(!change.pressed && change.previousPressed)panelPressDurations[p.label]=change.uptimeMillis-downAt
                }
            }
        }
    }.combinedClickable(onClick={
        if((panelPressDurations[p.label] ?: 0L)<android.view.ViewConfiguration.getLongPressTimeout()){panelActivity?.let{it.setSystemBarsVisible(!it.systemBarsVisible)}}
    },onDoubleClick={onCustomize(p.label)})
    if(cells.first().parameter.label==PANEL_SHIFTLIGHT) {
        Box(editable(cells.first().parameter,Modifier.width(widthDp.dp)).testTag("panel_shiftlight")){ShiftLightBar(state.copy(shift=state.shift.copy(enabled=true)))}
    }else Row(Modifier.requiredWidth(rowWidthDp.dp),horizontalArrangement=Arrangement.spacedBy(if(state.panel.dense)2.dp else 5.dp)) {
        cells.forEach{cell->
            val p=cell.parameter;val style=panelStyle(p,state.panel,state.formats)
            val width=panelCellWidth(widthDp,state.panel.columns,cell.span,state.panel.dense).dp
            var modifier=Modifier.onGloballyPositioned{onBounds(p.label,it.boundsInRoot())}.width(width).heightIn(min=with(density){heightPx.toDp()}).onSizeChanged{if(it.height>heightPx)heightPx=it.height}
            if(dragKey==p.label || dropKey==p.label)modifier=modifier.border(2.dp,MaterialTheme.colorScheme.primary,RoundedCornerShape(8.dp))
            if(previewKey==p.label)modifier=modifier.border(1.dp,MaterialTheme.colorScheme.primary,RoundedCornerShape(if(state.panel.dense)8.dp else if(style=="card")16.dp else 12.dp))
            Box(modifier){
                PanelTile(p,state,style,editable(p,Modifier.fillMaxWidth().heightIn(min=with(density){heightPx.toDp()})),onVisible)
                if(onRemove!=null)IconButton({onRemove(p.label)},Modifier.align(Alignment.TopEnd).size(32.dp).testTag("remove_panel_${p.label}")){Icon(AppMaterialIcons.Close,"Remover ${parameterTitle(p,state)}",Modifier.size(18.dp))}
            }
        }
    }
}
@Composable fun DensePanel(savedState:DashboardState,onResetExtrema:()->Unit={},onCustomize:((String)->Unit)?=null,onVisible:(String,Boolean)->Unit={_,_->},onReorder:((List<String>,Boolean)->Unit)?=null,onDragScroll:((Float)->Unit)?=null,onRemove:((String)->Unit)?=null,showResetExtrema:Boolean=true,landscape:Boolean=landscapeWindow()) {
    val state=savedState.forPanelOrientation(landscape)
    val bounds=remember{mutableMapOf<String,Rect>()}
    var origin by remember{mutableStateOf(Offset.Zero)}
    var viewport by remember{mutableStateOf(Rect.Zero)}
    var dragKey by remember{mutableStateOf<String?>(null)}
    var dropKey by remember{mutableStateOf<String?>(null)}
    var point by remember{mutableStateOf(Offset.Zero)}
    var moved by remember{mutableStateOf(false)}
    val currentState by rememberUpdatedState(state)
    val reorder by rememberUpdatedState(onReorder)
    val scroll by rememberUpdatedState(onDragScroll)
    val edge=with(LocalDensity.current){40.dp.toPx()}
    LaunchedEffect(dragKey) {
        while(dragKey!=null) {
            val direction=when {point.y>viewport.bottom-edge->1;point.y<viewport.top+edge-> -1;else->0}
            if(moved && direction!=0){scroll?.invoke(direction*edge*.18f);dropKey=panelDropTarget(bounds,point)}
            delay(32)
        }
    }
    val dragModifier=if(onReorder==null)Modifier else Modifier.pointerInput(landscape) {
        detectDragGesturesAfterLongPress(
            onDragStart={local->point=origin+local;dragKey=panelDropTarget(bounds,point);dropKey=dragKey;moved=false},
            onDrag={change,delta->change.consume();point=origin+change.position;if(delta.getDistance()>0f)moved=true;dropKey=panelDropTarget(bounds,point)},
            onDragCancel={dragKey=null;dropKey=null},
            onDragEnd={
                val source=dragKey;val target=dropKey
                if(source!=null) {
                    if(moved && target!=null && source!=target) {
                        val order=panelGridRows(currentState).flatten().map{it.parameter.label}.filter{it!=PANEL_SHIFTLIGHT}
                        reorder?.invoke(movePanelParameter(order,source,target),landscape)
                    }
                }
                dragKey=null;dropKey=null
            })
    }
    BoxWithConstraints(Modifier.fillMaxWidth().testTag("panel_drag_area").onGloballyPositioned{origin=it.positionInRoot();viewport=it.boundsInRoot()}.then(dragModifier)) {
        val width=panelContentWidth(maxWidth.value,state.panel)
        val rows=panelGridRows(state)
        val hasReadings=rows.any{row->row.any{it.parameter.label!=PANEL_SHIFTLIGHT}}
        SideEffect{bounds.keys.retainAll(rows.flatten().map{it.parameter.label}.toSet())}
        Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(if(state.panel.dense)2.dp else 5.dp)) {
            if(!state.connected && state.lastPanelValues.isNotEmpty() && state.lastPanelProfile==(state.activeProfile?.name ?: state.selectedProfile))Text("Últimas leituras · "+java.text.SimpleDateFormat("dd/MM HH:mm:ss",AppText.locale).format(java.util.Date(state.lastPanelAt))+" · desconectado",style=MaterialTheme.typography.bodySmall,modifier=Modifier.testTag("panel_last_readings"))
            rows.forEach{row->key(row.map{it.parameter.label}){
                val usedWidth=if(state.panel.widePanel)panelCellWidth(width,state.panel.columns,row.sumOf{it.span},state.panel.dense)else width
                ColumnScrollPanel(state.panel.widePanel,width,state.panel.columns,state.panel.dense,row.first().parameter.label){
                    PanelGridRow(row,state,width,onCustomize,onVisible,dragEnabled=onReorder!=null,dragKey=dragKey,dropKey=dropKey,onBounds={key,rect->bounds[key]=rect},rowWidthDp=usedWidth,onRemove=onRemove)
                }
            }}
            if(!hasReadings)Text("Escolha as leituras em Personalizar painel.")
            if(showResetExtrema && state.panel.showExtrema && hasReadings)TextButton(onClick=onResetExtrema,modifier=Modifier.testTag("reset_panel_extrema")){Icon(AppMaterialIcons.RestartAlt,null,Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text("Reiniciar mín./máx.")}
        }
        dragKey?.let{key->val p=panelParameters(state).firstOrNull{it.label==key}
            if(moved && p!=null)AppSurface(Modifier.offset{IntOffset((point.x-origin.x).roundToInt().coerceAtLeast(0),(point.y-origin.y-48.dp.toPx()).roundToInt().coerceAtLeast(0))}.widthIn(max=180.dp).zIndex(5f).testTag("dragging_parameter"),shape=RoundedCornerShape(8.dp),color=MaterialTheme.colorScheme.primaryContainer,shadowElevation=8.dp){Text(parameterTitle(p,state),Modifier.padding(8.dp),style=MaterialTheme.typography.bodySmall)}
        }
    }
}

@Composable internal fun OrientationPanelEditor(state:DashboardState,onDismiss:()->Unit,initialVisualKey:String?=null,panelWidthDp:Float?=null,landscapeMode:Boolean,initialTab:Int=0,onVisualKey:(String?)->Unit={},onOrientation:(List<String>,Map<String,String>,PanelConfig,Boolean)->Unit,onSave:(List<String>,Map<String,String>,PanelConfig)->Unit) {
    val onLayoutFiles=LocalLayoutFiles.current
    val available=panelParameters(state).distinctBy{it.label}
    var selected by rememberSaveable{mutableStateOf(if(state.selectionSaved)state.pinned else ReferencePanelDefaults.create(available,landscapeMode).selected)}
    var config by rememberSaveable{mutableStateOf(state.panel)}
    var formats by rememberSaveable{mutableStateOf(state.formats)}
    var query by rememberSaveable{mutableStateOf("")}
    var onlySelected by rememberSaveable{mutableStateOf(false)}
    var editorTab by rememberSaveable(initialTab){mutableIntStateOf(initialTab.coerceIn(0,2))}
    var alarmKey by rememberSaveable{mutableStateOf<String?>(null)}
    var alarmReturnKey by rememberSaveable{mutableStateOf<String?>(null)}
    var visualKey by rememberSaveable(initialVisualKey){mutableStateOf(initialVisualKey?.takeIf{key->key==PANEL_SHIFTLIGHT || available.any{it.label==key}})}
    val visualDraftProvider=remember { arrayOf<(() -> PanelConfig)?>(null) }
    fun back(){when{alarmKey!=null->{alarmKey=null;visualKey=alarmReturnKey;alarmReturnKey=null};visualKey!=null->{if(initialVisualKey!=null)onDismiss()else visualKey=null};else->onDismiss()}}

    ScreenDialog(onDismissRequest=::back,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        ImmersiveWindow()
        AppSurface(Modifier.fillMaxSize().stableDrawingPadding(),color=MaterialTheme.colorScheme.background) {
          Column(Modifier.fillMaxSize()) {
            SettingsBackHeader("Painel e alarmes",::back,Modifier.padding(horizontal=12.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal=12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                listOf(false to "Retrato",true to "Paisagem").forEach{(mode,label)->ExpressiveFilterChip(landscapeMode==mode,{if(mode!=landscapeMode){onVisualKey(visualKey);onOrientation(selected,formats,visualDraftProvider[0]?.invoke() ?: config,mode)}},enabled=alarmKey==null,label={Text(label)},modifier=Modifier.testTag("edit_orientation_$mode"))}
            }
            Box(Modifier.weight(1f)) {
            if(visualKey==PANEL_SHIFTLIGHT) {
                ShiftPanelPlacement(config,selected.mapNotNull{k->available.firstOrNull{it.label==k}}, {if(initialVisualKey!=null)onDismiss()else visualKey=null}){if(initialVisualKey!=null)onSave(selected,formats,it)else{config=it;visualKey=null}}
            } else if(visualKey!=null) {
                val p=available.first{it.label==visualKey}
                ParameterVisualEditor(p,state.copy(pinned=selected,selectionSaved=true),config,formats,panelWidthDp,landscapeMode,{if(initialVisualKey!=null)onDismiss()else visualKey=null},onAlarm={draft->config=draft;alarmReturnKey=p.label;visualKey=null;alarmKey=p.label},onDraftProvider={visualDraftProvider[0]=it}){if(initialVisualKey!=null)onSave(selected,formats,it)else{config=it;visualKey=null}}
            } else if(alarmKey!=null) {
                val key=alarmKey!!
                val p=available.first{it.label==key}
                AlarmEditor(p,state,config.alarms[key] ?: AlarmRule(),{alarmKey=null;visualKey=alarmReturnKey;alarmReturnKey=null}){rule->
                    val next=config.copy(alarms=config.alarms+(key to rule))
                    if(initialVisualKey!=null)onSave(selected,formats,next)else{config=next;alarmKey=null;visualKey=alarmReturnKey;alarmReturnKey=null}
                }
            } else Column(Modifier.fillMaxSize().imePadding().padding(horizontal=12.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text("Seu painel",Modifier.weight(1f),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
                }
                Text("${state.activeProfile?.name ?: state.selectedProfile} · ${selected.size}/${available.size} leituras",style=MaterialTheme.typography.labelMedium)
                FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("Leituras","Layout","Alarmes").forEachIndexed{index,label->ExpressiveFilterChip(editorTab==index,{editorTab=index},label={Text(label)})}}
                val parameterScroll=androidx.compose.foundation.lazy.rememberLazyListState()
                LazyColumn(Modifier.weight(1f).expressiveScrollbar(parameterScroll).testTag("panel_editor_scroll"),state=parameterScroll) {
                item {Column {
                OutlinedButton(onClick={
                    val preset=ReferencePanelDefaults.create(available,landscapeMode)
                    config=preset.config.copy(alarms=config.alarms,landscape=config.landscape,landscapePinned=config.landscapePinned,landscapeFormats=config.landscapeFormats).preservingLockedSizes(config)
                    selected=preset.selected;formats=emptyMap()
                },modifier=Modifier.fillMaxWidth().testTag("restore_panel_default")){Icon(AppMaterialIcons.RestartAlt,null,Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text("Redefinir para o padrão")}
                FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                 TextButton({val order=ReferencePanelDefaults.create(available,landscapeMode).selected;selected=selected.sortedBy{order.indexOf(it).takeIf{it>=0} ?: Int.MAX_VALUE};config=restorePanelPart(config,LayoutPart.POSITIONS)}){Text("Restaurar ordem")}
                 TextButton({config=restorePanelPart(config,LayoutPart.SIZES)}){Text("Restaurar tamanhos")}
                 TextButton({config=restorePanelPart(config,LayoutPart.APPEARANCE);formats=emptyMap()}){Text("Restaurar aparência")}
                }
                Text("As restaurações parciais mantêm parâmetros selecionados, limites de alarme e a outra orientação. Aplicadas somente ao Salvar.",style=MaterialTheme.typography.bodySmall)
                Text("Restaura as leituras, a ordem, os tamanhos e os formatos deste modo. Alarmes preservados. Toque em Salvar para aplicar.",style=MaterialTheme.typography.bodySmall)
                if(editorTab==1) {
                onLayoutFiles?.let{files->
                    OutlinedButton(onClick={files(selected,formats,config)},modifier=Modifier.fillMaxWidth().testTag("open_layout_files")){Text("Salvar/carregar layout")}
                    Text("Aplica os ajustes atuais antes de abrir os arquivos.",style=MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment=Alignment.CenterVertically){Text("Deslizar para os lados",Modifier.weight(1f));Switch(config.widePanel,{config=config.withWidePanel(it,landscapeMode)},modifier=Modifier.testTag("panel_wide"))}
                Text(if(landscapeMode)"Colunas · paisagem"else"Colunas · retrato",style=MaterialTheme.typography.labelMedium)
                PanelColumnChoices(config.columns,landscapeMode,{count->
                    val wide = config.widePanel || (!landscapeMode && count > 6)
                    config = config.copy(
                        columns = count,
                        widePanel = wide,
                        spans = config.spans.mapValues { (key, span) ->
                            if (key !in config.sizeLocks && span == config.columns) count else span
                        }
                    )
                },Modifier.fillMaxWidth())
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text("Número ${config.fontSize} sp",style=MaterialTheme.typography.labelMedium)
                    ExpressiveSlider(config.fontSize.toFloat(),{config=config.withGlobalValueSize(it.roundToInt())},valueRange=(if(landscapeMode)12f else 16f)..40f,modifier=Modifier.weight(1f).testTag("panel_global_value_size"))
                    Text("Unid.",style=MaterialTheme.typography.labelSmall);Switch(config.showUnits,{config=config.copy(showUnits=it)})
                }
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text("Mínimo e máximo",Modifier.weight(1f),style=MaterialTheme.typography.labelMedium)
                    Switch(config.showExtrema,{config=config.copy(showExtrema=it)})

                }
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text("Alta densidade",Modifier.weight(1f),style=MaterialTheme.typography.labelMedium)
                    TextButton(onClick={config=config.optimizeForOrientation(landscapeMode)}){Text("Otimizar espaço")}
                    Switch(config.dense,{config=config.copy(dense=it)},modifier=Modifier.testTag("panel_density"))
                }
                if(landscapeMode)OutlinedButton(onClick={selected=available.map{it.label};config=config.overview()},modifier=Modifier.fillMaxWidth().testTag("landscape_overview")){Text("Visão geral · todos os parâmetros")}
                OutlinedButton(onClick={visualKey=PANEL_SHIFTLIGHT},modifier=Modifier.fillMaxWidth().testTag("shift_placement")){Icon(AppMaterialIcons.Traffic,null,Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text("Posicionar shiftlight")}
                Row(verticalAlignment=Alignment.CenterVertically){Text("Nomes abreviados",Modifier.weight(1f));Switch(config.shortLabels,{config=config.copy(shortLabels=it)})}
                Text("Com rolagem lateral, as colunas mantêm espaço para os valores. No painel, segure e arraste para reposicionar; dê dois toques para personalizar. Parâmetros mais largos mostram o nome completo.",style=MaterialTheme.typography.bodySmall)
                } else {
                Text(if(editorTab==2)"Escolha um parâmetro para definir quando e como avisar."else"Marque as leituras. Use Visual para escolher Cartão, Barra ou Texto.",style=MaterialTheme.typography.bodySmall)
                OutlinedTextField(query,{query=it},singleLine=true,label={Text("Buscar leitura, nome original ou descrição")},modifier=Modifier.fillMaxWidth())
                Row(verticalAlignment=Alignment.CenterVertically) {
                    ExpressiveFilterChip(onlySelected,{onlySelected=!onlySelected},label={Text("Selecionadas")})
                    if(editorTab==0)TextButton(onClick={selected=available.map{it.label}}){Text("Todas")}
                    if(editorTab==0)TextButton(onClick={selected=emptyList()}){Text("Limpar")}
                }
                if(available.isEmpty())Text("Escolha a ECU exata em ECU e protocolo ou conecte para identificar a central PSA.",style=MaterialTheme.typography.bodySmall)
                }
                }}
                val ordered=selected.mapNotNull{k->available.firstOrNull{it.label==k}}+available.filter{it.label !in selected}
                if(editorTab!=1) items(ordered.filter{(!onlySelected || it.label in selected) && (AppText.text(parameterTitle(it,state))+panelTitle(it,state)+it.label+AppText.text(it.description)).contains(query,true)},key={it.label}) {p->
                        Column(Modifier.fillMaxWidth().padding(vertical=4.dp)) {
                            Row(verticalAlignment=Alignment.CenterVertically) {
                                if(editorTab==0)Checkbox(p.label in selected,{checked->selected=if(checked)selected+p.label else selected-p.label})
                                Column(Modifier.weight(1f)) {
                                    Text(parameterTitle(p,state),style=MaterialTheme.typography.bodyMedium)
                                    Text("${p.label} · ${p.unit}",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick={alarmKey=p.label}){Icon(if(config.alarms[p.label]?.enabled==true)AppMaterialIcons.NotificationsActive else AppMaterialIcons.NotificationsNone,"Alarme de ${parameterTitle(p,state)}")}
                            }
                            if(editorTab==0 && p.label in selected)Row(verticalAlignment=Alignment.CenterVertically) {
                                val index=selected.indexOf(p.label)
                                Text("${index+1}",style=MaterialTheme.typography.labelSmall)
                                IconButton(onClick={selected=selected.toMutableList().apply{removeAt(index);add(index-1,p.label)}},enabled=index>0){Icon(AppMaterialIcons.ArrowUpward,"Subir ${parameterTitle(p,state)}")}
                                IconButton(onClick={selected=selected.toMutableList().apply{removeAt(index);add(index+1,p.label)}},enabled=index<selected.lastIndex){Icon(AppMaterialIcons.ArrowDownward,"Descer ${parameterTitle(p,state)}")}
                                TextButton(onClick={visualKey=p.label},modifier=Modifier.testTag("visual_${p.label}")){Text("Visual",fontSize=12.sp)}
                            }
                            HorizontalDivider()
                        }
                }
                }
                ExpressiveEditorBar(onDismiss,{onSave(selected,formats,config)},available.isNotEmpty())
            }
        }
          }
          }
    }
}

@Composable internal fun AlarmEditor(p:PsaParam,state:DashboardState,rule:AlarmRule,onDismiss:()->Unit,onSave:(AlarmRule)->Unit) {
    var enabled by rememberSaveable{mutableStateOf(rule.enabled)}
    var threshold by rememberSaveable{mutableStateOf(rule.limit.toString())}
    var hysteresis by rememberSaveable{mutableStateOf(rule.hysteresis.toString())}
    var below by rememberSaveable{mutableStateOf(rule.below)}
    var sound by rememberSaveable{mutableStateOf(rule.sound)}
    var vibration by rememberSaveable{mutableStateOf(rule.vibration)}
    var soundUri by rememberSaveable{mutableStateOf(rule.soundUri)}
    val context=LocalContext.current
    var visual by rememberSaveable{mutableStateOf(rule.visual)}
    var visualStyle by rememberSaveable{mutableStateOf(rule.visualStyle)}
    var useBands by rememberSaveable{mutableStateOf(rule.borderBands!=null)}
    var bandLow by rememberSaveable{mutableStateOf((rule.borderBands?.low ?: (rule.limit-kotlin.math.max(1.0,kotlin.math.abs(rule.limit)*.25))).toString())}
    var bandHigh by rememberSaveable{mutableStateOf((rule.borderBands?.high ?: rule.limit).toString())}
    var lowColor by rememberSaveable{mutableStateOf(rule.borderBands?.lowColor ?: "#FFFFFF")}
    var idealColor by rememberSaveable{mutableStateOf(rule.borderBands?.idealColor ?: "#00C853")}
    var highColor by rememberSaveable{mutableStateOf(rule.borderBands?.highColor ?: "#FF3B30")}
    var borderColor by rememberSaveable{mutableStateOf(rule.borderColor)}
    var repeat by rememberSaveable{mutableStateOf(rule.repeatSeconds.toString())}
    var previewing by remember{mutableStateOf(false)}
    var advanced by rememberSaveable{mutableStateOf(false)}
    val scope=rememberCoroutineScope()
    val limit=threshold.replace(',','.').toDoubleOrNull()?.takeIf{it.isFinite()}
    val margin=hysteresis.replace(',','.').toDoubleOrNull()?.takeIf{it.isFinite() && it>=0}
    val seconds=repeat.toIntOrNull()?.takeIf{it in 3..60}
    val low=bandLow.replace(',','.').toDoubleOrNull() ?: Double.NaN
    val high=bandHigh.replace(',','.').toDoubleOrNull() ?: Double.NaN
    val bands=AlarmBorderBands(low,high,lowColor,idealColor,highColor)
    val validBorder=visualStyle!="BORDER" || !visual || if(useBands)AlarmBorderBandsCodec.valid(bands)else FullShift.colorValid(borderColor)
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Text("Alarme · ${parameterTitle(p,state)}",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End) {
            TextButton(onClick=onDismiss){Text("Cancelar")}
            TextButton(onClick={onSave(AlarmRule(enabled,limit!!,below,margin!!,sound,visual,seconds!!,vibration,soundUri,visualStyle,AppearanceCodec.normalizeHex(borderColor) ?: rule.borderColor,if(visualStyle=="BORDER")if(useBands)bands else null else rule.borderBands))},enabled=limit!=null && margin!=null && seconds!=null && validBorder && (!enabled || sound || visual || vibration)){Text("Aplicar")}
        }
        Column(Modifier.weight(1f).expressiveVerticalScroll(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text("Este alarme vale em retrato e paisagem.",style=MaterialTheme.typography.bodySmall)
            Row(verticalAlignment=Alignment.CenterVertically){Text("Ativar este alarme",Modifier.weight(1f));Switch(enabled,{enabled=it})}
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                ExpressiveFilterChip(!below,{below=false},label={Text("Acima de")});ExpressiveFilterChip(below,{below=true},label={Text("Abaixo de")})
            }
            OutlinedTextField(threshold,{threshold=it},label={Text("Limite do aviso · ${p.unit}")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true,isError=limit==null)
            Text(if(below)"Avisa quando a leitura fica abaixo do limite."else"Avisa quando a leitura fica acima do limite.",style=MaterialTheme.typography.bodySmall)
            Text("Como avisar",style=MaterialTheme.typography.titleMedium)
            Row(verticalAlignment=Alignment.CenterVertically){Text("Aviso visual",Modifier.weight(1f));Switch(visual,{visual=it})}
            if(visual)Column(Modifier.fillMaxWidth().testTag("alarm_visual_choices")){
                listOf("MESSAGE" to "Mensagem de alerta","BORDER" to "Contorno no parâmetro").forEach{(key,label)->
                    Row(Modifier.fillMaxWidth().selectable(visualStyle==key,onClick={visualStyle=key},role=androidx.compose.ui.semantics.Role.RadioButton).padding(vertical=4.dp).testTag("alarm_visual_$key"),verticalAlignment=Alignment.CenterVertically){RadioButton(visualStyle==key,null);Text(label)}
                }
            }
            if(visual && visualStyle=="BORDER"){
                Row(verticalAlignment=Alignment.CenterVertically){Text("Cores por faixa",Modifier.weight(1f));Switch(useBands,{useBands=it},Modifier.testTag("alarm_border_bands"))}
                if(useBands){
                    OutlinedTextField(bandLow,{bandLow=it},label={Text("Mínimo da faixa ideal · ${p.unit}")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true,isError=!low.isFinite() || low>=high,modifier=Modifier.fillMaxWidth().testTag("alarm_band_low"))
                    OutlinedTextField(bandHigh,{bandHigh=it},label={Text("Máximo da faixa ideal · ${p.unit}")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true,isError=!high.isFinite() || low>=high,modifier=Modifier.fillMaxWidth().testTag("alarm_band_high"))
                    Text("Limites nas unidades originais da ECU. O limite do aviso acima continua controlando bip e vibração.",style=MaterialTheme.typography.bodySmall)
                    ColorChoice("Cor abaixo da faixa",lowColor){lowColor=it}
                    ColorChoice("Cor na faixa ideal",idealColor){idealColor=it}
                    ColorChoice("Cor acima da faixa",highColor){highColor=it}
                }else ColorChoice("Cor do contorno de alerta",borderColor){borderColor=it}
            }
            Row(verticalAlignment=Alignment.CenterVertically){Text("Bip de serviço",Modifier.weight(1f));Switch(sound,{sound=it})}
            Row(verticalAlignment=Alignment.CenterVertically){Text("Vibrar aparelho",Modifier.weight(1f));Switch(vibration,{vibration=it})}
            SoundPicker(soundUri,{soundUri=it})
            TextButton(onClick={advanced=!advanced}){Text(if(advanced)"Ocultar ajustes avançados"else"Ajustes avançados")}
            if(advanced) {
            OutlinedTextField(hysteresis,{hysteresis=it},label={Text("Margem para rearmar · ${p.unit}")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true,isError=margin==null)
            Text("Unidade original da ECU (${p.unit}). A margem evita bipes repetidos junto do limite. Acima: rearma no limite menos a margem; abaixo: limite mais a margem.",style=MaterialTheme.typography.labelSmall)
            OutlinedTextField(repeat,{repeat=it},label={Text("Repetir bip · 3 a 60 segundos")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true,isError=seconds==null)
            }
            TextButton(onClick={scope.launch{previewing=true;try{AlarmFeedback.play(context,true,vibration,soundUri)}finally{previewing=false}}},enabled=!previewing){Text("Ouvir bip")}
            Text("O bip atual é sintetizado. Vibração depende do aparelho. Alarmes continuam durante a conexão em segundo plano e exigem leitura atual (rotação: 1,5 s; demais: 8 s; pneus: 60 s).",style=MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable private fun ParameterVisualEditor(p:PsaParam,state:DashboardState,original:PanelConfig,formats:Map<String,String>,panelWidthDp:Float?,landscapeMode:Boolean,onDismiss:()->Unit,onAlarm:(PanelConfig)->Unit,onDraftProvider:((() -> PanelConfig)?)->Unit,onSave:(PanelConfig)->Unit) {
    val openGraph=LocalParameterGraph321.current
    var draft by rememberSaveable(p.label){mutableStateOf(original)}
    val initialRange=original.ranges[p.label] ?: panelPressureDefaultRange(p,original) ?: PanelRange(0.0,p.limit.takeIf{it>0}?.toDouble() ?: 100.0)
    var low by rememberSaveable(p.label){mutableStateOf(initialRange.min.toString())}
    var high by rememberSaveable(p.label){mutableStateOf(initialRange.max.toString())}
    val a=low.replace(',','.').toDoubleOrNull();val b=high.replace(',','.').toDoubleOrNull()
    val valid=a!=null && b!=null && a.isFinite() && b.isFinite() && b>a
    val style=panelStyle(p,draft,formats)
    val currentDraft by rememberUpdatedState(if(style=="bar" && valid)draft.copy(ranges=draft.ranges+(p.label to PanelRange(a!!,b!!)))else draft)
    DisposableEffect(p.label) {
        onDraftProvider { currentDraft }
        onDispose { onDraftProvider(null) }
    }
    Column(Modifier.fillMaxSize()) {
        Text("Visual · ${parameterTitle(p,state)}",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold,modifier=Modifier.padding(12.dp))
        Text("Identificador original: ${p.label}",style=MaterialTheme.typography.labelSmall,modifier=Modifier.padding(horizontal=12.dp))
        Column(Modifier.weight(1f).expressiveVerticalScroll().padding(horizontal=8.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            val context=androidx.compose.ui.platform.LocalContext.current
            val help=remember(p.label,state.selectedProfile){TechnicalHelp.forParameter(context,state.activeProfile?.name ?: state.selectedProfile,p.label)}
            RawText(parameterTitle(p,state),style=MaterialTheme.typography.titleMedium)
            help.forEach{entry->Text(entry.text,style=MaterialTheme.typography.bodyMedium)}
            if(openGraph!=null && meterSelectable(p))OutlinedButton({openGraph(p.label)},Modifier.fillMaxWidth().testTag("parameter_open_graph")){Icon(AppMaterialIcons.ShowChart,null);Spacer(Modifier.width(8.dp));Text("Ver gráfico do sensor")}
            FilledTonalButton(onClick={onAlarm(draft)},modifier=Modifier.fillMaxWidth().testTag("parameter_alarm")) {
                Icon(AppMaterialIcons.NotificationsActive,null,Modifier.size(18.dp));Spacer(Modifier.width(8.dp));Text("Configurar alarme")
            }
            OutlinedButton(onClick={
                val defaults=ReferencePanelDefaults.create(panelParameters(state),landscapeMode).config
                val span=((defaults.spans[p.label] ?: 1).toFloat()/defaults.columns*draft.columns).roundToInt().coerceIn(1,draft.columns)
                draft=draft.copy(styles=draft.styles+(p.label to (defaults.styles[p.label] ?: panelStyle(p,PanelConfig(),emptyMap()))),sizes=draft.sizes-p.label,textSizes=draft.textSizes-p.label,sizeLocks=draft.sizeLocks-p.label,spans=draft.spans+(p.label to span),ranges=draft.ranges-p.label,vacuumEnabled=draft.vacuumEnabled-p.label,extremaVisible=draft.extremaVisible+(p.label to true))
                low=(panelPressureDefaultRange(p,draft)?.min ?: 0.0).toString();high=(panelPressureDefaultRange(p,draft)?.max ?: p.limit.takeIf{it>0}?.toDouble() ?: 100.0).toString()
            },modifier=Modifier.fillMaxWidth().testTag("restore_parameter_default")){Icon(AppMaterialIcons.RestartAlt,null,Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text("Redefinir este parâmetro")}
            val units=ParameterUnits.options(p.unit)
            if(units.isNotEmpty()) {
                Text("Unidade deste parâmetro")
                FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    (listOf("Padrão")+units).forEach{unit->ExpressiveFilterChip(selected=if(unit=="Padrão")p.label !in draft.unitOverrides else draft.unitOverrides[p.label]==unit,onClick={draft=draft.copy(unitOverrides=if(unit=="Padrão")draft.unitOverrides-p.label else draft.unitOverrides+(p.label to unit))},label={Text(unit)})}
                }
            }
            if(panelSupportsVacuum(p.label)){
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                    Column(Modifier.weight(1f)){
                        Text("Mostrar vácuo")
                        Text(if(p.label.equals("TurboInstr",true))"Usa a admissão solicitada quando disponível, sem copiar a pressão medida."else "Mostra valores negativos abaixo da pressão atmosférica. Desativado, o mínimo exibido é zero.",style=MaterialTheme.typography.bodySmall)
                    }
                    Switch(panelVacuumEnabled(p.label,draft),{enabled->
                        draft=draft.copy(vacuumEnabled=draft.vacuumEnabled+(p.label to enabled))
                        if(p.label !in original.ranges)low=panelPressureDefaultRange(p,draft)!!.min.toString()
                    },modifier=Modifier.testTag("parameter_show_vacuum"))
                }
            }
            Text("Ajustes somente deste parâmetro",style=MaterialTheme.typography.titleSmall)
            Text("Formato",style=MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                listOf(Triple("card","Cartão",AppMaterialIcons.Dashboard),Triple("bar","Barra",AppMaterialIcons.BarChart),Triple("text","Texto",AppMaterialIcons.TextFields)).forEach{(key,label,icon)->
                    ExpressiveFilterChip(selected=style==key,onClick={draft=draft.copy(styles=draft.styles+(p.label to key))},label={Text(label)},leadingIcon={Icon(icon,null,Modifier.size(18.dp))},modifier=Modifier.weight(1f).testTag("parameter_style_$key"))
                }
            }
            val font=draft.valueSize(p.label)
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Text("Tamanho do valor: $font sp",Modifier.weight(1f))
                val locked=p.label in draft.sizeLocks
                val lockInteraction=remember{androidx.compose.foundation.interaction.MutableInteractionSource()}
                AppIconHint(if(locked)"Desbloquear tamanho deste parâmetro"else"Bloquear tamanho deste parâmetro"){
                IconToggleButton(interactionSource=lockInteraction,shape=if(LocalAppVisualStyle.current=="EXPRESSIVE")expressiveControlShape(lockInteraction,locked)else androidx.compose.foundation.shape.CircleShape,checked=locked,onCheckedChange={draft=draft.withSizeLocked(p.label,it)},modifier=Modifier.testTag("parameter_size_lock")){
                    Icon(if(locked)AppMaterialIcons.Lock else AppMaterialIcons.LockOpen,if(locked)"Desbloquear tamanho deste parâmetro"else"Bloquear tamanho deste parâmetro")
                }}
            }
            Text(if(p.label in draft.sizeLocks)"Tamanho bloqueado: alterações gerais do layout não mudam este parâmetro."else"Tamanho desbloqueado: acompanha o layout geral. Um ajuste individual ativa o cadeado.",style=MaterialTheme.typography.bodySmall)
            ExpressiveSlider(font.toFloat(),{draft=draft.withIndividualValueSize(p.label,it.roundToInt())},valueRange=12f..48f,modifier=Modifier.testTag("parameter_value_size"))
            val occupied=(draft.spans[p.label] ?: if(style=="card" && draft.sizes[p.label]==3)2 else 1).coerceIn(1,draft.columns)
            Text("Largura deste parâmetro",style=MaterialTheme.typography.titleSmall)
            Text("Ocupa $occupied de ${draft.columns} colunas. ${draft.columns} = linha inteira.",style=MaterialTheme.typography.bodySmall)
            if(draft.columns<=6)ExpressiveChoices((1..draft.columns).map{it.toString()},occupied-1,{draft=draft.withIndividualSpan(p.label,it+1)},Modifier.fillMaxWidth().testTag("parameter_span"))
            else ExpressiveSlider(occupied.toFloat(),{draft=draft.withIndividualSpan(p.label,it.roundToInt())},valueRange=1f..draft.columns.toFloat(),steps=(draft.columns-2).coerceAtLeast(0),modifier=Modifier.fillMaxWidth().testTag("parameter_span"))
            OutlinedButton(onClick={draft=draft.withIndividualSpan(p.label,draft.columns)},modifier=Modifier.fillMaxWidth().testTag("parameter_full_width")){Text("Ocupar a linha inteira")}
            Text("A grade geral fica em Painel → Layout. Alterar esta largura não muda a largura configurada dos outros itens.",style=MaterialTheme.typography.bodySmall)
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text("Mostrar mín./máx.",Modifier.weight(1f));Switch(draft.extremaVisible[p.label]!=false,{draft=draft.copy(extremaVisible=draft.extremaVisible+(p.label to it))},enabled=draft.showExtrema)
            }
            if(!draft.showExtrema)Text("Ative Mínimo e máximo nas opções gerais do painel.",style=MaterialTheme.typography.bodySmall)
            if(style=="bar") {
                Text("Escala da barra · unidade original (${p.unit})",style=MaterialTheme.typography.bodyMedium)
                OutlinedTextField(low,{low=it},label={Text("Início da escala")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),modifier=Modifier.fillMaxWidth(),isError=!valid)
                OutlinedTextField(high,{high=it},label={Text("Fim da escala")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),modifier=Modifier.fillMaxWidth(),isError=!valid)
                Text("A escala define o preenchimento; mínimo e máximo registram os valores medidos. A escala não altera os alarmes.",style=MaterialTheme.typography.bodySmall)
            }
            Text("Prévia da linha do painel",style=MaterialTheme.typography.titleSmall)
            Box(Modifier.fillMaxWidth().testTag("parameter_visual_preview")) {
                val landscape=landscapeWindow()
                val previewConfig=draft.copy(ranges=if(valid)draft.ranges+(p.label to PanelRange(a!!,b!!))else draft.ranges)
                val device=androidx.compose.ui.platform.LocalConfiguration.current
                val sameOrientation=landscapeMode==landscape
                val viewport=if(sameOrientation)panelWidthDp ?: (device.screenWidthDp-16).toFloat() else ((if(landscapeMode)maxOf(device.screenWidthDp,device.screenHeightDp)else minOf(device.screenWidthDp,device.screenHeightDp))-16).toFloat()
                val available=panelContentWidth(viewport,previewConfig)
                val previewState=state.copy(panel=previewConfig)
                val row=panelGridRows(previewState).firstOrNull{cells->cells.any{it.parameter.label==p.label}}
                    ?: listOf(PanelGridCell(p,previewConfig.columns.coerceIn(2,16)))
                if(previewConfig.widePanel || !sameOrientation)Box(Modifier.horizontalScroll(rememberScrollState())){PanelGridRow(row,previewState,available,previewKey=p.label)}
                else PanelGridRow(row,previewState,available,previewKey=p.label)
            }
        }
        ExpressiveEditorBar(onDismiss,{onSave(if(style=="bar")draft.copy(ranges=draft.ranges+(p.label to PanelRange(a!!,b!!)))else draft)},style!="bar" || valid)
    }
}

@Composable private fun ShiftPanelPlacement(original:PanelConfig,selected:List<PsaParam>,onDismiss:()->Unit,onSave:(PanelConfig)->Unit) {
    var shown by rememberSaveable{mutableStateOf(original.shiftPosition>=0)}
    var position by rememberSaveable{mutableIntStateOf(if(original.shiftPosition>=0)original.shiftPosition.coerceAtMost(selected.size)else selected.size)}
    Column(Modifier.fillMaxSize().padding(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Text("Shiftlight no painel",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
        Row(verticalAlignment=Alignment.CenterVertically){Text("Mostrar shiftlight no painel",Modifier.weight(1f));Switch(shown,{shown=it})}
        Text(when(position){0->"Início do painel";selected.size->"Fim do painel";else->"Antes de ${parameterTitle(selected[position])}"})
        Row(verticalAlignment=Alignment.CenterVertically) {
            IconButton(onClick={position--},enabled=shown && position>0){Icon(AppMaterialIcons.ArrowUpward,"Subir shiftlight")}
            ExpressiveSlider(position.toFloat(),{position=it.roundToInt().coerceIn(0,selected.size)},enabled=shown && selected.isNotEmpty(),valueRange=0f..selected.size.coerceAtLeast(1).toFloat(),modifier=Modifier.weight(1f))
            IconButton(onClick={position++},enabled=shown && position<selected.size){Icon(AppMaterialIcons.ArrowDownward,"Descer shiftlight")}
        }
        Text("Escolha a posição entre as leituras. Segure o bloco no painel para reposicioná-lo.",style=MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.weight(1f))
        ExpressiveEditorBar(onDismiss,{onSave(original.copy(shiftPosition=if(shown)position else -1))},true)
    }
}
