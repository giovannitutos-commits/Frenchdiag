@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class,androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package br.com.frenchdiag.ui

import android.animation.ValueAnimator
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

internal data class IntroductionPage(val content:IntroStep,val scene:String)
internal fun introductionPages(firstRun:Boolean):List<IntroductionPage> {
 val guide=introSteps.map{IntroductionPage(it,"area")}
 if(!firstRun)return guide
 val connection=guide.first{it.content.title=="Conecte o carro"}
 return listOf(
  IntroductionPage(IntroStep("Bem-vindo ao FrenchDiag","Vamos conhecer o app","Você não precisa conhecer mecânica para começar. O FrenchDiag mostra as informações que o carro disponibiliza, ajuda a consultar falhas e salva leituras para você conferir depois.",0,listOf("Vamos mostrar onde tocar, o que cada área faz e como voltar às opções.","Avance no seu ritmo. Você pode pular agora e rever tudo em Configurações → Guia das funções.","Faça os primeiros ajustes com o carro parado.")),"welcome"),
  connection.copy(scene="connect"),
  IntroductionPage(IntroStep("Entenda os nomes, sem complicação","Antes de explorar","Estes nomes aparecem nas telas do app. Conhecê-los ajuda a entender o que você está vendo, mesmo na primeira vez.",5,listOf("OBD · é a conexão de diagnóstico do carro. O adaptador encaixa nessa tomada e faz a ponte com o celular.","ECU ou central · é o módulo eletrônico que controla uma parte do carro, como o motor ou o câmbio.","Parâmetro · é uma informação lida do carro: rotação, temperatura, pressão ou tensão da bateria.","DTC ou código de falha · é um código registrado pela central. Ele orienta a investigação; não identifica sozinho uma peça a trocar.","CSV · é o arquivo onde ficam guardadas as leituras e seus horários. Você pode abrir, analisar e compartilhar depois.")),"terms")
 )+guide.filter{it!==connection}+IntroductionPage(IntroStep("Tudo pronto para começar","Painel → Configurações → Conexão com o carro","Agora você sabe onde ficam as principais funções. Conecte o adaptador, confira o estado no topo e comece observando as leituras no Painel.",0,listOf("Sem adaptador agora? Você pode conhecer as configurações e preparar a aparência do painel.","Para rever: abra a engrenagem de Configurações e toque em Guia das funções.","Se aparecer —, ainda não há leitura atual daquele parâmetro. Confira a conexão e o perfil do veículo.")),"ready")
}

