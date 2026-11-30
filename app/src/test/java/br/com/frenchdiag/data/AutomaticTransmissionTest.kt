package br.com.frenchdiag.data

import org.junit.Assert.*
import org.junit.Test

class AutomaticTransmissionTest {
    private val gear=PsaParam("GearB","","22D409","",8,10,"integer","icontext",1.0,15,0,0,mapOf(0 to "N",7 to "R"),0,0,1)
    private val base=PsaProfile("MED17_4_4v2",0,listOf(gear))
    @Test fun selectorIsOptionalAndSeparateFromEngagedGear(){
        assertEquals(base,AutomaticTransmission.withSelector(base,false))
        val augmented=AutomaticTransmission.withSelector(base,true)
        assertEquals(listOf("AutoSelector","GearB"),augmented.usable.map{it.label})
        assertEquals(gear,augmented.usable.last())
        assertEquals(listOf("AutoSelector","GearB"),AutomaticTransmission.pinned(listOf("GearB"),augmented,true))
        assertEquals(listOf("Other"),AutomaticTransmission.pinned(listOf("Other"),augmented,true))
    }
    @Test fun selectorSupportsDeclaredPrndCodesWithoutGuessingFromGearNumber(){
        val p=AutomaticTransmission.withSelector(base,true).usable.first()
        listOf("00" to "P","01" to "R","02" to "N","03" to "D","06" to "M").forEach{(value,text)->
            assertEquals(text,TelemetryCompatibility.decode(base.name,p,"0462D4E7$value",1000)!!.display)
            assertEquals(text,TelemetryCompatibility.decode(base.name,p,"0562D4E700$value",1000)!!.display)
        }
        assertNull(TelemetryCompatibility.decode(base.name,p,"0462D40903",1000))
        assertNull(TelemetryCompatibility.decode(base.name,p,"0362D4E7",1000))
        assertNull(TelemetryCompatibility.decode(base.name,p,"0462D4E704",1000)!!.value)
    }
    @Test fun unrelatedProfilesAreNotProbedAndUnsupportedDidCanBeDisabled(){
        val other=base.copy(name="OTHER");assertEquals(other,AutomaticTransmission.withSelector(other,true))
        assertTrue(AutomaticTransmission.unsupported("7F2231"));assertTrue(AutomaticTransmission.unsupported("037F2231"))
        assertFalse(AutomaticTransmission.unsupported("7F2278"));assertFalse(AutomaticTransmission.unsupported("NO DATA"))
    }
    @Test fun recognitionRequiresFreshPrndFromASelectorNotAnEngagedGearNumber(){
        val profile=AutomaticTransmission.withSelector(base)
        fun reading(value:Double?,display:String,time:Long=1000)=mapOf("AutoSelector" to Reading(value,display,time))
        assertFalse(AutomaticTransmission.recognized(profile,mapOf("GearB" to Reading(3.0,"3",1000)),1000))
        assertFalse(AutomaticTransmission.recognized(profile,reading(null,"—"),1000))
        assertTrue(AutomaticTransmission.recognized(profile,reading(6.0,"M"),1000))
        assertFalse(AutomaticTransmission.recognized(profile,reading(0.0,"P"),61000))
        assertTrue(AutomaticTransmission.recognized(profile,reading(0.0,"P"),1000))
        assertTrue(AutomaticTransmission.recognized(profile,reading(1.0,"R"),1000))
        assertTrue(AutomaticTransmission.recognized(profile,reading(2.0,"N"),1000))
        assertTrue(AutomaticTransmission.recognized(profile,reading(3.0,"D"),1000))
    }
    @Test fun sharedEngineGearNeutralAndReverseCannotDistinguishManualFromAutomatic(){
        val param=gear.copy(label="Gear",enums=mapOf(0 to "N",8 to "D",9 to "R",10 to "P"));val profile=base.copy(parameters=listOf(param))
        fun detected(value:Double,text:String)=AutomaticTransmission.recognized(profile,mapOf("Gear" to Reading(value,text,1000)),1000)
        assertFalse(detected(0.0,"N"));assertFalse(detected(9.0,"R"));assertFalse(detected(3.0,"3"))
        assertTrue(detected(8.0,"D"));assertTrue(detected(10.0,"P"))
    }

}
