@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package br.com.frenchdiag.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.DashboardState

internal fun showDtcSuccess320(state:DashboardState,empty:Boolean)=state.dtcRead && !state.dtcLoading && state.dtcPollError==null && empty

@Composable internal fun DtcSuccessBadge320(){
 Column(Modifier.fillMaxWidth().padding(vertical=24.dp).testTag("dtc_success_badge"),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
  Surface(shape=MaterialShapes.Cookie12Sided.toShape(),color=Color(0xFFC5ED82),contentColor=Color(0xFF243600),modifier=Modifier.size(88.dp)){
   Box(contentAlignment=Alignment.Center){Icon(AppMaterialIcons.Check,null,Modifier.size(40.dp))}
  }
  Text("Nenhuma falha encontrada",color=MaterialTheme.colorScheme.onSurface,style=MaterialTheme.typography.titleMedium,textAlign=TextAlign.Center)
  Text("Nenhum DTC retornado pela central selecionada nesta consulta. Isso não verifica todas as centrais do veículo.",style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant,textAlign=TextAlign.Center,modifier=Modifier.padding(horizontal=16.dp))
 }
}
