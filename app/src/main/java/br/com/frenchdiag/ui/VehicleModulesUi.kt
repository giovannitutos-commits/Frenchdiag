package br.com.frenchdiag.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import br.com.frenchdiag.data.*

internal val vehicleModules=listOf(
    Triple(0,"Motor","Injeção, temperaturas, turbo e combustível"),
    Triple(8,"Câmbio · Gearbox","Marchas, óleo, rotações e falhas"),
    Triple(4,"Direção · Steer","Assistência, torque, bomba e falhas"),
    Triple(Tpms.CATEGORY,"Pneus · TPMS","Pressão e temperatura dos quatro pneus"))
@Composable internal fun VehicleModuleShortcuts(state:DashboardState,onModule:(Int)->Unit) {
    FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        vehicleModules.forEach{(id,name,_)->ExpressiveFilterChip(state.category==id,{onModule(id)},enabled=!state.operationBusy && !state.connecting,label={Text(name.substringBefore(" ·"))},modifier=Modifier.testTag("module_shortcut_$id"))}
    }
}
/** Fixed dialog viewport: vertical swipes scroll the list, never move a sheet anchor. */
@Composable internal fun VehicleModulesSheet(state:DashboardState,onDismiss:()->Unit,onModule:(Int)->Unit) {
    ScreenDialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        ImmersiveWindow()
        AppSurface(Modifier.fillMaxSize().stableDrawingPadding(),color=MaterialTheme.colorScheme.background){
          Column(Modifier.fillMaxSize().padding(16.dp)) {
            SettingsBackHeader("Motor e centrais",onDismiss)
            Text("Escolha o sistema e depois o perfil exato da central.",style=MaterialTheme.typography.bodyMedium)
            val moduleScroll=androidx.compose.foundation.lazy.rememberLazyListState()
            LazyColumn(Modifier.weight(1f).fillMaxWidth().expressiveScrollbar(moduleScroll).testTag("modules_scroll"),state=moduleScroll,verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(vertical=16.dp)) {
                vehicleModules.forEach{(id,name,detail)->item(key=id){
                    val expressive=LocalAppVisualStyle.current=="EXPRESSIVE"
                    val interaction=remember{MutableInteractionSource()}
                    val pressed by interaction.collectIsPressedAsState()
                    val radius by animateDpAsState(if(pressed && expressive)12.dp else 28.dp,spring(dampingRatio=.7f,stiffness=400f),label="module shape")
                    val selected=state.category==id
                    AppSurface(onClick={onModule(id)},interactionSource=interaction,enabled=!state.operationBusy && !state.connecting,
                        shape=RoundedCornerShape(topStart=radius,topEnd=radius,bottomStart=if(expressive)12.dp else radius,bottomEnd=radius),
                        color=if(selected)MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier=Modifier.fillMaxWidth().animateContentSize(spring(dampingRatio=.7f,stiffness=400f)).testTag("choose_module_$id")){
                        Row(Modifier.padding(if(selected && expressive)20.dp else 16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)){
                            Icon(when(id){0->AppMaterialIcons.Speed;8->AppMaterialIcons.Settings;4->AppMaterialIcons.DirectionsCar;else->AppMaterialIcons.TireRepair},null,tint=MaterialTheme.colorScheme.primary)
                            Column(Modifier.weight(1f)){Text(name,style=MaterialTheme.typography.titleMedium);Text(detail,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
                            Icon(AppMaterialIcons.ChevronRight,null,tint=MaterialTheme.colorScheme.primary)
                        }
                    }
                }}
                item{Text("As leituras e falhas das centrais identificadas podem ser registradas junto do motor. Os pneus podem aparecer no painel principal.",style=MaterialTheme.typography.bodySmall)}
            }
          }
        }
    }
}

@Composable internal fun TpmsSettingsSheet(state:DashboardState,onDismiss:()->Unit,onChooseMotor:()->Unit={},onSave:(Boolean)->Unit={}) {
    ScreenDialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        ImmersiveWindow()
        AppSurface(Modifier.fillMaxSize().stableDrawingPadding(),color=MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                SettingsBackHeader("Pneus · TPMS",onDismiss)
                Text("Os pneus são consultados apenas enquanto esta tela está aberta. Ao fechar ou minimizar, a leitura extra para e a ECU mantém a prioridade.")
                if(!Tpms.compatible(state)) {
                    Text("Escolha um motor PSA em CAN de 500 kbps para consultar os protocolos TPMS fornecidos.")
                    OutlinedButton(onClick=onChooseMotor){Text("Escolher motor")}
                }else if(!state.connected)Text("Conecte o adaptador ao motor para ler os pneus.")
                else Text("Pressão e temperatura alternadas na mesma conexão OBD2. DTCs TPMS dependem de protocolo específico.",style=MaterialTheme.typography.bodySmall)
                state.tpmsNotice?.let{Text(it,style=MaterialTheme.typography.bodySmall)}
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    TpmsCar320(state)
                    Tpms.profile.usable.forEach{p->
                        val reading=state.readings[p.label]?.takeIf{state.connected && android.os.SystemClock.elapsedRealtime()-it.time in 0..59999}
                        val display=displayReading(p,reading,state)
                        AppOutlinedCard(Modifier.fillMaxWidth().testTag("tpms_reading_"+p.label)){
                            Row(Modifier.fillMaxWidth().padding(12.dp),verticalAlignment=Alignment.CenterVertically){
                                Text(Tpms.title(p.label).orEmpty(),Modifier.weight(1f))
                                Text(display.first+" "+display.second,style=MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
                Text("Fora desta tela, pneus não são atualizados no painel. O registro inclui os valores obtidos durante a consulta.",style=MaterialTheme.typography.bodySmall)
            }
        }
    }
}
@Composable internal fun SecondaryModuleFaults(state:DashboardState,filter:Int=0) {
    state.modules.toSortedMap().values.forEach{module->
        AppOutlinedCard(Modifier.fillMaxWidth().testTag("module_faults_${module.category}")) {
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(vehicleModuleName(module.category)+(module.profile?.name?.let{" · "+it.replace('_','.')} ?: ""),style=MaterialTheme.typography.titleMedium)
                if(module.profile==null)Text(module.notice ?: "Central não identificada nesta conexão.")
                else {
                    module.dtcError?.let{Text(it)}
                    when {
                        module.faults==null->Text("DTCs ainda não consultados.")
                        module.faults.isEmpty()->Text("Nenhum DTC retornado nesta consulta.")
                        else->{
                            val shown=module.faults.filter{fault->val active=diagnosticStatus(fault,usesUdsFaultStatus(module.profile))==DiagnosticStatus.ACTIVE;filter==0 || filter==1 && active || filter==2 && !active}
                            if(shown.isEmpty())Text("Sem falhas para este filtro.",style=MaterialTheme.typography.bodySmall)
                            shown.forEach{fault->Text(fault.fullCode,style=MaterialTheme.typography.titleMedium);Text(fault.description);if(fault.detail.isNotBlank())Text(fault.detail,style=MaterialTheme.typography.bodySmall);Text("Status: ${fault.status}",style=MaterialTheme.typography.labelSmall)}
                        }
                    }
                }
            }
        }
    }
    if(state.tpmsEnabled)Text("Pneus TPMS: pressão e temperatura no painel e no log. Consulta de DTC ainda não fornecida.",style=MaterialTheme.typography.bodySmall)
}
