package br.com.frenchdiag.ui

import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class UnifiedAdvanceBoostTest {
    private val now=10000L
    private fun profile(name:String="MED17_4_2")=PsaCatalog(RuntimeEnvironment.getApplication()).profiles.first{it.name==name}
    private fun sample(values:List<Double> = listOf(-1.0,2.0,-4.0,3.0)):DashboardState {
        val p=profile()
        return DashboardState(connected=true,activeProfile=p,selectedProfile=p.name,pressureUnit="bar",readings=values.mapIndexed{i,v->"Cyl.${i+1}AdvCorr" to Reading(v,"$v",now-i*100L)}.toMap()+mapOf("TurboPress" to Reading(2400.0,"2400",now),"AtmosphPress" to Reading(1000.0,"1000",now)))
    }
    @Test fun oneValuePrioritizesLargestPositiveOtherwiseMostNegativeWithoutSumming(){
        for(values in listOf(listOf(-1.0,2.0,-4.0,3.0),listOf(-1.0,4.5,-2.25,3.0),listOf(.1,-2.25,1.5,0.0),listOf(-1.0,-2.25,-4.0,-3.0),listOf(1.0,2.0,3.0,4.5),listOf(-20.0,-30.0,.75,-1.0),listOf(0.0,-2.25,-4.0,0.0),listOf(0.0,0.0,0.0,0.0),listOf(-0.0,0.0,0.0,-0.0))){
            val s=sample(values);val actual=unifiedAdvanceReading(s,now)!!
            val expected=values.filter{it>0.0}.maxOrNull() ?: values.minOrNull()!!
            assertEquals(expected,actual.value!!,.00001)
            assertEquals(now-300,actual.time)
            val shown=meterReading(s,MeterSlot(UNIFIED_ADVANCE_KEY),now)
            assertEquals(actual.value!!,shown.value!!,0.0);assertEquals("°",shown.unit)
            assertEquals(-30.0,shown.min,0.0);assertEquals(30.0,shown.max,0.0)
        }
    }
    @Test fun missingExpiredFutureOrInvalidChannelsNeverBecomeAFalseZeroOrPartialMaximum(){
        val s=sample()
        val mutations=listOf(s.readings-"Cyl.4AdvCorr",s.readings+("Cyl.4AdvCorr" to Reading(3.0,"3",1L)),s.readings+("Cyl.4AdvCorr" to Reading(3.0,"3",now+1)),s.readings+("Cyl.4AdvCorr" to Reading(Double.NaN,"invalid",now)))
        mutations.forEach{readings->val state=s.copy(readings=readings);assertNull(unifiedAdvanceReading(state,now));assertEquals("—",meterReading(state,MeterSlot(UNIFIED_ADVANCE_KEY),now).text)}
        assertNull(unifiedAdvanceReading(s.copy(connected=false),now))
        assertNull(unifiedAdvanceReading(s,now+ReadingFreshness.NORMAL_MS+1))
    }
    @Test fun discoversThreeToSixCylindersAndExcludesActualAdvanceChannels(){
        val first=profile().usable.first{it.label=="Cyl.1AdvCorr"}
        for(count in listOf(3,6)){
            val params=(1..count).map{first.copy(label="Cyl.${it}AdvCorr")}+first.copy(label="Cyl.1Adv")
            val p=PsaProfile("TEST",0,params)
            val readings=params.associate{it.label to Reading(if(it.label=="Cyl.1Adv")99.0 else -it.label.substringAfter('.').substringBefore("Adv").toDouble(),"",now)}
            val s=DashboardState(connected=true,activeProfile=p,selectedProfile=p.name,readings=readings)
            assertEquals(count,advanceCorrectionParameters(s).size);assertEquals(-count.toDouble(),unifiedAdvanceReading(s,now)!!.value!!,.00001)
        }
        assertTrue(syntheticMeterParameters(DashboardState()).isEmpty())
    }
    @Test fun prioritizesAllCylindersAndAtmosphereWithoutSendingASyntheticPid(){
        val s=sample().copy(fullShiftVisible=true,meters=MeterSettings(listOf(MeterSlot(UNIFIED_ADVANCE_KEY),MeterSlot("TurboPress"))))
        val keys=pollingPriority(s,emptySet())
        assertTrue(keys.containsAll(listOf("Cyl.1AdvCorr","Cyl.2AdvCorr","Cyl.3AdvCorr","Cyl.4AdvCorr","TurboPress","AtmosphPress")))
        assertFalse(keys.contains(UNIFIED_ADVANCE_KEY))
        assertFalse(pollingPriority(s.copy(fullShiftVisible=false),emptySet()).contains("Cyl.1AdvCorr"))
    }
    @Test fun boostAlwaysSubtractsAtmosphereOnceAndVacuumOnlyChangesNegativeDisplay(){
        val s=sample();val plain=MeterSlot("TurboPress");val vacuum=plain.copy(showVacuum=true)
        assertEquals(1.4,meterReading(s,plain,now).value!!,.000001)
        assertEquals(1.4,meterReading(s,vacuum,now).value!!,.000001)
        assertEquals(0.0,meterReading(s,plain,now).min,0.0);assertEquals(-1.0,meterReading(s,vacuum,now).min,0.0)
        val idle=s.copy(readings=s.readings+("TurboPress" to Reading(500.0,"500",now)))
        assertEquals(0.0,meterReading(idle,plain,now).value!!,0.0)
        assertEquals(-.5,meterReading(idle,vacuum,now).value!!,.000001)
        val altitude=s.copy(readings=s.readings+("AtmosphPress" to Reading(850.0,"850",now)))
        assertEquals(1.55,meterReading(altitude,plain,now).value!!,.000001)
    }
    @Test fun profileLabelCaseUnitConversionAndRequestedBoostUseTheSameReference(){
        val p=profile("MED17_4_4")
        val s=sample().copy(activeProfile=p,selectedProfile=p.name,readings=mapOf("Turbopress" to Reading(2400.0,"2400",now),"AtmosphPress" to Reading(1000.0,"1000",now),"TurboInstr" to Reading(2600.0,"2600",now)))
        assertEquals(1.4,meterReading(s,MeterSlot("TurboPress"),now).value!!,.00001)
        assertEquals(1.6,meterReading(s,MeterSlot("TurboInstr"),now).value!!,.00001)
        assertEquals(140.0,meterReading(s.copy(pressureUnit="kPa"),MeterSlot("Turbopress"),now).value!!,.00001)
        assertNull(meterReading(s.copy(readings=s.readings-"Turbopress"),MeterSlot("TurboPress"),now).value)
    }
    @Test fun aggregateChoiceAndPositionSurviveLayoutAndBackupRoundTrips(){
        val slot=MeterSlot(UNIFIED_ADVANCE_KEY,style="sport",portraitPlacement=MeterPlacement(.2f,.4f,.5f,.5f))
        val saved=LayoutFileCodec.snapshot(sample().copy(meters=MeterSettings(listOf(slot))))
        assertEquals(slot,LayoutFileCodec.decode(LayoutFileCodec.encode(saved)).meters.slots.single())
        val backup=PersonalizationBackup(1794564000000L,listOf(saved))
        assertEquals(slot,PersonalizationBackupCodec.decode(PersonalizationBackupCodec.encode(backup)).layouts.single().meters.slots.single())
    }
}
