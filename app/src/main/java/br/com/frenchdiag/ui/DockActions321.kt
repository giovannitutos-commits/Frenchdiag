@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package br.com.frenchdiag.ui

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*

internal val LocalDockRecordToggle321=staticCompositionLocalOf<(() -> Unit)?>{null}
internal val LocalDockDtcCount321=staticCompositionLocalOf{0}
internal val LocalParameterGraph321=staticCompositionLocalOf<((String)->Unit)?>{null}
internal fun dockDtcCount321(s:DashboardState)=(s.codes+s.faults.map{it.fullCode}).distinct().size+s.modules.values.sumOf{it.faults.orEmpty().map{f->f.fullCode}.distinct().size}

@Composable internal fun Modifier.dockTabInput321(index:Int,isSelected:Boolean,onClick:()->Unit,source:MutableInteractionSource?=null):Modifier {
 val record=LocalDockRecordToggle321.current;val active=LocalRecordingActive.current
 return this.combinedClickable(interactionSource=source ?: remember{MutableInteractionSource()},indication=androidx.compose.foundation.LocalIndication.current,role=Role.Tab,onClick=onClick,onLongClick=if(index==4)record else null,onLongClickLabel=if(index==4 && record!=null)if(active)"Pausar gravação CSV"else"Iniciar gravação CSV"else null).semantics{selected=isSelected}
}

/** One gesture owner: nested NavigationRailItem click handlers otherwise swallow a hold. */
@Composable internal fun DockRailItem321(index:Int,page:Int,label:String,onPage:(Int)->Unit,wide:Boolean){
 val selected=page==index;val c=MaterialTheme.colorScheme;val tap=rememberTap320()
 AppSurface(Modifier.fillMaxWidth().padding(horizontal=6.dp,vertical=3.dp).heightIn(min=64.dp).dockTabInput321(index,selected,{tap();onPage(index)}).testTag("rail_tab_$index").semantics{contentDescription=AppText.text(label)},shape=RoundedCornerShape(24.dp),color=Color.Transparent,contentColor=if(selected)c.onSecondaryContainer else c.onSurfaceVariant){
  if(wide)Row(Modifier.padding(12.dp),horizontalArrangement=Arrangement.spacedBy(16.dp),verticalAlignment=Alignment.CenterVertically){DockIconSelection(selected,Modifier.width(56.dp)){RecordingNavMarker(index){Icon(tabIcons[index],null,Modifier.size(24.dp))}};Text(label)}
  else Column(Modifier.padding(vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(5.dp)){DockIconSelection(selected,Modifier.width(56.dp)){RecordingNavMarker(index){Icon(tabIcons[index],null,Modifier.size(24.dp))}};Text(label,style=MaterialTheme.typography.labelSmall,maxLines=1)}
 }
}
