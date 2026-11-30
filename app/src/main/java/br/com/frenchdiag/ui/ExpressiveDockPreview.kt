package br.com.frenchdiag.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import br.com.frenchdiag.data.AppText
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.AppAppearance
import br.com.frenchdiag.data.effectiveDockStyle
import br.com.frenchdiag.data.floatingDock
import br.com.frenchdiag.data.orderedDockDestinations
import io.github.itshedimisawi.vitro.glassBackdrop
import io.github.itshedimisawi.vitro.rememberGlassBackdrop
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

/** A real backdrop in the settings window, where the main window's source is unavailable. */
@Composable internal fun ExpressiveDockPreview(appearance:AppAppearance){
    var previewPage by remember(appearance.dockDestinations){mutableStateOf(appearance.orderedDockDestinations.firstOrNull() ?: 0)}
    val backdrop=remember{HazeState()}
    val vitroBackdrop = rememberGlassBackdrop()
    val capture = when {
        !appearance.dockTranslucent || LocalReducedVisuals319.current -> Modifier
        appearance.effectiveDockStyle == "COLOROS" -> Modifier.glassBackdrop(vitroBackdrop)
        else -> Modifier.glassBackdrop(vitroBackdrop)
    }
    Box(Modifier.fillMaxWidth().height(152.dp).testTag("dock_preview").semantics{stateDescription=AppText.text(expressiveTabs[previewPage])}){
        Row(Modifier.fillMaxSize().then(capture),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            listOf(Triple("RPM","2850",Color(0xFF214F78)),Triple("Água","92 °C",Color(0xFF28664D)),Triple("Turbo","0,7 bar",Color(0xFF6C4931))).forEach{(title,value,color)->
                Column(Modifier.weight(1f).fillMaxHeight().background(color).padding(8.dp),verticalArrangement=Arrangement.SpaceBetween){
                    Text(title,color=Color.White,style=MaterialTheme.typography.labelSmall)
                    Text(value,color=Color.White,style=MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(72.dp))
                }
            }
        }
        CompositionLocalProvider(LocalDockBackdrop provides backdrop, LocalVitroDockBackdrop provides vitroBackdrop,LocalDockRecordToggle321 provides null,LocalRecordingActive provides false,LocalDockDtcCount321 provides 0){Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(4.dp)){if(appearance.floatingDock)ExpressiveDock(previewPage,{previewPage=it},appearance=appearance)else TraditionalDock(previewPage,{previewPage=it},{},appearance)}}
    }
}
