package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
import org.json.*
class MeterScale346Test {
 private val base=MeterSlot("Coolant",min=0.0,max=100.0,colors=listOf(MeterColor(0.0,"#00FF00")))
 @Test fun everyCustomPointAndRemovedElementSurvivesExport(){
  val slot=base.copy(style="torque_rs",indicator="none",pointCount=6,scalePoints=listOf(0.0,10.0,35.0,60.0,90.0,100.0),showFace=false,showRim=false,showTicks=false,showNumbers=false,showValue=false,showStatus=false,showThemeLogo=false,showTrack=false,minorTicks=0,segmentCount=50)
  assertTrue(MeterCodec.valid(MeterSettings(listOf(slot))))
  assertEquals(MeterSettings(listOf(slot)),MeterCodec.decodeStrict(MeterCodec.encode(MeterSettings(listOf(slot)))))
 }
 @Test fun sixAutomaticPointsHaveTwentyDegreeSteps(){assertEquals(listOf(0.0,20.0,40.0,60.0,80.0,100.0),meterScaleValues(base.copy(pointCount=6),0.0,100.0))}
 @Test fun scaleRejectsDuplicateDescendingOutOfRangeAndNonFinitePoints(){
  listOf(listOf(0.0,0.0,100.0),listOf(20.0,10.0),listOf(-1.0,100.0),listOf(0.0,101.0),listOf(0.0,Double.NaN)).forEach{assertFalse(meterScaleValid(base.copy(scalePoints=it)))}
  assertFalse(meterScaleValid(base.copy(pointCount=1)));assertFalse(meterScaleValid(base.copy(segmentCount=101)))
 }
 @Test fun fourModesAreIndependentAcrossEveryCircularStyle(){
  listOf("arc","sport","torque_rs","rally","numbered","race_tacho").forEach{style->
   listOf("needle" to (true to false),"fill" to (false to true),"both" to (true to true),"none" to (false to false)).forEach{(mode,result)->val s=base.copy(style=style,indicator=mode);assertEquals(result.first,meterNeedleVisible(s));assertEquals(result.second,meterFillVisible(s))}
  }
 }
 @Test fun previousMeterExportsStillImport(){
  val array=JSONArray(MeterCodec.encode(MeterSettings(listOf(base))));val obj=array.getJSONObject(0)
  listOf("pointCount","minorTicks","segmentCount","scalePoints","showTicks","showNumbers","showValue","showFace","showRim","showTrack","showStatus","showThemeLogo").forEach{obj.remove(it)}
  assertEquals(base,MeterCodec.decodeStrict(array.toString()).slots.single())
 }
}
