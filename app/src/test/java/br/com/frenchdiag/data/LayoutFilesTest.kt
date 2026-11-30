package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import org.json.JSONObject
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class LayoutFilesTest {
 private fun sample()=LayoutFileCodec.snapshot(DashboardState(selectedProfile="OBD-II",selectionSaved=true,pinned=listOf("0C","05"),formats=mapOf("05" to "text"),
  panel=PanelConfig(columns=3,landscape=PanelConfig(columns=12),spans=mapOf("0C" to 2),unitOverrides=mapOf("05" to "°F"),alarms=mapOf("05" to AlarmRule(true,105.0,soundUri="builtin:double"))),appearance=AppAppearance(accent="BLUE"),graphKeys=listOf("05")))
 @Test fun fileRoundTripPreservesBothOrientationsAndIndividualPresentation(){val s=sample();val restored=LayoutFileCodec.read(LayoutFileCodec.encode(s).byteInputStream());assertEquals(s,restored);assertEquals(12,restored.panel.landscape!!.columns);assertEquals(2,restored.panel.spans["0C"])}
 @Test fun carFavoritesRoundTripAndOldBackupsRemainCompatible(){
  val source=sample().copy(carFavorites=listOf("05","0C"))
  assertEquals(source,LayoutFileCodec.decode(LayoutFileCodec.encode(source)))
  assertNull(LayoutFileCodec.decode(LayoutFileCodec.encode(sample())).carFavorites)
  val app=RuntimeEnvironment.getApplication();val model=DashboardModel(app)
  try{model.configureProfile("OBD-II",0,"CAN");model.applySavedLayout(source);assertEquals(source.carFavorites,CarFavorites.load(app,model.state.value));assertEquals(source.carFavorites,model.savedLayout().carFavorites)}finally{model.stop()}
 }
 @Test fun oldHyperosAndGlassLayoutsImportAsExpressive(){
  listOf("HYPEROS","GLASS").forEach{style->
   val j=JSONObject(LayoutFileCodec.encode(sample()));j.getJSONObject("appearance").put("dockStyle",style)
   val restored=LayoutFileCodec.decode(j.toString())
   assertEquals("EXPRESSIVE",restored.appearance.effectiveDockStyle)
   assertEquals(sample().pinned,restored.pinned)
  }
 }
 @Test fun oldCircularButtonsAreDisabledAndDockOpacitySurvivesImport(){
  val j=JSONObject(LayoutFileCodec.encode(sample()))
  j.getJSONObject("appearance").put("circularHeader",true).apply{remove("dockOpacity");remove("dockTranslucent")}
  val restored=LayoutFileCodec.decode(j.toString())
  assertFalse(restored.appearance.circularHeader)
  assertEquals(.72f,restored.appearance.dockOpacity)
  assertTrue(restored.appearance.dockTranslucent)
  val custom=sample().copy(appearance=sample().appearance.copy(dockOpacity=.35f,dockTranslucent=false))
  assertEquals(custom,LayoutFileCodec.decode(LayoutFileCodec.encode(custom)))
 }
 @Test fun originalPsaFormatsRoundTrip(){val profile=PsaCatalog(RuntimeEnvironment.getApplication()).profiles.first{it.name=="MED17_4_2"};val source=DashboardState(selectedProfile=profile.name,activeProfile=profile,formats=profile.usable.associate{it.label to it.style});val saved=LayoutFileCodec.snapshot(source);assertEquals(saved,LayoutFileCodec.decode(LayoutFileCodec.encode(saved)))}
 @Test fun invalidFilesCannotSilentlyBecomeDefaultLayouts(){
  val text=LayoutFileCodec.encode(sample());val bad=listOf("bad",JSONObject(text).put("version",2).toString(),JSONObject(text).put("format","other").toString(),JSONObject(text).apply{getJSONObject("panel").put("columns",0)}.toString(),"[".repeat(30)+"]".repeat(30))
  bad.forEach{try{LayoutFileCodec.decode(it);fail("Expected rejection")}catch(_:IllegalArgumentException){}catch(_:org.json.JSONException){}}
 }
 @Test fun hugeAndBinaryFilesAreRejected(){listOf(ByteArray(LayoutFileCodec.MAX_BYTES+1){32},byteArrayOf(0xAC.toByte(),0xED.toByte(),0,5)).forEach{try{LayoutFileCodec.read(it.inputStream());fail("Expected rejection")}catch(_:Exception){}}}
 @Test fun backupExcludesConnectionAndCustomSoundLocations(){val source=DashboardState(selectionSaved=true,pinned=listOf("0C"),wifiHost="private-adapter.local",autoTarget=AutoTarget("wifi",host="secret-address",port=1234),panel=PanelConfig(alarms=mapOf("05" to AlarmRule(soundUri="https://private/audio"))),fullShift=FullShiftSettings(soundUri="content://private/audio"));val raw=LayoutFileCodec.encode(LayoutFileCodec.snapshot(source));assertFalse(raw.contains("private"));assertFalse(raw.contains("secret-address"));assertFalse(raw.contains("autoTarget"));assertFalse(raw.contains("wifiHost"))}
 @Test fun importingUsesOneProfileAndDoesNotChangeConnectionSettings(){
  val app=RuntimeEnvironment.getApplication();app.getSharedPreferences("settings",0).edit().clear().commit();val model=DashboardModel(app)
  try{model.configureProfile("OBD-II",0,"CAN");model.setReconnectOnLoss(false);model.saveSettings("Escuro",false,"keep-host","35000",1000,false);val target=sample();model.applySavedLayout(target);assertEquals(target.panel,model.state.value.panel);assertEquals(target.pinned,model.state.value.pinned);assertEquals("keep-host",model.state.value.wifiHost);assertFalse(model.state.value.reconnectOnLoss)
   val before=model.savedLayout();try{model.applySavedLayout(target.copy(profile="MED17_4_2"));fail("Expected profile check")}catch(_:IllegalArgumentException){};assertEquals(before,model.savedLayout())
   val reloaded=DashboardModel(app);assertEquals(target.panel,reloaded.state.value.panel);assertEquals(target.pinned,reloaded.state.value.pinned);assertEquals(target.formats,reloaded.state.value.formats);reloaded.stop()
  }finally{model.stop()}
 }
 private fun legacyJson(panel:PanelConfig):JSONObject {
  val j=JSONObject(LayoutFileCodec.encode(sample().copy(panel=panel)))
  fun remove(p:JSONObject){p.remove("sizeLocks");p.optJSONObject("landscape")?.let{remove(it)}}
  remove(j.getJSONObject("panel"));return j
 }
 @Test fun oldLayoutsStillLoadAndTheirIndividualSizesAreProtected(){
  val j=legacyJson(sample().panel.copy(textSizes=mapOf("0C" to 28)))
  val panel=LayoutFileCodec.decode(j.toString()).panel
  assertTrue("0C" in panel.sizeLocks);assertEquals(28,panel.withGlobalValueSize(36).valueSize("0C"))
  assertEquals(12,panel.landscape!!.columns)
 }
 @Test fun lockAndIndividualWidthSurviveExportAndImport(){
  val s=sample().copy(panel=sample().panel.withIndividualValueSize("0C",32).withIndividualSpan("0C",2))
  assertEquals(s,LayoutFileCodec.decode(LayoutFileCodec.encode(s)))
 }
 @Test fun migratingAnOldLayoutDoesNotAcceptInvalidColumnCounts(){
  val j=legacyJson(sample().panel);j.getJSONObject("panel").put("columns",0)
  try{LayoutFileCodec.decode(j.toString());fail("Invalid old panel must still be rejected")}catch(_:IllegalArgumentException){}
 }

}
