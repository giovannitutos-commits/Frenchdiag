package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class MeterStyleTest {
 @Test fun stylesAndSizesRoundTrip(){
  for(style in listOf("arc","needle","segments","digital","sport")){
   val s=MeterSettings(List(3){MeterSlot("0C",style=style,size=.8f,showTitle=false,showScale=false)})
   assertTrue(MeterCodec.valid(s));assertEquals(s,MeterCodec.decode(MeterCodec.encode(s)))
   assertEquals(s,LayoutFileCodec.decode(LayoutFileCodec.encode(LayoutFileCodec.snapshot(DashboardState(meters=s)))).meters)
  }
 }
 @Test fun invalidStyleAndSizeAreRejected(){
  assertFalse(MeterCodec.valid(MeterSettings(List(3){MeterSlot("0C",style="unknown")})))
  assertFalse(MeterCodec.valid(MeterSettings(List(3){MeterSlot("0C",size=Float.NaN)})))
 }
}
