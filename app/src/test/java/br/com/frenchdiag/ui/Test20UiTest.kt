package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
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
class Test20UiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 private fun restorer():StateRestorationTester {rule.runOnUiThread{val root=rule.activity.findViewById<android.view.ViewGroup>(android.R.id.content);(root.getChildAt(0) as? androidx.compose.ui.platform.AbstractComposeView)?.disposeComposition();root.removeAllViews()};return StateRestorationTester(rule)}
 @Test fun approvedSettingsHaveLeadingBackArrowAndSearchRoutesToRpm(){
  var shiftCalls=0;var dismissed=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){SettingsSheet(DashboardState(),{dismissed++},{},{},{},{},{},{_,_,_,_,_->},onShift={shiftCalls++})}}}
  val header=rule.onNodeWithTag("settings_header").fetchSemanticsNode().boundsInRoot
  val back=rule.onNodeWithTag("settings_back").fetchSemanticsNode().boundsInRoot
  assertTrue(back.left<header.left+24);assertTrue(back.top>=header.top);assertTrue(back.bottom<=header.bottom)
  rule.onNodeWithText("Fechar").assertDoesNotExist()
  capture("test20-settings-${rule.activity.resources.configuration.orientation}.png")
  rule.onNodeWithTag("settings_group_0").performScrollTo().performClick()
  rule.onNodeWithText("Conexão com o carro").assertIsDisplayed()
  capture("test20-connection-${rule.activity.resources.configuration.orientation}.png")
  rule.onNodeWithTag("settings_back").performClick()
  assertEquals(0,dismissed)
  rule.onNodeWithTag("settings_search").performTextInput("rpm")
  rule.onNodeWithText("Shiftlight da tela principal").performScrollTo().performClick();assertEquals(1,shiftCalls)
  rule.onNodeWithTag("settings_back").performClick()
  rule.onNodeWithTag("settings_group_0").assertExists()
  rule.onNodeWithTag("settings_back").performClick();assertEquals(1,dismissed)
 }
 @Test fun everyRpmPlacementMatchesItsActualBoundsInBothOrientations(){
  val s=mutableStateOf(DashboardState(connected=true,values=mapOf("0C" to 2450.0),shift=ShiftSettings(enabled=true)))
  var landscape by mutableStateOf(false)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Box(Modifier.width(340.dp).padding(12.dp)){ShiftLightBar(s.value,previewLandscape=landscape)}}}}
  for(mode in listOf(false,true))for(align in listOf("left","center","right"))for(below in listOf(false,true)){
   rule.runOnIdle{landscape=mode;s.value=s.value.copy(rpmAt=android.os.SystemClock.elapsedRealtime(),shift=s.value.shift.copy(portraitRpm=if(!mode)RpmPlacement(align,below)else RpmPlacement(),landscapeRpm=if(mode)RpmPlacement(align,below)else RpmPlacement()))}
   val row=rule.onNodeWithTag("shift_rpm_row").fetchSemanticsNode().boundsInRoot
   val value=rule.onNodeWithTag("shift_live_rpm").fetchSemanticsNode().boundsInRoot
   val bar=rule.onNodeWithTag("shift_segments").fetchSemanticsNode().boundsInRoot
   when(align){"left"->assertEquals(row.left,value.left,1f);"right"->assertEquals(row.right,value.right,1f);else->assertEquals(row.center.x,value.center.x,1f)}
   if(below)assertTrue(value.top>=bar.bottom)else assertTrue(value.bottom<=bar.top)
  }
 }
 @Test fun orientationDraftsSurviveRestorationAndSaveIndependently(){
  val restore=restorer();var saved:ShiftSettings?=null
  restore.setContent{FrenchDiagTheme("Escuro",false){ShiftSettingsSheet(DashboardState(shift=ShiftSettings(enabled=true)),{}, {saved=it})}}
  rule.onNodeWithTag("shift_edit_portrait").performScrollTo().performClick()
  rule.onNodeWithTag("shift_align_left").performScrollTo().performClick()
  rule.onNodeWithTag("shift_rpm_below").performScrollTo().performClick()
  rule.onNodeWithTag("shift_edit_landscape").performScrollTo().performClick()
  rule.onNodeWithTag("shift_align_right").performScrollTo().performClick()
  rule.onNodeWithTag("shift_rpm_above").performScrollTo().performClick()
  restore.emulateSavedInstanceStateRestore()
  rule.onNodeWithTag("shift_align_right").assertIsSelected()
  rule.onNodeWithTag("shift_edit_portrait").performScrollTo().performClick()
  rule.onNodeWithTag("shift_align_left").assertIsSelected();rule.onNodeWithTag("shift_rpm_below").assertIsSelected()
  rule.onNodeWithTag("shift_segments").performScrollTo().assertIsDisplayed()
  capture("test20-rpm-position.png")
  rule.onNodeWithText("Salvar shiftlight").performScrollTo().performClick()
  assertEquals(RpmPlacement("left",true),saved!!.portraitRpm);assertEquals(RpmPlacement("right",false),saved!!.landscapeRpm)
 }
 @Test @Config(qualifiers="pt-rBR-w873dp-h393dp-land-mdpi") fun landscapeSettingsRemainScrollableAndBackIsAccessible(){approvedSettingsHaveLeadingBackArrowAndSearchRoutesToRpm();capture("test20-settings-landscape.png")}
 @Test fun searchIgnoresAccentsAndMatchesAllWords(){assertTrue(settingsMatches("conexao veiculo","Conexão e veículo"));assertTrue(settingsMatches("RPM paisagem","Posição do RPM","Retrato e paisagem"));assertFalse(settingsMatches("rpm consumo","RPM","Rotação"))}
}
