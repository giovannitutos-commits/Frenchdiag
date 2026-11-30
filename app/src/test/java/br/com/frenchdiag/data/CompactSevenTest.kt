package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class CompactSevenTest {
    @Test fun sixColumnsAndSidewaysPreferenceRoundTripWithoutChangingAlarmKeys(){
        val c=PanelConfig(columns=6,widePanel=true,shortLabels=true,alarms=mapOf("TurboInstr" to AlarmRule(true,1.5)),styles=mapOf("TurboInstr" to "bar"))
        assertEquals(c,PanelCodec.decode(PanelCodec.encode(c)));assertEquals(6,c.moreReadings().columns);assertTrue(c.moreReadings().widePanel)
    }
    @Test fun abbreviationsDoNotRenameProtocolKeysAndCanBeTurnedOff(){
        val p=PsaParam("TurboInstr","","21C1","bar",0,1,"double","text",1.0,100,0,0,emptyMap(),0,0,1)
        assertEquals("Turbo sol.",panelTitle(p,DashboardState()));assertEquals("Turbo solicitado",panelTitle(p,DashboardState(panel=PanelConfig(shortLabels=false))));assertEquals("TurboInstr",p.label)
    }
}
