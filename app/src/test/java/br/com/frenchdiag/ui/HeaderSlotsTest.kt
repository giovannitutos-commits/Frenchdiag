package br.com.frenchdiag.ui
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.*
import org.junit.Test
class HeaderSlotsTest {
 @Test fun centeredCameraUsesSpaceOnBothSidesWithoutATopBand(){
  val s=headerSlots(393f,64f,listOf(Rect(150f,0f,210f,64f)),96f,112f)
  assertEquals(0f,s.top,0f);assertTrue(s.leftEnd<=150f);assertTrue(s.rightStart>=210f)
 }
 @Test fun cornerCamerasUseTheFreeSideWithoutVerticalPadding(){
  val left=headerSlots(393f,64f,listOf(Rect(0f,0f,48f,40f)),96f,112f)
  assertEquals(0f,left.top,0f);assertTrue(left.leftStart>=48f)
  val right=headerSlots(393f,64f,listOf(Rect(345f,0f,393f,40f)),96f,112f)
  assertEquals(0f,right.top,0f);assertTrue(right.rightEnd<=345f)
 }
 @Test fun wideNotchClearsOnlyItsPhysicalBottomWhenControlsCannotFitBesideIt(){
  val s=headerSlots(393f,64f,listOf(Rect(100f,0f,300f,40f)),96f,112f)
  assertEquals(40f,s.top,0f)
 }
 @Test fun cameraBelowTheHeaderDoesNotCreateATopMargin(){
  val s=headerSlots(393f,56f,listOf(Rect(0f,100f,48f,180f)),96f,112f)
  assertEquals(0f,s.top,0f);assertEquals(0f,s.leftStart,0f);assertEquals(393f,s.rightEnd,0f)
 }
}
