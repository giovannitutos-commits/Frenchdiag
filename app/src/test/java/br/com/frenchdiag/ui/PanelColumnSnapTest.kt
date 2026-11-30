package br.com.frenchdiag.ui
import org.junit.Assert.*
import org.junit.Test
class PanelColumnSnapTest {
 @Test fun highVelocityAdvancesOneColumnInsteadOfAWholeScreen(){
  assertEquals(104,columnSnapTarget(10,8000f,104f,1000))
  assertEquals(416,columnSnapTarget(350,8000f,104f,1000))
  assertEquals(312,columnSnapTarget(350,-8000f,104f,1000))
 }
 @Test fun releaseAndButtonsSnapToColumnsAndRespectEdges(){
  assertEquals(104,columnSnapTarget(90,0f,104f,1000))
  assertEquals(208,columnStepTarget(104,1,104f,1000))
  assertEquals(104,columnStepTarget(208,-1,104f,1000))
  assertEquals(936,columnStepTarget(1000,-1,104f,1000))
  assertEquals(1000,columnStepTarget(988,1,104f,1000))
  assertEquals(0,columnStepTarget(0,-1,104f,1000))
 }
}
