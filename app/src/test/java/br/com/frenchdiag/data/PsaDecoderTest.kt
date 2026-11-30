package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class PsaDecoderTest {
    private fun p(start:Int=8,end:Int=12,scale:Double=1.0,offset:Int=0,transform:Int=0,kind:String="double",shift:Int=0,mask:Int=0)=PsaParam("test","","22D520","mbar",start,end,kind,"text",scale,100,offset,transform,emptyMap(),shift,mask,1)
    @Test fun originalLengthPrefixAndDidMatchArePreserved() {
        assertEquals("0662D52000FA00",PsaDecoder.canonical("006\r0:62 D5 20 00 FA 00\r>","22D520"))
        assertNull(PsaDecoder.canonical("62D52100FA", "22D520"))
        assertNull(PsaDecoder.canonical("7F2231", "22D520"))
    }
    @Test fun dpfPressureAndTemperatureUseOriginalOffsets() {
        val pressure=PsaDecoder.canonical("62D52000FA","22D520")!!
        assertEquals(250.0,PsaDecoder.decode(p(),pressure,1000)!!.value!!,.0001)
        val temp="0562D52E15C2"
        assertEquals(284.0,PsaDecoder.decode(p(scale=.1,offset=-273),temp,1000)!!.value!!,.0001)
    }
    @Test fun sootByteSwapDoesNotBecomeHugeLoad() {
        assertEquals(2.0,PsaDecoder.decode(p(scale=.0078125,transform=4),"0562D5260001",1000)!!.value!!,.0001)
    }
    @Test fun signedAndBitfieldTransforms() {
        assertEquals(-1.0,PsaDecoder.decode(p(transform=12),"0562D520FFFF",1000)!!.value!!,.001)
        assertEquals(-2.0,PsaDecoder.decode(p(transform=22),"0562D520FEFF",1000)!!.value!!,.001)
        assertEquals(3.0,PsaDecoder.decode(p(transform=6,shift=4,mask=3),"0562D5200030",1000)!!.value!!,.001)
        assertEquals(-1.0,PsaDecoder.decode(p(start=10,end=12,transform=14),"0562D52000FF",1000)!!.value!!,.001)
    }
    @Test fun unverifiedSoftwareAndTruncationRemainUnknown() {
        assertNull(PsaDecoder.decode(p(transform=16),"0562D520000A",1000))
        assertEquals(1.0,PsaDecoder.decode(p(transform=16),"0562D520000A",1000,40000)!!.value!!,.001)
        assertNull(PsaDecoder.decode(p(),"0462D52000",1000))
    }
    @Test fun learningBitStatesAreNormalized() {
        val param=p(start=18,end=20).copy(style="learning",limit=32)
        assertEquals(1.0,PsaDecoder.decode(param,"0961C800000000000020",1000)!!.value!!,.001)
        assertEquals(0.0,PsaDecoder.decode(param,"0961C800000000000004",1000)!!.value!!,.001)
    }
    @Test fun udsAndKwpFaultsUseTwoByteCodeAndRetainStatus() {
        val defs=mapOf(0x107A to ("Known" to "Detail"))
        val uds=PsaDecoder.faultCodes("5902FF107A0028","190226",defs)!!
        assertEquals("P107A",uds.single().code);assertEquals("28",uds.single().status)
        assertEquals("Known",uds.single().description)
        assertEquals("P107A",PsaDecoder.faultCodes("5701107A28","17FF00",defs)!!.single().code)
        assertNull(PsaDecoder.faultCodes("5702107A28","17FF00",defs))
        assertEquals(emptyList<PsaFault>(),PsaDecoder.faultCodes("5700","17FF00",defs))
    }
}
