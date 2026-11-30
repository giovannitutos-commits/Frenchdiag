@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package br.com.frenchdiag.ui

import androidx.compose.foundation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.snap
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*
import io.github.itshedimisawi.vitro.*

@Composable internal fun Modifier.photosDockBackdrop322(a:AppAppearance,shape:RoundedCornerShape):Modifier{
 val c=MaterialTheme.colorScheme
 if(!a.dockTranslucent || LocalReducedVisuals319.current)return background(c.surfaceContainerHigh)
 val dark=c.background.luminance()<.5f
 val tint=(if(dark)Color(0xFF202020)else Color(0xFFF7F7F7)).copy(alpha=expressiveDockTint(a.dockOpacity))
 val glass=remember(dark,tint){Glass.Clear.copy(appearance=if(dark)GlassAppearance.Dark else GlassAppearance.Light,tint=tint,shadowOpacity=0f)}
 val source=LocalVitroDockBackdrop.current
 return if(source!=null)glassEffect(source,glass,shape)else background(c.surfaceContainerHigh.copy(alpha=.65f+a.dockOpacity*.25f))
}

@Composable internal fun PhotosDock322(page:Int,onPage:(Int)->Unit,modifier:Modifier=Modifier,appearance:AppAppearance,onSettings:()->Unit){
 val c=MaterialTheme.colorScheme;val pill=RoundedCornerShape(50);val tap=rememberTap320()
 val destinations=AppearanceCodec.normalizeDockDestinations(appearance.dockDestinations)
 BoxWithConstraints(modifier.fillMaxWidth().testTag("expressive_dock")){
  val density=LocalDensity.current
  val textMeasurer=rememberTextMeasurer()
  val labelStyle=MaterialTheme.typography.labelMedium.copy(fontWeight=FontWeight.Bold)
  val cellWidth=if(maxWidth>=600.dp)64.dp else 48.dp
  // Size for the longest available label; removing a destination never redistributes cells.
  val widestLabel=expressiveTabs.take(5).maxOf { textMeasurer.measure(AppText.text(it),labelStyle,maxLines=1,softWrap=false).size.width }
  val activeWidth=if(appearance.dockLabels) maxOf(cellWidth,with(density){widestLabel.toDp()}+42.dp) else cellWidth
  val desiredWidth=10.dp+cellWidth*destinations.size+(if(page in destinations)activeWidth-cellWidth else 0.dp)
  val visibleWidth=minOf(desiredWidth,(maxWidth-64.dp).coerceAtLeast(48.dp))
  val scroll=rememberScrollState()
  val reduced=LocalReducedVisuals319.current
  Row(Modifier.width(visibleWidth+64.dp).align(Alignment.Center),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
   Box(Modifier.width(visibleWidth).height(64.dp).shadow(4.dp,pill).clip(pill).dockBackdrop(appearance,pill).testTag("photos_dock_surface")){
    Row(Modifier.fillMaxSize().horizontalScroll(scroll).padding(5.dp).selectableGroup(),verticalAlignment=Alignment.CenterVertically){
    destinations.forEach{i->
     key(i){
     val label=expressiveTabs[i]
     val selected=page==i
     val bg by androidx.compose.animation.animateColorAsState(if(selected)c.primaryContainer else Color.Transparent,animationSpec=if(reduced)snap()else tween(180),label="Photos destination")
     val width by animateDpAsState(if(selected)activeWidth else cellWidth,animationSpec=if(reduced)snap()else tween(180),label="Photos destination width")
     val showName=selected && appearance.dockLabels
     val requester=remember{BringIntoViewRequester()}
     LaunchedEffect(selected,activeWidth,visibleWidth){if(selected){if(!reduced)delay(190);requester.bringIntoView()}}
     Row(Modifier.width(width).fillMaxHeight().bringIntoViewRequester(requester).clip(pill).background(bg).dockTabInput321(i,selected,{tap();onPage(i)}).testTag("dock_tab_$i").semantics{contentDescription=AppText.text(label)}.padding(horizontal=3.dp),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
      CompositionLocalProvider(LocalContentColor provides if(selected)c.onPrimaryContainer else c.onSurface){
       AppIconHint(label,enabled=!showName){RecordingNavMarker(i){Icon(if(selected)tabIcons[i]else dockOutlineIcons[i],null,Modifier.size(23.dp))}}
       if(showName){Spacer(Modifier.width(5.dp));Text(AppText.text(label),modifier=Modifier.testTag("dock_active_label_$i"),style=labelStyle,maxLines=1,softWrap=false,overflow=TextOverflow.Ellipsis)}
      }
     }
     }
    }
   }
   }
   DockSettingsButton323(appearance.copy(dockLabels=false),56.dp,56.dp,onSettings)
  }
 }
}
