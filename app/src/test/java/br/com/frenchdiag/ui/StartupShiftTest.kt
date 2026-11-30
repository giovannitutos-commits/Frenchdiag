package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.runtime.mutableStateOf
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StartupShiftTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun screenshot(name:String){
  rule.runOnIdle {
   val view=rule.activity.window.decorView
   val image=android.graphics.Bitmap.createBitmap(view.width,view.height,android.graphics.Bitmap.Config.ARGB_8888)
   view.draw(android.graphics.Canvas(image))
   val output=File(System.getProperty("screenshotDir"),name+".png");output.parentFile.mkdirs()
   output.outputStream().use{image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)}
  }
 }
 @Test fun liveRpmReplacesTargetAndClearsDisconnectedAndStaleReadings(){
  val state=mutableStateOf(DashboardState(connected=true,values=mapOf("0C" to 2450.0),rpmAt=android.os.SystemClock.elapsedRealtime(),shift=ShiftSettings(enabled=true,target=6000,compact=true,scale=.6f,widthPercent=25)))
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){ShiftLightBar(state.value)}}}
  rule.onNodeWithText("2450 rpm").assertExists()
  rule.onNodeWithText("6000 rpm").assertDoesNotExist()
  rule.onNodeWithText("Shiftlight").assertDoesNotExist()
  screenshot("shiftlight-small")
  rule.runOnIdle{state.value=state.value.copy(values=mapOf("0C" to 3100.0),rpmAt=android.os.SystemClock.elapsedRealtime())}
  rule.onNodeWithText("3100 rpm").assertExists()
  rule.runOnIdle{state.value=state.value.copy(connected=false)}
  rule.onNodeWithText("— rpm").assertExists()
  rule.runOnIdle{state.value=state.value.copy(connected=true,rpmAt=android.os.SystemClock.elapsedRealtime()-2000)}
  rule.onNodeWithText("— rpm").assertExists()
 }
 @Test fun resizingHidesTitleAndSavesChosenSize(){
  var saved:ShiftSettings?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){ShiftSettingsSheet(DashboardState(shift=ShiftSettings(enabled=true)),{}, {saved=it})}}}
  rule.onNodeWithText("Shiftlight").assertDoesNotExist()
  rule.onNodeWithTag("shift_scale").performScrollTo().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress){it(.8f)}
  rule.onNodeWithText("Shiftlight").assertDoesNotExist()
  rule.onNodeWithTag("shift_width").performScrollTo().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress){it(50f)}
  rule.onNodeWithText("Salvar shiftlight").performScrollTo().performClick()
  rule.runOnIdle{assertEquals(.8f,saved!!.scale);assertEquals(50,saved!!.widthPercent);assertTrue(saved!!.compact)}
 }
 @Test fun introductionCanSkipOrCompleteAndBothRemainCompleted(){
  val preferences=IntroPreferences(rule.activity)
  rule.runOnUiThread{rule.activity.getSharedPreferences("welcome",0).edit().clear().commit();rule.activity.setContent{FrenchDiagTheme("Escuro",false){IntroScreen{preferences.finish()}}}}
  rule.onNodeWithTag("skip_intro").performClick()
  rule.runOnIdle{assertTrue(IntroPreferences(rule.activity).complete)}
  rule.runOnUiThread{rule.activity.getSharedPreferences("welcome",0).edit().clear().commit()}
  repeat(introSteps.size){screenshot("intro-${it+1}");rule.onNodeWithTag("intro_next").performClick()}
  rule.runOnIdle{assertTrue(IntroPreferences(rule.activity).complete)}
 }
}
