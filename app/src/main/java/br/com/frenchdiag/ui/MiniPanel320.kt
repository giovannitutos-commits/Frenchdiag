package br.com.frenchdiag.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.frenchdiag.data.*

internal fun androidActivity320(context:android.content.Context)=generateSequence(context){(it as? android.content.ContextWrapper)?.baseContext?.takeUnless{next->next===it}}.filterIsInstance<br.com.frenchdiag.MainActivity>().firstOrNull()
fun miniPanelKeys320(s:DashboardState):List<String> {
 val available=panelParameters(s).map{it.label}.toSet();val configured=s.experience.pipKeys.filter{it in available}.take(3)
 if(configured.size>=2)return configured
 return listOf("Coolant","05","TurboPress","0B","Battery","42").filter{it in available}.distinctBy{when(it){"Coolant","05"->"temp";"TurboPress","0B"->"boost";else->"voltage"}}.take(3)
}
@Composable fun MiniPanel320(model:DashboardModel,s:DashboardState){
 val keys=miniPanelKeys320(s)
 DisposableEffect(keys){model.setMiniParameters(keys.toSet());model.setFullShiftVisible(false);onDispose{model.setMiniParameters(emptySet())}}
 AppSurface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background,contentColor=MaterialTheme.colorScheme.onBackground){
  Column(Modifier.fillMaxSize().padding(6.dp),verticalArrangement=Arrangement.SpaceEvenly){
   Text(if(s.connected)"FrenchDiag · ao vivo"else"FrenchDiag · sem conexão",fontSize=10.sp)
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
    keys.forEach{key->val p=panelParameters(s).firstOrNull{it.label==key} ?: return@forEach;val now=android.os.SystemClock.elapsedRealtime();val reading=s.readings[key]?.takeIf{s.connected && ReadingFreshness.fresh(key,it.time,now)};val shown=displayReading(p,panelRelativePressure(p,reading,s,now),s)
     Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){Text(parameterTitle(p,s),fontSize=9.sp,maxLines=2);Text(shown.first,fontSize=24.sp,maxLines=1);Text(shown.second,fontSize=10.sp)}
    }
   }
  }
 }
}
@Composable internal fun ExitChoice320(onCancel:()->Unit,onMinimize:()->Unit,onExit:()->Unit){
 AlertDialog(onDismissRequest=onCancel,title={Text("O que deseja fazer?")},text={Text("Minimizar mantém a sessão em segundo plano. Sair encerra a conexão e a gravação.")},confirmButton={TextButton(onExit,modifier=Modifier.testTag("exit_app_confirm")){Text("Sair")}},dismissButton={Row{TextButton(onMinimize,modifier=Modifier.testTag("minimize_app_confirm")){Text("Minimizar")};TextButton(onCancel){Text("Cancelar")}}})
}
