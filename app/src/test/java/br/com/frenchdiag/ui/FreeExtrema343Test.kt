package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w600dp-h900dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FreeExtrema343Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 @Test fun draggingAnExtremeLeavesGaugeAndOtherExtremeStillAndSurvivesOrientation(){
  val initial=MeterSlot("Revs",showIcon=false,portraitPlacement=MeterPlacement(.1f,.1f,.4f,.35f))
  var settings by mutableStateOf(MeterSettings(listOf(initial)))
  var landscape by mutableStateOf(false)
  var gaugeDrags=0
  val reading=InstrumentReading("Revs","Rotação",3000.0,"3000","rpm",0.0,7000.0,3000.0,null,observedMin=800.0,observedMax=6200.0)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){
   FreeMeterCanvas(DashboardState(),settings,listOf(reading),landscape,true,0,
    Modifier.size(if(landscape)560.dp else 400.dp,if(landscape)400.dp else 650.dp).background(Color.Black),
    onSelect={},onPlace={_,_->gaugeDrags++},onBeginEdit={},onTapControls={},
    onMoveExtrema={_,minimum,position->settings=MeterSettings(listOf(settings.slots[0].withExtremaPosition(minimum,landscape,position)))})
  }}}
  val high=rule.onNodeWithTag("free_meter_max_0").fetchSemanticsNode().boundsInRoot
  val meter=rule.onNodeWithTag("free_meter_0").fetchSemanticsNode().boundsInRoot
  rule.onNodeWithTag("free_meter_min_0").performTouchInput{swipe(center,center+Offset(190f,300f),500)}
  val low=rule.onNodeWithTag("free_meter_min_0").fetchSemanticsNode().boundsInRoot
  assertTrue("Minimum is free outside the gauge",low.top>meter.bottom)
  assertEquals(high,rule.onNodeWithTag("free_meter_max_0").fetchSemanticsNode().boundsInRoot)
  assertEquals(meter,rule.onNodeWithTag("free_meter_0").fetchSemanticsNode().boundsInRoot)
  assertEquals(0,gaugeDrags)
  val portrait=settings.slots[0].minPortrait
  rule.runOnIdle{landscape=true}
  rule.onNodeWithTag("free_meter_min_0").performTouchInput{swipe(center,center+Offset(90f,-50f),500)}
  assertNotNull(settings.slots[0].minLandscape);assertEquals(portrait,settings.slots[0].minPortrait)
  rule.runOnIdle{landscape=false;settings=MeterCodec.decode(MeterCodec.encode(settings))}
  assertEquals(portrait,settings.slots[0].minPortrait)
  assertEquals(low,rule.onNodeWithTag("free_meter_min_0").fetchSemanticsNode().boundsInRoot)
 }
}
