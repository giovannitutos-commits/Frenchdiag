package br.com.frenchdiag.data

import org.junit.Assert.*
import org.junit.Test

class PsaRecordedTraceTest {
    private val rpmReply="017\r0:61FF032A9251\r1:76774D64646465\r2:FFFF60606060FF\r3:FF765F\r>"
    private fun param(label:String,command:String,start:Int,end:Int,scale:Double=1.0,offset:Int=0)=
        PsaParam(label,label,command,"",start,end,"double","text",scale,6000,offset,0,emptyMap(),0,0,1)
    @Test fun med17LocalIdFFRecordedReplyDecodesRpmAndBattery() {
        val canonical=PsaDecoder.canonical(rpmReply,"21C18001",allowPsaLocalIdFF=true)!!
        assertEquals("1761FF032A925176774D64646465FFFF60606060FFFF765F",canonical)
        assertEquals(810.0,PsaDecoder.decode(param("Revs","21C18001",6,10),canonical,1000)!!.value!!,.001)
        assertEquals(14.6,PsaDecoder.decode(param("Battery","21C18001",10,12,.1),canonical,1000)!!.value!!,.001)
    }
    @Test fun recordedTurboBlockPreservesOffsets() {
        val raw="026\r0:61FF03229200\r1:595B2D00000031\r2:FF18C060C060C0\r3:60C060FFFFFF2F\r4:005903F252FF0A\r5:00000000\r>"
        val canonical=PsaDecoder.canonical(raw,"21C58001",allowPsaLocalIdFF=true)!!
        assertEquals(890.0,PsaDecoder.decode(param("TurboInstr","21C58001",12,16,10.0),canonical,1000)!!.value!!,.001)
        assertEquals(890.0,PsaDecoder.decode(param("TurboPress","21C58001",56,60,10.0),canonical,1000)!!.value!!,.001)
    }
    @Test fun exceptionDoesNotWeakenIdentificationOrUdsMatching() {
        assertNull(PsaDecoder.canonical(rpmReply,"21C18001"))
        assertNull(PsaDecoder.canonical(rpmReply,"2180",allowPsaLocalIdFF=true))
        assertNull(PsaDecoder.canonical(rpmReply,"21FE",allowPsaLocalIdFF=true))
        assertNull(PsaDecoder.canonical(rpmReply,"22D400",allowPsaLocalIdFF=true))
        assertNull(PsaDecoder.canonical("61C20001","21C18001",allowPsaLocalIdFF=true))
        assertNull(PsaDecoder.canonical("7F2131","21C18001",allowPsaLocalIdFF=true))
    }
}
