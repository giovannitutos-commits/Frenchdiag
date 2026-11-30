@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package br.com.frenchdiag.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*

@Composable private fun ActionCard320(title:String,description:String,badge:String,icon:ImageVector,onClick:()->Unit,modifier:Modifier=Modifier.fillMaxWidth()){
 AppSurface(onClick=onClick,modifier=modifier,shape=RoundedCornerShape(24.dp),color=MaterialTheme.colorScheme.surfaceContainerHigh){Row(Modifier.padding(16.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){
  Icon(icon,null,tint=MaterialTheme.colorScheme.primary);Column(Modifier.weight(1f)){Text(title,style=MaterialTheme.typography.titleMedium);Text(description,style=MaterialTheme.typography.bodySmall);Text(badge,style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary)};Icon(AppMaterialIcons.ChevronRight,null)
 }}
}
@Composable internal fun DiagnosticShortcuts320(state:DashboardState,onMotor:()->Unit,onTpms:()->Unit,onModules:()->Unit){
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
  OutlinedButton(onMotor,Modifier.weight(1f).heightIn(min=56.dp)){Icon(AppMaterialIcons.Speed,null,Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text("Motor e leituras")}
  OutlinedButton(onTpms,Modifier.weight(1f).heightIn(min=56.dp)){Icon(AppMaterialIcons.TireRepair,null,Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text("Pneus / TPMS")}
 }
}
@Composable internal fun WorkshopHub320(state:DashboardState,onReports:()->Unit,onOperations:()->Unit,onTerminal:()->Unit){
 Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
  Text("Ferramentas de oficina",style=MaterialTheme.typography.titleMedium)
  BoxWithConstraints(Modifier.fillMaxWidth()){
   val wide=maxWidth>=720.dp
   val cardWidth=if(wide)(maxWidth-16.dp)/3 else maxWidth
   FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
     ActionCard320("Relatório antes / depois","Falhas, leituras e comparação do serviço","Histórico disponível sem conexão",AppMaterialIcons.Assessment,onReports,Modifier.width(cardWidth))
     ActionCard320("Procedimentos e testes","Aprendizados, adaptações e atuadores disponíveis no perfil","Intervenção · conferir pré-condições",AppMaterialIcons.Build,onOperations,Modifier.width(cardWidth))
     ActionCard320("Terminal OBD / CAN","Comandos manuais e respostas brutas","Avançado · consultas pausadas durante o comando",AppMaterialIcons.Terminal,onTerminal,Modifier.width(cardWidth))
   }
  }
  Text("As rotinas só são executadas após a confirmação já existente. A lista não cria procedimentos que a ECU não disponibiliza.",style=MaterialTheme.typography.bodySmall)
 }
}
