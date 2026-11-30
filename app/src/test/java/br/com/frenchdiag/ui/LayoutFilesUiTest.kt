package br.com.frenchdiag.ui
import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.*
import java.io.ByteArrayOutputStream
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LayoutFilesUiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun open():DashboardModel {
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  model.stop();model.setAutoConnect(false);model.configureProfile("OBD-II",0,"CAN");model.setPinned(listOf("0C"))
  rule.runOnUiThread{rule.activity.setContent{val s by model.state.collectAsState();FrenchDiagTheme("Escuro",false){LayoutFilesDialog(model,s,{})}}}
  return model
 }
 @Test fun saveUsesTheAndroidDocumentPickerAndWritesACompleteLayout(){
  val model=open();rule.onNodeWithTag("export_layout").performClick()
  var pending:org.robolectric.shadows.ShadowActivity.IntentForResult?=null
  rule.waitUntil(5000){Shadows.shadowOf(rule.activity).nextStartedActivityForResult?.also{pending=it}!=null}
  val launched=pending!!;assertEquals(Intent.ACTION_CREATE_DOCUMENT,launched.intent.action)
  val uri=Uri.parse("content://layout-test/export");val output=ByteArrayOutputStream();Shadows.shadowOf(rule.activity.contentResolver).registerOutputStream(uri,output)
  rule.runOnUiThread{rule.activity.activityResultRegistry.dispatchResult(launched.requestCode,Activity.RESULT_OK,Intent().setData(uri))}
  rule.waitUntil(5000){output.size()>0};rule.onNodeWithTag("layout_file_notice").assertTextContains("Arquivo salvo",substring=true)
  assertEquals(model.savedLayout(),LayoutFileCodec.decode(output.toString("UTF-8")))
 }
 @Test fun importPreviewsBeforeApplyingAndRestoresTheSelectedColumns(){
  val model=open();val desired=model.savedLayout().copy(panel=model.state.value.panel.copy(columns=4,landscape=PanelConfig(columns=12)))
  val uri=Uri.parse("content://layout-test/import");Shadows.shadowOf(rule.activity.contentResolver).registerInputStream(uri,LayoutFileCodec.encode(desired).byteInputStream())
  rule.onNodeWithTag("import_layout").performClick();val launched=Shadows.shadowOf(rule.activity).nextStartedActivityForResult;assertEquals(Intent.ACTION_OPEN_DOCUMENT,launched.intent.action)
  rule.runOnUiThread{rule.activity.activityResultRegistry.dispatchResult(launched.requestCode,Activity.RESULT_OK,Intent().setData(uri))}
  rule.waitUntil(5000){rule.onAllNodesWithText("Carregar este layout?").fetchSemanticsNodes().isNotEmpty()}
  assertNotEquals(4,model.state.value.panel.columns)
  rule.onNodeWithText("Carregar").performClick();rule.runOnIdle{assertEquals(4,model.state.value.panel.columns);assertEquals(12,model.state.value.panel.landscape!!.columns)}
 }
 @Test fun reconnectingCanBeStoppedAndAllNewSettingsAreReachable(){
  var stopped=false;var fast=true;var beep=true;var retry=true
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){ConnectionWizard(DashboardState(reconnecting=true,status="Aguardando adaptador"),emptyList(),null,{},{},{},{},{},{},{stopped=true},{_,_,_,_->},{},{},onReconnect={retry=it},onLossBeep={beep=it},onFast={fast=it})}}}
  rule.onNodeWithText("Parar reconexão").performScrollTo().performClick();assertTrue(stopped)
  rule.onNodeWithTag("fast_comm_switch").performScrollTo().performClick();rule.onNodeWithTag("loss_beep_switch").performScrollTo().performClick();rule.onNodeWithTag("reconnect_switch").performScrollTo().performClick()
  assertFalse(fast);assertFalse(beep);assertFalse(retry)
 }
 @Test fun driveBackupPickerWritesAllPersonalizationAndPreviewsBeforeRestore(){
  val model=open();model.setPanel(model.state.value.panel.copy(columns=4))
  rule.onNodeWithTag("export_drive_backup").performScrollTo().performClick()
  var pending:org.robolectric.shadows.ShadowActivity.IntentForResult?=null
  rule.waitUntil(5000){Shadows.shadowOf(rule.activity).nextStartedActivityForResult?.also{pending=it}!=null}
  val launched=pending!!;assertEquals(Intent.ACTION_CREATE_DOCUMENT,launched.intent.action)
  assertTrue(launched.intent.getStringExtra(Intent.EXTRA_TITLE)!!.endsWith(".fdbackup"))
  val uri=Uri.parse("content://layout-test/backup");val output=ByteArrayOutputStream()
  Shadows.shadowOf(rule.activity.contentResolver).registerOutputStream(uri,output)
  rule.runOnUiThread{rule.activity.activityResultRegistry.dispatchResult(launched.requestCode,Activity.RESULT_OK,Intent().setData(uri))}
  rule.waitUntil(5000){output.size()>0}
  val backup=PersonalizationBackupCodec.decode(output.toString("UTF-8"));assertEquals(4,backup.layouts.first{it.profile=="OBD-II"}.panel.columns)
  model.setPanel(model.state.value.panel.copy(columns=2))
  Shadows.shadowOf(rule.activity.contentResolver).registerInputStream(uri,output.toByteArray().inputStream())
  rule.onNodeWithTag("restore_drive_backup").performScrollTo().performClick()
  val restore=Shadows.shadowOf(rule.activity).nextStartedActivityForResult;assertEquals(Intent.ACTION_OPEN_DOCUMENT,restore.intent.action)
  rule.runOnUiThread{rule.activity.activityResultRegistry.dispatchResult(restore.requestCode,Activity.RESULT_OK,Intent().setData(uri))}
  rule.waitUntil(5000){rule.onAllNodesWithText("Restaurar personalização?").fetchSemanticsNodes().isNotEmpty()}
  assertEquals(2,model.state.value.panel.columns)
  rule.onNodeWithText("Restaurar").performClick();rule.runOnIdle{assertEquals(4,model.state.value.panel.columns)}
 }

}
