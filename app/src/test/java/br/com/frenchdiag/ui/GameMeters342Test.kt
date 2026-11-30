package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w600dp-h900dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GameMeters342Test {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    private val reading=InstrumentReading("Revs","Rotação",4250.0,"4250","rpm",0.0,7000.0,4250.0,null,observedMin=850.0,observedMax=6250.0)
    @Test fun everyNewStyleDrawsCurrentValuesAndBothExtremes(){
        val styles=GAME_METER_STYLES.toList()
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){
            Column(Modifier.fillMaxSize().background(Color(0xFF070D13)).padding(12.dp)){
                styles.chunked(2).forEachIndexed{row,pair->Row{
                    pair.forEachIndexed{col,style->Column(Modifier.weight(1f)){
                        Text(style,color=Color.White)
                        MeterDial(reading,row*2+col,Color.White,Color(0xFF65E7FF),220.dp,style,MeterSlot("Revs",style=style,showIcon=false))
                    }}
                }}
            }
        }}}
        styles.indices.forEach{i->
            rule.onNodeWithTag("gauge_value_$i").assertExists()
            rule.onNodeWithTag("meter_min_$i").assertIsDisplayed()
            rule.onNodeWithTag("meter_max_$i").assertIsDisplayed()
        }
        capture("game-meters-342.png")
    }
    @Test fun changingPositionMovesOnlyTheSelectedExtremeAndCanHideBoth(){
        var slot by mutableStateOf(MeterSlot("Revs",showIcon=false))
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){MeterDial(reading,0,Color.White,Color.Cyan,300.dp,slot=slot)}}}
        val low=rule.onNodeWithTag("meter_min_0").fetchSemanticsNode().boundsInRoot
        val high=rule.onNodeWithTag("meter_max_0").fetchSemanticsNode().boundsInRoot
        rule.runOnIdle{slot=slot.copy(minX=.5f,minY=.1f)}
        val moved=rule.onNodeWithTag("meter_min_0").fetchSemanticsNode().boundsInRoot
        assertTrue(moved.top<low.top);assertTrue(moved.left>low.left)
        assertEquals(high,rule.onNodeWithTag("meter_max_0").fetchSemanticsNode().boundsInRoot)
        rule.runOnIdle{slot=slot.copy(showExtrema=false)}
        rule.onNodeWithTag("meter_min_0").assertDoesNotExist();rule.onNodeWithTag("meter_max_0").assertDoesNotExist()
    }
    private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{
        val view=rule.activity.window.decorView
        val bitmap=android.graphics.Bitmap.createBitmap(view.width,view.height,android.graphics.Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        val file=File(System.getProperty("screenshotDir"),name);file.parentFile.mkdirs()
        file.outputStream().use{bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()
    }}
}
