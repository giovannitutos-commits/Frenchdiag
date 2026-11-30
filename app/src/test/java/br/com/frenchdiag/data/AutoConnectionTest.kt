package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class AutoConnectionTest {
    private val target=AutoTarget("bluetooth","ELM327","AA:BB:CC:DD:EE:FF")
    @Test fun targetRoundTripAndValidation() {
        assertEquals(target,AutoTargetCodec.decode(AutoTargetCodec.encode(target)))
        val wifi=AutoTarget("wifi",host="192.168.0.10",port=35000)
        assertEquals(wifi,AutoTargetCodec.decode(AutoTargetCodec.encode(wifi)))
        assertNull(AutoTargetCodec.decode("bad json"))
        assertNull(AutoTargetCodec.decode(AutoTargetCodec.encode(target.copy(address="headphones"))))
        assertFalse(wifi.copy(port=0).valid());assertFalse(wifi.copy(host="").valid())
    }
    @Test fun oneAttemptPerOpeningAndNoRepeatOnRotation() {
        val gate=AutoOpenGate()
        assertTrue(gate.take(true,target,false));assertFalse(gate.take(true,target,false))
        gate.background();assertTrue(gate.take(true,target,false))
    }
    @Test fun noAutomaticGuessWhenUnconfiguredDisabledOrBusy() {
        assertFalse(AutoOpenGate().take(true,null,false))
        assertFalse(AutoOpenGate().take(false,target,false))
        assertFalse(AutoOpenGate().take(true,target,true))
    }
    @Test fun manualDisconnectIsRespectedUntilNextOpening() {
        val gate=AutoOpenGate();gate.suppress();assertFalse(gate.take(true,target,false))
        gate.background();assertTrue(gate.take(true,target,false))
    }
}
