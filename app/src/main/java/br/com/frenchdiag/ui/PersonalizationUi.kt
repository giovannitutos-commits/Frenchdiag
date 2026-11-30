@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package br.com.frenchdiag.ui

import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*

internal val accentLabels=listOf("Original","Lilás","Verde","Azul","Rosa","Laranja","Cinza","Personalizada")
@Composable internal fun PersonalizationSheet(state:DashboardState,onDismiss:()->Unit,onSave:(String,Boolean,AppAppearance)->Unit) {
    val context=androidx.compose.ui.platform.LocalContext.current
    var contextualHaptics by rememberSaveable{mutableStateOf(context.getSharedPreferences("contextual_haptics",0).getBoolean("enabled",true))}
    var theme by rememberSaveable{mutableStateOf(state.theme)}
    var dynamic by rememberSaveable{mutableStateOf(state.dynamic)}
    var appearance by rememberSaveable{mutableStateOf(state.appearance)}
    var custom by rememberSaveable{mutableStateOf(appearance.customHex)}
    val valid=appearance.accent!="CUSTOM" || AppearanceCodec.normalizeHex(custom)!=null
    FrenchDiagTheme(theme,dynamic,appearance=appearance.copy(customHex=AppearanceCodec.normalizeHex(custom) ?: appearance.customHex),updateSystemBars=false) {
        StableModal(onDismiss=onDismiss,title="Aparência e dock") {
            Column(Modifier.fillMaxWidth().fillMaxHeight().imePadding().expressiveVerticalScroll().padding(20.dp).testTag("personalization_sheet"),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                Text("Aparência",style=MaterialTheme.typography.titleMedium)
                Text("A prévia acompanha os ajustes. Toque em Aplicar personalização para salvar, ou Cancelar para descartar.",style=MaterialTheme.typography.bodySmall)
                ExpressiveChoices(listOf("Escuro","Claro","Sistema"),listOf("Escuro","Claro","Sistema").indexOf(theme),{theme=listOf("Escuro","Claro","Sistema")[it]},Modifier.fillMaxWidth())
                PreferenceSwitch("Preto AMOLED",appearance.amoled,{appearance=appearance.copy(amoled=it)},enabled=theme!="Claro")
                Text("Usa preto puro no fundo quando o tema escuro estiver ativo.",style=MaterialTheme.typography.bodySmall)
                PreferenceSwitch("Cores do Android",dynamic,{dynamic=it},enabled=Build.VERSION.SDK_INT>=31)
                Text("Cor de destaque",style=MaterialTheme.typography.titleMedium)
                Text(if(dynamic && Build.VERSION.SDK_INT>=31)"Selecione uma cor abaixo para substituir as cores do Android."else"Escolha a cor dos botões, seleções e navegação.",style=MaterialTheme.typography.bodySmall)
                AppearanceCodec.accents.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        row.forEach { key ->
                            val index=AppearanceCodec.accents.indexOf(key)
                            val seed=when(key){"ORIGINAL"->PeugeotSport323;"CUSTOM"->Color(android.graphics.Color.parseColor(AppearanceCodec.normalizeHex(custom) ?: appearance.customHex));else->accentSeeds.getValue(key)}
                            val selected=!dynamic && appearance.accent==key
                            ExpressiveFilterChip(selected=selected,onClick={dynamic=false;appearance=appearance.copy(accent=key)},label={Text(accentLabels[index])},leadingIcon={Box(Modifier.size(24.dp).background(seed,CircleShape).border(1.dp,MaterialTheme.colorScheme.outline,CircleShape).testTag("accent_swatch_"+key))},trailingIcon={if(selected)Icon(AppMaterialIcons.Check,null,Modifier.size(18.dp))},modifier=Modifier.weight(1f).heightIn(min=52.dp).semantics{contentDescription=AppText.text("Cor de destaque: "+accentLabels[index])})
                        }
                    }
                }
                if(appearance.accent=="CUSTOM") {
                    RgbColorPicker(AppearanceCodec.normalizeHex(custom) ?: appearance.customHex){custom=it}
                    OutlinedTextField(custom,{custom=it.take(7)},label={Text("Cor hexadecimal (#RRGGBB)")},supportingText={if(!valid)Text("Informe seis dígitos hexadecimais, por exemplo #6750A4.")},isError=!valid,singleLine=true,modifier=Modifier.fillMaxWidth())
                }
                PersonalizationPreview(appearance)
                HorizontalDivider()
                Text("Estilo da dock",style=MaterialTheme.typography.titleMedium)
                DockStylePicker(appearance){appearance=it}
                DockShortcutEditor323(appearance){appearance=it}
                Text("Prévia da navegação",style=MaterialTheme.typography.labelLarge)
                if(appearance.floatingDock){
                    PreferenceSwitch("Dock com transparência",appearance.dockTranslucent,{appearance=appearance.copy(dockTranslucent=it)})
                    if(appearance.dockTranslucent){
                    Text("Opacidade da dock · ${(appearance.dockOpacity*100).roundToInt()}%",style=MaterialTheme.typography.labelLarge)
                    ExpressiveSlider(appearance.dockOpacity,{appearance=appearance.copy(dockOpacity=it)},startIcon=AppMaterialIcons.BlurOn,endIcon=AppMaterialIcons.Opacity,valueRange=.1f.. .9f,modifier=Modifier.testTag("dock_opacity"))
                    Text("Menor valor deixa o conteúdo atrás da dock mais visível. A prévia abaixo usa cartões de exemplo.",style=MaterialTheme.typography.bodySmall)
                    }else Text("Dock sólida, sem transparência nem desfoque.",style=MaterialTheme.typography.bodySmall)
                    ExpressiveDockPreview(appearance)
                }else ExpressiveDockPreview(appearance)
                PreferenceSwitch(if(appearance.effectiveDockStyle=="PHOTOS")"Mostrar nome do destino ativo"else "Mostrar nomes na dock",appearance.dockLabels,{appearance=appearance.copy(dockLabels=it)},enabled=appearance.floatingDock)
                if(!appearance.floatingDock)Text("A barra clássica sempre exibe os nomes.",style=MaterialTheme.typography.bodySmall)
                PreferenceSwitch("Feedback tátil de conexão e diagnóstico",contextualHaptics,{contextualHaptics=it},enabled=appearance.floatingDock)
                Text("Pulso suave após conectar por Bluetooth e clique após a ECU confirmar o apagamento de falhas. Segue a vibração de toque do Android.",style=MaterialTheme.typography.bodySmall)
                Text("Barra superior",style=MaterialTheme.typography.titleMedium)
                PreferenceSwitch("Degradê suave",appearance.headerGradient,{appearance=appearance.copy(headerGradient=it)})
                PreferenceSwitch("Ocultar dock ao rolar",appearance.dockAutoHide,{appearance=appearance.copy(dockAutoHide=it)})
                Text("Ao rolar para cima a dock reaparece. Você também pode usar o botão de retorno.",style=MaterialTheme.typography.bodySmall)
                Button(onClick={
                    context.getSharedPreferences("contextual_haptics",0).edit().putBoolean("enabled",contextualHaptics).apply()
                    onSave(theme,dynamic,appearance.copy(customHex=AppearanceCodec.normalizeHex(custom) ?: appearance.customHex))},enabled=valid,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text("Aplicar personalização")}
                TextButton(onDismiss,Modifier.fillMaxWidth()){Text("Cancelar")}
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
@Composable private fun PreferenceSwitch(label:String,checked:Boolean,onChecked:(Boolean)->Unit,enabled:Boolean=true) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(label,Modifier.weight(1f));Switch(checked,onChecked,Modifier.semantics{contentDescription=AppText.text(label)},enabled=enabled)}
}

