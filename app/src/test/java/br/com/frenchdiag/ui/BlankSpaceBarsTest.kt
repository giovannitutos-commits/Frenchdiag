package br.com.frenchdiag.ui

import android.view.MotionEvent
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.DisplayCutoutCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BlankSpaceBarsTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun tap(node:SemanticsNodeInteraction,window:android.view.Window?=null){
  rule.mainClock.advanceTimeBy(100)
  val p=node.fetchSemanticsNode().boundsInRoot.center
  rule.runOnUiThread {
   val t=android.os.SystemClock.uptimeMillis()
   listOf(MotionEvent.ACTION_DOWN to t,MotionEvent.ACTION_UP to t+40).forEach{(action,time)->
    val e=MotionEvent.obtain(t,time,action,p.x,p.y,0);e.source=android.view.InputDevice.SOURCE_TOUCHSCREEN
    if(window==null)rule.activity.dispatchTouchEvent(e)else window.callback.dispatchTouchEvent(e)
    e.recycle()
   }
  };rule.waitForIdle()
 }
 @Test fun clickableControlsPreserveBothStatesWhileEmptySpaceToggles(){
  var clicks=0;var checked by mutableStateOf(false);var text by mutableStateOf("")
  rule.runOnUiThread{rule.activity.setContent{
   FrenchDiagTheme("Escuro",false){Column(Modifier.fillMaxSize().toggleBarsOnlyOnBlankSpace()){
    Button(onClick={clicks++},modifier=Modifier.testTag("button")){Text("Action")}
    Switch(checked,{checked=it},Modifier.testTag("switch"))
    Checkbox(checked,{checked=it},Modifier.testTag("checkbox"))
    FilterChip(checked,{checked=!checked},label={Text("Choice")},modifier=Modifier.testTag("chip"))
    Card(onClick={clicks++},modifier=Modifier.fillMaxWidth().height(60.dp).testTag("card")){Text("Card")}
    Slider(.5f,{},modifier=Modifier.testTag("slider"))
    TextField(text,{text=it},modifier=Modifier.testTag("field"))
    Box(Modifier.weight(1f).fillMaxWidth().testTag("blank"))
   }}
  }}
  listOf(false,true).forEach{visible->
   rule.runOnIdle{rule.activity.setSystemBarsVisible(visible)}
   listOf("button","switch","checkbox","chip","card","slider","field").forEach{tag->
    tap(rule.onNodeWithTag(tag));rule.runOnIdle{assertEquals("Control $tag",visible,rule.activity.systemBarsVisible)}
   }
   tap(rule.onNodeWithTag("blank"));rule.runOnIdle{assertEquals(!visible,rule.activity.systemBarsVisible)}
  }
  assertEquals(4,clicks)
 }
 @Test fun controlThatRemovesItselfDoesNotBecomeABackgroundTap(){
  var shown by mutableStateOf(true)
  rule.runOnUiThread{rule.activity.setContent{
   FrenchDiagTheme("Escuro",false){Box(Modifier.fillMaxSize().toggleBarsOnlyOnBlankSpace()){
    if(shown)Button(onClick={shown=false},modifier=Modifier.testTag("remove")){Text("Remove")}
   }}
  };rule.activity.setSystemBarsVisible(false)}
  tap(rule.onNodeWithTag("remove"));rule.onNodeWithTag("remove").assertDoesNotExist()
  rule.runOnIdle{assertFalse(rule.activity.systemBarsVisible)}
 }
 @Test fun dialogControlsPreserveBarsAndItsBlankSpaceStillToggles(){
  var clicks=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){StableModal({}){
   Column(Modifier.fillMaxSize()){
    Button(onClick={clicks++},modifier=Modifier.testTag("dialog_action")){Text("Dialog action")}
    Box(Modifier.weight(1f).fillMaxWidth().testTag("dialog_blank"))
   }
  }}};rule.activity.setSystemBarsVisible(false)}
  rule.waitForIdle();val window=ShadowDialog.getLatestDialog().window!!
  tap(rule.onNodeWithTag("dialog_action"),window)
  rule.runOnIdle{assertEquals(1,clicks);assertFalse(rule.activity.systemBarsVisible)}
  tap(rule.onNodeWithTag("dialog_blank"),window)
  rule.runOnIdle{assertTrue(rule.activity.systemBarsVisible)}
  tap(rule.onNodeWithTag("dialog_action"),window)
  rule.runOnIdle{assertEquals(2,clicks);assertTrue(rule.activity.systemBarsVisible)}
 }
 @Test fun fourteenLandscapeColumnsCanBeSelectedDirectly(){
  var selected by mutableIntStateOf(4)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){
   PanelColumnChoices(selected,true,{selected=it},Modifier.fillMaxWidth())
  }}}
  rule.onNodeWithTag("landscape_columns_14").assertIsDisplayed().performClick()
  rule.runOnIdle{assertEquals(14,selected)}
  rule.onNodeWithTag("landscape_columns_14").assertIsSelected()
  val saved=PanelCodec.decode(PanelCodec.encode(PanelConfig(columns=4,landscape=PanelConfig(columns=selected))))
  assertEquals(14,saved.forOrientation(true).columns)
  assertEquals(4,saved.forOrientation(false).columns)
 }
 @Test fun orientationChipsStayBelowCameraCutoutEvenWithSystemBarsHidden(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){
   OrientationPanelEditor(DashboardState(),{},landscapeMode=false,onOrientation={_,_,_,_->},onSave={_,_,_->})
  }}}
  rule.waitForIdle();val window=ShadowDialog.getLatestDialog().window!!
  fun insets(top:Int,left:Int,visible:Boolean){
   rule.runOnUiThread{
    val cutout=DisplayCutoutCompat(android.graphics.Rect(left,top,0,0),listOf(android.graphics.Rect(150,0,210,top)))
    val i=WindowInsetsCompat.Builder().setDisplayCutout(cutout)
     .setInsets(WindowInsetsCompat.Type.displayCutout(),Insets.of(left,top,0,0))
     .setInsets(WindowInsetsCompat.Type.systemBars(),Insets.of(0,if(visible)24 else 0,0,if(visible)48 else 0))
     .setVisible(WindowInsetsCompat.Type.systemBars(),visible).build()
    ViewCompat.dispatchApplyWindowInsets(window.decorView.findViewById(android.R.id.content),i)
   };rule.waitForIdle()
  }
  insets(64,0,false)
  val hidden=rule.onNodeWithTag("edit_orientation_true").fetchSemanticsNode().boundsInRoot
  assertTrue("Landscape chip must clear the camera",hidden.top>=64f)
  insets(64,0,true)
  assertEquals(hidden.top,rule.onNodeWithTag("edit_orientation_true").fetchSemanticsNode().boundsInRoot.top,1f)
  insets(0,48,false)
  assertTrue(rule.onNodeWithTag("edit_orientation_false").fetchSemanticsNode().boundsInRoot.left>=48f)
 }
}
