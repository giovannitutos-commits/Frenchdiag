package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class PanelOrientationTest {
    @Test fun independentGridsShareChosenReadingsAndFormatsAcrossOrientations(){
        val c=PanelConfig(columns=3,styles=mapOf("a" to "bar"),alarms=mapOf("a" to AlarmRule(true,10.0)),landscape=PanelConfig(columns=16,fontSize=12,styles=mapOf("a" to "text"),showExtrema=false),landscapePinned=listOf("b","a"),landscapeFormats=mapOf("a" to "text"))
        assertEquals(c,PanelCodec.decode(PanelCodec.encode(c)))
        val s=DashboardState(panel=c,pinned=listOf("a"),formats=mapOf("a" to "progress"),selectionSaved=true)
        assertEquals(3,s.forPanelOrientation(false).panel.columns);assertEquals(16,s.forPanelOrientation(true).panel.columns)
        assertEquals(listOf("a"),s.forPanelOrientation(false).pinned);assertEquals(listOf("a"),s.forPanelOrientation(true).pinned);assertEquals(s.formats,s.forPanelOrientation(true).formats)
        assertEquals(c.alarms,s.forPanelOrientation(true).panel.alarms);assertEquals(c,s.panel)
    }
    @Test fun oldPortraitIsPreservedAndLandscapeStartsFromTheSameGridUntilCustomized(){
        val c=PanelCodec.decode("{\"columns\":4,\"fontSize\":24}")
        assertEquals(4,c.forOrientation(false).columns);assertEquals(24,c.forOrientation(false).fontSize)
        assertEquals(4,c.forOrientation(true).columns);assertEquals(c.showExtrema,c.forOrientation(true).showExtrema)
        assertEquals(4,c.columns)
    }
    @Test fun overviewDoesNotChangeChosenStylesOrAlarmThresholds(){
        val c=PanelConfig(styles=mapOf("x" to "bar"),alarms=mapOf("x" to AlarmRule(true,12.0)))
        val n=c.overview();assertEquals(c.styles,n.styles);assertEquals(c.alarms,n.alarms);assertTrue(n.columns>6);assertEquals(12,n.fontSize)
    }
}
