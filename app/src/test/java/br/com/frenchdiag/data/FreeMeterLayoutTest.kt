package br.com.frenchdiag.data

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONArray
import org.json.JSONObject

class FreeMeterLayoutTest {
    @Test fun draggingAndResizingStayInsideTheScreenAndRespectOrientation(){
        val start=MeterPlacement(.5f,.5f,.25f,.3f)
        val moved=start.moved(900f,-900f,400f,800f)
        assertEquals(1f,moved.x,0f);assertEquals(0f,moved.y,0f)
        val resized=moved.resized(800f,-800f,400f,800f)
        assertEquals(moved.width,resized.width,.00001f);assertEquals(.07f,resized.height,0f);assertTrue(resized.valid())
        assertEquals(moved.x*(1-moved.width),resized.x*(1-resized.width),.00001f)
        assertEquals(1f,start.copy(x=0f,y=0f).resized(900f,900f,400f,800f).width,0f)
        val slot=MeterSlot("0C",portraitPlacement=start,landscapePlacement=MeterPlacement(0f,1f,.5f,.4f))
        val changed=slot.withPlacement(moved,false)
        assertEquals(moved,changed.portraitPlacement);assertEquals(slot.landscapePlacement,changed.landscapePlacement)
    }
    @Test fun allStylesAndTwentyFourMixedWidgetsRoundTrip(){
        val s=MeterSettings(List(24){i->MeterSlot(if(i%2==0)"0C"else"05",style=METER_STYLES[i%METER_STYLES.size].first,label="Instrumento $i",showUnit=i%2==0,showAge=true,portraitPlacement=defaultMeterPlacement(i,24,false),landscapePlacement=defaultMeterPlacement(i,24,true))})
        assertTrue(MeterCodec.valid(s));assertEquals(s,MeterCodec.decode(MeterCodec.encode(s)))
        val saved=LayoutFileCodec.snapshot(DashboardState(meters=s))
        assertEquals(s,LayoutFileCodec.decode(LayoutFileCodec.encode(saved)).meters)
        assertFalse(MeterCodec.valid(s.copy(slots=s.slots+MeterSlot("0C"))))
        val empty=MeterSettings(emptyList());assertEquals(empty,MeterCodec.decode(MeterCodec.encode(empty)))
        assertEquals(MeterSettings(),MeterCodec.decode(null))
    }
    @Test fun oldLayoutsHaveDefaultsAndAddingDoesNotMoveExistingWidgets(){
        val source=MeterSettings().freezePlacements()
        val enlarged=source.copy(slots=source.slots+MeterSlot("05",style="text",portraitPlacement=MeterPlacement()))
        source.slots.indices.forEach{i->assertEquals(source.slots[i],enlarged.slots[i])}
        val layout=JSONObject(LayoutFileCodec.encode(LayoutFileCodec.snapshot(DashboardState())))
        val a=layout.getJSONArray("meters")
        for(i in 0 until a.length())for(key in listOf("portraitPlacement","landscapePlacement","label","showUnit","showAge"))a.getJSONObject(i).remove(key)
        val decoded=LayoutFileCodec.decode(layout.toString())
        assertEquals(3,decoded.meters.slots.size);assertTrue(decoded.meters.slots.all{it.portraitPlacement==null && it.showUnit})
    }
    @Test fun invalidCoordinatesCannotSilentlyBecomeAnImportedLayout(){
        val j=JSONObject(LayoutFileCodec.encode(LayoutFileCodec.snapshot(DashboardState(meters=MeterSettings().freezePlacements()))))
        j.getJSONArray("meters").getJSONObject(0).getJSONObject("portraitPlacement").put("width",4.0)
        try{LayoutFileCodec.decode(j.toString());fail("Invalid geometry must be rejected")}catch(_:IllegalArgumentException){}
        assertFalse(MeterPlacement(Float.NaN,0f,.3f,.3f).valid())
    }
}
