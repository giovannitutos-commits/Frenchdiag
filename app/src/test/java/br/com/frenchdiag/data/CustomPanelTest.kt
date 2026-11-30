package br.com.frenchdiag.data

import org.junit.Assert.*
import org.junit.Test
class CustomPanelTest {
    @Test fun visualSettingsRoundTripAndOldSettingsRemainCompatible() {
        val c=PanelConfig(columns=4,dense=true,shiftPosition=2,showExtrema=false,styles=mapOf("Coolant" to "text","Revs" to "bar"),textSizes=mapOf("Coolant" to 38),spans=mapOf("Coolant" to 2),extremaVisible=mapOf("Revs" to false),ranges=mapOf("Revs" to PanelRange(-100.0,7000.0)),alarms=mapOf("Coolant" to AlarmRule(enabled=true,limit=100.0)))
        assertEquals(c,PanelCodec.decode(PanelCodec.encode(c)))
        val old=PanelCodec.decode("{\"columns\":2,\"sizes\":{\"Coolant\":3}}")
        assertEquals(2,old.columns);assertEquals(3,old.sizes["Coolant"]);assertTrue(old.showExtrema)
        val invalid=PanelCodec.decode("{\"styles\":{\"a\":\"oops\"},\"ranges\":{\"b\":{\"min\":4,\"max\":1}},\"textSizes\":{\"a\":100}}")
        assertTrue(invalid.styles.isEmpty());assertTrue(invalid.ranges.isEmpty());assertEquals(48,invalid.textSizes["a"])
    }
    @Test fun densityPresetPreservesReadingsAndAlarmConfiguration() {
        val c=PanelConfig(columns=2,fontSize=36,sizes=mapOf("Coolant" to 3),textSizes=mapOf("Coolant" to 48),spans=mapOf("Coolant" to 2),styles=mapOf("Coolant" to "bar"),ranges=mapOf("Coolant" to PanelRange(0.0,120.0)),alarms=mapOf("Coolant" to AlarmRule(true,100.0)))
        val compact=c.moreReadings()
        assertTrue(compact.dense);assertEquals(2,compact.columns);assertEquals(16,compact.fontSize);assertEquals(16,compact.valueSize("Coolant"));assertEquals(2,compact.spans["Coolant"])
        assertEquals(c.alarms,compact.alarms);assertEquals(c.styles,compact.styles);assertEquals(c.ranges,compact.ranges)
    }
    @Test fun referenceLayoutPutsPriorityCardsFirstWithoutDroppingAlarmConfiguration() {
        fun p(k:String)=PsaParam(k,k,"","",0,0,"integer","text",1.0,100,0,0,emptyMap(),0,0,1)
        val available=listOf(p("Revs"),p("Battery"),p("Coolant"),p("OilTemp"))
        assertEquals(listOf("Battery","Coolant","OilTemp","Revs"),referencePanelOrder(available,listOf("Revs","Battery")))
        val c=PanelConfig(alarms=mapOf("Coolant" to AlarmRule(true,103.0)),ranges=mapOf("Revs" to PanelRange(0.0,7000.0)))
        val next=c.referenceCompact(available)
        assertTrue(next.dense);assertEquals(2,next.columns);assertFalse(next.showExtrema);assertEquals(c.alarms,next.alarms);assertEquals(c.ranges,next.ranges)
    }
    @Test fun extremaAccumulateOnlyValidSamplesAndResetStartsANewWindow() {
        var e=PanelExtrema.update(emptyMap(),mapOf("a" to Reading(12.0,"",0)))
        e=PanelExtrema.update(e,mapOf("a" to Reading(8.0,"",1),"b" to Reading(-2.0,"",1)))
        e=PanelExtrema.update(e,mapOf("a" to Reading(20.0,"",2)))
        listOf(null,Double.NaN,Double.POSITIVE_INFINITY).forEach{e=PanelExtrema.update(e,mapOf("a" to Reading(it,"",3)))}
        assertEquals(8.0 to 20.0,e["a"]);assertEquals(-2.0 to -2.0,e["b"])
        val reset=PanelExtrema.update(emptyMap(),mapOf("a" to Reading(15.0,"",4)))
        assertEquals(15.0 to 15.0,reset["a"])
    }
}
