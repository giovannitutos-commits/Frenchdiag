package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.geometry.Offset
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Usability318Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 @Test fun recordingCardShowsWaitingAndPausedDurationWithoutLosingActions(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){CsvRecordingCard(false,123,false,{},{},{},startedAt=1000,lastSampleAt=66000){}}}}
  rule.onNodeWithText("123 amostras nesta conexão · 00:01:05").assertExists()
  rule.onNodeWithTag("records_record_control").assertIsEnabled();capture("318-csv-dark.png")
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Claro",false){CsvRecordingCard(true,0,false,{},{},{}){}}}}
  rule.onNodeWithText("Aguardando leituras").assertExists();capture("318-csv-light.png")
 }
 @Test fun connectionChangesFromAdapterToEcuAndOffersRecovery(){
  var state by mutableStateOf(DashboardState(connecting=true))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){LiveHeader320("Painel",state,false,{},{},{},false)}}}
  rule.onNodeWithText("Buscando adaptador").assertExists()
  rule.runOnIdle{state=state.copy(adapterReady=true)}
  rule.onNodeWithText("Conectando à central").assertExists();capture("318-connection.png")
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){QuickConnectionSheet320(DashboardState(),{},{},{})}}}
  rule.onNodeWithText("Configurar / reconectar").assertExists()
 }
 @Test fun dtcExplainsCausesAndSettingsShortcutsReachRecording(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Column{DtcGuidanceContent("P0087(00)",true)}}}}
  rule.onNodeWithText("Possíveis causas").assertExists();capture("318-dtc.png")
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){SettingsSheet(DashboardState(),{},{},{},{},{},{},{_,_,_,_,_->})}}}
  rule.onNodeWithTag("settings_quick_3").performScrollTo().performClick()
  rule.onNodeWithText("Intervalo de gravação").performScrollTo().assertExists()
 }
 @Test fun movingClusterCanBeUndoneAndSavedWithoutChangingOtherOrientation(){
  var saved:MeterSettings?=null
  val meters=MeterSettings(slots=listOf(MeterSlot("0C",style="text",showExtrema=false))).freezePlacements()
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){FullShiftScreen(DashboardState(meters=meters),{},{},{saved=it})}}}
  rule.onNodeWithTag("free_meter_0").performClick()
  rule.onNodeWithTag("edit_free_layout").performClick()
  rule.onNodeWithTag("undo_cluster_change").assertIsNotEnabled()
  rule.onNodeWithTag("free_meter_0").performTouchInput{swipe(center,center+Offset(40f,60f),500)}
  rule.onNodeWithTag("undo_cluster_change").assertIsEnabled().performClick()
  rule.onNodeWithTag("save_free_layout").performClick()
  rule.runOnIdle{assertEquals(meters.slots,saved!!.slots);assertEquals(meters.forOrientation324(true).slots,saved!!.forOrientation324(true).slots)}
 }
}
