@file:OptIn(ExperimentalMaterial3Api::class,ExperimentalLayoutApi::class)
package br.com.frenchdiag.ui

import android.content.ClipData
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import br.com.frenchdiag.data.*
import kotlinx.coroutines.launch

@Composable fun UnitsDialog(state:DashboardState,onDismiss:()->Unit,onSave:(Boolean,Boolean,String)->Unit) {
    var celsius by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(state.celsius)}
    var km by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(state.km)}
    var pressure by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(state.pressureUnit)}
    StableModal(onDismiss=onDismiss,title="Unidades de medida") {
        Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
                Text("Temperatura",fontWeight=FontWeight.Bold)
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){ExpressiveFilterChip(celsius,{celsius=true},label={Text("°C")});ExpressiveFilterChip(!celsius,{celsius=false},label={Text("°F")})}
                Text("Distância e velocidade",fontWeight=FontWeight.Bold)
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){ExpressiveFilterChip(km,{km=true},label={Text("km · km/h")});ExpressiveFilterChip(!km,{km=false},label={Text("mi · mph")})}
                Text("Pressão",fontWeight=FontWeight.Bold)
                FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){MeasurementUnits.pressureOptions.forEach{p->ExpressiveFilterChip(pressure==p,{pressure=p},label={Text(if(p=="ECU")"Original"else p)})}}
                Text("As unidades mudam a visualização e os gráficos. Limites dos alarmes, registros CSV e histórico usam as unidades originais indicadas no editor e em cada registro. Grandezas sem conversão disponível mantêm a unidade da ECU.",style=MaterialTheme.typography.bodySmall)
            }
            Button(onClick={onSave(celsius,km,pressure)},modifier=Modifier.fillMaxWidth()){Text("Salvar unidades")}
        }
    }
}

@Composable fun HelpSupportDialog(model:DashboardModel,state:DashboardState,onDismiss:()->Unit) {
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    var log by remember{mutableStateOf<String?>(null)};var busy by remember{mutableStateOf(false)};var problem by remember{mutableStateOf<String?>(null)}
    var technical by remember{mutableStateOf(false)}
    if(technical)TechnicalHelpDialog(state.activeProfile?.name ?: state.selectedProfile){technical=false}
    var topic by remember{mutableStateOf<String?>(null)}
    val faq=listOf(
        "Conectar o adaptador" to "Abra Configurações → Conexão com o carro e siga os três passos. Ligue a ignição. Pareie o ELM327 Bluetooth nas configurações do Android e permita dispositivos próximos. Para Wi-Fi, conecte à rede do adaptador e confira endereço e porta nas configurações do FrenchDiag. Bluetooth BLE não é suportado.",
        "ECU suportada, mas sem leituras" to "Escolha a central exata e o protocolo correspondente. O nome do veículo não garante o perfil. Confira a ignição, o adaptador e a tela de qualidade da conexão. Se houver resposta, mas nenhum valor válido, prepare o diagnóstico abaixo com o erro e a comunicação registrada.",
        "Leituras e qualidade da conexão" to "Em Configurações → Conexão com o carro → Detalhes técnicos, veja idade, intervalo das leituras, latência, respostas sem dados e timeouts. Uma troca com o ELM não significa que o parâmetro foi decodificado corretamente.",
        "Gráficos sobrepostos" to "Na aba Motor, escolha até quatro leituras. Cada curva usa uma escala própria, com os valores na legenda. Congelar preserva a imagem atual; Retomar acompanha a sessão. Lacunas não são preenchidas com valores inventados.",
        "Alarmes, unidades e shiftlight" to "Os limites são definidos nas unidades originais mostradas no editor. A margem evita novos disparos na oscilação do limite. O histórico está em Registros. No shiftlight inteiro, configure faixas crescentes, cores e limite máximo. Sem RPM atual a tela fica neutra.",
        "Som, vibração e histórico" to "Confira o volume de mídia do aparelho. A vibração depende do hardware. Alarmes monitoram leituras recentes com o app em primeiro plano. Registros simulados são identificados e podem ser filtrados no histórico."
    )
    ScreenDialog(onDismissRequest={if(log!=null)log=null else onDismiss()},properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        AppSurface(Modifier.fillMaxSize().stableDrawingPadding()) {
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                SettingsBackHeader(if(log==null)"Ajuda e suporte"else"Log do aplicativo",{if(log!=null)log=null else onDismiss()})
                if(log!=null)RawText(log!!,modifier=Modifier.weight(1f).verticalScroll(rememberScrollState()),fontFamily=FontFamily.Monospace,style=MaterialTheme.typography.bodySmall)
                else Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Text("Perfil: ${state.activeProfile?.name ?: state.selectedProfile} · ${state.protocol}",style=MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick={technical=true},modifier=Modifier.fillMaxWidth()){Text("Ajuda técnica dos parâmetros e funções")}
                    faq.forEach{(title,body)->AppOutlinedCard(onClick={topic=if(topic==title)null else title},modifier=Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text(title,fontWeight=FontWeight.Bold);if(topic==title)Text(body,style=MaterialTheme.typography.bodyMedium)}
                    }}
                    HorizontalDivider()
                    Text("Enviar diagnóstico",style=MaterialTheme.typography.titleLarge)
                    Text("O anexo inclui versão do app, aparelho, perfil/protocolo, erro, leituras e últimas trocas com a ECU. Pode conter identificação do veículo retornada pela central. Você pode visualizar o log e revisar a mensagem no seu app de e-mail.",style=MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick={scope.launch{busy=true;try{log=model.supportPreview()}catch(e:Exception){problem=e.message}finally{busy=false}}},enabled=!busy,modifier=Modifier.fillMaxWidth()){Text("Visualizar log")}
                    Button(onClick={scope.launch{
                        busy=true;problem=null
                        try {
                            val file=model.exportSupport();val uri=FileProvider.getUriForFile(context,"${context.packageName}.files",file)
                            val intent=Intent(Intent.ACTION_SEND).apply {
                                type="message/rfc822";putExtra(Intent.EXTRA_EMAIL,arrayOf("giovannibstocco@gmail.com"))
                                putExtra(Intent.EXTRA_SUBJECT,br.com.frenchdiag.data.AppText.text("FrenchDiag · diagnóstico ${state.activeProfile?.name ?: state.selectedProfile}"))
                                putExtra(Intent.EXTRA_TEXT,br.com.frenchdiag.data.AppText.text("Descreva o problema e informe veículo, ano, motor, adaptador e o que estava fazendo.\n\nPerfil: ${state.activeProfile?.name ?: state.selectedProfile}\nProtocolo: ${state.protocol}\nStatus: ${state.status}\n\nDiagnóstico anexado."))
                                putExtra(Intent.EXTRA_STREAM,uri);clipData=ClipData.newRawUri(br.com.frenchdiag.data.AppText.text("Diagnóstico FrenchDiag"),uri);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent,br.com.frenchdiag.data.AppText.text("Enviar diagnóstico por e-mail")))
                        }catch(e:Exception){problem="Não foi possível abrir o e-mail. Confira se há um app de correio instalado. ${e.message.orEmpty()}"}finally{busy=false}
                    }},enabled=!busy,modifier=Modifier.fillMaxWidth()){Text(if(busy)"Preparando diagnóstico…"else"Enviar log por e-mail")}
                    problem?.let{Text(it,color=MaterialTheme.colorScheme.error)}
                }
            }
        }
    }
}
