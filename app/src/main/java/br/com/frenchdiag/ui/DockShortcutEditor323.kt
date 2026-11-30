package br.com.frenchdiag.ui
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*

@Composable internal fun DockShortcutEditor323(appearance:AppAppearance,onChange:(AppAppearance)->Unit){
 val selected=appearance.orderedDockDestinations
 val colorOs=appearance.effectiveDockStyle=="COLOROS"
 fun move(index:Int,delta:Int){val at=selected.indexOf(index);val target=at+delta;if(at<0||target !in selected.indices)return;val list=selected.toMutableList();list.removeAt(at);list.add(target,index);onChange(appearance.copy(dockDestinations=list))}
 Column(Modifier.fillMaxWidth().testTag("dock_shortcut_editor"),verticalArrangement=Arrangement.spacedBy(4.dp)){
  Text("Atalhos da dock",style=MaterialTheme.typography.titleMedium)
  Text("Escolha de 2 a 5 destinos e use as setas para ordenar. Os destinos desmarcados saem da dock, sem substituição. Configurações permanece separado."+(if(colorOs)" Na ColorOS, Painel também fica fixo e separado à esquerda."else ""),style=MaterialTheme.typography.bodySmall)
  (selected+(0..4).filter{it !in selected}).forEach{i->
   val enabled=i in selected;val position=selected.indexOf(i)
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
    Checkbox(checked=enabled,onCheckedChange={checked->onChange(appearance.copy(dockDestinations=if(checked)selected+i else selected-i))},enabled=!(colorOs&&i==0)&&(!enabled||selected.size>2),modifier=Modifier.testTag("dock_include_$i"))
    Icon(tabIcons[i],null,Modifier.size(22.dp));Spacer(Modifier.width(8.dp));Text(AppText.text(expressiveTabs[i]),Modifier.weight(1f))
    IconButton(onClick={move(i,-1)},enabled=enabled&&position>(if(colorOs)1 else 0),modifier=Modifier.testTag("dock_move_up_$i")){Icon(AppMaterialIcons.ExpandLess,"Mover ${AppText.text(expressiveTabs[i])} para antes")}
    IconButton(onClick={move(i,1)},enabled=enabled&&position<selected.lastIndex&&!(colorOs&&i==0),modifier=Modifier.testTag("dock_move_down_$i")){Icon(AppMaterialIcons.ExpandMore,"Mover ${AppText.text(expressiveTabs[i])} para depois")}
   }
  }
  TextButton(onClick={onChange(appearance.copy(dockDestinations=listOf(0,1,2,3,4)))},modifier=Modifier.testTag("dock_shortcuts_reset")){Text("Restaurar atalhos padrão")}
 }
}
