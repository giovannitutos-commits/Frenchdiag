package br.com.frenchdiag.car

import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Test

class CarRefreshTest {
    @Test fun ordinaryFramesAreLimitedButCriticalEventsBypassTheGate(){
        val gate=CarRefreshGate()
        assertTrue(gate.shouldRefresh(1000))
        assertFalse(gate.shouldRefresh(1020))
        assertFalse(gate.shouldRefresh(1249))
        assertTrue(gate.shouldRefresh(1250))
        assertTrue(gate.shouldRefresh(1251,true))
        assertFalse(gate.shouldRefresh(1252))
        assertTrue(gate.shouldRefresh(1501))
    }
    @Test fun criticalChangesAreNotTriggeredByEveryRpmFrame(){
        val events=CarCriticalEvents();val s=DashboardState(connected=true)
        assertFalse(events.changed(s,emptySet()))
        assertFalse(events.changed(s.copy(values=mapOf("0C" to 1000.0)),emptySet()))
        assertTrue(events.changed(s,setOf("05")))
        assertFalse(events.changed(s,setOf("05")))
        assertTrue(events.changed(s.copy(codes=listOf("P0100")),setOf("05")))
    }
    @Test fun clearingRequiresFreshStoppedEngineAndVehicle(){
        val s=DashboardState(connected=true,readings=mapOf("0C" to Reading(0.0,"",1000),"0D" to Reading(0.0,"",1000)))
        assertTrue(carCanClear(s,1000))
        assertFalse(carCanClear(s.copy(readings=s.readings+("0D" to Reading(1.0,"",1000))),1000))
        assertFalse(carCanClear(s.copy(readings=s.readings+("0C" to Reading(800.0,"",1000))),1000))
        assertFalse(carCanClear(s,100000))
        assertFalse(carCanClear(s.copy(readings=emptyMap()),1000))
    }
    @Test fun colorsRequireFreshConfiguredLimitsAndNeverInventZero(){
        val rule=AlarmRule(enabled=true,limit=100.0,hysteresis=5.0)
        val s=DashboardState(connected=true,panel=PanelConfig(alarms=mapOf("05" to rule)))
        assertEquals(CarAlarmLevel.NORMAL,CarAlarmStatus.level("05",s,1000))
        fun at(v:Double,time:Long=1000)=s.copy(readings=mapOf("05" to Reading(v,"",time)))
        assertEquals(CarAlarmLevel.NORMAL,CarAlarmStatus.level("05",at(80.0),1000))
        assertEquals(CarAlarmLevel.WARNING,CarAlarmStatus.level("05",at(98.0),1000))
        assertEquals(CarAlarmLevel.CRITICAL,CarAlarmStatus.level("05",at(110.0),1000))
        assertEquals(CarAlarmLevel.NORMAL,CarAlarmStatus.level("05",at(110.0,1),100000))
        assertEquals(CarAlarmLevel.NORMAL,CarAlarmStatus.level("05",at(110.0).copy(connected=false),1000))
    }
}
