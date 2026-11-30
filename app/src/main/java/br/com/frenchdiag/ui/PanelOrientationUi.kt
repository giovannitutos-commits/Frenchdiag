@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package br.com.frenchdiag.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*

@Composable internal fun PanelColumnChoices(columns:Int,landscape:Boolean,onChange:(Int)->Unit,modifier:Modifier=Modifier) {
    Column(modifier){
        Row(Modifier.fillMaxWidth(),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
            Text("$columns colunas",Modifier.weight(1f))
            ExpressiveFilterChip(selected=columns==14,onClick={onChange(14)},label={Text("14 colunas")},modifier=Modifier.testTag(if(landscape)"landscape_columns_14"else"portrait_columns_14"))
        }
        FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
            (2..if(landscape)16 else 14).filter{it!=14}.forEach{count->ExpressiveFilterChip(selected=columns==count,onClick={onChange(count)},label={Text("$count")},modifier=Modifier.testTag(if(landscape)"landscape_columns_$count"else"portrait_columns_$count"))}
        }
    }
}
@Composable fun PanelEditor(state:DashboardState,onDismiss:()->Unit,initialVisualKey:String?=null,panelWidthDp:Float?=null,initialTab:Int=0,physicalLandscape:Boolean=landscapeWindow(),onSave:(List<String>,Map<String,String>,PanelConfig)->Unit) {
    var landscapeMode by rememberSaveable{mutableStateOf(physicalLandscape)}
    var activeVisualKey by rememberSaveable { mutableStateOf(initialVisualKey) }
    var master by rememberSaveable{mutableStateOf(state.panel)}
    var portraitLabels by rememberSaveable{mutableStateOf(if(state.selectionSaved)state.pinned else panelParameters(state).take(12).map{it.label})}
    var portraitFormats by rememberSaveable{mutableStateOf(state.formats)}
    fun commit(labels:List<String>,formats:Map<String,String>,config:PanelConfig) {
        portraitLabels=labels;portraitFormats=formats
        master = master.withEditedGrid(config, landscapeMode)
    }
    val effective=state.copy(panel=master,pinned=portraitLabels,formats=portraitFormats,selectionSaved=true).forPanelOrientation(landscapeMode)

    val outerFiles=LocalLayoutFiles.current
    val files:LayoutFileAction?=if(outerFiles==null)null else {labels,formats,config->commit(labels,formats,config);outerFiles(portraitLabels,portraitFormats,master)}
    CompositionLocalProvider(LocalLayoutFiles provides files){
    key(landscapeMode){OrientationPanelEditor(effective,onDismiss,activeVisualKey,panelWidthDp,landscapeMode,initialTab=initialTab,onVisualKey={activeVisualKey=it},
        onOrientation={labels,formats,config,next->commit(labels,formats,config);landscapeMode=next}){labels,formats,config->commit(labels,formats,config);onSave(portraitLabels,portraitFormats,master)}}
    }
}
