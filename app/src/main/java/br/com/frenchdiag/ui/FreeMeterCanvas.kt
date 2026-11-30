package br.com.frenchdiag.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.*
import androidx.compose.ui.zIndex
import br.com.frenchdiag.data.*
import kotlin.math.roundToInt

@Composable internal fun FreeMeterCanvas(state:DashboardState,settings:MeterSettings,readings:List<InstrumentReading>,landscape:Boolean,editing:Boolean,selected:Int?,modifier:Modifier=Modifier,
    onSelect:(Int)->Unit,onPlace:(Int,MeterPlacement)->Unit,onBeginEdit:(Int)->Unit,onTapControls:()->Unit,onMoveExtrema:(Int,Boolean,MeterExtremaPosition)->Unit={_,_,_->}){
    val gridOptions=rememberExperience()
    val currentGrid by rememberUpdatedState(gridOptions)
    val currentSlots by rememberUpdatedState(settings.slots)
    val currentExtrema by rememberUpdatedState(onMoveExtrema)
    val currentPlaceWidget by rememberUpdatedState(onPlace)
    val currentSelect by rememberUpdatedState(onSelect);val currentEdit by rememberUpdatedState(onBeginEdit);val currentTap by rememberUpdatedState(onTapControls)
    BoxWithConstraints(modifier.testTag("free_meter_canvas")){
        val density=LocalDensity.current
        val widthPx=with(density){maxWidth.toPx()};val heightPx=with(density){maxHeight.toPx()}
        if(editing)androidx.compose.foundation.Canvas(Modifier.fillMaxSize()){
            val step=gridOptions.gridPercent/100f;val ink=Color.White.copy(alpha=.12f)
            for(n in 1..(99/gridOptions.gridPercent)){drawLine(ink,Offset(size.width*n*step,0f),Offset(size.width*n*step,size.height));drawLine(ink,Offset(0f,size.height*n*step),Offset(size.width,size.height*n*step))}
            if(gridOptions.guides)selected?.let{i->settings.slots.getOrNull(i)?.placement(i,settings.slots.size,landscape)?.let{p->val x=(p.x*(1-p.width)+p.width/2)*size.width;val y=(p.y*(1-p.height)+p.height/2)*size.height;drawLine(Color(0xFFFFC857).copy(alpha=.65f),Offset(x,0f),Offset(x,size.height),1.dp.toPx());drawLine(Color(0xFFFFC857).copy(alpha=.65f),Offset(0f,y),Offset(size.width,y),1.dp.toPx())}}
        }
        settings.slots.forEachIndexed{i,slot->
            val place=slot.placement(i,settings.slots.size,landscape)
            val currentPlace by rememberUpdatedState(place)
            val reading=readings[i]
            val borderHex=rememberAlarmBorderColor(slot.parameter,state)
            val active=meterBandColor(slot,reading.raw,meterRange(reading.parameter,slot,state).second)?.let{runCatching{Color(android.graphics.Color.parseColor(it))}.getOrNull()} ?: MaterialTheme.colorScheme.primary
            val selectionScale by animateFloatAsState(1f,spring(dampingRatio=.7f,stiffness=400f),label="meter selection")
            Box(Modifier.graphicsLayer{scaleX=selectionScale;scaleY=selectionScale}.offset{IntOffset((widthPx*(1-place.width)*place.x).roundToInt(),(heightPx*(1-place.height)*place.y).roundToInt())}
                .width(maxWidth*place.width).height(maxHeight*place.height)
                .zIndex(if(editing && selected==i)settings.slots.size.toFloat()+1 else i.toFloat())
                .then(if(editing)Modifier.border(if(selected==i)2.dp else 1.dp,if(selected==i)MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha=.7f),RoundedCornerShape(10.dp))else Modifier)
                .then(if(!editing && borderHex!=null)Modifier.border(2.dp,Color(android.graphics.Color.parseColor(borderHex)),RoundedCornerShape(10.dp)).semantics{stateDescription="Contorno: $borderHex"}else Modifier)
                .clipToBounds().testTag("free_meter_$i")
                .pointerInput(editing,i,landscape,widthPx,heightPx){
                    if(editing){var raw=currentPlace;detectDragGestures(onDragStart={raw=currentPlace;currentSelect(i)}){change,delta->change.consume();raw=raw.moved(delta.x,delta.y,widthPx,heightPx)
                        val next=if(currentGrid.grid)snapMeter(raw,currentSlots.filterIndexed{j,_->j!=i}.mapIndexed{j,s->s.placement(if(j>=i)j+1 else j,currentSlots.size,landscape)},currentGrid.gridPercent/100f,.018f)else raw
                        currentPlaceWidget(i,next)
                    }}
                    else detectTapGestures(onTap={currentTap()},onLongPress={currentEdit(i)})
                }.then(if(editing)Modifier.clickable{currentSelect(i)}else Modifier)){
                FreeMeterWidget(reading,i,slot.copy(showExtrema=false),active,Modifier.fillMaxSize().padding(if(editing)4.dp else 0.dp))

            }
        }
        // Outside the gauge's clip and gestures: extrema can be placed anywhere on the board.
        settings.slots.forEachIndexed{i,slot->
            val reading=readings[i]
            if(slot.showExtrema && reading.parameter?.enums.isNullOrEmpty() && reading.parameter?.kind!="text" && (!reading.key.startsWith("__") || reading.key==UNIFIED_ADVANCE_KEY)){
                val meter=slot.placement(i,settings.slots.size,landscape)
                val labelWidth=(maxWidth*meter.width*.48f).coerceAtLeast(72.dp).coerceAtMost(maxWidth)
                val labelHeight=maxOf(40.dp,with(density){(slot.extremaSp*1.6f).sp.toDp()}).coerceAtMost(maxHeight)
                val labelWidthPx=with(density){labelWidth.toPx()};val labelHeightPx=with(density){labelHeight.toPx()}
                listOf(true,false).forEach{minimum->
                    val position=freeExtremaPosition(slot,i,settings.slots.size,landscape,minimum,widthPx,heightPx,labelWidthPx,labelHeightPx)
                    val latestPosition by rememberUpdatedState(position)
                    Box(Modifier.offset{IntOffset(((widthPx-labelWidthPx)*position.x).roundToInt(),((heightPx-labelHeightPx)*position.y).roundToInt())}
                        .width(labelWidth).height(labelHeight).zIndex(settings.slots.size*2f+2f)
                        .testTag(if(minimum)"free_meter_min_$i"else"free_meter_max_$i")
                        .semantics{contentDescription=(if(minimum)"Mínimo de "else"Máximo de ")+reading.title}
                        .pointerInput(editing,i,minimum,landscape,widthPx,heightPx,labelWidthPx,labelHeightPx){
                            if(editing){
                                var dragged=latestPosition
                                detectDragGestures(onDragStart={dragged=latestPosition;currentSelect(i)}){change,delta->
                                    change.consume();dragged=dragged.moved(delta.x,delta.y,widthPx,heightPx,labelWidthPx,labelHeightPx)
                                    val next = if (currentGrid.grid) dragged.snapToBoard(
                                        widthPx, heightPx, labelWidthPx, labelHeightPx, currentGrid.gridPercent / 100f, .018f
                                    ) else dragged
                                    currentExtrema(i, minimum, next)
                                }
                            }else detectTapGestures(onTap={currentTap()},onLongPress={currentEdit(i)})
                        },contentAlignment=Alignment.Center){
                        Box(Modifier.fillMaxWidth()
                            .then(if(editing)Modifier.border(1.dp,if(selected==i)MaterialTheme.colorScheme.primary else Color.Gray,RoundedCornerShape(5.dp))else Modifier)
                            .padding(horizontal=4.dp,vertical=3.dp),contentAlignment=Alignment.Center){
                            val number=if(minimum)reading.observedMin else reading.observedMax
                            CompositionLocalProvider(LocalContentColor provides Color.White,LocalTextStyle provides LocalTextStyle.current.copy(shadow=androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha=.8f),Offset(0f,1f),3f))){
                                PanelValue((if(minimum)"Mín "else"Máx ")+(number?.let{formatMeterScale(it,reading)} ?: "—"),slot.extremaSp,Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }
        if(editing)selected?.takeIf{it in settings.slots.indices}?.let{i->
            val p=settings.slots[i].placement(i,settings.slots.size,landscape)
            val latestPlacement by rememberUpdatedState(p)
            val touch=with(density){44.dp.toPx()}
            Box(Modifier.offset{IntOffset((widthPx*((1-p.width)*p.x+p.width)-touch).coerceIn(0f,(widthPx-touch).coerceAtLeast(0f)).roundToInt(),(heightPx*((1-p.height)*p.y+p.height)-touch).coerceIn(0f,(heightPx-touch).coerceAtLeast(0f)).roundToInt())}.size(44.dp).zIndex(settings.slots.size*3f+4).background(MaterialTheme.colorScheme.primary.copy(alpha=.9f),RoundedCornerShape(topStart=12.dp)).testTag("resize_meter_$i").pointerInput(i,landscape,widthPx,heightPx){var raw = latestPlacement
                detectDragGestures(onDragStart = { raw = latestPlacement;currentSelect(i) }) { change, delta ->
                    change.consume()
                    raw = raw.resized(delta.x, delta.y, widthPx, heightPx)
                    val next = if (currentGrid.grid) raw.snapResizeToBoard(currentGrid.gridPercent / 100f, .018f) else raw
                    currentPlaceWidget(i, next)
                }},contentAlignment=Alignment.Center){Icon(AppMaterialIcons.OpenInFull,"Redimensionar instrumento",Modifier.size(20.dp),tint=MaterialTheme.colorScheme.onPrimary)}
        }
        if(settings.slots.isEmpty())Text(if(editing)"Toque em + para adicionar informações"else"Toque na tela e em editar para adicionar informações",Modifier.align(Alignment.Center).padding(24.dp),color=Color.Gray,textAlign=TextAlign.Center)
    }
}
@Composable private fun FreeMeterWidget(r:InstrumentReading,index:Int,slot:MeterSlot,active:Color,modifier:Modifier){
    if(slot.parameter==FREE_IMAGE_KEY){Box(modifier.testTag("free_panel_image_$index")){MeterImageLayer(slot)};return}
    Column(modifier,horizontalAlignment=Alignment.CenterHorizontally){
        if(slot.showTitle)Text(r.title,Modifier.fillMaxWidth().testTag("gauge_title_$index"),color=Color.White,fontSize=slot.titleSp.sp,lineHeight=(slot.titleSp+3).sp,maxLines=2,textAlign=TextAlign.Center)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){
            if(slot.style in listOf("text","lcd"))MeterIconLayer(r,index,slot,Color.White,Modifier.fillMaxSize()){TextMeterDisplay(r,index,slot.copy(showValue=false,showUnit=false,showAge=false),Color.White,active,Modifier.fillMaxSize(),slot.style=="lcd")}
            else MeterDial(r,index,Color.White,active,minOf(maxWidth,maxHeight).coerceAtLeast(1.dp),slot.style,slot)
        }
        if(slot.showScale && slot.style!="text")Text("${formatMeterScale(r.min,r)} – ${formatMeterScale(r.max,r)}${if(slot.showUnit)" ${r.unit}"else""}",color=Color.LightGray,fontSize=10.sp,maxLines=1,textAlign=TextAlign.Center)


    }
}
@Composable internal fun AddMeterTypeDialog(onDismiss:()->Unit,onType:(String)->Unit){
    AlertDialog(onDismissRequest=onDismiss,title={Text("Adicionar informação")},text={Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
        Button(onClick={onType("gauge")},modifier=Modifier.fillMaxWidth().testTag("add_gauge_type")){Text("Manômetro")}
        OutlinedButton(onClick={onType("image")},modifier=Modifier.fillMaxWidth().testTag("add_image_type")){Text("Imagem livre")}
        OutlinedButton(onClick={onType("text")},modifier=Modifier.fillMaxWidth().testTag("add_text_type")){Text("Somente texto")}
    }},confirmButton={},dismissButton={TextButton(onClick=onDismiss){Text("Cancelar")}})
}
