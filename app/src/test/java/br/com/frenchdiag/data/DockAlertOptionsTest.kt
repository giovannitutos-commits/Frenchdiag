package br.com.frenchdiag.data

import org.json.JSONObject
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class DockAlertOptionsTest {
 @Test fun oldAppearanceKeepsItsNavigationAndAllFourStylesPersist(){
  assertEquals("EXPRESSIVE",AppearanceCodec.decode("{}").effectiveDockStyle)
  assertEquals("CLASSIC",AppearanceCodec.decode("""{"dockCompact":false}""").effectiveDockStyle)
  for(style in AppearanceCodec.dockStyles){
   val a=AppAppearance(dockStyle=style,dockCompact=style!="CLASSIC",circularHeader=false,headerGradient=true)
   assertEquals(a,AppearanceCodec.decode(AppearanceCodec.encode(a)))
   assertEquals(style!="CLASSIC",a.floatingDock)
  }
  assertEquals("EXPRESSIVE",AppearanceCodec.decode("""{"dockStyle":"unknown"}""").effectiveDockStyle)
 }
 @Test fun alarmStyleSurvivesPanelAndPortableLayoutAndOldBackupsRemainReadable(){
  val rule=AlarmRule(enabled=true,limit=100.0,visualStyle="BORDER",borderBands=AlarmBorderBands(70.0,100.0,"#112233","#445566","#778899"))
  val state=DashboardState(panel=PanelConfig(alarms=mapOf("05" to rule)),appearance=AppAppearance(dockStyle="HYPEROS",circularHeader=true,headerGradient=true))
  val layout=LayoutFileCodec.snapshot(state)
  val text=LayoutFileCodec.encode(layout)
  val loaded=LayoutFileCodec.decode(text)
  assertEquals(rule,loaded.panel.alarms["05"])
  assertEquals("EXPRESSIVE",loaded.appearance.effectiveDockStyle)
  val backup=PersonalizationBackupCodec.decode(PersonalizationBackupCodec.encode(PersonalizationBackup(1000,listOf(layout))))
  assertEquals(rule,backup.layouts.single().panel.alarms["05"])
  val old=JSONObject(text);val a=old.getJSONObject("appearance");listOf("dockStyle","circularHeader","headerGradient").forEach{a.remove(it)}
  val oldAlarm=old.getJSONObject("panel").getJSONObject("alarms").getJSONObject("05");listOf("visualStyle","borderColor","borderBands").forEach{oldAlarm.remove(it)}
  val migrated=LayoutFileCodec.decode(old.toString())
  assertEquals("MESSAGE",migrated.panel.alarms.getValue("05").visualStyle)
  assertEquals("EXPRESSIVE",migrated.appearance.effectiveDockStyle)
 }
 @Test fun borderRespectsFreshnessConnectionModeAndHysteresis(){
  val rule=AlarmRule(enabled=true,limit=100.0,hysteresis=5.0,visualStyle="BORDER")
  val s=DashboardState(connected=true,panel=PanelConfig(alarms=mapOf("05" to rule)),readings=mapOf("05" to Reading(110.0,"110",1000)))
  assertTrue(parameterBorderAlarm("05",s,1100))
  assertFalse(parameterBorderAlarm("05",s.copy(connected=false),1100))
  assertFalse(parameterBorderAlarm("05",s,100000))
  assertFalse(parameterBorderAlarm("05",s.copy(panel=s.panel.copy(alarms=mapOf("05" to rule.copy(visualStyle="MESSAGE")))),1100))
  assertFalse(parameterBorderAlarm("05",s.copy(panel=s.panel.copy(alarms=mapOf("05" to rule.copy(visual=false)))),1100))
  val event=AlarmEvent("a","OBD-II",false,"05","°C",false,100.0,1,1,0,110.0,110.0,98.0)
  val inMargin=s.copy(readings=mapOf("05" to Reading(98.0,"98",1000)),alarmEvents=listOf(event))
  assertTrue(parameterBorderAlarm("05",inMargin,1100))
  assertFalse(parameterBorderAlarm("05",inMargin.copy(readings=mapOf("05" to Reading(94.0,"94",1000))),1100))
 }
 @Test fun userChoosesEachBandColorAndBoundariesAndInvalidSamplesRemainNeutral(){
  val bands=AlarmBorderBands(70.0,100.0,"#112233","#445566","#778899")
  val rule=AlarmRule(enabled=true,visualStyle="BORDER",borderBands=bands)
  val s=DashboardState(connected=true,panel=PanelConfig(alarms=mapOf("05" to rule)))
  for((value,color) in listOf(69.0 to "#112233",70.0 to "#445566",85.0 to "#445566",100.0 to "#445566",101.0 to "#778899")){
   val live=s.copy(readings=mapOf("05" to Reading(value,"$value",1000)))
   assertEquals(color,parameterBorderColor("05",live,1100))
   assertNull(parameterBorderColor("05",live,100000))
   assertNull(parameterBorderColor("05",live.copy(connected=false),1100))
  }
  assertNull(parameterBorderColor("05",s.copy(readings=mapOf("05" to Reading(Double.NaN,"",1000))),1100))
  assertEquals(rule,PanelCodec.decode(PanelCodec.encode(s.panel)).alarms["05"])
  assertFalse(AlarmBorderBandsCodec.valid(bands.copy(low=100.0)))
  assertFalse(AlarmBorderBandsCodec.valid(bands.copy(highColor="bad")))
 }

}
