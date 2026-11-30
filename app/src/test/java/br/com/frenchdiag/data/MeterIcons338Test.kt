package br.com.frenchdiag.data
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.json.JSONObject
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class MeterIcons338Test {
 @Test fun iconPresentationRoundTripsThroughCodecLayoutAndBackup(){
  val slots=MeterSettings(listOf(MeterSlot("05",showIcon=true,iconX=.25f,iconY=.75f,iconScale=1.5f),MeterSlot("TurboPress",showIcon=false)))
  assertEquals(slots,MeterCodec.decode(MeterCodec.encode(slots)))
  val layout=LayoutFileCodec.snapshot(DashboardState(meters=slots,selectionSaved=true,pinned=listOf("05")))
  assertEquals(layout,LayoutFileCodec.decode(LayoutFileCodec.encode(layout)))
  val backup=PersonalizationBackup(1L,listOf(layout))
  assertEquals(backup,PersonalizationBackupCodec.decode(PersonalizationBackupCodec.encode(backup)))
 }
 @Test fun legacyLayoutsWithoutIconFieldsStillLoadExistingDials(){
  val layout=LayoutFileCodec.snapshot(DashboardState(selectionSaved=true,pinned=listOf("05")))
  val json=JSONObject(LayoutFileCodec.encode(layout));val slots=json.getJSONArray("meters")
  for(i in 0 until slots.length())for(key in listOf("showIcon","iconX","iconY","iconScale"))slots.getJSONObject(i).remove(key)
  val restored=LayoutFileCodec.decode(json.toString())
  assertEquals(layout.meters,restored.meters)
 }
 @Test fun invalidIconCoordinatesAreRejected(){
  for(slot in listOf(MeterSlot("05",iconX=-1f),MeterSlot("05",iconY=Float.NaN),MeterSlot("05",iconScale=3f)))assertFalse(MeterCodec.valid(MeterSettings(listOf(slot))))
 }
}
