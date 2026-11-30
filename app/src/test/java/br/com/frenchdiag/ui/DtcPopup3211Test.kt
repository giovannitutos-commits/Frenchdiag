package br.com.frenchdiag.ui

import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[35],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DtcPopup3211Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 @Test fun popupListsCodesAndTapOpensFaultsWithTheClearAction(){
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  model.markInitialConnectionShown();model.setAutoConnect(false)
  val state=DashboardState(connected=true,dtcRead=true,codes=listOf("P0300","P0420"),dtcNotice=DtcEvent(1,listOf("P0300","P0420"),SystemClock.elapsedRealtime()),dtcSettings=DtcAlertSettings(sound=false))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,state)}}}
  rule.onNodeWithTag("dtc_popup_codes",useUnmergedTree=true).assertTextContains("P0300\nP0420")
  rule.onNodeWithTag("new_dtc_notice").performClick()
  rule.onNodeWithTag("dtc_target_selector").assertExists()
  rule.onNodeWithTag("clear_dtc_button").assertExists()
  rule.onNodeWithTag("clear_dtc_button").performScrollTo().performClick()
  rule.onNodeWithText("Sim, apagar falhas").assertExists()
 }
 @Test fun timeoutKeepsPopupForFifteenSecondsThenDismissesOnlyOnce(){
  var dismissals=0
  val event=DtcEvent(2,listOf("P0133"),SystemClock.elapsedRealtime())
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Box(Modifier.fillMaxSize()){DtcNotice(event,{}, {dismissals++})}}}}
  rule.waitForIdle()
  rule.mainClock.autoAdvance=false
  rule.onNodeWithTag("new_dtc_notice").assertExists()
  rule.mainClock.advanceTimeBy(14000);rule.onNodeWithTag("new_dtc_notice").assertExists()
  rule.mainClock.advanceTimeBy(1200);rule.waitForIdle()
  rule.onNodeWithTag("new_dtc_notice").assertDoesNotExist();assertEquals(1,dismissals)
 }
 @Test fun closeButtonDoesNotOpenFaultsOrWaitForTheTimeout(){
  var opens=0;var closes=0
  val event=DtcEvent(3,listOf("Direção · U0121"),SystemClock.elapsedRealtime())
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){DtcNotice(event,{opens++},{closes++})}}}
  rule.onNodeWithTag("dismiss_dtc_popup").performClick()
  rule.onNodeWithTag("new_dtc_notice").assertDoesNotExist();assertEquals(0,opens);assertEquals(1,closes)
 }
 @Test fun expiredEventDoesNotReappearWhenTheViewIsRecreated(){
  var dismissals=0
  val event=DtcEvent(5,listOf("P0420"),SystemClock.elapsedRealtime()-16000)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){DtcNotice(event,{}, {dismissals++})}}}
  rule.waitForIdle();rule.onNodeWithTag("new_dtc_notice").assertDoesNotExist();assertEquals(1,dismissals)
 }
 @Test fun closedPopupDoesNotDismissAgainAtItsOriginalDeadline(){
  var dismissals=0
  val event=DtcEvent(6,listOf("P0300"),SystemClock.elapsedRealtime())
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){DtcNotice(event,{}, {dismissals++})}}}
  rule.onNodeWithTag("dismiss_dtc_popup").performClick();rule.mainClock.advanceTimeBy(16000)
  rule.onNodeWithTag("new_dtc_notice").assertDoesNotExist();assertEquals(1,dismissals)
 }
 @Test @Config(qualifiers="pt-rBR-w873dp-h393dp-land-mdpi") fun clusterPopupNavigatesToTheSameFaultScreen(){
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  model.markInitialConnectionShown();model.setAutoConnect(false)
  var state by mutableStateOf(DashboardState(appearance=AppAppearance(dockStyle="CLASSIC"),fullShift=FullShiftSettings(sound=false,vibration=false),dtcSettings=DtcAlertSettings(sound=false)))
  rule.runOnUiThread{rule.activity.setSystemBarsVisible(true);rule.activity.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,state)}}}
  rule.onNodeWithTag("reveal_dock").performClick()
  rule.onNodeWithTag("traditional_tab_1").performClick()
  rule.onNodeWithTag("shift_screen").assertExists()
  rule.runOnIdle{state=state.copy(connected=true,codes=listOf("P0299"),dtcRead=true,dtcNotice=DtcEvent(4,listOf("P0299"),SystemClock.elapsedRealtime()))}
  rule.onNodeWithTag("dtc_popup_codes",useUnmergedTree=true).assertTextContains("P0299")
  rule.onNodeWithTag("new_dtc_notice").performClick()
  rule.onNodeWithTag("shift_screen").assertDoesNotExist()
  rule.onNodeWithTag("dtc_target_selector").assertExists()
  rule.onNodeWithTag("clear_dtc_button").assertExists()
 }
}
