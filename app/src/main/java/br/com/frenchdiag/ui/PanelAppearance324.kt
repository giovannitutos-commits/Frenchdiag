package br.com.frenchdiag.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*

internal val LocalPanelGlass324=staticCompositionLocalOf{ExperienceConfig()}
@Composable internal fun PanelBackground324(c:ExperienceConfig,modifier:Modifier){
 MeterBoardBackground(c.copy(meterBackground=c.panelBackground,meterBackgroundFit=c.panelBackgroundFit,meterBackgroundDim=c.panelBackgroundDim),modifier.testTag("panel_image_background"))
}
@Composable internal fun Modifier.panelGlass324():Modifier{
 val c=LocalPanelGlass324.current;if(LocalReducedVisuals319.current)return this.background((if(c.panelBackground.isNotBlank())Color.Black else MaterialTheme.colorScheme.surfaceContainer).copy(alpha=if(c.panelBackground.isNotBlank())c.panelOpacity else 1f));if(!c.panelGlass)return this
 val body=if(c.panelBackground.isNotBlank())Color.Black else MaterialTheme.colorScheme.surfaceContainer
 if(c.panelOpacity>=.99f || c.panelBackground.isBlank())return this.background(body.copy(alpha=c.panelOpacity))
 return this.cachedPanelGlass325(body.copy(alpha=c.panelOpacity))
}
@Composable internal fun PanelAppearanceDialog324(c:ExperienceConfig,onDismiss:()->Unit,onSave:(ExperienceConfig)->Unit){
 var glass by rememberSaveable{mutableStateOf(c.panelGlass)};var opacity by rememberSaveable{mutableFloatStateOf(c.panelOpacity)}
 val mapped=c.copy(meterBackground=c.panelBackground,meterBackgroundFit=c.panelBackgroundFit,meterBackgroundDim=c.panelBackgroundDim)
 BackgroundEditor324(mapped,"Fundo do Painel",{
  Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text("Efeito Vitro nos blocos",Modifier.weight(1f));Switch(glass,{glass=it},Modifier.testTag("panel_glass_switch"))}
  Text("Transparência dos blocos · ${kotlin.math.round((1f-opacity)*100).toInt()}%")
  ExpressiveSlider(1f-opacity,{opacity=(1f-it).coerceIn(.05f,1f)},valueRange=0f..0.95f,modifier=Modifier.testTag("panel_glass_opacity"))
  Text("Menor opacidade deixa a imagem mais visível. Valores, ícones e bordas de alarme continuam legíveis e opacos.",style=MaterialTheme.typography.bodySmall)
 },onDismiss){next->onSave(c.copy(panelBackground=next.meterBackground,panelBackgroundFit=next.meterBackgroundFit,panelBackgroundDim=next.meterBackgroundDim,panelGlass=glass,panelOpacity=opacity))}
}
