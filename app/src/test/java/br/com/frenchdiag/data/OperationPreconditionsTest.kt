package br.com.frenchdiag.data

import org.junit.Assert.*
import org.junit.Test

class OperationPreconditionsTest {
    private fun blocked(body:()->Unit){try{body();fail("Must reject the condition")}catch(_:IllegalStateException){}}
    @Test fun confirmedClearMayDeferUnavailableReadingsToTheEcu(){
        assertTrue(OperationPreconditions.stopped(null,null,true))
        assertTrue(OperationPreconditions.stopped(null,0.0,true))
        assertTrue(OperationPreconditions.stopped(0.0,null,true))
        assertFalse(OperationPreconditions.stopped(0.0,0.0,true))
    }
    @Test fun runningEngineAndMovingVehicleRemainBlockedEvenWhenTheOtherReadingIsUnavailable(){
        blocked{OperationPreconditions.stopped(810.0,null,true)}
        blocked{OperationPreconditions.stopped(null,.5,true)}
        blocked{OperationPreconditions.stopped(0.0,10.0,true)}
    }
    @Test fun actuatorsStillRequireReadingsWhenTheProfileDeclaresThem(){
        blocked{OperationPreconditions.stopped(null,0.0)}
        blocked{OperationPreconditions.stopped(0.0,null)}
        assertFalse(OperationPreconditions.stopped(0.0,0.0))
    }
    @Test fun invalidMeasurementsAreUnavailableAndNeverAssumedToBeZero(){
        assertTrue(OperationPreconditions.stopped(Double.NaN,Double.POSITIVE_INFINITY,true))
        blocked{OperationPreconditions.stopped(-1.0,0.0)}
        blocked{OperationPreconditions.stopped(Double.NaN,0.0)}
    }
}