@Composable internal fun IntroScreen(firstRun:Boolean=false,onFinish:()->Unit) {
 var replayFull by rememberSaveable { mutableStateOf(false) }
 if(replayFull && !firstRun){IntroScreen(firstRun=true){replayFull=false;onFinish()};return}
 val pages=remember(firstRun){introductionPages(firstRun)}
 var step by rememberSaveable(firstRun){mutableIntStateOf(0)}
 var topicsOpen by remember{mutableStateOf(false)}
 val motion=Build.VERSION.SDK_INT<26 || ValueAnimator.areAnimatorsEnabled()
 val progress by animateFloatAsState((step+1f)/pages.size,tween(if(motion)300 else 0),label="intro progress")
 fun chooseDestination(destination:Int){val found=pages.indexOfFirst{it.content.destination==destination && it.scene in listOf("area","connect")};if(found>=0)step=found}
 BackHandler {if(step>0)step-- else onFinish()}
 val c=MaterialTheme.colorScheme
 Surface(Modifier.fillMaxSize().testTag("intro_screen"),color=c.background,contentColor=c.onBackground){
  Column(Modifier.fillMaxSize().stableDrawingPadding().padding(horizontal=20.dp,vertical=8.dp)){
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
    Column(Modifier.weight(1f)){
     Text("FrenchDiag",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
     Text(if(firstRun)"Primeiros passos"else"Guia das funções",style=MaterialTheme.typography.labelMedium,color=c.onSurfaceVariant)
    }
    Box {
     IconButton({topicsOpen=true},Modifier.testTag("guide_topics")){Icon(AppMaterialIcons.ListAlt,"Escolher assunto")}
     DropdownMenu(topicsOpen,{topicsOpen=false},Modifier.heightIn(max=360.dp)){
      pages.forEachIndexed{index,page->DropdownMenuItem(text={Text("${index+1}. ${page.content.title}")},onClick={step=index;topicsOpen=false},modifier=Modifier.testTag("intro_topic_$index"))}
     }
    }
    TextButton(onFinish,Modifier.testTag("skip_intro")){Text(if(firstRun)"Pular"else"Fechar")}
   }
   Row(Modifier.fillMaxWidth().padding(top=8.dp,bottom=6.dp),horizontalArrangement=Arrangement.SpaceBetween){
    Text(if(firstRun)"Role para ver as dicas"else"Encontre o que precisa",style=MaterialTheme.typography.labelMedium,color=c.onSurfaceVariant)
    Text("${step+1} / ${pages.size}",style=MaterialTheme.typography.labelMedium,color=c.primary,modifier=Modifier.testTag("intro_progress"))
   }
   LinearProgressIndicator(progress={progress},modifier=Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),gapSize=0.dp,drawStopIndicator={})
   AnimatedContent(targetState=step,modifier=Modifier.weight(1f).fillMaxWidth(),transitionSpec={
    val direction=if(targetState>initialState)1 else -1
    ((fadeIn(tween(if(motion)260 else 0))+slideInHorizontally(tween(if(motion)340 else 0)){direction*it/9}) togetherWith
     (fadeOut(tween(if(motion)120 else 0))+slideOutHorizontally(tween(if(motion)220 else 0)){-direction*it/12})).using(SizeTransform(clip=false))
   },label="introduction page"){index->
    val page=pages[index.coerceIn(pages.indices)];val item=page.content
    val scroll=rememberScrollState()
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(vertical=16.dp).testTag("intro_page_$index"),verticalArrangement=Arrangement.spacedBy(18.dp)){
     if(!firstRun && index==0)OutlinedButton({replayFull=true},Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("intro_replay_full")){Icon(AppMaterialIcons.School,null,Modifier.size(20.dp));Spacer(Modifier.width(8.dp));Text("Ver introdução completa")}
     IntroductionScene(page,index,motion,::chooseDestination)
     Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
      Text(if(page.scene=="welcome")"SEU CARRO, MAIS FÁCIL DE ENTENDER"else if(page.scene=="ready")"PODE COMEÇAR"else expressiveTabs[item.destination].uppercase(),style=MaterialTheme.typography.labelSmall,color=c.primary)
      Text(item.title,Modifier.testTag("intro_title"),style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
      Text(item.body,style=MaterialTheme.typography.bodyLarge,color=c.onSurface)
     }
     if(page.scene !in listOf("welcome","terms")){
      Column(Modifier.fillMaxWidth().testTag("intro_route"),verticalArrangement=Arrangement.spacedBy(8.dp)){
       Text("Onde tocar",style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.Bold)
       item.location.split(" → ").forEachIndexed{number,label->
        Surface(shape=RoundedCornerShape(14.dp),color=c.surfaceContainerHigh,contentColor=c.onSurface){
         Row(Modifier.fillMaxWidth().padding(12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically){
          Box(Modifier.size(24.dp).background(c.primaryContainer,CircleShape),contentAlignment=Alignment.Center){Text("${number+1}",color=c.onPrimaryContainer,style=MaterialTheme.typography.labelSmall)}
          Text(label,Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium)
         }
        }
       }
      }
     }
     Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
      Text(if(page.scene=="terms")"Um nome de cada vez"else"Para não ficar na dúvida",style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.Bold)
      item.tips.forEachIndexed{number,tip->
       Surface(Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp),color=c.surfaceContainerLow,contentColor=c.onSurface){
        Row(Modifier.padding(14.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.Top){
         Icon(if(page.scene=="terms")AppMaterialIcons.School else AppMaterialIcons.Check,null,Modifier.size(18.dp),tint=c.primary)
         Text(tip,Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium)
        }
       }
      }
     }
     Spacer(Modifier.height(8.dp))
    }
   }
   HorizontalDivider(color=c.outlineVariant)
   Row(Modifier.fillMaxWidth().padding(top=10.dp,bottom=4.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
    if(step>0)OutlinedButton({step--},Modifier.heightIn(min=48.dp).testTag("intro_back")){Icon(AppMaterialIcons.ArrowBack,"Voltar",Modifier.size(20.dp))}
    androidx.compose.material3.Button({if(step==pages.lastIndex)onFinish()else step++},Modifier.weight(1f).heightIn(min=52.dp).testTag("intro_next")){
     Text(if(step==pages.lastIndex)if(firstRun)"Começar a usar"else"Concluir guia"else if(step==0 && firstRun)"Vamos começar"else"Próximo")
     Spacer(Modifier.width(8.dp));Icon(if(step==pages.lastIndex)AppMaterialIcons.Check else AppMaterialIcons.ArrowForward,null,Modifier.size(20.dp))
    }
   }
  }
 }
}

