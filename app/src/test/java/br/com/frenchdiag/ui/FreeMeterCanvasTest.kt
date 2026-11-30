package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.*
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w600dp-h900dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FreeMeterCanvasTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    private var saved:MeterSettings?=null
    private fun initial()=MeterSettings(listOf(MeterSlot("0C",style="minimal",portraitPlacement=MeterPlacement(.1f,.3f,.3f,.25f),landscapePlacement=MeterPlacement(.2f,.2f,.3f,.4f)),MeterSlot("05",style="text",showScale=false,portraitPlacement=MeterPlacement(.8f,.8f,.3f,.2f),landscapePlacement=MeterPlacement(.8f,.8f,.3f,.2f))))
    private fun show(settings:MeterSettings=initial()){
        rule.runOnUiThread{rule.activity.setContent{
            var current by remember{mutableStateOf(settings)}
            FrenchDiagTheme("Escuro",false){FullShiftScreen(DashboardState(meters=current,fullShift=FullShiftSettings(sound=false,vibration=false)),{},{},{saved=it;current=it})}
        }}
    }
    private fun edit(){rule.onNodeWithTag("shift_screen").performClick();rule.onNodeWithTag("edit_free_layout").performClick()}
    @Test fun draggingAndCornerResizingPersistWithoutReopeningAndroidBars(){
        val source=initial();show(source);edit()
        val before=rule.onNodeWithTag("free_meter_0").getUnclippedBoundsInRoot()
        rule.onNodeWithTag("free_meter_0").performTouchInput{swipe(center,center+Offset(70f,80f),400)}
        val moved=rule.onNodeWithTag("free_meter_0").getUnclippedBoundsInRoot()
        assertTrue(moved.left>before.left+20.dp);assertTrue(moved.top>before.top+20.dp)
        rule.onNodeWithTag("resize_meter_0",useUnmergedTree=true).performTouchInput{swipe(center,center+Offset(60f,60f),400)}
        val resized=rule.onNodeWithTag("free_meter_0").getUnclippedBoundsInRoot()
        assertTrue(resized.width>moved.width+20.dp);assertTrue(resized.height>moved.height+20.dp)
        rule.onNodeWithTag("save_free_layout").performClick()
        rule.runOnIdle{val result=requireNotNull(saved);assertTrue(result.slots[0].portraitPlacement!!.x>source.slots[0].portraitPlacement!!.x);assertTrue(result.slots[0].portraitPlacement!!.width>source.slots[0].portraitPlacement!!.width);assertEquals(source.slots[0].landscapePlacement,result.slots[0].landscapePlacement);assertFalse(rule.activity.systemBarsVisible)}
    }
    @Test fun addTextInformationThenRemoveAndSaveAnEmptyBoard(){
        show(MeterSettings(emptyList()));edit()
        rule.onNodeWithTag("add_free_meter").performClick();rule.onNodeWithTag("add_text_type").performClick()
        rule.onNodeWithTag("meter_pick___clock__").performScrollTo().performClick()
        rule.onNodeWithTag("free_meter_0").assertExists()
        rule.onNodeWithContentDescription("Mais opções do layout").performClick();rule.onNodeWithText("Remover selecionado").performClick()
        rule.onNodeWithTag("free_meter_0").assertDoesNotExist()
        rule.onNodeWithTag("save_free_layout").performClick()
        rule.runOnIdle{assertTrue(requireNotNull(saved).slots.isEmpty())}
    }
    @Test fun clockAndOnlyTextRemainAfterSaveAndDoNotShowRelativePressureLabel(){
        show(MeterSettings(emptyList()));edit()
        rule.onNodeWithTag("add_free_meter").performClick();rule.onNodeWithTag("add_text_type").performClick()
        rule.onNodeWithTag("meter_pick___clock__").performScrollTo().performClick();rule.onNodeWithTag("save_free_layout").performClick()
        rule.onNodeWithTag("gauge_0").assertExists()
        rule.onAllNodesWithText("Pressão relativa",substring=true).assertCountEquals(0)
        rule.runOnIdle{assertEquals("text",requireNotNull(saved).slots.single().style);assertEquals("__clock__",requireNotNull(saved).slots.single().parameter)}
    }
    @Test fun cancellingAnEditLeavesTheSavedLayoutUntouched(){
        show();edit();rule.onNodeWithTag("free_meter_0").performTouchInput{swipe(center,center+Offset(50f,60f),400)}
        rule.onNodeWithContentDescription("Cancelar edição").performClick()
        rule.runOnIdle{assertNull(saved)}
    }
    @Test @Config(qualifiers="pt-rBR-w900dp-h600dp-land-mdpi") fun landscapeDragKeepsPortraitPosition(){
        val source=initial();show(source);edit()
        rule.onNodeWithTag("free_meter_0").performTouchInput{swipe(center,center+Offset(80f,60f),400)}
        rule.onNodeWithTag("save_free_layout").performClick()
        rule.runOnIdle{val result=requireNotNull(saved);assertEquals(source.slots[0].portraitPlacement,result.slots[0].portraitPlacement);assertTrue(result.forOrientation324(true).slots[0].landscapePlacement!!.x>source.slots[0].landscapePlacement!!.x)}
    }
    @Test fun textParametersRespectFreshnessAndAppInformationDoesNotNeedVehicleData(){
        val now=10000L;val p=PsaParam("Gear","Marcha","21AB","",0,0,"text","text",1.0,0,0,0,mapOf(4 to "D"),0,0,1)
        val state=DashboardState(connected=true,activeProfile=PsaProfile("TEST",0,listOf(p)),readings=mapOf("Gear" to Reading(null,"D",now)))
        assertEquals("D",meterReading(state,MeterSlot("Gear",style="text"),now).text)
        assertEquals("—",meterReading(state,MeterSlot("Gear",style="text"),now+9000).text)
        assertEquals("—",meterReading(state.copy(connected=false),MeterSlot("Gear",style="text"),now).text)
        assertEquals("Desconectado",meterReading(state.copy(connected=false),MeterSlot("__connection__",style="text"),now).text)
        assertEquals("TEST",meterReading(state.copy(connected=false),MeterSlot("__ecu__",style="text"),now).text)
    }
    @Test @Config(qualifiers="pt-rBR-w1100dp-h800dp-land-mdpi") fun allStylesRenderOnBlackWithoutTheRedBackdrop(){
        val settings=MeterSettings(METER_STYLES.map{(style,name)->MeterSlot("0C",style=style,label=name,showScale=false)})
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){FullShiftScreen(DashboardState(meters=settings,connected=true,demo=true,values=mapOf("0C" to 2450.0),rpmAt=android.os.SystemClock.elapsedRealtime(),fullShift=FullShiftSettings(sound=false,vibration=false)),{},{})}}}
        settings.slots.indices.forEach{i->rule.onNodeWithTag("gauge_$i").assertExists()}
        rule.runOnIdle{val v=rule.activity.window.decorView;val bitmap=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(bitmap));assertEquals(android.graphics.Color.BLACK,bitmap.getPixel(1,v.height-2));val file=File(System.getProperty("screenshotDir"),"free-style-grid.png");file.parentFile.mkdirs();file.outputStream().use{bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()}
    }
}
