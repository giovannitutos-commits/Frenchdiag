@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,androidx.compose.material3.ExperimentalMaterial3Api::class)
package br.com.frenchdiag.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.material3.carousel.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*
import kotlinx.coroutines.launch

@Composable internal fun rememberTap320():()->Unit {
 val haptic=LocalHapticFeedback.current;val c=rememberExperience();return {if(c.haptics)haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)}
}
@Composable internal fun GroupedAction320(index:Int,count:Int,onClick:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true,color:Color=MaterialTheme.colorScheme.surfaceContainerHigh,content:@Composable ()->Unit){
 val source=remember{MutableInteractionSource()};val pressed by source.collectIsPressedAsState();val corner by animateDpAsState(if(pressed)16.dp else 4.dp,if(LocalReducedVisuals319.current)androidx.compose.animation.core.snap()else FrenchExpressiveMotion.fastSpatialSpec(),label="group corner");val tap=rememberTap320()
 AppSurface(onClick={tap();onClick()},enabled=enabled,interactionSource=source,modifier=modifier.fillMaxWidth(),color=color,shape=RoundedCornerShape(if(index==0 && !pressed)20.dp else corner,if(index==0 && !pressed)20.dp else corner,if(index==count-1 && !pressed)20.dp else corner,if(index==count-1 && !pressed)20.dp else corner),content=content)
}

@Composable internal fun SplitDtc320(state:DashboardState,category:Int,onTarget:(Int)->Unit,clear:Boolean,onExecute:()->Unit){
 var menu by rememberSaveable{mutableStateOf(false)};val tap=rememberTap320();val enabled=state.connected && dtcTargetSupported(state,category) && !state.operationBusy && !state.dtcLoading && (!clear || !state.demo)
 Box(Modifier.fillMaxWidth()){
  SplitButtonLayout(modifier=Modifier.fillMaxWidth(),leadingButton={
   SplitButtonDefaults.LeadingButton(onClick={tap();onExecute()},enabled=enabled,modifier=Modifier.widthIn(min=160.dp).testTag(if(clear)"clear_dtc_button"else"read_faults")){
    if(state.dtcLoading && !clear)AppLoadingIndicator(Modifier.size(20.dp))else Icon(if(clear)AppMaterialIcons.DeleteSweep else AppMaterialIcons.Search,null)
    Spacer(Modifier.width(8.dp));Text(if(clear)"Apagar falhas"else if(state.dtcLoading)"Consultando…"else"Ler falhas")
   }
  },trailingButton={SplitButtonDefaults.TrailingButton(checked=menu,onCheckedChange={tap();menu=it},enabled=!state.operationBusy && !state.dtcLoading,modifier=Modifier.testTag(if(clear)"clear_ecu_menu"else"read_ecu_menu")){Icon(AppMaterialIcons.ExpandMore,"Escolher central")}})
  DropdownMenu(menu,{menu=false}){
   DTC_TARGET_CATEGORIES.forEach{target->DropdownMenuItem(text={Text(dtcTargetName(state,target)+(if(target==category)" · selecionada"else""))},enabled=dtcTargetSupported(state,target),onClick={tap();onTarget(target);menu=false},modifier=Modifier.testTag("dtc_target_$target"))}
   DropdownMenuItem(text={Text("ABS · perfil não disponível")},enabled=false,onClick={})
   DropdownMenuItem(text={Text("BSI · perfil não disponível")},enabled=false,onClick={})
  }
 }
}

@Composable internal fun RecordingToolbar320(state:DashboardState,expanded:Boolean,onExpand:()->Unit,onRecord:(Boolean)->Unit,onMark:(String)->Unit,modifier:Modifier=Modifier){
 var note by rememberSaveable{mutableStateOf<String?>(null)};val tap=rememberTap320()
 HorizontalFloatingToolbar(expanded=expanded,modifier=modifier.testTag("recording_floating_toolbar"),trailingContent={
  TextButton({note=""},enabled=state.recording){Icon(AppMaterialIcons.Flag,null);Spacer(Modifier.width(4.dp));Text("Marcar evento")}
 }){
  FilledTonalIconButton({tap();onRecord(!state.recording)},Modifier.testTag("toolbar_record")){Icon(if(state.recording)AppMaterialIcons.Pause else AppMaterialIcons.FiberManualRecord,if(state.recording)"Pausar gravação"else"Gravar CSV")}
  IconButton({tap();onExpand()},Modifier.testTag("toolbar_expand")){Icon(if(expanded)AppMaterialIcons.ExpandMore else AppMaterialIcons.ExpandLess,if(expanded)"Recolher controles"else"Mostrar controles")}
 }
 note?.let{draft->AlertDialog(onDismissRequest={note=null},title={Text("Marcar evento no log")},text={OutlinedTextField(draft,{note=it.take(200)},label={Text("O que aconteceu?")},placeholder={Text("Ex.: aceleração, subida, troca de marcha")})},confirmButton={TextButton({tap();onMark(draft.ifBlank{"Evento"});note=null},enabled=state.recording){Text("Marcar")}},dismissButton={TextButton({note=null}){Text("Cancelar")}})}
}

@Composable internal fun OperationProgress320(state:DashboardState,modifier:Modifier=Modifier){
 val fraction=state.actionProgress
 if(state.operationBusy){
  if(fraction!=null)LinearWavyProgressIndicator(progress={fraction.coerceIn(0f,.99f)},modifier=modifier.fillMaxWidth().testTag("routine_wavy_progress"))
  else LinearWavyProgressIndicator(modifier=modifier.fillMaxWidth().testTag("routine_wavy_indeterminate"))
 }else if(state.actionCompleted)LinearProgressIndicator(progress={1f},modifier=modifier.fillMaxWidth().testTag("routine_completed_progress"))
}

@Composable internal fun ModuleCarousel320(state:DashboardState,onModule:(Int)->Unit){
 val categories=listOf(0,Tpms.CATEGORY,8,4,1,2);val carousel=rememberCarouselState{categories.size};val tap=rememberTap320()
 Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
  Text("Centrais do veículo",style=MaterialTheme.typography.titleMedium)
  HorizontalMultiBrowseCarousel(state=carousel,preferredItemWidth=210.dp,modifier=Modifier.fillMaxWidth().height(112.dp),itemSpacing=8.dp){index->
   val category=categories[index]
   AppSurface(onClick={tap();onModule(category)},modifier=Modifier.fillMaxWidth().height(108.dp).maskClip(RoundedCornerShape(24.dp)).testTag("module_carousel_$category"),shape=RoundedCornerShape(24.dp),color=if(category==state.category)MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh){
    Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
     Icon(if(category==9)AppMaterialIcons.TireRepair else if(category==0)AppMaterialIcons.Speed else AppMaterialIcons.Memory,null)
     Text(vehicleModuleName(category),style=MaterialTheme.typography.titleMedium)
    }
   }
  }
 }
}
