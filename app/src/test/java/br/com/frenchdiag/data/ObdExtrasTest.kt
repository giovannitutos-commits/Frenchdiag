package br.com.frenchdiag.data

import org.junit.Assert.*
import org.junit.Test

class ObdExtrasTest {
    @Test fun readinessDecodesMilCountAndIncompleteMonitors() {
        val r=ObdExtras.readiness("410182076520")!!
        assertTrue(r.milOn);assertEquals(2,r.storedCodes);assertFalse(r.compressionIgnition)
        assertEquals(7,r.monitors.size)
        assertFalse(r.monitors.first{it.name=="Sensor de O2"}.complete)
        assertTrue(r.monitors.first{it.name=="Catalisador"}.complete)
    }
    @Test fun readinessRejectsShortReply()=assertNull(ObdExtras.readiness("41018207"))
    @Test fun vinFromMultiFrameCanReply() {
        val raw="014\r0: 49 02 01 57 50 30\r1: 5A 5A 5A 39 39 5A 54\r2: 53 33 39 32 31 32 34\r\r"
        assertEquals("WP0ZZZ99ZTS392124",ObdExtras.vin(raw))
    }
    @Test fun vinRejectsInvalidReply()=assertNull(ObdExtras.vin("NO DATA"))
    @Test fun dtcsWithAndWithoutCountByte() {
        assertEquals(listOf("P0133","P0420"),ObdExtras.dtcs("430201330420",3,true))
        assertEquals(listOf("P0133","P0420"),ObdExtras.dtcs("4301330420",3,false))
        assertEquals(listOf("U0100"),ObdExtras.dtcs("4A01C100",0x0A,true))
        assertTrue(ObdExtras.dtcs("430000",3,true).isEmpty())
    }
    @Test fun freezeFrameValueAndDtc() {
        assertEquals(1726.0,ObdExtras.freezeFrameValue("420C001AF8","0C")!!,0.001)
        assertEquals("P0133",ObdExtras.freezeFrameDtc("4202000133"))
        assertNull(ObdExtras.freezeFrameDtc("4202000000"))
    }
}
