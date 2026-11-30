package br.com.frenchdiag.data

import org.junit.Assert.*
import org.junit.Test

class ObdTest {
    @Test fun parsesRpmWithElmNoiseAndEcho() {
        assertEquals(1726.0, Obd.pid("010C\rSEARCHING...\r41 0C 1A F8\r>", "0C")!!, .001)
    }
    @Test fun missingAndTruncatedValuesRemainUnknown() {
        assertNull(Obd.pid("NO DATA\r>", "05"))
        assertNull(Obd.pid("410C1A\r>", "0C"))
        assertNull(Obd.pid("410C1A\r410D30\r>", "0C"))
        assertNull(Obd.pid("410D30\r>", "05"))
        assertNull(Obd.pid("CAN ERROR\r>", "10"))
    }
    @Test fun decodesScaleAndSignedOffset() {
        assertEquals(-40.0, Obd.pid("410500", "05")!!, .001)
        assertEquals(100.0, Obd.pid("4104FF", "04")!!, .001)
        assertEquals(14.2, Obd.pid("41423778", "42")!!, .001)
        assertEquals(24.8, Obd.pid("411009B0", "10")!!, .001)
    }
    @Test fun canDtcCountIsNotMistakenForCode() {
        assertEquals(listOf("P0133", "P0420"), Obd.dtcs("43 02 01 33 04 20\r>"))
        assertEquals(emptyList<String>(), Obd.dtcs("43000000000000\r>"))
    }
    @Test fun parsesMultiLineAndMultipleEcuCodes() {
        assertEquals(listOf("P0133", "P0420", "U0100", "P0401"),
            Obd.dtcs("00C\r0:430301330420\r1:C10000000000\r430104010000\r>"))
    }
    @Test fun legacyDtcHasNoCanCountByte() {
        assertEquals(listOf("P0133", "P0420"), Obd.dtcs("43013304200000\r>", can=false))
    }
    @Test fun supportedPidsRespectBitmapOrderAndBase() {
        assertEquals(setOf("01","20"), Obd.supported("410080000001",0))
        assertEquals(setOf("42"), Obd.supported("414040000000",0x40))
        assertNull(Obd.supported("41008000",0))
    }
    @Test fun timeoutIsNotPresentedAsNoFaults() {
        assertNull(Obd.dtcs("NO DATA\r>"))
        assertNull(Obd.dtcs("STOPPED\r>"))
        assertNull(Obd.dtcs("43020133\r>"))
    }
}
