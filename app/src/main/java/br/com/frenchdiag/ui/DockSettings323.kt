@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package br.com.frenchdiag.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.AppAppearance
import br.com.frenchdiag.data.AppText
import br.com.frenchdiag.data.effectiveDockStyle
import androidx.compose.material.icons.rounded.Sort

/** Separate from the destination pill; same optics, readable abbreviated label and full accessible name. */
@Composable internal fun DockSettingsButton323(appearance:AppAppearance,width:Dp,height:Dp,onClick:()->Unit){
 val source=remember{MutableInteractionSource()};val pressed by source.collectIsPressedAsState();val tap=rememberTap320()
 val scale by animateFloatAsState(if(pressed).92f else 1f,if(LocalReducedVisuals319.current)androidx.compose.animation.core.snap()else FrenchExpressiveMotion.fastSpatialSpec(),label="settings press")
 val colorOs = appearance.effectiveDockStyle == "COLOROS"
 val shape = if(appearance.effectiveDockStyle=="PHOTOS") RoundedCornerShape(50) else if (colorOs) RoundedCornerShape(24.dp) else RoundedCornerShape(22.dp)
 val c=MaterialTheme.colorScheme
 AppSurface(onClick={tap();onClick()},interactionSource=source,shape=shape,color=Color.Transparent,contentColor=c.onSurface,modifier=Modifier.width(width).height(height).shadow(3.dp,shape).clip(shape).dockBackdrop(appearance,shape).testTag("dock_settings").semantics{contentDescription=AppText.text("Configurações")}){
  Column(Modifier.fillMaxSize().padding(horizontal=4.dp,vertical=6.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
   Box(Modifier.height(32.dp),contentAlignment=Alignment.Center){AppIconHint("Configurações",enabled=!appearance.dockLabels){Icon(AppMaterialIcons.Settings,null,Modifier.size(26.dp).graphicsLayer{scaleX=scale;scaleY=scale},tint=c.onSurface)}}
   if(appearance.dockLabels){Spacer(Modifier.height(if(colorOs)3.dp else 4.dp));DockLabel("Config.",false)}
  }
 }
}
