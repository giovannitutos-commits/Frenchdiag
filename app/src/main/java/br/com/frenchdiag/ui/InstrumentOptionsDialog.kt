package br.com.frenchdiag.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable internal fun InstrumentOptionsDialog(onDismiss:()->Unit,onMeters:()->Unit,onShift:()->Unit,fullscreen:Boolean=true,onFullscreen:(Boolean)->Unit={},onBackground:(()->Unit)?=null,onPip:(()->Unit)?=null) {
    StableModal(onDismiss){Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
        Text("Instrumentos e aviso de troca",style=MaterialTheme.typography.headlineSmall)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
            Text("Tela cheia · ocultar barras e dock",Modifier.weight(1f))
            Switch(fullscreen,onFullscreen,modifier=Modifier.testTag("meters_fullscreen"))
        }
        Button(onMeters,Modifier.fillMaxWidth().heightIn(min=56.dp).testTag("open_meter_editor")){Text("Manômetros · estilo, tamanho e escala")}
        if(onBackground!=null)OutlinedButton(onBackground,Modifier.fillMaxWidth().heightIn(min=56.dp).testTag("open_board_background")){Text("Imagem de fundo do painel")}
        if(onPip!=null){OutlinedButton(onPip,Modifier.fillMaxWidth().heightIn(min=56.dp).testTag("open_gauge_pip")){Text("Picture-in-Picture")};Text("Mostra as leituras escolhidas em uma janela sobre Waze ou Maps.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
        OutlinedButton(onShift,Modifier.fillMaxWidth().heightIn(min=56.dp).testTag("open_shift_alert")){Text("Aviso de troca · cores, som e vibração")}
    }}
}
