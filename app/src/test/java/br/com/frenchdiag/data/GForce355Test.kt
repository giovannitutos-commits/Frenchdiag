package br.com.frenchdiag.data
import org.junit.*
import org.junit.Assert.*
@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class GForce355Test {
 @Test fun flatAndUprightPhoneProjectLateralAndLongitudinalG(){
  val flat=horizontalG(GForceSample(GVector(9.80665,4.903325,0.0),GVector(0.0,0.0,9.80665),1,true),0)!!
  assertEquals(1.0,flat.first,.0001);assertEquals(.5,flat.second,.0001)
  val upright=horizontalG(GForceSample(GVector(9.80665,0.0,-4.903325),GVector(0.0,9.80665,0.0),1,true),0)!!
  assertEquals(1.0,upright.first,.0001);assertEquals(.5,upright.second,.0001)
 }
 @Test fun rotationAndVerticalMotionAreHandled(){
  val lateral=GForceSample(GVector(9.80665,0.0,0.0),GVector(0.0,0.0,9.80665),1,true)
  val rotated=horizontalG(lateral,1)!!;assertEquals(0.0,rotated.first,.0001);assertEquals(1.0,rotated.second,.0001)
  val vertical=horizontalG(lateral.copy(linear=GVector(0.0,0.0,9.80665)),0)!!;assertEquals(0.0,vertical.first,.0001);assertEquals(0.0,vertical.second,.0001)
 }
 @Test fun invalidOrUnavailableSensorDoesNotBecomeZeroG(){
  assertNull(horizontalG(GForceSample(),0));assertNull(horizontalG(GForceSample(GVector(Double.NaN,0.0,0.0),at=1,available=true),0))
 }
 @Test fun gMeterIsPortableAndMakesNoEcuRequests(){
  val slot=newMeterSlot(G_FORCE_PARAMETER,"dial");assertEquals("g_force",slot.style)
  assertTrue(meterDependencies(slot,DashboardState()).isEmpty())
  assertEquals(slot,MeterCodec.decodeStrict(MeterCodec.encode(MeterSettings(listOf(slot)))).slots.single())
 }
}
