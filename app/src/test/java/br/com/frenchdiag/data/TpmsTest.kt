package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class TpmsTest {
    @Test fun allEightCsvDefinitionsHaveExactDidsAndUnits(){
        assertEquals(listOf("22D610","22D60F","22D612","22D611","22D60E","22D60D","22D60C","22D60B"),Tpms.profile.usable.map{it.command})
        assertEquals(listOf("psi","psi","psi","psi","°C","°C","°C","°C"),Tpms.profile.usable.map{it.unit})
    }
    @Test fun pressureUsesTheSupplied255And69RatherThan256(){
        Tpms.profile.usable.take(4).forEach{p->val c=PsaDecoder.canonical("62${p.command.drop(2)}0866",p.command)!!;assertEquals((8*255+102)/69.0,Tpms.decode(p,c,1)!!.value!!,1e-9)}
    }
    @Test fun temperaturesAllowBelowZeroAndNormalizeCelsius(){
        Tpms.profile.usable.drop(4).forEach{p->assertEquals(-50.0,Tpms.decode(p,"0462${p.command.drop(2)}00",1)!!.value!!,0.0);assertEquals(25.0,Tpms.decode(p,"0462${p.command.drop(2)}4B",1)!!.value!!,0.0)}
    }
    @Test fun malformedWrongDidNegativeAndUnavailableRepliesNeverInventZero(){
        val p=Tpms.profile.usable.first()
        for(s in listOf("", "0562D6110866","0562D61008","0562D610FFFF","057F2231"))assertNull(Tpms.decode(p,s,1))
        assertEquals("",Tpms.normalize("NO DATA\r7F2231\r22D610>",p.command).payload)
    }
    @Test fun canHeaderAndPaddingAreRemovedAndReceiveIdIsObserved(){
        val r=Tpms.normalize("70004410C0C80000000\r6C70562D61008660000\r>","22D610")
        assertEquals("6C7",r.receiveId);assertEquals("62D6100866",r.payload)
        assertEquals("62D6100866",Tpms.normalize("0562D61008660000>","22D610").payload)
    }
    @Test(expected=IllegalStateException::class) fun multipleRespondersAreRejectedRatherThanChoosingOne(){Tpms.normalize("6C70562D61008660000\r6C80562D61008660000>","22D610")}
    @Test fun displayLimitsDoNotClampOrFabricateThePhysicalReading(){val p=Tpms.profile.usable.first();assertTrue(Tpms.decode(p,"0562D6102000",1)!!.value!!>50)}
}
