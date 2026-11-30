package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class ShiftSizeLayoutTest {
 @Test fun layoutRoundTripPreservesCompactSizingAndLegacyDefaults(){
  val original=ShiftSettings(enabled=true,scale=.7f,widthPercent=40,compact=true)
  val encoded=LayoutFileCodec.encode(LayoutFileCodec.snapshot(DashboardState(shift=original)))
  assertEquals(original,LayoutFileCodec.decode(encoded).shift)
  val legacy=org.json.JSONObject(encoded)
  legacy.getJSONObject("shift").apply{remove("scale");remove("widthPercent");remove("compact")}
  val restored=LayoutFileCodec.decode(legacy.toString()).shift
  assertEquals(1f,restored.scale);assertEquals(100,restored.widthPercent);assertFalse(restored.compact)
 }
 @Test fun invalidScaleIsRejected(){
  val encoded=org.json.JSONObject(LayoutFileCodec.encode(LayoutFileCodec.snapshot(DashboardState())))
  encoded.getJSONObject("shift").put("scale",8)
  assertThrows(IllegalArgumentException::class.java){LayoutFileCodec.decode(encoded.toString())}
 }
}
