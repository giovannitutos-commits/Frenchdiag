package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class FullShiftTest {
 @org.junit.Test fun sharedTargetPreservesStrictOrderedColorBands(){
  val source=FullShiftSettings()
  listOf(500,3000,6000,12000).forEach{target->val result=FullShift.withTarget(source,target);org.junit.Assert.assertEquals(target,result.target);org.junit.Assert.assertTrue(FullShift.valid(result))}
 }

    private val s=FullShiftSettings()
    @Test fun colorBoundariesAndMaximum() {
        assertEquals("#00695C",FullShift.color(s,0.0,1000,1100))
        assertEquals("#1565C0",FullShift.color(s,3000.0,1000,1100))
        assertEquals("#F9A825",FullShift.color(s,4500.0,1000,1100))
        assertEquals(s.maxColor,FullShift.color(s,6000.0,1000,1100))
        assertEquals(s.maxColor,FullShift.color(s,5950.0,1000,1100,true))
        assertEquals("#EF6C00",FullShift.color(s,5899.0,1000,1100,true))
    }
    @Test fun missingOrStaleRpmHasNoColor() {
        assertNull(FullShift.color(s,null,1000,1100))
        assertNull(FullShift.color(s,6500.0,1000,2501))
        assertNull(FullShift.color(s,Double.NaN,1000,1100))
        assertNull(FullShift.color(s,-1.0,1000,1100))
        assertNull(FullShift.color(s,6000.0,1200,1100))
    }
    @Test fun validatesRangesAndColors() {
        assertTrue(FullShift.valid(s))
        assertFalse(FullShift.valid(s.copy(target=0)))
        assertFalse(FullShift.valid(s.copy(zones=listOf(RpmColor(100,"#000000")))))
        assertFalse(FullShift.valid(s.copy(zones=s.zones.reversed())))
        assertFalse(FullShift.valid(s.copy(zones=s.zones+RpmColor(6000,"#FFFFFF"))))
        assertFalse(FullShift.valid(s.copy(maxColor="#INVALID")))
        assertFalse(FullShift.valid(s.copy(zones=emptyList())))
    }
    @Test fun persistenceAndLegacyLowTarget() {
        val custom=s.copy(sound=false,vibration=true,soundUri="content://audio/beep",maxColor="#FFFFFF")
        assertEquals(custom,FullShift.decode(FullShift.encode(custom)))
        val fallback=FullShift.decode(null,1200)
        assertEquals(1200,fallback.target);assertTrue(FullShift.valid(fallback))
        assertTrue(FullShift.valid(FullShift.decode("bad json")))
    }
    @Test fun alarmNewFieldsAndOldDefaults() {
        val rule=AlarmRule(enabled=true,vibration=true,soundUri="content://audio/approved")
        val c=PanelConfig(alarms=mapOf("Coolant" to rule))
        assertEquals(c,PanelCodec.decode(PanelCodec.encode(c)))
        val old=PanelCodec.decode("{\"alarms\":{\"Coolant\":{\"enabled\":true,\"limit\":100}}}").alarms.getValue("Coolant")
        assertFalse(old.vibration);assertEquals("",old.soundUri)
    }
}
