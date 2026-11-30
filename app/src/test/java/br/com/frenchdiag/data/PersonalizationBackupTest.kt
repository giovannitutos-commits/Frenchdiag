package br.com.frenchdiag.data

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import org.json.JSONObject
import org.json.JSONArray

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class PersonalizationBackupTest {
    private fun sample()=PersonalizationBackup(1794564000000L,listOf(
        LayoutFileCodec.snapshot(DashboardState(selectionSaved=true,pinned=listOf("0C"),meters=MeterSettings(List(3){MeterSlot("0C",style="sport")}))),
        LayoutFileCodec.snapshot(DashboardState(selectedProfile="MED17_4_2",selectionSaved=true,pinned=emptyList()))))
    private fun rejected(action:()->Unit){try{action();fail("Expected rejection")}catch(_:IllegalArgumentException){}catch(_:org.json.JSONException){}catch(_:java.nio.charset.CharacterCodingException){}}
    @Test fun allProfilesAndSportCustomizationRoundTrip(){
        val source=sample()
        assertEquals(source,PersonalizationBackupCodec.read(PersonalizationBackupCodec.encode(source).byteInputStream()))
        assertEquals("sport",source.layouts.first().meters.slots.first().style)
    }
    @Test fun nestedInvalidLayoutCannotSilentlyRestoreDefaults(){
        val j=JSONObject(PersonalizationBackupCodec.encode(sample()))
        j.getJSONArray("layouts").getJSONObject(1).getJSONArray("meters").getJSONObject(0).put("style","invalid")
        rejected{PersonalizationBackupCodec.decode(j.toString())}
    }
    @Test fun duplicateProfilesUnknownVersionAndTruncatedDataAreRejected(){
        val raw=PersonalizationBackupCodec.encode(sample())
        val j=JSONObject(raw);j.getJSONArray("layouts").put(j.getJSONArray("layouts").getJSONObject(0))
        rejected{PersonalizationBackupCodec.decode(j.toString())}
        rejected{PersonalizationBackupCodec.decode(JSONObject(raw).put("version",2).toString())}
        rejected{PersonalizationBackupCodec.decode(raw.dropLast(5))}
        rejected{PersonalizationBackupCodec.decode(JSONObject(raw).put("layouts",JSONArray()).toString())}
    }
    @Test fun oversizedAndInvalidUtf8FilesAreRejected(){
        rejected{PersonalizationBackupCodec.read(ByteArray(PersonalizationBackupCodec.MAX_BYTES+1){32}.inputStream())}
        rejected{PersonalizationBackupCodec.read(byteArrayOf(0xC3.toByte(),0x28).inputStream())}
        rejected{PersonalizationBackupCodec.decode("[".repeat(30)+"]".repeat(30))}
    }
    @Test fun unsupportedProfileLeavesEveryLayoutAndPreferenceUntouched(){
        val app=RuntimeEnvironment.getApplication();val prefs=app.getSharedPreferences("settings",0)
        prefs.edit().clear().commit();val model=DashboardModel(app)
        try{
            model.configureProfile("OBD-II",0,"CAN")
            val before=model.savedLayout();val stored=prefs.all.toMap()
            rejected{model.restorePersonalizationBackup(sample().copy(layouts=listOf(before.copy(theme="Claro"),before.copy(profile="UNKNOWN_ECU"))))}
            assertEquals(before,model.savedLayout());assertEquals(stored,prefs.all)
        }finally{model.stop()}
    }
    @Test fun restorePersistsAllProfilesAndKeepsConnection(){
        val app=RuntimeEnvironment.getApplication();val prefs=app.getSharedPreferences("settings",0)
        prefs.edit().clear().commit();val model=DashboardModel(app)
        try{
            model.configureProfile("OBD-II",0,"CAN");model.saveSettings("Escuro",false,"keep-host","35000",1000,false)
            model.restorePersonalizationBackup(sample())
            assertEquals("keep-host",model.state.value.wifiHost)
            assertEquals("sport",model.state.value.meters.slots.first().style)
            assertTrue(prefs.contains("meters_MED17_4_2"))
            assertEquals(setOf("OBD-II","MED17_4_2"),model.personalizationBackup().layouts.map{it.profile}.toSet())
        }finally{model.stop()}
    }
}