@Composable private fun IntroductionScene(page:IntroductionPage,index:Int,motion:Boolean,onDestination:(Int)->Unit){
 val c=MaterialTheme.colorScheme
 val phase=remember(index){Animatable(if(motion)0f else 1f)}
 LaunchedEffect(index,motion){if(motion){phase.snapTo(0f);phase.animateTo(1f,tween(850,easing=FastOutSlowInEasing))}else phase.snapTo(1f)}
 Surface(Modifier.fillMaxWidth().graphicsLayer{alpha=.4f+.6f*phase.value;translationY=(1-phase.value)*12.dp.toPx()}.testTag("intro_scene"),shape=RoundedCornerShape(28.dp),color=c.surfaceContainer,contentColor=c.onSurface){
  Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
    Text(if(page.scene=="connect")"Comece pela conexão"else if(page.scene=="ready")"Você já conhece o caminho"else"Conheça a tela",Modifier.weight(1f),style=MaterialTheme.typography.labelMedium)
    Text("EXEMPLO",style=MaterialTheme.typography.labelSmall,color=c.onSurfaceVariant)
   }
   when(page.scene){
    "welcome","ready"->{
     Row(Modifier.fillMaxWidth().heightIn(min=116.dp),horizontalArrangement=Arrangement.spacedBy(16.dp),verticalAlignment=Alignment.CenterVertically){
      Box(Modifier.size(80.dp).graphicsLayer{scaleX=.82f+.18f*phase.value;scaleY=scaleX}.background(c.primaryContainer,RoundedCornerShape(24.dp)),contentAlignment=Alignment.Center){Icon(if(page.scene=="ready")AppMaterialIcons.Check else AppMaterialIcons.DirectionsCar,null,Modifier.size(42.dp),tint=c.onPrimaryContainer)}
      Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)){Text(if(page.scene=="ready")"Um passo de cada vez"else"Seu carro. Suas informações.",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold);Text(if(page.scene=="ready")"Conectar · observar · consultar · salvar"else"Leituras, falhas e registros em um só lugar.",style=MaterialTheme.typography.bodySmall)}
     }
    }
    "connect"->{
     Row(Modifier.fillMaxWidth().height(108.dp),verticalAlignment=Alignment.CenterVertically){
      listOf(AppMaterialIcons.DirectionsCar,AppMaterialIcons.Memory,AppMaterialIcons.Bluetooth).forEachIndexed{i,icon->
       Column(Modifier.weight(1f).graphicsLayer{alpha=(phase.value*1.6f-i*.15f).coerceIn(.25f,1f)},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
        Box(Modifier.size(44.dp).background(c.primaryContainer,CircleShape),contentAlignment=Alignment.Center){Icon(icon,null,Modifier.size(26.dp),tint=c.onPrimaryContainer)}
        Text(listOf("Carro","Adaptador","Celular")[i],style=MaterialTheme.typography.labelSmall)
       }
       if(i<2)Icon(AppMaterialIcons.ChevronRight,null,Modifier.size(18.dp),tint=c.primary)
      }
     }
     Text("Tomada OBD + adaptador + Bluetooth ou Wi-Fi",style=MaterialTheme.typography.bodySmall,color=c.onSurfaceVariant)
    }
    "terms"->{
     Row(Modifier.fillMaxWidth().height(112.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
      listOf("OBD" to "Conexão","ECU" to "Central","DTC" to "Falha").forEachIndexed{i,(name,meaning)->
       Surface(Modifier.weight(1f).graphicsLayer{translationY=(1-phase.value)*(i+1)*8.dp.toPx()},shape=RoundedCornerShape(18.dp),color=c.primaryContainer,contentColor=c.onPrimaryContainer){Column(Modifier.padding(vertical=20.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)){Text(name,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium);Text(meaning,style=MaterialTheme.typography.labelSmall)}}
      }
     }
    }
    else->AreaPreview(page.content.destination,phase.value)
   }
   IntroDockMap(page.content.destination,onDestination)
   Text("Toque nos ícones acima para conhecer cada área.",style=MaterialTheme.typography.labelSmall,color=c.onSurfaceVariant)
  }
 }
}

