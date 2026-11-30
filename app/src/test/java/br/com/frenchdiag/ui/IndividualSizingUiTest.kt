package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.IntSize
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IndividualSizingUiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun fixture(panel:PanelConfig=PanelConfig(columns=3)):DashboardState {
  val params=(1..28).map{PsaParam("Size$it","","21C1","rpm",0,1,"integer","text",1.0,6000,0,0,emptyMap(),0,0,1)}
  return DashboardState(activeProfile=PsaProfile("SIZE_TEST",0,params),selectedProfile="SIZE_TEST",selectionSaved=true,pinned=params.map{it.label},panel=panel)
 }
 private fun show(state:DashboardState,key:String?=null,onSave:(PanelConfig)->Unit){rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){androidx.compose.runtime.key(state.panel,key){PanelEditor(state,{},initialVisualKey=key){_,_,config->onSave(config)}}}}}}
 private fun progress(tag:String,value:Float){rule.onNodeWithTag(tag).performScrollTo().performSemanticsAction(SemanticsActions.SetProgress){it(value)}}
 @Test fun changingAnIndividualSizeLocksItAndTheGlobalSliderPreservesIt(){
  val state=fixture();var saved:PanelConfig?=null
  show(state,"Size1"){saved=it}
  rule.onNodeWithTag("parameter_size_lock").performScrollTo().assertIsOff()
  progress("parameter_value_size",28f)
  rule.onNodeWithTag("parameter_size_lock").performScrollTo().assertIsOn()
  rule.onNodeWithText("Salvar").performClick()
  rule.runOnIdle{assertEquals(28,saved!!.valueSize("Size1"));assertTrue("Size1" in saved!!.sizeLocks)}
  show(state.copy(panel=saved!!)){saved=it}
  rule.onNodeWithText("Layout").performClick();progress("panel_global_value_size",36f)
  rule.onNodeWithText("Salvar").performClick()
  rule.runOnIdle{assertEquals(28,saved!!.valueSize("Size1"));assertEquals(36,saved!!.valueSize("Size2"))}
  show(state.copy(panel=saved!!),"Size1"){saved=it}
  rule.onNodeWithTag("parameter_size_lock").performScrollTo().performClick().assertIsOff()
  rule.onNodeWithText("Salvar").performClick()
  rule.runOnIdle{assertEquals(36,saved!!.valueSize("Size1"))}
 }
 @Test fun choosingFourteenColumnsInPortraitEnablesSideScrolling(){
  var saved:PanelConfig?=null;show(fixture()){saved=it}
  rule.onNodeWithText("Layout").performClick()
  rule.onNodeWithTag("panel_wide").performScrollTo().assertIsOff()
  rule.onNodeWithTag("portrait_columns_14").performScrollTo().performClick().assertIsSelected()
  rule.onNodeWithTag("panel_wide").performScrollTo().assertIsOn()
  rule.onNodeWithText("Salvar").performClick()
  rule.runOnIdle{
   assertEquals(14,saved!!.columns)
   assertTrue(saved!!.widePanel)
   assertEquals(3,saved!!.forOrientation(true).columns)
  }
 }
 @Test fun landscapeUsesTheRealWindowAndSavesFourteenWithoutChangingPortrait(){
  var saved:PanelConfig?=null;val state=fixture()
  rule.runOnUiThread{rule.activity.setContent{CompositionLocalProvider(LocalWindowInfo provides object:WindowInfo{
   override val isWindowFocused=true
   override val containerSize=IntSize(873,393)
  }){FrenchDiagTheme("Escuro",false){PanelEditor(state,{}){_,_,config->saved=config}}}}}
  rule.onNodeWithTag("edit_orientation_true").assertIsSelected()
  rule.onNodeWithText("Layout").performClick()
  rule.onNodeWithTag("landscape_columns_14").performScrollTo().performClick()
  rule.onNodeWithTag("landscape_columns_16").performScrollTo().assertIsDisplayed()
  rule.onNodeWithText("Salvar").performClick()
  rule.runOnIdle{assertEquals(14,saved!!.landscape!!.columns);assertEquals(3,saved!!.columns)}
 }
 @Test fun swipingOneRowKeepsOtherRowsAndHeaderFixedWithoutArrowControls(){
  val state=fixture(PanelConfig(columns=14,widePanel=true,showExtrema=false))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Column(Modifier.fillMaxSize()){
   Text("Cabeçalho fixo",modifier=Modifier.testTag("fixed_header"));DensePanel(state)
  }}}}
  val header=rule.onNodeWithTag("fixed_header").fetchSemanticsNode().boundsInRoot
  fun position(key:String)=rule.onNodeWithTag("panel_row_scroll_$key").fetchSemanticsNode().config[SemanticsProperties.HorizontalScrollAxisRange].value()
  val initialSecond=position("Size15")
  rule.onNodeWithTag("panel_row_scroll_Size1").performTouchInput{swipeLeft(durationMillis=400)}
  rule.waitForIdle();val first=position("Size1")
  assertTrue(first>0f);assertEquals(initialSecond,position("Size15"),.5f)
  assertEquals(header,rule.onNodeWithTag("fixed_header").fetchSemanticsNode().boundsInRoot)
  rule.onNodeWithTag("panel_row_scroll_Size15").performTouchInput{swipeLeft(durationMillis=400)}
  rule.waitForIdle();assertTrue(position("Size15")>0f);assertEquals(first,position("Size1"),.5f)
  rule.onNodeWithTag("column_scroll_controls").assertDoesNotExist()
  rule.onNodeWithTag("column_previous").assertDoesNotExist();rule.onNodeWithTag("column_next").assertDoesNotExist()
 }

 @Test fun incompleteRowsDoNotScrollIntoEmptyTrailingColumns(){
  val all=fixture(PanelConfig(columns=14,widePanel=true,showExtrema=false));val state=all.copy(pinned=all.pinned.take(16))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){DensePanel(state)}}}
  val row=rule.onNodeWithTag("panel_row_scroll_Size15")
  assertEquals(0f,row.fetchSemanticsNode().config[SemanticsProperties.HorizontalScrollAxisRange].maxValue(),.5f)
  row.performTouchInput{swipeLeft(durationMillis=400)};rule.waitForIdle()
  assertEquals(0f,row.fetchSemanticsNode().config[SemanticsProperties.HorizontalScrollAxisRange].value(),.5f)
 }

}
