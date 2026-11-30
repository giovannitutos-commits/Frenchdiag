package br.com.frenchdiag.data

import org.junit.Assert.*
import org.junit.Test

class GaugePollingTest {
    @Test fun focusedPollingNeverWaitsForHiddenCommandsAndRetainsRoundRobinForConsumers(){
        val poller=TelemetryPoller(listOf("turbo","correction","unused-slow"))
        val selected=List(40){poller.next(setOf("turbo","correction"),it.toLong(),foregroundOnly=true)}
        assertEquals(20,selected.count{it=="turbo"});assertEquals(20,selected.count{it=="correction"})
        assertFalse(selected.contains("unused-slow"))
        assertNull(poller.next(emptySet(),50,foregroundOnly=true))
        assertTrue(List(8){poller.next(setOf("turbo"),60)}.contains("unused-slow"))
    }
    @Test fun blockedVisibleCommandDoesNotFallBackToAHiddenTimeout(){
        val poller=TelemetryPoller(listOf("turbo","unrelated"))
        repeat(3){poller.complete("turbo",false,100)}
        assertNull(poller.next(setOf("turbo"),200,true))
        assertEquals("turbo",poller.next(setOf("turbo"),1100,true))
    }
    @Test fun batchRollbackDoesNotSkipVisibleCommandsInFocusedMode(){
        val poller=TelemetryPoller(listOf("a","b","c","hidden"))
        val selected=List(9){poller.nextBatch(setOf("a","b","c"),0,2,foregroundOnly=true){false}.single()}
        assertEquals(listOf("a","b","c","a","b","c","a","b","c"),selected)
    }
    @Test fun faultsAreExcludedFromBackgroundButExplicitFaultConsumersRemainReadable(){
        val commands=listOf("21C1","21C5","17FF00","190226","GEAR")
        val poller=TelemetryPoller(telemetryPollingCommands(commands,"21C1","GEAR"),telemetryBackgroundExclusions(commands))
        assertEquals(setOf("21C1","21C5"),List(8){poller.next(emptySet())}.toSet())
        assertEquals("17FF00",poller.next(setOf("17FF00"),foregroundOnly=true))
        assertEquals("190226",poller.next(setOf("190226"),foregroundOnly=true))
    }
    @Test fun focusKeepsAlarmsAndCarConsumersButDropsInactivePhoneCardsAndGraphs(){
        val s=DashboardState(fullShiftVisible=true,graphKeys=listOf("oldGraph"),meters=MeterSettings(listOf(MeterSlot("0D"))),panel=PanelConfig(alarms=mapOf("05" to AlarmRule(enabled=true))))
        val visible=pollingVisible(s,setOf("oldCard"),setOf("42"))
        val priority=pollingPriority(s,visible)
        assertTrue(priority.containsAll(listOf("0D","42","05")));assertFalse(priority.contains("oldGraph"));assertFalse(priority.contains("oldCard"))
        for(state in listOf(s.copy(recording=true),s.copy(currentTrip=Trip(profile="OBD-II")))){
            assertTrue(gaugesFocused(state));val keys=pollingPriority(state,pollingVisible(state,setOf("oldCard"),emptySet()));assertFalse(keys.contains("oldCard"));assertFalse(keys.contains("oldGraph"));assertTrue(keys.contains("0D"))
        }
    }
}
