package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class MetersTest {
 @Test fun codecKeepsIndependentParametersNegativeAndFractionalColorBands(){
  val s=MeterSettings(listOf(MeterSlot("Battery",0.0,16.0,listOf(MeterColor(0.0,"#000000"),MeterColor(12.5,"#00FF00")),"#FF0000"),MeterSlot("Coolant",-20.0,140.0,listOf(MeterColor(-20.0,"#FFFFFF"),MeterColor(100.0,"#FF0000"))),MeterSlot("P_FLpressure")))
  assertTrue(MeterCodec.valid(s));assertEquals(s,MeterCodec.decode(MeterCodec.encode(s)))
  assertEquals("#000000",meterBandColor(s.slots[0],12.4));assertEquals("#00FF00",meterBandColor(s.slots[0],12.5));assertEquals("#FF0000",meterBandColor(s.slots[0],16.0));assertEquals("#FF0000",meterBandColor(s.slots[0],20.0));assertNull(meterBandColor(s.slots[0],null))
 }
 @Test fun badRangesColorsAndUnorderedBandsAreRejected(){
  val p=MeterSlot("Battery",0.0,16.0,listOf(MeterColor(0.0,"#00FF00")))
  fun valid(s:MeterSlot)=MeterCodec.valid(MeterSettings(List(3){s}))
  assertFalse(valid(p.copy(parameter="")));assertFalse(valid(p.copy(max=0.0)));assertFalse(valid(p.copy(maxColor="red")));assertFalse(valid(p.copy(colors=listOf(MeterColor(1.0,"#00FF00")))));assertFalse(valid(p.copy(colors=listOf(MeterColor(0.0,"invalid")))));assertFalse(valid(p.copy(colors=p.colors+MeterColor(16.0,"#FF0000"))))
  assertEquals(MeterSettings(),MeterCodec.decode("bad"));assertEquals(MeterSettings(),MeterCodec.decode(null))
 }
}
