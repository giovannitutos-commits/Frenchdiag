package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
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
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DtcTargets349UiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 private fun show(state:DashboardState,read:(Int)->Unit={},clear:(Int)->Unit={}){rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){AppSurface(color=MaterialTheme.colorScheme.background){Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){FaultsPage(state,{},{},{},{},{},{},onReadModule=read,onClearModule=clear)}}}}}}
 @Test fun chosenCentralIsCapturedForBothReadAndClear(){
  var read=-1;var clear=-1
  val s=DashboardState(connected=true,activeProfile=PsaProfile("ENGINE",0,emptyList()),category=0,protocol="CAN",codes=listOf("P0001"),dtcRead=true)
  show(s,{read=it},{clear=it})
  rule.onNodeWithTag("dtc_target_4").performClick()
  capture("dtc349-steering.png")
  rule.onNodeWithTag("read_faults").performScrollTo().performClick()
  rule.runOnIdle{assertEquals(4,read)}
  rule.onNodeWithTag("fault_P0001").assertDoesNotExist()
  rule.onNodeWithTag("clear_dtc_button").performScrollTo().performClick()
  rule.runOnIdle{assertEquals(4,clear)}
 }
 @Test fun genericObdCannotClearTheSteeringModule(){show(DashboardState(connected=true));rule.onNodeWithTag("dtc_target_4").performClick();rule.onNodeWithTag("read_faults").performScrollTo().assertIsNotEnabled();rule.onNodeWithTag("clear_dtc_button").performScrollTo().assertIsNotEnabled()}
 @Test fun confirmationNamesTheCentral(){rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){MaintenanceConfirmationForTarget(null,{},"Direção") {}}}};rule.onNodeWithText("Apagar falhas de Direção?").assertExists();rule.onNodeWithText("Sim, apagar falhas").assertIsNotEnabled();capture("dtc349-confirmation.png")}
}
