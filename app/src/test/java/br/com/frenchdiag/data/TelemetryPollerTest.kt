package br.com.frenchdiag.data

import org.junit.Assert.*
import org.junit.Test

class TelemetryPollerTest {
    @Test fun visibleCommandGetsThreeTurnsWhileAllHiddenCommandsStillAdvance() {
        val poller=TelemetryPoller(listOf("visible","a","b","c"))
        val actual=List(12){poller.next(setOf("visible"))}
        assertEquals(9,actual.count{it=="visible"})
        assertEquals(listOf("a","b","c"),actual.filter{it!="visible"})
    }
    @Test fun equallyVisibleParametersShareTheLinkInsteadOfFavoringTheFirst() {
        val commands=(1..30).map{"22%04X".format(it)}
        val poller=TelemetryPoller(commands)
        assertEquals(commands+commands,List(60){poller.next(commands.toSet())})
    }
    @Test fun withoutVisibleCardsAllParametersKeepTheirNormalRoundRobin() {
        val poller=TelemetryPoller(listOf("a","b","c"))
        assertEquals(listOf("a","b","c","a","b","c"),List(6){poller.next(emptySet())})
    }
    @Test fun viewportChangesTakeEffectOnTheNextTurnWithoutReconnecting() {
        val poller=TelemetryPoller(listOf("a","b","c"))
        assertEquals("a",poller.next(setOf("a")))
        assertEquals("c",poller.next(setOf("c")))
        assertEquals("b",poller.next(setOf("b")))
    }
    @Test fun sharedBlocksAreQueriedOnceAndSingleCommandProfilesKeepWorking() {
        val poller=TelemetryPoller(listOf("21C1","21C1"))
        assertEquals(List(6){"21C1"},List(6){poller.next(setOf("21C1"))})
        assertNull(TelemetryPoller(emptyList()).next(setOf("unknown")))
    }
    @Test fun enabledAlarmsAndGraphsStayPrioritizedEvenOffscreenAndCoolantIsRetained() {
        val state=DashboardState(graphKeys=listOf("AirFlow"),panel=PanelConfig(alarms=mapOf("OilPress" to AlarmRule(enabled=true),"Battery" to AlarmRule(enabled=false))))
        assertEquals(setOf("Speed","AirFlow","OilPress","Coolant","05"),pollingPriority(state,setOf("Speed")))
    }
}
