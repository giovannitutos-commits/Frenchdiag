package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class DtcMonitoringTest {
    @Test fun periodicScheduleHasBaselineAndNeverRepeatsTheSameCode() {
        val monitor=DtcMonitor(1000)
        assertFalse(monitor.due(2999));assertTrue(monitor.due(3000))
        assertTrue(monitor.success(listOf("P0133"),3000).isEmpty())
        assertFalse(monitor.due(12999));assertTrue(monitor.due(13000))
        assertEquals(listOf("P0420"),monitor.success(listOf("P0133","P0420","P0420"),13000))
        monitor.success(emptyList(),23000)
        assertTrue(monitor.success(listOf("P0420"),33000).isEmpty())
        monitor.cleared(33000)
        assertEquals(listOf("P0420"),monitor.success(listOf("P0420"),35000))
    }
    @Test fun errorsBackOffWithoutChangingTheBaselineAndManualResumeCanRetry() {
        val monitor=DtcMonitor(0);monitor.success(emptyList(),0)
        monitor.failed(10000);assertEquals(30000,monitor.nextAt)
        monitor.failed(30000);assertEquals(70000,monitor.nextAt)
        monitor.failed(70000);assertEquals(130000,monitor.nextAt)
        monitor.requestNow(71000);assertTrue(monitor.due(71000))
        assertEquals(listOf("P1234-56"),monitor.success(listOf("P1234-56"),71000))
    }
    @Test fun settingsRoundTripPreservesSoundAndClampsMalformedVolume() {
        val settings=DtcAlertSettings(false,false,true,"content://audio/personal",.4f)
        assertEquals(settings,DtcSettingsCodec.decode(DtcSettingsCodec.encode(settings)))
        assertEquals(1f,DtcSettingsCodec.decode("{\"volume\":9}").volume,0f)
        assertEquals(DtcAlertSettings(),DtcSettingsCodec.decode("invalid"))
    }
    @Test fun storedProfileCommandIsReusedRatherThanAssumingUdsForAllControllers() {
        val p=PsaParam("Errors","","17FF00","",2,4,"integer","text",1.0,0,0,7,emptyMap(),0,0,1)
        assertEquals("17FF00",DtcMonitor.command(PsaProfile("MED17_4_2",0,listOf(p)),true))
        assertEquals("03",DtcMonitor.command(null,false))
        assertEquals("190226",DtcMonitor.command(PsaProfile("UDS",0,emptyList()),true))
    }
    @Test fun clearingTheMotorDoesNotTurnExistingGearboxFaultsIntoNewAlerts(){
        val monitor=DtcMonitor(0);val gearbox="Câmbio · P0700"
        monitor.success(listOf("P0133",gearbox),2000);monitor.cleared(4000,listOf(gearbox))
        assertEquals(listOf("P0420"),monitor.success(listOf(gearbox,"P0420"),6000))
    }
}
