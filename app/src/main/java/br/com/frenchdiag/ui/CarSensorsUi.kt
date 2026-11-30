package br.com.frenchdiag.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import br.com.frenchdiag.data.*

@Composable internal fun CarSensorsEditor(state:DashboardState,onDismiss:()->Unit){
    val context=LocalContext.current
    val profile=state.activeProfile?.name ?: state.selectedProfile
    val parameters=panelParameters(state).distinctBy{it.label}
    var selected by remember(profile){mutableStateOf(CarFavorites.load(context,state) ?: state.pinned.take(6))}
    var query by remember{mutableStateOf("")}
    ScreenDialog(onDismiss,DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)){
        AppSurface(Modifier.fillMaxSize().stableDrawingPadding()){
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                SettingsBackHeader("Sensores do Android Auto",onDismiss)
                Text("Escolha até 6 sensores para esta central. A multimídia ajusta a quantidade por página ao limite do veículo.")
                Text("Selecionados · ${selected.size}/6",style=MaterialTheme.typography.titleMedium)
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())){
                    selected.forEachIndexed{i,key->
                        val p=parameters.firstOrNull{it.label==key}
                        Row(verticalAlignment=Alignment.CenterVertically){
                            Text("${i+1}. ${p?.let{parameterTitle(it,state)} ?: key}",Modifier.weight(1f))
                            IconButton({selected=selected.toMutableList().apply{add(i-1,removeAt(i))}},enabled=i>0){Icon(AppMaterialIcons.KeyboardArrowUp,"Mover para cima")}
                            IconButton({selected=selected.toMutableList().apply{add(i+1,removeAt(i))}},enabled=i<selected.lastIndex){Icon(AppMaterialIcons.KeyboardArrowDown,"Mover para baixo")}
                            IconButton({selected=selected-key}){Icon(AppMaterialIcons.Close,"Remover sensor")}
                        }
                    }
                    OutlinedTextField(query,{query=it},label={Text("Buscar sensor")},modifier=Modifier.fillMaxWidth(),singleLine=true)
                    parameters.filter{it.label !in selected && settingsMatches(query,parameterTitle(it,state),it.label)}.forEach{p->
                        TextButton({selected=selected+p.label},enabled=selected.size<6,modifier=Modifier.fillMaxWidth()){
                            Icon(AppMaterialIcons.Add,null);Text(parameterTitle(p,state),Modifier.weight(1f))
                        }
                    }
                }
                Button({CarFavorites.save(context,state,selected);onDismiss()},enabled=selected.isNotEmpty(),modifier=Modifier.fillMaxWidth()){Text("Salvar sensores da multimídia")}
            }
        }
    }
}
