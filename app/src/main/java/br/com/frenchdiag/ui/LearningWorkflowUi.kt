package br.com.frenchdiag.ui
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*
import kotlinx.coroutines.delay

@Composable fun LearningWorkflowCard(s:DashboardState,onOff:()->Unit,onRead:()->Unit,onReconnect:()->Unit={}) {
    val w=s.learning ?: return
    var now by remember{mutableLongStateOf(android.os.SystemClock.elapsedRealtime())}
    LaunchedEffect(w.phase){while(true){now=android.os.SystemClock.elapsedRealtime();delay(500)}}
    AppOutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text("Acompanhamento de aprendizado",style=MaterialTheme.typography.titleMedium)
            Text("${w.profile} · ${AppText.text(w.action)}")
            Text(when(w.phase){"baseline"->"Leitura anterior salva; reset ainda não confirmado.";"reset_acknowledged"->"A ECU confirmou o comando. Desligue a ignição e confirme abaixo.";"ignition_off"->"Ignição desligada: confirmação do usuário. Aguarde ${((30000-(now-w.offElapsed)).coerceAtLeast(0)/1000)} s. Depois religue e reconecte à mesma central.";else->"Estados posteriores relidos da ECU e salvos. Confira a comparação; isso não comprova adaptação mecânica concluída."})
            if(w.phase in listOf("reset_acknowledged","ignition_off"))OutlinedButton(onClick=onOff,enabled=!s.connected){Text("Confirmar ignição desligada / reiniciar contagem")}
            if(w.phase=="ignition_off" && !s.connected)Button(onClick=onReconnect,enabled=w.canReconnect(now)){Text("Abrir conexão com o carro")}
            if(w.phase=="ignition_off")Button(onClick=onRead,enabled=s.connected && !s.operationBusy && s.activeProfile?.name==w.profile && w.canReconnect(now)){Text("Reler estados após reconexão")}
            w.before.forEach{(key,value)->RawText("${AppText.text(key)}: ${AppText.text(value)} → ${w.after[key]?.let{AppText.text(it)} ?: "—"}",style=MaterialTheme.typography.bodyMedium)}
        }
    }
}
