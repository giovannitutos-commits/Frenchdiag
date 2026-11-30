package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class MotorVisibility334Test {
 @Test fun outgoingMotorConsumersAreExcludedWhilePanelRemains(){
  val base=DashboardState(phonePollingManaged=true)
  assertEquals(setOf("panel"),phonePollingConsumers(base,setOf("panel"),setOf("motor")))
  assertEquals(setOf("panel","motor"),phonePollingConsumers(base.copy(motorScreenVisible=true),setOf("panel"),setOf("motor")))
 }
 @Test fun graphsRequireBothMotorPageAndExpandedGraphs(){
  val base=DashboardState(phonePollingManaged=true,graphKeys=listOf("hiddenGraph"))
  for(state in listOf(base,base.copy(motorScreenVisible=true),base.copy(motorGraphsVisible=true))){
   assertFalse(pollingPriority(state,emptySet()).contains("hiddenGraph"))
  }
  assertTrue(pollingPriority(base.copy(motorScreenVisible=true,motorGraphsVisible=true),emptySet()).contains("hiddenGraph"))
 }
}
