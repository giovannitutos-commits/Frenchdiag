package br.com.frenchdiag.ui
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
internal val LocalRecordingActive=staticCompositionLocalOf{false}
/** Only the badge animates; this owns no telemetry subscription or navigation timer. */
@Composable internal fun RecordingNavMarker(index:Int,content:@Composable ()->Unit){
 val active=LocalRecordingActive.current && index==4
 val dtcs=if(index==2)LocalDockDtcCount321.current else 0
 Box(Modifier.then(if(active)Modifier.semantics{stateDescription="Gravação ativada"}else Modifier),contentAlignment=Alignment.Center){
  content()
  if(active){
   val transition=rememberInfiniteTransition(label="Log recording")
   val pulse by transition.animateFloat(.45f,1f,infiniteRepeatable(tween(700,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="recording pulse")
   Box(Modifier.align(Alignment.TopEnd).offset(x=3.dp,y=(-3).dp).size(10.dp).graphicsLayer{alpha=pulse;scaleX=.9f+.2f*pulse;scaleY=scaleX}.background(Color(0xFFFF3B30),CircleShape).border(1.dp,MaterialTheme.colorScheme.surface,CircleShape).testTag("dock_recording_indicator").semantics{contentDescription="Gravação de log ativada"})
  }
  if(dtcs>0)Box(Modifier.align(Alignment.TopEnd).offset(x=10.dp,y=(-5).dp).background(Color(0xFFFFB547),CircleShape).size(18.dp).testTag("dock_dtc_indicator").semantics{contentDescription="$dtcs códigos de falha conhecidos"},contentAlignment=Alignment.Center){Text(if(dtcs>9)"9+"else"$dtcs",color=Color(0xFF3B2600),fontSize=10.sp,lineHeight=12.sp)}
 }
}
