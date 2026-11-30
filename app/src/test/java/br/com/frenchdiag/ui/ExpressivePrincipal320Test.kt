@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[35],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExpressivePrincipal320Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{
  val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0}
  val node=android.graphics.RenderNode("qa").apply{setPosition(0,0,v.width,v.height)};val canvas=node.beginRecording();v.draw(canvas);node.endRecording()
  val rendered=org.robolectric.util.ReflectionHelpers.callStaticMethod<android.graphics.Bitmap>(android.graphics.HardwareRenderer::class.java,"createHardwareBitmap",org.robolectric.util.ReflectionHelpers.ClassParameter.from(android.graphics.RenderNode::class.java,node),org.robolectric.util.ReflectionHelpers.ClassParameter.from(Int::class.javaPrimitiveType!!,v.width),org.robolectric.util.ReflectionHelpers.ClassParameter.from(Int::class.javaPrimitiveType!!,v.height))
  val b=rendered.copy(android.graphics.Bitmap.Config.ARGB_8888,false);rendered.recycle();val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()
 }}
 @Test fun recordingToolbarIsAbsentAndClusterStillOpens(){
  val app=rule.activity.application as br.com.frenchdiag.FrenchDiagApplication;val model=app.carRuntime.model
  model.markInitialConnectionShown();model.setAutoConnect(false)
  rule.runOnUiThread{rule.activity.setSystemBarsVisible(true);rule.activity.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,DashboardState())}}}
  rule.onNodeWithTag("recording_floating_toolbar").assertDoesNotExist()
  capture("320-principal-panel.png")
  rule.onNodeWithTag("reveal_dock").performClick();rule.onNodeWithTag("dock_tab_1").performClick();rule.onNodeWithTag("shift_screen").assertExists()
 }
 @Test fun emptySuccessRequiresCompletedSuccessfulQuery(){
  assertFalse(showDtcSuccess320(DashboardState(),true))
  assertFalse(showDtcSuccess320(DashboardState(dtcRead=true,dtcLoading=true),true))
  assertFalse(showDtcSuccess320(DashboardState(dtcRead=true,dtcPollError="Timeout"),true))
  assertFalse(showDtcSuccess320(DashboardState(dtcRead=true),false))
  assertTrue(showDtcSuccess320(DashboardState(dtcRead=true),true))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){DtcSuccessBadge320()}}}
  rule.onNodeWithTag("dtc_success_badge").assertIsDisplayed()
  rule.onNodeWithText("Nenhuma falha encontrada").assertIsDisplayed();capture("320-principal-dtc-badge.png")
 }
 @Test fun headerKeepsTechnicalDetailsOutAndControlsAreIndependent(){
  var connect=0;var record=0;var edit=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){LiveHeader320("Painel",DashboardState(),false,{connect++},{record++},{edit++},false)}}}
  rule.onNodeWithTag("header_screen_title").assertTextEquals("Painel")
  rule.onNodeWithText("Conectar").assertIsDisplayed()
  rule.onNodeWithTag("header_status_pill").performClick();rule.onNodeWithTag("header_record").performClick();rule.onNodeWithTag("header_edit").performClick()
  assertEquals(1,connect);assertEquals(1,record);assertEquals(1,edit)
  rule.onNodeWithContentDescription("Configurações").assertDoesNotExist()
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){LiveHeader320("Painel",DashboardState(connecting=true,recording=true),false,{},{},{},true)}}}
  rule.onNodeWithTag("header_app_name").assertTextEquals("FrenchDiag").assertIsDisplayed()
  rule.onNodeWithText("REC").assertDoesNotExist()
  rule.onNodeWithTag("header_recording_dot",useUnmergedTree=true).assertExists()
  capture("322-header-recording.png")
 }
 @Test fun headerDtcAppearsAndOpensFaultsUntilCodesAreCleared() {
  val app = rule.activity.application as br.com.frenchdiag.FrenchDiagApplication
  val model = app.carRuntime.model
  model.markInitialConnectionShown()
  model.setAutoConnect(false)
  var state by mutableStateOf(DashboardState())
  rule.runOnUiThread {
   rule.activity.setSystemBarsVisible(true)
   rule.activity.setContent { FrenchDiagTheme("Escuro", false) { FrenchDiagApp(model, state) } }
  }
  rule.onNodeWithTag("header_dtc").assertDoesNotExist()
  rule.runOnIdle { state = state.copy(codes = listOf("P0300"), dtcRead = true) }
  rule.onNodeWithTag("header_dtc").assertIsDisplayed().performClick()
  rule.onNodeWithTag("dtc_target_selector").assertExists()
  rule.onNodeWithText("P0300", substring = true).assertExists()
  rule.runOnIdle { state = state.copy(codes = emptyList()) }
  rule.onNodeWithTag("header_dtc").assertDoesNotExist()
 }
 @Test fun dtcEdgePulsesForNewCodesAndEndsWhileFaultRemains() {
  var state by mutableStateOf(DashboardState(connected = true))
  rule.runOnUiThread { rule.activity.setContent { DtcEdgeAlert(state, androidx.compose.ui.Modifier.fillMaxSize()) } }
  val edge = rule.onNodeWithTag("dtc_edge_alert")
  edge.assertDoesNotExist()
  rule.mainClock.autoAdvance = false
  fun update(next: DashboardState) {
   rule.runOnUiThread {
    state = next
    androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
   }
   rule.mainClock.advanceTimeByFrame()
   rule.waitForIdle()
   rule.mainClock.advanceTimeByFrame()
   rule.waitForIdle()
  }
  update(state.copy(codes = listOf("P0300")))
  rule.mainClock.advanceTimeBy(500)
  edge.assertExists()
  rule.mainClock.advanceTimeBy(4000)
  edge.assertExists()
  rule.mainClock.advanceTimeBy(4000)
  edge.assertDoesNotExist()
  update(state.copy(dtcUpdatedAt = 10000))
  edge.assertDoesNotExist()
  update(state.copy(codes = listOf("P0301")))
  rule.mainClock.advanceTimeBy(500)
  edge.assertExists()
 }
 @Test fun disconnectedReadAndClearDisabledButTargetMenuRemainsAccessible(){
  var calls=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Column{SplitDtc320(DashboardState(),0,{},false,{calls++});SplitDtc320(DashboardState(),0,{},true,{calls++})}}}}
  rule.onNodeWithTag("read_faults").assertIsNotEnabled();rule.onNodeWithTag("clear_dtc_button").assertIsNotEnabled()
  rule.onNodeWithTag("read_ecu_menu").performClick()
  rule.onNodeWithText("ABS · perfil não disponível").assertIsNotEnabled()
  rule.onNodeWithText("BSI · perfil não disponível").assertIsNotEnabled()
  assertEquals(0,calls)
 }
 @Test fun readRateCountsTelemetryAndDecaysWhenNoFreshSamplesArrive(){
  assertNull(headerRate320(listOf(1000L to 10L),1500))
  assertEquals(18.0,headerRate320(listOf(1000L to 10L,2000L to 28L),2000)!!,.001)
  assertEquals(0.0,headerRate320(listOf(1000L to 10L,2000L to 28L),8000)!!,.001)
 }
 @Test fun eventMarkersRoundTripWithoutPollutingNumericChannels(){
  val dir=Files.createTempDirectory("events320").toFile();val store=SessionStore(dir)
  assertFalse(store.appendEvent("real","ECU","Sem sessão"))
  val file=store.start("real","ECU")
  val at=System.currentTimeMillis();file.appendText(listOf(at,"real","ECU","RPM",1000,"rpm","1000",at,1000,0,"valid").joinToString(","){SessionStore.quote(it.toString())}+"\n")
  val note="Teste, com \"aspas\"";assertTrue(store.appendEvent("real","ECU",note));store.finish()
  assertEquals(1,logCatalog320(file).channels.size)
  assertEquals(1L,logCatalog320(file).rows)
  val wide=exportWide320(file,java.io.File(dir,"export"),false).readText()
  assertTrue(wide.contains("\"Event\""));assertTrue(wide.contains("Teste, com \"\"aspas\"\""))
  assertEquals(1,store.stats(file.name).size)
  dir.deleteRecursively()
 }
 @Test fun preferencesDoNotResetAutomaticRecordingUnlessTriggerChanges(){
  val base=ExperienceConfig(trigger=true)
  assertFalse(triggerSettingsChanged(base,base.copy(haptics=false,peakHaptics=true,night="TIME",voice=true)))
  assertTrue(triggerSettingsChanged(base,base.copy(pedal=81.0)))
  for(status in DiagnosticStatus.values()){
   assertEquals(status==DiagnosticStatus.ACTIVE,diagnosticFilterMatches320(1,status))
   assertEquals(status==DiagnosticStatus.PENDING,diagnosticFilterMatches320(2,status))
  }
 }
}
