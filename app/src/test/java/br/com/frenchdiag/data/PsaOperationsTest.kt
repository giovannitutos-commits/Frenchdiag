package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class PsaOperationsTest {
    @Test fun oilCounterEncodingIsBoundedAndMatchesOriginalScale() {
        assertEquals("3BCB00000000",PsaOperations.oilCounterCommand(0))
        assertEquals("3BCB0000FFFF",PsaOperations.oilCounterCommand(1))
        assertEquals("3BCBFFFE0001",PsaOperations.oilCounterCommand(65535))
        try{PsaOperations.oilCounterCommand(65536);fail()}catch(_:IllegalArgumentException){}
    }
    @Test fun datedBlockHasFixedLengthAndFields() {
        val block=PsaOperations.clearDateBlock(31,10,2026)
        assertEquals(34,block.length)
        assertTrue(block.startsWith("34CF000000090000001F0A1A000000"))
        assertEquals(block,PsaOperations.clearDateBlock(31,10,2026))
    }
}
