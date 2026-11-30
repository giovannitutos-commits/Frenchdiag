package br.com.frenchdiag.ui

import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import br.com.frenchdiag.data.*
import kotlinx.coroutines.delay

/** Local preview only: never writes fake RPM into telemetry or logs. */
@Composable internal fun ShiftSimulation(state:DashboardState,shift:ShiftSettings,onDismiss:()->Unit){
    var now by remember{mutableLongStateOf(SystemClock.elapsedRealtime())}
    var rpm by remember{mutableFloatStateOf(shift.target.toFloat())}
    var flash by remember{mutableStateOf(true)}
    LaunchedEffect(Unit){while(true){now=SystemClock.elapsedRealtime();flash=!flash;delay(250)}}
    ScreenDialog(onDismiss,DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)){
        ImmersiveWindow()
        AppSurface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background){
            Box(Modifier.fillMaxSize()){
                // No safe-drawing padding here: the contour receives the real window cutout.
                ShiftLightBar(state.copy(connected=true,rpmAt=now,values=state.values+("0C" to if(flash)rpm.toDouble()else 0.0),shift=shift),previewLandscape=landscapeWindow(),previewColor=runCatching{androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(state.fullShift.maxColor))}.getOrNull())
                Column(Modifier.align(Alignment.Center).stableDrawingPadding().padding(24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
                    Text("Simulação de shiftlight",style=MaterialTheme.typography.headlineSmall)
                    Text("${rpm.toInt()} rpm · troca em ${shift.target} rpm")
                    ExpressiveSlider(rpm,{rpm=it},valueRange=0f..12000f)
                    Text("Prévia local, sem alterar as leituras do carro. O contorno usa o recorte informado pelo Android, somente em retrato.")
                    Button(onDismiss,Modifier.fillMaxWidth()){Text("Encerrar simulação")}
                }
            }
        }
    }
}
