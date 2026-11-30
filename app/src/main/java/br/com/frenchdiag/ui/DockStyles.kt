@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package br.com.frenchdiag.ui

import androidx.compose.foundation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*

internal val dockStyleLabels=listOf("Clássico","Expressive","ColorOS")
@Composable internal fun DockStylePicker(appearance:AppAppearance,onChange:(AppAppearance)->Unit){
    val descriptions=listOf("Visual tradicional, barras planas e cantos discretos","Padrão do app · transparência Vitro e atalhos personalizáveis","Vidro fosco com Painel e Configurações separados")
    Column(Modifier.selectableGroup(),verticalArrangement=Arrangement.spacedBy(8.dp)){
        AppearanceCodec.dockStyles.forEachIndexed{i,key->
            val selected=appearance.effectiveDockStyle==key
            AppSurface(shape=RoundedCornerShape(16.dp),color=if(selected)MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,border=if(selected)BorderStroke(1.dp,MaterialTheme.colorScheme.primary)else null){
                Row(Modifier.fillMaxWidth().selectable(selected,onClick={onChange(appearance.copy(dockStyle=key,dockCompact=key!="CLASSIC",circularHeader=false))},role=Role.RadioButton).heightIn(min=if(selected)88.dp else 76.dp).padding(10.dp).testTag("dock_style_$key"),verticalAlignment=Alignment.CenterVertically){
                    RadioButton(selected,null)
                    Column(Modifier.weight(1f)){Text(dockStyleLabels[i],fontWeight=if(selected)androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Normal);Text(descriptions[i],style=MaterialTheme.typography.bodySmall)}
                }
            }
        }
    }
}

