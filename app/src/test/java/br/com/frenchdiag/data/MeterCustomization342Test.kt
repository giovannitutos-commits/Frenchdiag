package br.com.frenchdiag.data

import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test

class MeterCustomization342Test {
    @Test fun independentExtremaPositionsAndStylesSurviveExportAndImport(){
        val styles=listOf("race_hud","race_tacho","race_led","rally","vertical","dual_arc")
        val slots=styles.mapIndexed{i,style->MeterSlot("Revs",style=style,minX=.13f,minY=.27f,maxX=.81f,maxY=.72f,extremaSp=18,showExtrema=i%2==0)}
        val layout=MeterSettings(slots)
        assertTrue(MeterCodec.valid(layout))
        assertEquals(layout,MeterCodec.decode(MeterCodec.encode(layout)))
    }
    @Test fun olderLayoutsKeepTheirStylesAndReceiveSafeDefaults(){
        val old=JSONArray(MeterCodec.encode(MeterSettings(listOf(MeterSlot("Coolant",style="classic")))))
        val item=old.getJSONObject(0)
        listOf("showExtrema","minX","minY","maxX","maxY","extremaSp").forEach{item.remove(it)}
        assertEquals(MeterSlot("Coolant",style="classic"),MeterCodec.decode(old.toString()).slots.single())
    }
    @Test fun rejectsPositionsThatWouldMoveTextOutsideTheInstrument(){
        val slot=MeterSlot("Revs")
        listOf(slot.copy(minX=Float.NaN),slot.copy(minY=-.1f),slot.copy(maxX=1.1f),slot.copy(maxY=Float.POSITIVE_INFINITY),slot.copy(extremaSp=0)).forEach{
            assertFalse(MeterCodec.valid(MeterSettings(listOf(it))))
        }
    }
}
