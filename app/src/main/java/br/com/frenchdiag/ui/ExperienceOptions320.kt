@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class,androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package br.com.frenchdiag.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import br.com.frenchdiag.data.*
import kotlinx.coroutines.launch

@Composable internal fun ExperienceSwitch320(label:String,description:String,value:Boolean,onChange:(Boolean)->Unit){
 Row(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(label,style=MaterialTheme.typography.titleSmall);Text(description,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)};Switch(value,onChange)}
}
@Composable private fun NumberOption320(label:String,value:Double,range:ClosedFloatingPointRange<Double>,onValid:(Double)->Unit){
 var text by remember(value){mutableStateOf(if(value%1==0.0)value.toInt().toString()else value.toString())}
 val parsed=text.replace(',','.').toDoubleOrNull();OutlinedTextField(text,{text=it;it.replace(',','.').toDoubleOrNull()?.takeIf{v->v.isFinite() && v in range}?.let(onValid)},label={Text(label)},singleLine=true,isError=parsed==null || !parsed.isFinite() || parsed !in range,modifier=Modifier.fillMaxWidth())
}
@Composable internal fun NightOptions320(c:ExperienceConfig,onChange:(ExperienceConfig)->Unit){
 Text("Noturno / AMOLED puro",style=MaterialTheme.typography.titleMedium)
 FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("OFF" to "Desligado","ON" to "Sempre","TIME" to "Horário","LIGHT" to "Luminosidade").forEach{(id,label)->FilterChip(c.night==id,{onChange(c.copy(night=id))},label={Text(label)},modifier=Modifier.testTag("night_$id"))}}
 Text("Fundo preto #000000, contornos discretos e cores menos intensas. O brilho do sistema continua sob seu controle.",style=MaterialTheme.typography.bodySmall)
 if(c.night in listOf("TIME","LIGHT")){NumberOption320("Início · hora 0–23",c.nightStart.toDouble(),0.0..23.0){onChange(c.copy(nightStart=it.toInt()))};NumberOption320("Fim · hora 0–23",c.nightEnd.toDouble(),0.0..23.0){onChange(c.copy(nightEnd=it.toInt()))}}
 if(c.night=="LIGHT"){NumberOption320("Ativar abaixo de · lux",c.lux.toDouble(),1.0..500.0){onChange(c.copy(lux=it.toFloat()))};Text("Estabilização de 3 s, com margem para não alternar continuamente. Sem sensor, usa o horário configurado.",style=MaterialTheme.typography.bodySmall)}
}
@Composable internal fun ExperienceOptions320(model:DashboardModel,state:DashboardState,initial:String,onDismiss:()->Unit){
 if(initial=="background"){MeterBackgroundDialog(landscapeWindow(),onDismiss);return}
 var topic by remember(initial){mutableStateOf(initial)};val c=state.experience;val context=LocalContext.current;val scope=rememberCoroutineScope()
 val topics=listOf("night" to "Noturno","grid" to "Editor","alarms" to "Alertas","logs" to "Gatilhos","feedback" to "Vibração","pip" to "Picture-in-Picture","tires" to "Pneus")
 ScreenDialog(onDismiss,DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)){ImmersiveWindow();AppSurface(Modifier.fillMaxSize().stableDrawingPadding()){
  Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   SettingsBackHeader(topics.firstOrNull{it.first==topic}?.second ?: "Preferências",onDismiss)

   Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
    when(topic){
     "night"->NightOptions320(c,model::configureExperience)
     "grid"->{Text("Alinhamento do painel",style=MaterialTheme.typography.titleMedium);ExperienceSwitch320("Grid magnético","Alinha bordas e centros ao mover mostradores.",c.grid){model.configureExperience(c.copy(grid=it))};ExperienceSwitch320("Guias visuais","Exibe a malha e o centro do instrumento selecionado.",c.guides){model.configureExperience(c.copy(guides=it))};NumberOption320("Espaçamento da malha · %",c.gridPercent.toDouble(),1.0..20.0){model.configureExperience(c.copy(gridPercent=it.toInt()))};Text("Nos medidores, toque em Editar e em Simular valores para conferir ponteiros e alarmes. A simulação não envia comandos nem entra no CSV.",style=MaterialTheme.typography.bodyMedium)}
     "alarms"->{Text("Prioridade dos alertas",style=MaterialTheme.typography.titleMedium);ExperienceSwitch320("Contorno nas bordas da tela","Âmbar ao atingir o limite; vermelho pulsante ao avançar além da margem de histerese/5%. Soma-se aos avisos individuais.",c.edgeAlerts){model.configureExperience(c.copy(edgeAlerts=it))};ExperienceSwitch320("Falar alarmes","Anuncia parâmetro, valor e unidade. A voz é independente do bip e pode funcionar em segundo plano durante a sessão.",c.voice){model.configureExperience(c.copy(voice=it))};ExperienceSwitch320("Atenuar música durante a voz","Solicita foco temporário e libera ao terminar, sem alterar o volume salvo.",c.duck){model.configureExperience(c.copy(duck=it))};OutlinedButton({scope.launch{runCatching{VoiceAlerts320.speak(context,"Atenção: temperatura da água em 105 graus",c.duck)}.onFailure{android.widget.Toast.makeText(context,"Voz indisponível: ${it.message}",android.widget.Toast.LENGTH_LONG).show()}}}){Text("Testar voz")};Text("Os limites, sons, vibração e avisos por parâmetro continuam no editor de alarmes. Voz depende do mecanismo e dos dados de fala instalados no Android.",style=MaterialTheme.typography.bodySmall)}
     "logs"->{Text("Gravação por condição",style=MaterialTheme.typography.titleMedium);ExperienceSwitch320("Armar gravação automática",if(state.autoRecording)"Gravando por gatilho"else if(state.connected)"Aguardando condição"else"Aguardando conexão real",c.trigger){model.configureExperience(c.copy(trigger=it))}
      FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("PEDAL" to "Pedal","BOOST" to "Turbo","RETARD" to "Retardo","ANY" to "Qualquer").forEach{(id,label)->FilterChip(c.triggerKind==id,{model.configureExperience(c.copy(triggerKind=id))},label={Text(label)})}}
      if(c.triggerKind in listOf("PEDAL","ANY"))NumberOption320("Pedal acima de · %",c.pedal,0.0..100.0){model.configureExperience(c.copy(pedal=it))}
      if(c.triggerKind in listOf("BOOST","ANY"))NumberOption320("Turbo acima de · bar relativos",c.boost,-1.0..10.0){model.configureExperience(c.copy(boost=it))}
      if(c.triggerKind in listOf("RETARD","ANY"))NumberOption320("Correção abaixo de · graus",c.retard,-40.0..0.0){model.configureExperience(c.copy(retard=it))}
      NumberOption320("Continuar após condição · segundos",c.tailSeconds.toDouble(),1.0..60.0){model.configureExperience(c.copy(tailSeconds=it.toInt()))};NumberOption320("Duração máxima · segundos",c.maxSeconds.toDouble(),10.0..1800.0){model.configureExperience(c.copy(maxSeconds=it.toInt()))}
      Text("Mantém até 5 s anteriores desde que armado. Somente amostras realmente recebidas entram no buffer, com horários e qualidade originais. Interromper uma gravação automática desarma o gatilho. Gravar todos os parâmetros aumenta as consultas como no modo manual.",style=MaterialTheme.typography.bodySmall)
      if(triggerDependencies(state.copy(experience=c.copy(trigger=true))).isEmpty())Text("O perfil atual não oferece os canais necessários para este gatilho.",color=MaterialTheme.colorScheme.error)
     }
     "pip"->{Text("Picture-in-Picture (PiP)",style=MaterialTheme.typography.titleMedium);Text("Selecione 2 ou 3 leituras. Use a janela sobre Waze, Maps ou outro aplicativo.")
      val selected=miniPanelKeys320(state)
      FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){panelParameters(state).filter{meterSelectable(it)}.forEach{p->FilterChip(p.label in selected,{val next=if(p.label in selected)selected-p.label else (selected+p.label).takeLast(3);if(next.size>=2)model.configureExperience(c.copy(pipKeys=next))},label={Text(parameterTitle(p,state))})}}
      Button({androidActivity320(context)?.enterMiniPanel()},enabled=selected.size>=2,modifier=Modifier.fillMaxWidth().testTag("start_mini_panel")){Text("Abrir Picture-in-Picture")}
      Text("Picture-in-Picture depende do suporte do Android/aparelho. Sem leitura atual, o valor mostra —.",style=MaterialTheme.typography.bodySmall)
     }
     "feedback"->{Text("Feedback ao toque",style=MaterialTheme.typography.titleMedium);ExperienceSwitch320("Vibração leve","Ao trocar abas, escolher opções e encerrar um teste.",c.haptics){model.configureExperience(c.copy(haptics=it))};ExperienceSwitch320("Avisar novo pico","Para sensores fixados ou em foco, com intervalo mínimo de 5 s. Desativado por padrão.",c.peakHaptics){model.configureExperience(c.copy(peakHaptics=it))}}
     "tires"->{Text("Perda rápida de pressão",style=MaterialTheme.typography.titleMedium);NumberOption320("Queda em até 30 s · psi",c.tpmsDropPsi,.5..20.0){model.configureExperience(c.copy(tpmsDropPsi=it))};Text("O desenho do carro aparece na tela de pneus. A avaliação é iniciada com as observações desta tela; sem sensor válido não é gerado um alerta.")}
    }
    Spacer(Modifier.height(24.dp))
   }
   Text("Preferências salvas automaticamente",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  }
 }}
}
@Composable internal fun NightShortcut320(){
 val context=LocalContext.current;val c=rememberExperience();var open by remember{mutableStateOf(false)}
 OutlinedButton({open=!open},Modifier.fillMaxWidth()){Text("Noturno / AMOLED automático")}
 if(open)NightOptions320(c){next->context.getSharedPreferences("settings",0).edit().putString("experience320",ExperienceCodec.encode(next)).apply()}
}
