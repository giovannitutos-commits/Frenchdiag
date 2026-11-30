package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class MeterExtrema343Test {
 @Test fun screenPositionsPersistIndependentlyForBothOrientations(){
  val slot=MeterSlot("Revs").withExtremaPosition(true,false,MeterExtremaPosition(.9f,.8f))
    .withExtremaPosition(false,false,MeterExtremaPosition(.1f,.2f))
    .withExtremaPosition(true,true,MeterExtremaPosition(.3f,.4f))
    .withExtremaPosition(false,true,MeterExtremaPosition(.6f,.7f))
  val layout=MeterSettings(listOf(slot));assertTrue(MeterCodec.valid(layout))
  assertEquals(layout,MeterCodec.decode(MeterCodec.encode(layout)))
  assertEquals(MeterExtremaPosition(.9f,.8f),slot.extremaPosition(true,false))
  assertEquals(MeterExtremaPosition(.6f,.7f),slot.extremaPosition(false,true))
 }
 @Test fun detachedPositionDoesNotFollowGaugeMovementAndClampsAtViewportEdges(){
  val original=MeterSlot("Revs",minPortrait=MeterExtremaPosition(.8f,.7f))
  val moved=original.withPlacement(MeterPlacement(0f,0f,.2f,.2f),false)
  assertEquals(original.minPortrait,freeExtremaPosition(moved,0,1,false,true,400f,600f,80f,40f))
  assertEquals(MeterExtremaPosition(1f,0f),MeterExtremaPosition(.5f,.5f).moved(10000f,-10000f,400f,600f,80f,40f))
  assertFalse(MeterCodec.valid(MeterSettings(listOf(original.copy(maxLandscape=MeterExtremaPosition(Float.NaN,0f))))))
 }
}