/** HyperOS uses Haze; foreground controls remain outside the backdrop. */
@Composable internal fun StyledDock(page:Int,onPage:(Int)->Unit,modifier:Modifier,appearance:AppAppearance,onSettings:()->Unit){
    val dark=MaterialTheme.colorScheme.background.luminance()<.5f
    val ink=if(dark)Color.White else Color(0xFF202020)
        val edge=if(dark)Color.White else Color.Black
    val shape=RoundedCornerShape(50)
    val rim=Brush.linearGradient(listOf(edge.copy(alpha=.20f),edge.copy(alpha=.10f),edge.copy(alpha=.14f)))
    Row(modifier.widthIn(max=if(appearance.dockLabels)520.dp else 440.dp).fillMaxWidth().testTag("expressive_dock"),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
        Row(Modifier.weight(1f).height(if(appearance.dockLabels)60.dp else 52.dp).shadow(2.dp,shape).clip(shape).hyperOsBackdrop().border(1.dp,rim,shape).padding(4.dp).selectableGroup().testTag("dock_surface_${appearance.effectiveDockStyle}"),verticalAlignment=Alignment.CenterVertically){
            expressiveTabs.take(5).forEachIndexed{i,label->
                val selected=page==i
                val selectedScale by animateFloatAsState(if(selected)1f else .92f,spring(dampingRatio=.7f,stiffness=400f),label="dock selection")
                val selectedColor=if(dark)Color(0xFF393939)else Color.White
                Column(Modifier.weight(1f).fillMaxHeight().clip(shape).dockTabInput321(i,selected,{onPage(i)}).semantics{contentDescription=AppText.text(label)}.padding(horizontal=2.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
                    DockIconSelection(selected){RecordingNavMarker(i){Icon(tabIcons[i],null,Modifier.size(20.dp).scale(selectedScale))}}
                    if(appearance.dockLabels){Spacer(Modifier.height(2.dp));CompositionLocalProvider(LocalContentColor provides ink){DockLabel(label,selected)}}
                }
            }
        }

        DockSettingsButton323(appearance.copy(dockLabels=false),52.dp,52.dp,onSettings)

    }
}

@Composable internal fun ClassicDock(page:Int,onPage:(Int)->Unit,onSettings:()->Unit,appearance:AppAppearance=AppAppearance(dockStyle="CLASSIC")){
 val c=MaterialTheme.colorScheme
 val destinations=appearance.orderedDockDestinations
 BoxWithConstraints(Modifier.fillMaxWidth().testTag("expressive_dock")){
  val cellWidth=dockCellWidth326(maxWidth.value,76f,5).dp
  val totalWidth=cellWidth*destinations.size+76.dp
  AppSurface(color=c.surfaceContainer,modifier=Modifier.align(Alignment.Center).horizontalScroll(rememberScrollState()).width(totalWidth).testTag("classic_dock_surface")){
   Row(Modifier.width(totalWidth).height(72.dp).padding(horizontal=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
    Row(Modifier.width(cellWidth*destinations.size).fillMaxHeight().selectableGroup()){
     destinations.forEach{i->
      val selected=page==i;val ink=if(selected)c.primary else c.onSurfaceVariant
      Column(Modifier.width(cellWidth).fillMaxHeight().dockTabInput321(i,selected,{onPage(i)}).testTag("traditional_tab_$i").padding(horizontal=2.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
       DockIconSelection(selected){RecordingNavMarker(i){Icon(tabIcons[i],null,Modifier.size(22.dp))}}
       Spacer(Modifier.height(3.dp));CompositionLocalProvider(LocalContentColor provides ink){DockLabel(expressiveTabs[i],selected)}
      }
     }
    }
    DockSettingsButton323(appearance.copy(dockLabels=false,dockTranslucent=false,dockStyle="CLASSIC"),52.dp,52.dp,onSettings)
   }
  }
 }
}

@Composable internal fun AppHeaderButton(onClick:()->Unit,circular:Boolean,modifier:Modifier=Modifier,content:@Composable ()->Unit){
    val source=remember{androidx.compose.foundation.interaction.MutableInteractionSource()}
    val expressive=LocalAppVisualStyle.current=="EXPRESSIVE"
    val shape=if(expressive)expressiveControlShape(source)else if(circular)CircleShape else appButtonShape()
    if(circular)OutlinedIconButton(onClick=onClick,modifier=modifier.size(48.dp),shape=shape,interactionSource=source,border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant),colors=IconButtonDefaults.outlinedIconButtonColors(containerColor=MaterialTheme.colorScheme.surfaceContainerHigh,contentColor=MaterialTheme.colorScheme.onSurface),content=content)
    else FilledTonalIconButton(onClick=onClick,modifier=modifier,shape=shape,interactionSource=source,content=content)
}

@Composable internal fun revealControlColors320()=IconButtonDefaults.filledTonalIconButtonColors()
@Composable internal fun DockRevealButton(onClick: () -> Unit) {
    AppIconHint("Mostrar navegação") {
        FilledTonalIconButton(onClick=onClick,modifier=Modifier.size(48.dp).testTag("reveal_dock"),shape=CircleShape,colors=revealControlColors320()){
            Icon(AppMaterialIcons.ExpandLess,"Mostrar navegação")
        }
    }
}

@Composable internal fun DockIconSelection(selected:Boolean,modifier:Modifier=Modifier,circular:Boolean=false,content:@Composable ()->Unit) {
 val c=MaterialTheme.colorScheme
 val color by androidx.compose.animation.animateColorAsState(if(selected)c.primaryContainer else Color.Transparent,label="icon selection")
 Box(modifier.then(if(circular)Modifier.size(32.dp)else Modifier.widthIn(max=64.dp).fillMaxWidth().height(32.dp)).background(color,if(circular)CircleShape else RoundedCornerShape(50)).testTag(if(selected)"dock_icon_selected" else "dock_icon_unselected"),contentAlignment=Alignment.Center){
  CompositionLocalProvider(LocalContentColor provides if(selected)c.onPrimaryContainer else c.onSurfaceVariant,content=content)
 }
}
