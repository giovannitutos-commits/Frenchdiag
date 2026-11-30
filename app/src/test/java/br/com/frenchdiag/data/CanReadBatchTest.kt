package br.com.frenchdiag.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class CanReadBatchTest {
    private val obd=listOf(CanReadRequest("010C"),CanReadRequest("0105"),CanReadRequest("010D"))
    private val replies=mapOf("010C" to "410C0C80","0105" to "41057D","010D" to "410D32")
    private fun learn(reader:CanReadBatch,requests:List<CanReadRequest>,responses:Map<String,String>) {
        repeat(2){requests.forEach{reader.observe(it,responses.getValue(it.command))}}
    }
    @Test fun learnsTwoSinglesThenReplacesThreeExchangesWithOneWithoutChangingValues()=runBlocking {
        val reader=CanReadBatch("01");val wire=mutableListOf<String>()
        repeat(2){reader.read(obd,individual={wire+=it;replies.getValue(it)},grouped={error("Not learned yet")})}
        assertEquals(6,wire.size)
        val published=mutableMapOf<String,String>()
        val result=reader.read(obd,individual={error("Should be one batch")},grouped={
            wire+=it;"008\r0:410C0C80057D\r1:0D32"
        },onReply={command,raw->published[command]=raw})
        assertEquals("010C050D",wire.last());assertEquals(7,wire.size)
        assertEquals(replies,result);assertEquals(replies,published)
        assertEquals(800.0,Obd.pid(result.getValue("010C"),"0C")!!,.001)
        assertEquals(85.0,Obd.pid(result.getValue("0105"),"05")!!,.001)
        assertEquals(50.0,Obd.pid(result.getValue("010D"),"0D")!!,.001)
        assertTrue(reader.active)
    }
    @Test fun malformedAmbiguousNegativeAndPartialBatchesFallBackWithoutPublishingPartialData()=runBlocking {
        val failures=listOf("NO DATA","?","7F0112","410CFFFF05","410CFFFF057D0D32FF",
            "410CFFFF057D0D32\r410C0000057D0D32","410CFFFF057D0D32\rCAN ERROR",
            "410D32057D0CFFFF","410CFFFF0CFFFF0D32","410CFFFF057D0D32\rSTOPPED")
        for(raw in failures) {
            val reader=CanReadBatch("01");learn(reader,obd,replies)
            val singles=mutableListOf<String>();val published=mutableMapOf<String,String>();var batches=0
            assertEquals(replies,reader.read(obd,individual={singles+=it;replies.getValue(it)},grouped={batches++;raw},onReply={c,r->published[c]=r}))
            assertTrue(raw,reader.disabled);assertTrue(reader.fallback);assertFalse(reader.active)
            assertEquals(replies,published);assertEquals(obd.map{it.command},singles)
            reader.read(obd,individual={replies.getValue(it)},grouped={error("Must not retry rejected batch")})
            assertEquals(1,batches)
        }
    }
    @Test fun udsDidsAreSplitUsingLearnedLengthsIncludingIdentifierBytesInsideData()=runBlocking {
        val reader=CanReadBatch("22")
        val requests=listOf(CanReadRequest("22D520",14),CanReadRequest("22D521",10))
        val responses=mapOf("22D520" to "62D520D52100","22D521" to "62D5217D")
        learn(reader,requests,responses)
        val result=reader.read(requests,individual={error("Expected grouped DID request")},grouped={
            assertEquals("22D520D521",it);"62D520D52100D5217D"
        })
        assertEquals(responses,result)
        assertEquals("0662D520D52100",PsaDecoder.canonical(result.getValue("22D520"),"22D520"))
    }
    @Test fun neverBatchesLocalBlocksDiagnosticsOrWritesAndNeverLearnsIncompleteOrVariableReplies()=runBlocking {
        val reader=CanReadBatch("22")
        val requests=listOf("21C18001","190226","2EF190","22D520","22D521").map{CanReadRequest(it)}
        val responses=mapOf("21C18001" to "61FF0102","190226" to "5902FF","2EF190" to "6EF190",
            "22D520" to "62D52000FA","22D521" to "62D52101")
        learn(reader,requests,responses)
        reader.observe(CanReadRequest("22D520"),"62D52000FA01")
        repeat(2){reader.observe(CanReadRequest("22D520"),"62D52000FA")}
        reader.read(requests,individual={responses.getValue(it)},grouped={error("Variable/local/write reads cannot be grouped")})
        assertFalse(reader.canCombine(requests.takeLast(2)))
        val obdReader=CanReadBatch("01")
        repeat(2){obdReader.observe(obd[0],"410C0C");obdReader.observe(obd[1],"41057D")}
        assertFalse(obdReader.canCombine(obd.take(2)))
    }
    @Test fun disabledConnectionsAndCancellationDoNotProbeOrRetry()=runBlocking {
        val disabled=CanReadBatch("01",false);learn(disabled,obd,replies)
        assertEquals(replies,disabled.read(obd,individual={replies.getValue(it)},grouped={error("Disabled") } ))
        val reader=CanReadBatch("01");learn(reader,obd,replies)
        try {
            reader.read(obd,individual={error("No retry after cancellation")},grouped={throw CancellationException("Stop")})
            fail("Cancellation must propagate")
        }catch(_:CancellationException){}
        assertFalse(reader.fallback)
        val fresh=CanReadBatch("01")
        assertFalse(fresh.disabled);assertFalse(fresh.canCombine(obd))
    }
    @Test fun rejectedExtraPollDoesNotChangeSchedulingAndBackoffIsHonored() {
        val commands=listOf("a","b","c","d")
        val single=TelemetryPoller(commands);val batch=TelemetryPoller(commands)
        repeat(24){assertEquals(listOf(single.next(setOf("a","b"),0)),batch.nextBatch(setOf("a","b"),0,3){false})}
        val scheduler=TelemetryPoller(commands)
        repeat(3){scheduler.complete("b",false,0)}
        val read=(0..7).flatMap{scheduler.nextBatch(commands.toSet(),1,3)}
        assertFalse("b" in read);assertTrue(read.containsAll(listOf("a","c","d")))
        val selected=scheduler.nextBatch(commands.toSet(),1001,3)
        assertEquals(selected.distinct(),selected)
    }
    @Test fun batchingDoesNotStarveAlternateParametersInOddSizedLists() {
        val commands=listOf("a","b","c","d","e")
        val scheduler=TelemetryPoller(commands)
        val selected=(1..10).flatMap{scheduler.nextBatch(commands.toSet(),0,2)}
        assertEquals((1..4).flatMap{commands},selected)
        val single=TelemetryPoller(listOf("a"));val batch=TelemetryPoller(listOf("a"))
        repeat(12){assertEquals(listOf(single.next(emptySet())),batch.nextBatch(emptySet(),0,3))}
        val normal=TelemetryPoller(commands);val grouped=TelemetryPoller(commands)
        val actual=(1..20).flatMap{grouped.nextBatch(setOf("a"),0,3)}
        assertEquals(List(actual.size){normal.next(setOf("a"))},actual)
    }
    @Test fun brokenTransportPropagatesAndCannotBeRetriedAsIfPromptWereSynchronized()=runBlocking {
        val reader=CanReadBatch("01");learn(reader,obd,replies)
        try {
            reader.read(obd,individual={error("A closed link cannot be reused")},grouped={throw java.io.IOException("No prompt")})
            fail("Transport failure must propagate")
        }catch(_:java.io.IOException){}
        assertTrue(reader.disabled);assertTrue(reader.fallback);assertFalse(reader.active)
    }
}
