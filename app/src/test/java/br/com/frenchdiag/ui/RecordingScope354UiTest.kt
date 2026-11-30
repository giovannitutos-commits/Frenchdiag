package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Icon
import androidx.compose.foundation.background
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RecordingScope354UiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 @Test fun scopeControlCanBeChangedBeforeRecordingStarts(){
  var all by mutableStateOf(false)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Column{RecordingScopeControl(all){all=it}}}}}
  rule.onNodeWithTag("record_all_parameters").assertIsOff().performClick().assertIsOn()
  rule.runOnIdle{assertTrue(all)}
 }
 @Test fun normalSettingsExposeScopeWithoutAdvancedModeAndSaveChoice(){
  var saved:Boolean?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){SettingsSheet(DashboardState(),{},{},{},{},{},{},onSave={_,_,_,_,_->},onRecordingScope={saved=it})}}}
  rule.onNodeWithTag("settings_group_4").performScrollTo().performClick()
  rule.onNodeWithTag("record_all_parameters").performScrollTo().assertIsOff().performClick()
  rule.onNodeWithTag("settings_save").performClick()
  rule.runOnIdle{assertEquals(true,saved)}
 }
 @Test fun recordingBadgeShowsAcrossDockStylesAndStopsWithRecording(){
  var recording by mutableStateOf(false);var style by mutableStateOf(0)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){CompositionLocalProvider(LocalRecordingActive provides recording){
   when(style){0->ExpressiveDock(0,{});1->TraditionalDock(0,{},{ });else->ExpressiveRail(0,{},false)}
  }}}}
  rule.onNodeWithTag("dock_recording_indicator",useUnmergedTree=true).assertDoesNotExist()
  rule.runOnIdle{recording=true}
  for(i in 0..2){rule.runOnIdle{style=i};rule.onNodeWithTag("dock_recording_indicator",useUnmergedTree=true).assertExists()}
  rule.runOnIdle{recording=false};rule.onNodeWithTag("dock_recording_indicator",useUnmergedTree=true).assertDoesNotExist()
 }
 @Test fun recordingBadgeActuallyPulsesWithoutMovingTheIcon(){
  rule.mainClock.autoAdvance=false
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Box(Modifier.background(Color.Black).testTag("recording_marker_frame")){CompositionLocalProvider(LocalRecordingActive provides true){RecordingNavMarker(4){Icon(tabIcons[4],null)}}}}}}
  fun redSum():Long{
   rule.waitForIdle();val bounds=rule.onNodeWithTag("dock_recording_indicator",useUnmergedTree=true).fetchSemanticsNode().boundsInRoot
   var sum=0L;rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));for(y in bounds.top.toInt().coerceAtLeast(0) until bounds.bottom.toInt().coerceAtMost(b.height))for(x in bounds.left.toInt().coerceAtLeast(0) until bounds.right.toInt().coerceAtMost(b.width))sum+=android.graphics.Color.red(b.getPixel(x,y));b.recycle()};return sum
  }
  rule.mainClock.advanceTimeBy(50);val first=redSum();val frame=rule.onNodeWithTag("recording_marker_frame").fetchSemanticsNode().boundsInRoot;rule.mainClock.advanceTimeBy(650);val second=redSum();assertEquals(frame,rule.onNodeWithTag("recording_marker_frame").fetchSemanticsNode().boundsInRoot)
  assertTrue("Recording animation changes rendered pixels",kotlin.math.abs(first-second)>10)
 }

}