@Composable private fun AreaPreview(destination:Int,phase:Float){
 val c=MaterialTheme.colorScheme
 when(destination){
  0->{
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
    listOf(Triple("Rotação","2.450","rpm"),Triple("Arrefecimento","92","°C")).forEachIndexed{i,(name,value,unit)->
     Surface(Modifier.weight(1f).graphicsLayer{translationY=(1-phase)*(i+1)*10.dp.toPx()},shape=RoundedCornerShape(18.dp),color=c.surfaceContainerHigh){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){Icon(if(i==0)AppMaterialIcons.Speed else AppMaterialIcons.Thermostat,null,Modifier.size(20.dp),tint=c.primary);Text(name,style=MaterialTheme.typography.labelSmall);Row(verticalAlignment=Alignment.Bottom){Text(value,style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold);Spacer(Modifier.width(4.dp));Text(unit,style=MaterialTheme.typography.labelSmall)}}}
    }
   }
   PreviewHint(AppMaterialIcons.Edit,"O lápis organiza suas leituras")
  }
  1->{
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp),verticalAlignment=Alignment.CenterVertically){
    Canvas(Modifier.size(116.dp)){
     val center=Offset(size.width/2,size.height/2);val radius=size.minDimension*.38f
     drawArc(c.outlineVariant,140f,260f,false,topLeft=Offset(size.width*.12f,size.height*.12f),size=androidx.compose.ui.geometry.Size(radius*2,radius*2),style=Stroke(7.dp.toPx(),cap=StrokeCap.Round))
     drawArc(c.primary,140f,190f*phase,false,topLeft=Offset(size.width*.12f,size.height*.12f),size=androidx.compose.ui.geometry.Size(radius*2,radius*2),style=Stroke(7.dp.toPx(),cap=StrokeCap.Round))
     val angle=(140f+190f*phase)*PI.toFloat()/180f;drawLine(c.onSurface,center,center+Offset(cos(angle)*radius*.78f,sin(angle)*radius*.78f),3.dp.toPx(),StrokeCap.Round);drawCircle(c.primary,5.dp.toPx(),center)
    }
    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("Instrumentos do seu jeito",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold);Text("Editar → +\nManômetro, texto ou imagem",style=MaterialTheme.typography.bodySmall)}
   }
  }
  2->{PreviewRow(AppMaterialIcons.WarningAmber,"Códigos de falha","Ler falhas → escolher a central");PreviewRow(AppMaterialIcons.Search,"Detalhes do código","Toque em uma falha para entender")}
  3->{PreviewRow(AppMaterialIcons.Build,"Procedimentos e testes","Veja as condições antes de executar");PreviewRow(AppMaterialIcons.InsertChart,"Antes e depois","Compare os dados do serviço")}
  4->{PreviewRow(AppMaterialIcons.RadioButtonChecked,"Gravar CSV","O botão de gravação guarda as leituras");PreviewRow(AppMaterialIcons.ListAlt,"Seus arquivos","Abra, analise ou compartilhe a sessão")}
  else->{PreviewRow(AppMaterialIcons.Search,"Pesquisar configurações","Digite o nome da opção que procura");PreviewRow(AppMaterialIcons.Settings,"Aparência, conexão e ajustes","A engrenagem abre as configurações")}
 }
}
@Composable private fun PreviewHint(icon:ImageVector,text:String){Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){Icon(icon,null,Modifier.size(16.dp),tint=MaterialTheme.colorScheme.primary);Text(text,style=MaterialTheme.typography.labelSmall)}}
@Composable private fun PreviewRow(icon:ImageVector,title:String,detail:String){val c=MaterialTheme.colorScheme;Surface(shape=RoundedCornerShape(16.dp),color=c.surfaceContainerHigh,contentColor=c.onSurface){Row(Modifier.fillMaxWidth().padding(12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically){Icon(icon,null,Modifier.size(24.dp),tint=c.primary);Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(title,style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.Bold);Text(detail,style=MaterialTheme.typography.bodySmall)}}}}
@Composable private fun IntroDockMap(destination:Int,onDestination:(Int)->Unit){
 val c=MaterialTheme.colorScheme
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(2.dp)){
  expressiveTabs.forEachIndexed{i,label->
   Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable{onDestination(i)}.padding(vertical=6.dp).testTag("intro_destination_$i").semantics{contentDescription=label;selected=i==destination},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(5.dp)){
    Box(Modifier.size(32.dp).background(if(i==destination)c.primaryContainer else Color.Transparent,CircleShape),contentAlignment=Alignment.Center){Icon(tabIcons[i],null,Modifier.size(20.dp),tint=if(i==destination)c.onPrimaryContainer else c.onSurfaceVariant)}
    DockLabel(if(i==5)"Config."else label,i==destination)
   }
  }
 }
}
