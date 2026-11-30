package br.com.frenchdiag.data

import org.junit.Assert.*
import org.junit.Test

class SingleByteDiagnosticReplyTest {
    @Test fun singleBytePositiveResponsesArePreserved(){
        assertEquals(listOf("54","44","C1","7E"),Obd.messages("54\r44\rC1\r7E\r>"))
        assertEquals("54",PsaDecoder.body("54\r>","14FFFFFF"))
        assertEquals("54",PsaDecoder.body("54\r>","14FF00"))
        assertEquals("C1",PsaDecoder.body("C1\r>","81"))
        assertEquals("54",PsaDecoder.body("0154\r>","14FFFFFF"))
    }
    @Test fun negativeAndUnrelatedRepliesCannotConfirmClear(){
        assertNull(PsaDecoder.body("7F1422\r>","14FFFFFF"))
        assertNull(PsaDecoder.body("NO DATA\r>","14FF00"))
        assertNull(PsaDecoder.body("44\r>","14FF00"))
        assertNull(PsaDecoder.body("5\r>","14FF00"))
    }
}
