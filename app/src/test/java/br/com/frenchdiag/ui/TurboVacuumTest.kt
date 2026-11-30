package br.com.frenchdiag.ui

import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class TurboVacuumTest {
    private val now=10000L
    private fun sample():DashboardState {
        val profile=PsaCatalog(RuntimeEnvironment.getApplication()).profiles.first{it.name=="MED17_4_2"}
        return DashboardState(connected=true,activeProfile=profile,selectedProfile=profile.name,pressureUnit="bar",
            readings=mapOf("TurboPress" to Reading(500.0,"500",now),"AtmosphPress" to Reading(1000.0,"1000",now)))
    }
    @Test fun homePressureSubtractsAtmosphereAndRetainsNegativeValues(){
        val state=sample()
        val p=panelParameters(state).first{it.label=="TurboPress"}
        for((absolute,expected) in listOf(500.0 to -500.0,1000.0 to 0.0,2400.0 to 1400.0)){
            val raw=Reading(absolute,absolute.toString(),now)
            assertEquals(expected,panelRelativePressure(p,raw,state,now)!!.value!!,.000001)
            assertEquals(absolute,raw.value!!,0.0)
        }
        assertNull(panelRelativePressure(p,null,state,now))
        assertNull(panelRelativePressure(p,state.readings[p.label],state.copy(connected=false),now))
        assertEquals(-513.25,panelRelativePressure(p,state.readings[p.label],state.copy(readings=state.readings-"AtmosphPress"),now)!!.value!!,.000001)
    }
    @Test fun absoluteTurboBecomesVacuumAndPositiveBoostAroundZero(){
        val slot=MeterSlot("TurboPress",showVacuum=true)
        val s=sample();val vacuum=meterReading(s,slot,now)
        assertEquals(-.5,vacuum.value!!,.000001);assertEquals(-1.0,vacuum.min,.000001);assertEquals(2.0,vacuum.max,.000001)
        assertEquals("bar",vacuum.unit);assertTrue(vacuum.note.isEmpty())
        val zero=meterReading(s.copy(readings=s.readings+("TurboPress" to Reading(1000.0,"1000",now))),slot,now)
        assertEquals(0.0,zero.value!!,.000001)
        val boost=meterReading(s.copy(readings=s.readings+("TurboPress" to Reading(2400.0,"2400",now))),slot,now)
        assertEquals(1.4,boost.value!!,.000001)
        assertEquals(0.0,meterReading(s,slot.copy(showVacuum=false),now).value!!,.000001)
    }
    @Test fun missingOrStaleAtmosphereUsesExplicitConfiguredReference(){
        val s=sample();val slot=MeterSlot("TurboPress",showVacuum=true,vacuumReferenceMbar=900.0)
        for(readings in listOf(s.readings-"AtmosphPress",s.readings+("AtmosphPress" to Reading(1000.0,"1000",1L)))){
            val reading=meterReading(s.copy(readings=readings),slot,now)
            assertEquals(-.4,reading.value!!,.000001);assertTrue(reading.note.isEmpty())
        }
    }
    @Test fun missingBoostNeverBecomesArtificialVacuum(){
        val s=sample();val slot=MeterSlot("TurboPress",showVacuum=true)
        assertNull(meterReading(s.copy(connected=false),slot,now).value)
        assertNull(meterReading(s.copy(readings=s.readings-"TurboPress"),slot,now).value)
        assertNull(meterReading(s,slot,now+ReadingFreshness.NORMAL_MS+1).value)
    }
    @Test fun vacuumSettingsSurviveLayoutsAndBackupsAndOldLayoutsKeepVacuumOff(){
        val slot=MeterSlot("TurboPress",showVacuum=true,vacuumReferenceMbar=980.0,style="sport")
        val settings=MeterSettings(listOf(MeterSlot("Revs"),slot,MeterSlot("Coolant")))
        assertEquals(settings,MeterCodec.decode(MeterCodec.encode(settings)))
        val saved=LayoutFileCodec.snapshot(sample().copy(meters=settings))
        assertEquals(settings,LayoutFileCodec.decode(LayoutFileCodec.encode(saved)).meters)
        val backup=PersonalizationBackup(1794564000000L,listOf(saved))
        assertEquals(backup,PersonalizationBackupCodec.decode(PersonalizationBackupCodec.encode(backup)))
        val old=org.json.JSONArray(MeterCodec.encode(settings));for(i in 0 until old.length()){old.getJSONObject(i).remove("showVacuum");old.getJSONObject(i).remove("vacuumReferenceMbar")}
        assertFalse(MeterCodec.decode(old.toString()).slots.any{it.showVacuum})
        assertFalse(MeterCodec.valid(MeterSettings(List(3){MeterSlot("Revs",showVacuum=true)})))
    }
    @Test fun kPaSensorAndBarometricObdParameterConvertConsistently(){
        val s=DashboardState(connected=true,pressureUnit="bar",readings=mapOf("0B" to Reading(40.0,"40",now),"33" to Reading(100.0,"100",now)))
        assertEquals(-.6,meterReading(s,MeterSlot("0B",showVacuum=true),now).value!!,.000001)
    }
    @Test fun homeAtmosphereIsScheduledOncePerSecondOnlyForVisiblePressures(){
        val s=sample()
        assertFalse("AtmosphPress" in panelPressureDependencies(s,setOf("TurboPress"),now))
        assertTrue("AtmosphPress" in panelPressureDependencies(s,setOf("TurboPress"),now+1000))
        assertTrue(panelPressureDependencies(s,setOf("Coolant"),now+1000).isEmpty())
    }

}
