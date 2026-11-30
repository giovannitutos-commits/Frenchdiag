package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class MeterLayout345Test {
 @Test fun portableImagesAndIndependentIndicatorsSurviveRoundTrip(){
  val settings=MeterSettings(listOf(MeterSlot("Revs",indicator="fill",imageData="aGVsbG8=",imageFront=true,imageScale=.6f,imageX=.2f,imageY=.8f,imageAlpha=.5f,scaleSize=1.4f),MeterSlot("TurboPress",indicator="needle")))
  assertEquals(settings,MeterCodec.decodeStrict(MeterCodec.encode(settings)))
 }
 @Test fun rejectsInvalidScaleAndIndicator(){
  assertFalse(MeterCodec.valid(MeterSettings(listOf(MeterSlot("Revs",scaleSize=Float.NaN)))))
  assertFalse(MeterCodec.valid(MeterSettings(listOf(MeterSlot("Revs",indicator="broken")))))
 }
 @Test fun existingLayoutsKeepOriginalIndicator(){assertEquals("auto",MeterCodec.decode("[{\"parameter\":\"Revs\",\"colors\":[],\"min\":null,\"max\":null}]").slots.single().indicator)}
 @Test fun invalidImportDoesNotBecomeDefaultLayout(){try{MeterCodec.decodeStrict("[]broken");fail()}catch(_:Exception){}}
}
