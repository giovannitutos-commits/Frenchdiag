package br.com.frenchdiag.data

import org.junit.Assert.*
import org.junit.Test

class TelemetryCompatibilityTest {
    private fun advance(cylinder:Int)=PsaParam("Cyl.${cylinder}Adv","","22D60${('A'.code+cylinder-1).toChar()}","°",8,12,"integer","icontext",.375,180,-36,0,emptyMap(),0,0,1)
    @Test fun allFourV2AdvancesAcceptACompleteOneByteReply(){
        listOf("60" to 0.0,"70" to 6.0,"80" to 12.0,"90" to 18.0).forEachIndexed{i,(raw,value)->val p=advance(i+1);val canonical=PsaDecoder.canonical("62${p.command.drop(2)}$raw",p.command)!!
            assertEquals(value,TelemetryCompatibility.decode("MED17_4_4v2",p,canonical,1000)!!.value!!,.001)}
    }
    @Test fun declaredTwoByteFormatRemainsUnchanged(){val p=advance(1);assertEquals(72.0,TelemetryCompatibility.decode("MED17_4_4v2",p,"0562D60A0120",1000)!!.value!!,.001)}
    @Test fun compatibilityIsRestrictedToExactProfileDidLabelAndFormula(){
        val p=advance(1);val raw="0462D60A70"
        assertNull(TelemetryCompatibility.decode("OTHER",p,raw,1000))
        assertNull(TelemetryCompatibility.decode("MED17_4_4v2",p.copy(label="Other"),raw,1000))
        assertNull(TelemetryCompatibility.decode("MED17_4_4v2",p.copy(scale=1.0),raw,1000))
        assertNull(TelemetryCompatibility.decode("MED17_4_4v2",p,"0462D60B70",1000))
        assertNull(TelemetryCompatibility.decode("MED17_4_4v2",p,"0362D60A",1000))
    }
    @Test fun counterExcludesUnknownStaleAndUnrequestedReadingsButKeepsGenuineZero(){
        val a=advance(1);val b=advance(2);val profile=PsaProfile("MED17_4_4v2",0,listOf(a,b))
        assertEquals(1,TelemetryCoverage.validCount(profile,mapOf(a.label to Reading(0.0,"0",1000),b.label to Reading(null,"—",1000),"Other" to Reading(1.0,"1",1000)),1000))
        assertEquals(0,TelemetryCoverage.validCount(profile,mapOf(a.label to Reading(6.0,"6",1000)),61000))
        assertEquals(2,TelemetryCoverage.total(profile))
    }
}
