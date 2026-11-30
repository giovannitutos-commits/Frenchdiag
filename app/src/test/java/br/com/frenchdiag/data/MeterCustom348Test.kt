package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
import org.json.JSONArray
class MeterCustom348Test {
 @Test fun textsAndAllImagesSurviveExport(){
  val c=MeterCustom(background=MeterArtwork("YmFjaw==",.2f,.3f,.9f,.8f),needle=MeterArtwork("bmVlZGxl",.4f,.6f,.7f),overlay=MeterArtwork("ZnJvbnQ=",scale=1.2f),pivotX=.45f,pivotY=.85f,needleAngle=-15f,startAngle=120f,sweep=300f)
  val s=MeterSettings(listOf(MeterSlot("Revs",style="custom",custom=c,valuePosition=MeterExtremaPosition(.3f,.4f),unitPosition=MeterExtremaPosition(.7f,.8f)),MeterSlot("Coolant")))
  assertTrue(MeterCodec.valid(s));assertEquals(s,MeterCodec.decodeStrict(MeterCodec.encode(s)));assertNull(s.slots[1].valuePosition)
 }
 @Test fun previousLayoutsGetDefaultTextPositionsAndEmptyCustomLayers(){
  val s=MeterSettings(listOf(MeterSlot("Revs",style="torque_rs")));val a=JSONArray(MeterCodec.encode(s));listOf("valuePosition","unitPosition","custom").forEach{a.getJSONObject(0).remove(it)};assertEquals(s,MeterCodec.decodeStrict(a.toString()))
 }
 @Test fun invalidPivotAndTextCoordinatesAreRejected(){
  assertFalse(MeterCustom(pivotY=1.1f).valid());assertFalse(MeterCustom(sweep=0f).valid());assertFalse(MeterCustom(needleAngle=Float.NaN).valid());assertFalse(MeterArtwork(scale=-1f).valid());assertFalse(MeterCodec.valid(MeterSettings(listOf(MeterSlot("Revs",unitPosition=MeterExtremaPosition(.5f,2f))))))
 }
 @Test fun rotationKeepsTheUserPivotStationary(){
  val c=MeterCustom(needle=MeterArtwork(x=.4f,y=.6f,scale=.8f),pivotX=.5f,pivotY=.9f,needleAngle=-10f,startAngle=135f,sweep=270f)
  val a=meterNeedleTransform(400f,400f,100,200,c,0f);val b=meterNeedleTransform(400f,400f,100,200,c,1f)
  assertEquals(160f,a.pivotX,.001f);assertEquals(240f,a.pivotY,.001f);assertEquals(a.left+a.width*c.pivotX,a.pivotX,.001f);assertEquals(a.top+a.height*c.pivotY,a.pivotY,.001f);assertEquals(a.pivotX,b.pivotX,.001f);assertEquals(a.top,b.top,.001f);assertEquals(270f,b.rotation-a.rotation,.001f)
 }
 @Test fun resettingTextPositionsKeepsTheArtwork(){val a=MeterSlot("Revs",style="custom",custom=MeterCustom(background=MeterArtwork("YWJj")),valuePosition=MeterExtremaPosition(.2f,.2f));val b=a.copy(valuePosition=null,unitPosition=null);assertEquals(a.custom,b.custom);assertEquals(.5f,meterValuePosition(b).x,.001f)}
}
