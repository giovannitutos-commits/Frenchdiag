package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class DiagnosticsTest {
    private val rule=AlarmRule(enabled=true,limit=100.0,hysteresis=2.0)
    @Test fun alarmIsOneEventUntilRearmWithPeakDurationAndContext() {
        val recorder=AlarmRecorder()
        fun tick(value:Double,now:Long)=recorder.update("MED",false,mapOf("Coolant" to rule),mapOf("Coolant" to Reading(value,"",now),"Battery" to Reading(14.1,"",now)),mapOf("Coolant" to "℃","Battery" to "V"),true,now,100000+now)
        tick(101.0,1000);tick(107.0,2000);tick(99.0,3000)
        assertEquals(1,recorder.events.size);val id=recorder.events.single().id
        assertNull(recorder.events.single().ended);assertEquals(107.0,recorder.events.single().extreme,0.0)
        assertEquals("V",recorder.events.single().contextUnits["Battery"])
        tick(98.0,4000);val e=recorder.events.single()
        assertEquals(id,e.id);assertNotNull(e.ended);assertEquals(3000L,e.durationMs);assertEquals("Rearmado",e.reason)
        tick(102.0,5000);assertEquals(2,recorder.events.size)
    }
    @Test fun staleAndDisconnectCloseEventsAndLowAlarmTracksMinimum() {
        val recorder=AlarmRecorder();val rules=mapOf("Battery" to rule.copy(limit=12.0,below=true,hysteresis=.5))
        recorder.update("MED",true,rules,mapOf("Battery" to Reading(11.5,"",1000)),mapOf("Battery" to "V"),true,1000,10000)
        recorder.update("MED",true,rules,mapOf("Battery" to Reading(10.9,"",2000)),mapOf("Battery" to "V"),true,2000,11000)
        assertEquals(10.9,recorder.events.single().extreme,0.0)
        recorder.update("MED",true,rules,mapOf("Battery" to Reading(10.9,"",2000)),emptyMap(),true,18000,27000)
        assertEquals("Leitura vencida/ausente",recorder.events.single().reason)
        recorder.update("MED",true,rules,mapOf("Battery" to Reading(11.0,"",19000)),emptyMap(),true,19000,28000)
        recorder.update("MED",true,rules,emptyMap(),emptyMap(),false,19500,28500)
        assertEquals("Desconectado",recorder.events.last().reason);assertTrue(recorder.events.all{it.simulated})
    }
    @Test fun ruleChangeClosesOldCycleAndResumeDoesNotInventDuration() {
        val r=AlarmRecorder()
        r.update("P",false,mapOf("x" to rule),mapOf("x" to Reading(120.0,"",1000)),emptyMap(),true,1000,2000)
        r.update("P",false,mapOf("x" to rule.copy(limit=110.0)),mapOf("x" to Reading(120.0,"",2000)),emptyMap(),true,2000,3000)
        assertEquals(2,r.events.size);assertEquals("Configuração alterada",r.events.first().reason)
        val restored=AlarmRecorder(r.events)
        assertTrue(restored.events.all{it.ended!=null});assertEquals("Aplicativo interrompido",restored.events.last().reason)
        assertEquals(r.events.last().durationMs,restored.events.last().durationMs)
    }
    @Test fun shiftTriggersAtTheTargetAndExpiresAt1500ms() {
        val r=AlarmRecorder();val rules=mapOf("__shift__" to rule.copy(limit=6000.0))
        r.update("P",false,rules,mapOf("__shift__" to Reading(6000.0,"",1000)),emptyMap(),true,1000,1000,true)
        assertEquals(1,r.events.size)
        r.update("P",false,rules,mapOf("__shift__" to Reading(6000.0,"",1000)),emptyMap(),true,2501,2501,true)
        assertNotNull(r.events.single().ended)
    }
    @Test fun plotsDoNotDuplicateCachedSamplesOrBridgeInvalidDataAndLongGaps() {
        var s=PlotSeries.append(emptyMap(),mapOf("a" to Reading(10.0,"",1000)))
        s=PlotSeries.append(s,mapOf("a" to Reading(10.0,"",1000)))
        assertEquals(1,s.getValue("a").size)
        s=PlotSeries.append(s,mapOf("a" to Reading(null,"",2000)))
        s=PlotSeries.append(s,mapOf("a" to Reading(12.0,"",3000)))
        s=PlotSeries.append(s,mapOf("a" to Reading(15.0,"",20000)))
        assertEquals(3,PlotSeries.segments(s.getValue("a"),0,30000).size)
    }
    @Test fun pressureConversionsAreReversibleAndUnknownUnitsUntouched() {
        assertEquals(1.0,MeasurementUnits.pressure(1000.0,"mbar","bar").first,1e-9)
        assertEquals(100.0,MeasurementUnits.pressure(1.0,"bar","kPa").first,1e-9)
        val psi=MeasurementUnits.pressure(1.0,"bar","psi").first
        assertEquals(1.0,MeasurementUnits.pressure(psi,"psi","bar").first,1e-9)
        assertEquals(12.0 to "rpm",MeasurementUnits.pressure(12.0,"rpm","psi"))
        assertEquals(1000.0 to "mbar",MeasurementUnits.pressure(1000.0,"mbar","ECU"))
    }
}
