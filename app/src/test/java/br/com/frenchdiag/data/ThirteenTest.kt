package br.com.frenchdiag.data
import org.junit.Test
import org.junit.Assert.*
class ThirteenTest {
 @Test fun orientationSharesSelectionAndOnlyUsesChosenColumnCounts(){
  val panel=PanelConfig(columns=3,styles=mapOf("Revs" to "text"),landscape=PanelConfig(columns=8),landscapePinned=listOf("Other"),landscapeFormats=mapOf("Other" to "progress"))
  val s=DashboardState(panel=panel,pinned=listOf("Battery","Revs"),selectionSaved=true,formats=mapOf("Revs" to "text"))
  val l=s.forPanelOrientation(true);assertEquals(s.pinned,l.pinned);assertEquals(s.formats,l.formats);assertEquals(s.panel.styles,l.panel.styles);assertEquals(8,l.panel.columns)
  assertEquals(3,s.forPanelOrientation(false).panel.columns)
  assertEquals(3,s.copy(panel=panel.copy(landscape=null)).forPanelOrientation(true).panel.columns)
 }
 @Test fun unitsConvertOnlyCompatibleDimensionsAndPersistIndependently(){
  assertEquals(32.0,ParameterUnits.convert(0.0,"°C","°F").first,0.0)
  assertEquals(1.0,ParameterUnits.convert(1000.0,"mbar","bar").first,0.00001)
  assertEquals(62.1371192,ParameterUnits.convert(100.0,"km/h","mph").first,0.00001)
  assertEquals(10.0,ParameterUnits.convert(10.0,"°C","bar").first,0.0)
  val p=PanelConfig(unitOverrides=mapOf("TurboPress" to "bar","FuelPress" to "psi"))
  assertEquals(p,PanelCodec.decode(PanelCodec.encode(p)))
 }
 @Test fun failedFramesKeepRecentSamplesWithoutMakingThemFresh(){
  val old=Reading(1200.0,"1200",1000);val missing=Reading(null,"—",2000)
  assertEquals(old,mergeTelemetry(mapOf("Revs" to old),mapOf("Revs" to missing),2000)["Revs"])
  assertEquals(missing,mergeTelemetry(mapOf("Revs" to old),mapOf("Revs" to missing),17000)["Revs"])
  assertEquals(old,mergeTelemetry(mapOf("P_FLpressure" to old),mapOf("P_FLpressure" to missing),40000)["P_FLpressure"])
 }
 @Test fun singleTapRevealsBarsButScrollingAndLongPressDoNot(){
  val t=br.com.frenchdiag.ui.TapGestureTracker(8f)
  assertFalse(t.observe(0,10f,10f,100));assertTrue(t.observe(1,12f,12f,200));assertFalse(t.observe(1,12f,12f,220))
  t.observe(0,10f,10f,300);t.observe(2,10f,30f,350);assertFalse(t.observe(1,10f,10f,400))
  t.observe(0,10f,10f,500);assertFalse(t.observe(1,10f,10f,1100))
 }
 @Test fun iconBackgroundIsLightByDefaultAndDarkChoicePersists(){
  assertFalse(AppearanceCodec.decode(null).iconDark)
  val dark=AppAppearance(iconDark=true);assertEquals(dark,AppearanceCodec.decode(AppearanceCodec.encode(dark)))
 }
}
