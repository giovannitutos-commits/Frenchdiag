@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package br.com.frenchdiag.ui

import android.animation.ValueAnimator
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import br.com.frenchdiag.R

/** Completion survives process death, updates and both the skip and finish paths. */
internal class IntroPreferences(context:android.content.Context) {
    private val prefs=context.getSharedPreferences("welcome",0)
    val complete:Boolean get()=prefs.getBoolean("introComplete",false)
    fun finish(){prefs.edit().putBoolean("introComplete",true).putInt("guideVersion",7).apply()}
}

@Composable fun StartupExperience(content:@Composable ()->Unit) {
    val context=LocalContext.current
    val preferences=remember(context){IntroPreferences(context)}
    var splashDone by rememberSaveable{mutableStateOf(false)}
    var introDone by rememberSaveable{mutableStateOf(preferences.complete)}
    when {
        !splashDone->LaunchAnimation{splashDone=true}
        !introDone->IntroScreen(firstRun=true){preferences.finish();introDone=true}
        else->content()
    }
}

internal fun launchLogoResource(dark:Boolean)=if(dark)R.drawable.frenchdiag_launch_dark else R.drawable.frenchdiag_launch_light

/** One bounded reveal per Activity launch; respects disabled system animations. */
@Composable internal fun LaunchAnimation(onFinished:()->Unit) {
    val progress=remember{Animatable(0f)}
    val latestFinish by rememberUpdatedState(onFinished)
    LaunchedEffect(Unit) {
        if(Build.VERSION.SDK_INT>=26 && !ValueAnimator.areAnimatorsEnabled()) {latestFinish();return@LaunchedEffect}
        progress.animateTo(1f,tween(1600,easing=androidx.compose.animation.core.LinearEasing))
        latestFinish()
    }
    val t=progress.value*1600
    val reveal=((t-80)/620).coerceIn(0f,1f).let{1-(1-it)*(1-it)*(1-it)}
    val exit=((t-1350)/250).coerceIn(0f,1f)
    val word=((t-380)/450).coerceIn(0f,1f)
    AppSurface(color=MaterialTheme.colorScheme.background,modifier=Modifier.fillMaxSize().testTag("launch_animation")) {
        Box(Modifier.fillMaxSize().stableDrawingPadding(),contentAlignment=Alignment.Center) {
            Column(horizontalAlignment=Alignment.CenterHorizontally,modifier=Modifier.graphicsLayer{alpha=1-exit}) {
                Image(painterResource(launchLogoResource(MaterialTheme.colorScheme.background.luminance()<.5f)),"Logo FrenchDiag",modifier=Modifier.size(192.dp).graphicsLayer{alpha=reveal;scaleX=.82f+.18f*reveal;scaleY=scaleX;translationY=(1-reveal)*16.dp.toPx()})
                Text("FrenchDiag",color=MaterialTheme.colorScheme.onBackground,fontSize=32.sp,fontWeight=FontWeight.Bold,modifier=Modifier.graphicsLayer{alpha=word;translationY=(1-word)*10.dp.toPx()})
                Spacer(Modifier.height(22.dp))
                Box(Modifier.width(112.dp).height(3.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest,RoundedCornerShape(3.dp))) {
                    Box(Modifier.fillMaxWidth(((t-450)/700).coerceIn(0f,1f)).fillMaxHeight().background(MaterialTheme.colorScheme.primary,RoundedCornerShape(3.dp)))
                }
            }
        }
    }
}

