package br.com.frenchdiag.data

import org.junit.Assert.*
import org.junit.Test

class DtcGuideDetail356Test {
    private val engineCodes=listOf(
        "P0087","P0088","P0192","P0193","P0130","P0171","P0172","P0299","P0234","P0016","P0011","P0012","P000A",
        "P0300","P0301","P0302","P0303","P0304","P0420","P0597","P0598","P0599","P0562","P0563","P0524",
        "P0101","P0102","P0103","P0106","P0107","P0108","P0112","P0113","P0117","P0118","P0121","P0122","P0123",
        "P0128","P0131","P0132","P0133","P0134","P0135","P0201","P0202","P0203","P0204","P0217","P0325","P0335","P0340",
        "P0351","P0352","P0353","P0354","P0401","P0442","P0455","P0500","P0505","P0606","P0627")
    @Test fun everyEngineEntryHasSeverityDescriptionAndSolutionSteps(){
        engineCodes.forEach{code->
            val note=DtcGuide.lookup(code,true)
            assertNotNull(code,note)
            assertNotNull("severity $code",note!!.severity)
            assertTrue("description $code",note.description.length>=80)
            assertTrue("solutions $code",note.solutions.size>=2)
            assertTrue("meaning $code",note.meaning.isNotBlank() && note.causes.isNotBlank() && note.check.isNotBlank())
        }
    }
    @Test fun severityMatchesTheRiskOfTheFault(){
        assertEquals(DtcSeverity.STOP,DtcGuide.lookup("P0524",true)!!.severity)
        assertEquals(DtcSeverity.STOP,DtcGuide.lookup("P0217",true)!!.severity)
        assertEquals(DtcSeverity.INFO,DtcGuide.lookup("P0420",true)!!.severity)
        assertEquals(DtcSeverity.ATTENTION,DtcGuide.lookup("P0300",true)!!.severity)
        assertEquals(DtcSeverity.ATTENTION,DtcGuide.lookup("p0087(00)",true)!!.severity)
    }
    @Test fun thpCombustionCodesKeepScopeAndGetSeverity(){
        assertNull(DtcGuide.lookup("P1337",true))
        assertEquals(DtcSeverity.ATTENTION,DtcGuide.lookup("P1337",true,true)!!.severity)
        assertTrue(DtcGuide.lookup("P1337",true,true)!!.meaning.contains("1"))
    }
    @Test fun otherModulesAndUnknownCodesStayWithoutSpecificGuidance(){
        assertNull(DtcGuide.lookup("P0087",false))
        assertNull(DtcGuide.lookup("P0000",true))
        assertNull(DtcGuide.lookup("U0001",true))
    }
    @Test fun familyDescribesCodeStructureWithoutInventingTheFault(){
        assertTrue(DtcGuide.family("P1234")!!.contains("fabricante"))
        assertTrue(DtcGuide.family("P0123")!!.contains("Powertrain"))
        assertTrue(DtcGuide.family("U0100")!!.contains("comunicação"))
        assertNull(DtcGuide.family("nada"))
    }
}