@Composable internal fun PersonalizationHub(onDismiss:()->Unit,onBack:()->Unit,onAppearance:()->Unit,onPanel:()->Unit,onShift:()->Unit) {
    StableModal(onDismiss=onDismiss) {
        Column(Modifier.fillMaxWidth().fillMaxHeight().expressiveVerticalScroll().padding(20.dp).testTag("personalization_hub"),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Text("Personalização",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
            Text("Deixe o aplicativo do seu jeito.",color=MaterialTheme.colorScheme.onSurfaceVariant)
            PersonalizationEntry("Aparência e dock","Tema, preto AMOLED, cores e navegação.",AppMaterialIcons.Palette,onAppearance)
            PersonalizationEntry("Painel e alarmes","Parâmetros, tamanho das informações e alertas.",AppMaterialIcons.DashboardCustomize,onPanel)
            PersonalizationEntry("Shiftlight","Cores, rotações e aviso de troca de marcha.",AppMaterialIcons.Traffic,onShift)
            ExpressiveBackButton(onBack)
            Spacer(Modifier.height(16.dp))
        }
    }
}
@Composable private fun PersonalizationEntry(title:String,description:String,icon:ImageVector,onClick:()->Unit) {
    AppSurface(onClick=onClick,shape=RoundedCornerShape(24.dp),color=MaterialTheme.colorScheme.surfaceContainerHigh,modifier=Modifier.fillMaxWidth()) {
        Row(Modifier.padding(18.dp),horizontalArrangement=Arrangement.spacedBy(14.dp),verticalAlignment=Alignment.CenterVertically) {
            if(LocalAppVisualStyle.current=="HYPEROS")HyperOsIconBadge(icon)else Icon(icon,null,tint=MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){Text(title,fontWeight=FontWeight.SemiBold);Text(description,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
            Icon(AppMaterialIcons.ChevronRight,null)
        }
    }
}
@Composable private fun PersonalizationPreview(appearance:AppAppearance) {
    val c=MaterialTheme.colorScheme
    AppSurface(color=c.background,shape=RoundedCornerShape(24.dp),border=androidx.compose.foundation.BorderStroke(1.dp,c.outlineVariant),modifier=Modifier.fillMaxWidth().testTag("personalization_preview")) {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("Prévia ao vivo do tema",style=MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth().background(if(appearance.headerGradient)hyperOsHeaderBrush()else appScreenBrush()).padding(8.dp).testTag("appearance_header_preview"),verticalAlignment=Alignment.CenterVertically){
                Text("FrenchDiag",Modifier.weight(1f),color=c.onBackground,fontWeight=FontWeight.Bold)
                Text("MED17.4.2",color=c.primary,style=MaterialTheme.typography.labelSmall)
            }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                AppSurface(color=c.surfaceContainer,shape=RoundedCornerShape(16.dp),modifier=Modifier.weight(1f)){Column(Modifier.padding(12.dp)){Text("Rotação",style=MaterialTheme.typography.bodySmall);Text("2500",style=MaterialTheme.typography.titleLarge);Text("rpm",color=c.primary)}}
                AppSurface(color=c.surfaceContainer,shape=RoundedCornerShape(16.dp),modifier=Modifier.weight(1f)){Column(Modifier.padding(12.dp)){Text("Arrefecimento",style=MaterialTheme.typography.bodySmall);Text("90",style=MaterialTheme.typography.titleLarge);Text("°C",color=c.primary)}}
            }
            Text("Exemplo visual; não são leituras do veículo.",style=MaterialTheme.typography.bodySmall,color=c.onSurfaceVariant)
        }
    }
}

@Composable internal fun RgbColorPicker(hex:String,onChange:(String)->Unit) {
    val color=android.graphics.Color.parseColor(hex)
    val channels=listOf(android.graphics.Color.red(color),android.graphics.Color.green(color),android.graphics.Color.blue(color))
    val labels=listOf("Vermelho (R)","Verde (G)","Azul (B)")
    val tints=listOf(Color(0xFFE45B5B),Color(0xFF61A85B),Color(0xFF5598E8))
    Column(Modifier.fillMaxWidth().testTag("rgb_picker"),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text("Seletor RGB",style=MaterialTheme.typography.titleSmall)
        AppSurface(decorate=false,color=Color(color),contentColor=contrastInk(Color(color)),shape=RoundedCornerShape(16.dp),border=androidx.compose.foundation.BorderStroke(1.dp,MaterialTheme.colorScheme.outline),modifier=Modifier.fillMaxWidth()) {Text(hex,Modifier.padding(16.dp),fontWeight=FontWeight.Bold)}
        labels.forEachIndexed { index,label ->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(label);Text(channels[index].toString())}
            ExpressiveSlider(value=channels[index].toFloat(),onValueChange={value->
                val next=channels.toMutableList();next[index]=value.roundToInt().coerceIn(0,255)
                onChange("#%02X%02X%02X".format(java.util.Locale.ROOT,next[0],next[1],next[2]))
            },valueRange=0f..255f,steps=254,colors=SliderDefaults.colors(thumbColor=tints[index],activeTrackColor=tints[index]),modifier=Modifier.fillMaxWidth().testTag("rgb_"+index).semantics{contentDescription=AppText.text(label)})
        }
    }
}
