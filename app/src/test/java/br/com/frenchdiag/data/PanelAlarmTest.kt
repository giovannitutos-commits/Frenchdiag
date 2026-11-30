package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class PanelAlarmTest {
    private val high=AlarmRule(enabled=true,limit=100.0,hysteresis=2.0)
    private fun sample(v:Double?,at:Long=1000)=Reading(v,v.toString(),at)
    @Test fun highThresholdAndRearm() {
        assertFalse(AlarmEvaluator.active(high,sample(100.0),true,1100,false))
        assertTrue(AlarmEvaluator.active(high,sample(101.0),true,1100,false))
        assertTrue(AlarmEvaluator.active(high,sample(99.0),true,1100,true))
        assertFalse(AlarmEvaluator.active(high,sample(98.0),true,1100,true))
    }
    @Test fun lowThresholdAndRearm() {
        val low=high.copy(below=true,limit=12.0,hysteresis=.5)
        assertTrue(AlarmEvaluator.active(low,sample(11.9),true,1100,false))
        assertFalse(AlarmEvaluator.active(low,sample(12.0),true,1100,false))
        assertTrue(AlarmEvaluator.active(low,sample(12.4),true,1100,true))
        assertFalse(AlarmEvaluator.active(low,sample(12.5),true,1100,true))
    }
    @Test fun staleMissingDisconnectedDisabledAndNonFiniteDoNotAlarm() {
        assertFalse(AlarmEvaluator.active(high,sample(101.0),true,16001,true))
        assertFalse(AlarmEvaluator.active(high,null,true,1100,true))
        assertFalse(AlarmEvaluator.active(high,sample(null),true,1100,true))
        assertFalse(AlarmEvaluator.active(high,sample(101.0),false,1100,true))
        assertFalse(AlarmEvaluator.active(high.copy(enabled=false),sample(101.0),true,1100,true))
        assertFalse(AlarmEvaluator.active(high,sample(Double.NaN),true,1100,true))
    }
    @Test fun settingsRoundTripAndCorruptionRecovery() {
        val config=PanelConfig(4,32,mapOf("Coolant" to 3),mapOf("Coolant" to high),false)
        assertEquals(config,PanelCodec.decode(PanelCodec.encode(config)))
        assertEquals(PanelConfig(),PanelCodec.decode("bad json"))
    }
    @Test fun offlineProfileAndGenericCatalogs() {
        val p=PsaParam("Coolant","", "21C1","°C",0,0,"double","text",1.0,120,0,0,emptyMap(),0,0,1)
        assertEquals(listOf(p),panelParameters(DashboardState(selectedProfile="MED",profiles=listOf(PsaProfile("MED",0,listOf(p))))))
        assertEquals(metrics.size,panelParameters(DashboardState()).size)
        assertTrue(panelParameters(DashboardState(selectedProfile="Automático PSA")).isEmpty())
    }
}
