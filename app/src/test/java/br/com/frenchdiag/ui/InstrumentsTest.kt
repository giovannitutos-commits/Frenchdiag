package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.*
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import android.os.SystemClock
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import java.io.File
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class InstrumentsTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun sample():DashboardState {val p=PsaCatalog(rule.activity).profiles.first{it.name=="MED17_4_2"};val now=SystemClock.elapsedRealtime();return DashboardState(connected=true,selectedProfile=p.name,activeProfile=p,values=mapOf("0C" to 4200.0),rpmAt=now,fullShift=FullShiftSettings(sound=false,vibration=false),pressureUnit="bar",readings=mapOf("Coolant" to Reading(92.0,"92",now),"TurboPress" to Reading(1800.0,"1800",now)))}
 private fun show(state:DashboardState,scale:Float=1f){rule.runOnUiThread{rule.activity.setContent{val d=LocalDensity.current;CompositionLocalProvider(LocalDensity provides Density(d.density,scale)){FrenchDiagTheme("Escuro",false){FullShiftScreen(state,{},{})}}}}}
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 @Test fun portraitKeepsRpmAboveBothAuxiliaryDials(){show(sample());rule.onNodeWithText("92").assertIsDisplayed();rule.onNodeWithText("1,80").assertIsDisplayed();val rpm=rule.onNodeWithTag("gauge_0").getUnclippedBoundsInRoot();val cool=rule.onNodeWithTag("gauge_1").getUnclippedBoundsInRoot();val turbo=rule.onNodeWithTag("gauge_2").getUnclippedBoundsInRoot();assertTrue(cool.top>=rpm.bottom);assertEquals(cool.top,turbo.top);assertTrue(cool.right<=turbo.left);capture("instrumentos-retrato.png")}
 @Test @Config(qualifiers="pt-rBR-w873dp-h393dp-land-mdpi") fun landscapeShowsCoolantAndTurboSideBySideWithRpm(){show(sample());rule.onNodeWithText("4200").assertIsDisplayed();rule.onNodeWithText("92").assertIsDisplayed();rule.onNodeWithText("1,80").assertIsDisplayed();val cool=rule.onNodeWithTag("gauge_1").getUnclippedBoundsInRoot();val turbo=rule.onNodeWithTag("gauge_2").getUnclippedBoundsInRoot();assertEquals((cool.top+cool.bottom)/2,(turbo.top+turbo.bottom)/2);assertTrue(cool.height>turbo.height*2);assertTrue(cool.right<turbo.left);capture("instrumentos-paisagem.png")}
 @Test @Config(qualifiers="pt-rBR-w640dp-h320dp-land-mdpi") fun smallLandscapeAndLargeFontsScrollWithoutCuttingTheReadings(){show(sample(),1.5f);rule.onNodeWithTag("gauge_value_1").performScrollTo().assertIsDisplayed();rule.onNodeWithTag("gauge_value_2").performScrollTo().assertIsDisplayed();
  val layouts=mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
  rule.onNodeWithText("1,80").performScrollTo().assertIsDisplayed().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult){it(layouts)}
  assertTrue(layouts.isNotEmpty());// Cached paragraphs can retain fractional spare width; check actual ink and clipping.
  val layout=layouts.single();assertFalse(layout.didOverflowHeight);assertFalse(layout.isLineEllipsized(0));assertTrue(layout.getLineRight(0)<=layout.size.width+1f)
  capture("instrumentos-fonte-grande.png")}
 @Test fun dockUsesOnlyMedidoresAndReturnsToThePreviousPage(){
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  model.markInitialConnectionShown();model.setAutoConnect(false)
  rule.runOnUiThread{rule.activity.setSystemBarsVisible(true);rule.activity.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,sample())}}}
  rule.onNodeWithTag("reveal_dock").performClick();rule.onNodeWithText("Motor").performClick()
  rule.onNodeWithTag("page_title_1").assertTextEquals("Motor e centrais")
  rule.onNodeWithText("Medidores").performClick();rule.onNodeWithTag("shift_screen").assertIsDisplayed()
  rule.onNodeWithText("Shiftlight").assertDoesNotExist()
  rule.onNodeWithTag("shift_screen").performTouchInput{click(center)}
  rule.onNodeWithText("MEDIDORES").assertIsDisplayed();rule.onNodeWithContentDescription("Voltar").performClick()
  rule.onNodeWithTag("page_title_1").assertTextEquals("Motor e centrais")
 }
 @Test fun choosingTpmsInTheProfileSelectorDoesNotReplaceTheMotorOrDisconnectIt(){
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  model.markInitialConnectionShown();model.setAutoConnect(false);model.configureProfile("MED17_4_2",0,"CAN")
  rule.runOnUiThread{rule.activity.setSystemBarsVisible(true);rule.activity.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,sample())}}}
  rule.onNodeWithTag("open_modules").performClick();rule.onNodeWithTag("choose_module_${Tpms.CATEGORY}").performScrollTo().performClick()
  rule.onNodeWithTag("tpms_reading_P_FLpressure").assertIsDisplayed()
  assertEquals("MED17_4_2",model.state.value.selectedProfile)
 }
 @Test fun absentAndExpiredSamplesNeverBecomeZeroAndMapIsNotPretendedToBeTurbo(){
  val s=sample();val now=SystemClock.elapsedRealtime()
  assertNull(instrumentReading(s.copy(connected=false),true,now).value)
  assertNull(instrumentReading(s,true,now+15001).value)
  val generic=DashboardState(connected=true,readings=mapOf("05" to Reading(90.0,"90",now),"0B" to Reading(180.0,"180",now)))
  assertEquals(90.0,instrumentReading(generic,false,now).value!!,0.0);assertNull(instrumentReading(generic,true,now).value)
  assertEquals("—",instrumentReading(s.copy(readings=emptyMap()),true,now).text)
  assertEquals(197.6,instrumentReading(s.copy(celsius=false),false,now).value!!,.001)
  assertEquals(1.8,instrumentReading(s,true,now).value!!,.001)
  assertTrue(pollingPriority(s.copy(fullShiftVisible=true),emptySet()).contains("TurboPress"))
  assertFalse(pollingPriority(s,emptySet()).contains("TurboPress"))
 }
}