internal data class IntroStep(val title:String,val location:String,val body:String,val destination:Int=0,val tips:List<String> = emptyList())
internal val introSteps=listOf(
    IntroStep("Conecte o carro","Configurações → Conexão & Adaptador → Conexão com o carro","Conecte o adaptador à tomada OBD e ligue a ignição. Selecione Bluetooth clássico ou Wi-Fi e escolha o aparelho ou endereço configurado. Acompanhe o estado no topo: conectando, conectado ou reconectando.",5,listOf("Bluetooth: faça o pareamento no Android antes de escolher o adaptador.","Wi-Fi: conecte o celular à rede do adaptador e confira host e porta.","Modo econômico atua em segundo plano. Se não houver valores, confira conexão, ignição e perfil da ECU.")),
    IntroStep("Conheça a navegação","Dock → Painel / Cluster / Diagnóstico / Oficina / Registros","Painel reúne as leituras; Cluster mostra os instrumentos personalizáveis; Diagnóstico reúne falhas e centrais; Oficina agrupa procedimentos; Registros guarda os arquivos CSV. A engrenagem separada abre Configurações.",0,listOf("Na ColorOS, Painel e Configurações ficam separados do grupo central. A seleção circular envolve só o ícone.","Se a dock estiver oculta, use a seta de navegação. Um toque no painel alterna a tela cheia.","O selo de falhas indica códigos já conhecidos. O ponto vermelho em Registros indica gravação ativa.")),
    IntroStep("Organize os parâmetros","Painel → Lápis no cabeçalho","Use o lápis para adicionar, remover e organizar leituras. Dois toques num parâmetro abrem o ajuste individual: apresentação, tamanho, limites e gráfico do sensor. Um toque alterna as barras do sistema.",0,listOf("Cartão, barra e texto são apresentações diferentes da mesma leitura.","Ajuste colunas e tamanhos sem perder os parâmetros escolhidos. O bloqueio protege o tamanho individual.","Mínimo e máximo mostram os extremos observados na sessão; reinicie os picos quando quiser começar outra medição.","O símbolo — significa ausência de leitura atual. Confira a unidade antes de comparar valores.")),
    IntroStep("Monte seu Cluster","Cluster → Editar → +","Adicione manômetros, textos ou imagens e organize cada elemento na grade. Personalize escala, limites, cores, ponteiro, valor e unidade pelas opções disponíveis no editor.",1,listOf("Configure retrato e paisagem separadamente. Ao girar o aparelho, confira o layout da orientação atual.","Arraste os elementos no modo de edição. A grade magnética ajuda a alinhar bordas e centros.","Use Simular valores para conferir a aparência sem enviar comandos ao veículo. A simulação não entra no CSV.","Ajuste a transparência do fundo para enxergar a imagem escolhida.")),
    IntroStep("Cores, dock e tela cheia","Configurações → Painel & Aparência → Aparência e dock","Escolha tema claro ou escuro, cor de destaque e estilo da dock: Clássica, Expressive ou ColorOS. A cor escolhida aparece nos controles e nos parâmetros. Configure nomes e transparência pelas opções da dock.",5,listOf("Painel e Cluster têm símbolos diferentes: blocos para parâmetros, mostrador para instrumentos.","A cápsula da Expressive e o círculo da ColorOS destacam apenas o ícone; o texto fica abaixo.","Use a busca das Configurações para encontrar imagem de fundo, unidades ou apresentação.")),
    IntroStep("Leia e entenda os DTC","Diagnóstico → Central do diagnóstico → Ler falhas","Selecione a central pela seta junto à leitura de falhas e execute a consulta. Toque em um código para abrir detalhes. Motor e leituras mostra sensores; Pneus / TPMS depende do suporte do veículo e do perfil.",2,listOf("O atalho de DTC no cabeçalho aparece quando existem códigos conhecidos. A quantidade também pode aparecer na dock.","Uma falha armazenada não confirma, sozinha, qual peça precisa ser substituída. Compare o código com os sintomas e os dados.","Apagar falhas altera a memória de diagnóstico. Registre os códigos e resolva a causa antes de apagar.")),
    IntroStep("Alarmes e Shiftlight","Configurações → Alarmes & Shift Light","Configure limites por parâmetro, cores, som e vibração. O Shiftlight usa as faixas de RPM configuradas para avisar a hora da troca. Ajuste posição e apresentação conforme a orientação da tela.",5,listOf("Escolha se o alarme deve exibir mensagem ou somente contorno, quando a opção estiver disponível.","As faixas de RPM e a simulação ajudam a conferir o aviso antes de usar no carro.","O contorno para novas falhas e os avisos de sensores têm configurações próprias.")),
    IntroStep("Grave uma sessão CSV","Cabeçalho do Painel → Ícone de gravação","O círculo de gravação no cabeçalho inicia o CSV. Durante a gravação, o botão vermelho permite parar. Também é possível segurar Registros na dock para iniciar ou pausar. O indicador vermelho em Registros mostra atividade.",4,listOf("Em Gravação & Viagens, escolha o intervalo de 0,5 s, 1 s ou 2 s e salve as preferências.","O CSV contém horário, idade e qualidade das amostras. O intervalo escolhido não garante que a ECU envie cada sensor nessa velocidade.","Gravar todos os parâmetros inclui os parâmetros da ECU ativa fora da tela; os sensores visíveis mantêm prioridade. Consultas extras podem reduzir a frequência.","O log de comunicação registra comandos e respostas para análise técnica; ele não é a mesma coisa que o CSV de leituras.")),
    IntroStep("Use os gatilhos automáticos","Configurações → Gravação & Viagens → Gravação por gatilho","Arme o gatilho e ajuste a condição por pedal, turbo ou retardo nas opções disponíveis. O estado indica se está aguardando conexão, aguardando condição ou gravando.",4,listOf("O buffer mantém até 5 segundos anteriores enquanto o gatilho está armado, usando somente amostras realmente recebidas.","Interromper uma gravação automática desarma o gatilho. Confira o estado antes de iniciar outra captura.","Consultar câmbio e direção durante a gravação adiciona consultas a outras centrais e pode reduzir a velocidade.")),
    IntroStep("Consulte arquivos e viagens","Registros → Abrir sessão CSV","Abra uma sessão para filtrar o período, consultar gráficos, adicionar nome ou nota e compartilhar o arquivo. Em Viagens, mapa e consumo, acompanhe os registros de trajeto e use as opções de exportação.",4,listOf("Marque eventos durante a sessão para facilitar a análise depois.","Trajetos dependem das permissões de localização e dos dados disponíveis. Confira as permissões se o mapa não mostrar o percurso.","Guarde o CSV original ao comparar duas sessões. Leituras ausentes ou antigas precisam ser consideradas na interpretação.")),
    IntroStep("Oficina, testes e terminal","Oficina → Procedimentos e testes","Oficina reúne comparação antes/depois, procedimentos e terminal OBD / CAN. As rotinas disponíveis dependem da central e do perfil. Leia as pré-condições e a confirmação de cada ação antes de executar.",3,listOf("Relatório antes/depois compara falhas e leituras entre os momentos do serviço.","O terminal é avançado: consultas normais ficam pausadas durante um comando manual.","A presença de uma tela não significa que o veículo suporte todos os testes.")),
    IntroStep("Salve seus ajustes e encontre ajuda","Configurações → Avançado & Backup","Use as opções de salvar, carregar, importar e exportar layouts para guardar a personalização. A busca no topo localiza configurações pelo nome. Este guia pode ser aberto novamente em Guia das funções.",5,listOf("Ao voltar para sair do Painel, Minimizar mantém a sessão em segundo plano; Sair encerra o aplicativo.","A conexão tenta se recuperar após uma interrupção. Confira o estado antes de confiar nos valores exibidos.","Android Auto tem seleção e apresentação próprias e depende da compatibilidade da central.","Para relatar um problema, informe versão do app, perfil da ECU, adaptador e passos para reproduzir."))
).sortedBy { it.destination }

@Composable internal fun IntroDialog(onFinish:()->Unit) {
    ScreenDialog(onFinish,DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)){ImmersiveWindow();IntroScreen(onFinish=onFinish)}
}

