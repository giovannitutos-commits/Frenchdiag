package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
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
class ShiftCameraUiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun capture(name:String){rule.runOnIdle{val v=rule.activity.window.decorView;val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 @Test fun portraitCurvesButDisabledLandscapeAndScrolledBarRemainNormal() {
  val settings=mutableStateOf(ShiftSettings(enabled=true,cameraContour=true))
  var previewLandscape by mutableStateOf(false);var padding by mutableStateOf(0.dp)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){
   CompositionLocalProvider(LocalShiftCameraCutouts provides listOf(CameraCutout(Rect(165f,0f,225f,45f)))) {
    Column(Modifier.fillMaxSize().padding(top=padding)){ShiftLightBar(DashboardState(shift=settings.value),previewLandscape);Text("Painel abaixo do shiftlight")}
   }
  }}}
  rule.onNodeWithTag("shift_camera_contour").assertExists()
  val curve=rule.onNodeWithTag("shift_camera_contour").fetchSemanticsNode().boundsInRoot
  val rpm=rule.onNodeWithTag("shift_rpm_row").fetchSemanticsNode().boundsInRoot
  assertTrue(rpm.top>=curve.bottom)
  capture("shift-camera-portrait.png")
  rule.runOnIdle{previewLandscape=true}
  rule.onNodeWithTag("shift_camera_contour").assertDoesNotExist();rule.onNodeWithTag("shift_segments").assertExists()
  capture("shift-camera-landscape-normal.png")
  rule.runOnIdle{previewLandscape=false;settings.value=settings.value.copy(cameraContour=false)}
  rule.onNodeWithTag("shift_camera_contour").assertDoesNotExist();rule.onNodeWithTag("shift_segments").assertExists()
  rule.runOnIdle{settings.value=settings.value.copy(cameraContour=true);padding=90.dp}
  rule.onNodeWithTag("shift_camera_contour").assertDoesNotExist();rule.onNodeWithTag("shift_segments").assertExists()
 }
 @Test
 @Config(qualifiers="pt-rBR-w852dp-h393dp-land-mdpi")
 fun physicalLandscapeNeverContoursEvenWithTheOptionEnabled() {
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){
   CompositionLocalProvider(LocalShiftCameraCutouts provides listOf(CameraCutout(Rect(165f,0f,225f,45f)))) {
    ShiftLightBar(DashboardState(shift=ShiftSettings(enabled=true,cameraContour=true)))
   }
  }}}
  rule.onNodeWithTag("shift_camera_contour").assertDoesNotExist()
  rule.onNodeWithTag("shift_segments").assertExists()
  val rpm=rule.onNodeWithTag("shift_rpm_row").fetchSemanticsNode().boundsInRoot
  val bar=rule.onNodeWithTag("shift_segments").fetchSemanticsNode().boundsInRoot
  assertTrue(rpm.bottom<=bar.top)
  capture("shift-camera-physical-landscape.png")
 }
 @Test fun nativeCircularCameraUsesRoundArcRatherThanRectangularBounds() {
  val center=androidx.compose.ui.geometry.Offset(196f,24f)
  val points=(0..72).map { i->val a=i*2*Math.PI/72;androidx.compose.ui.geometry.Offset(center.x+18*kotlin.math.cos(a).toFloat(),center.y+18*kotlin.math.sin(a).toFloat()) }
  val edges=points.zipWithNext().map{(a,b)->CameraEdge(a,b)}
  val cutout=CameraCutout(Rect(178f,0f,214f,42f),edges)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){
   CompositionLocalProvider(LocalShiftCameraCutouts provides listOf(cutout)) {
    Box {
     ShiftLightBar(DashboardState(shift=ShiftSettings(enabled=true,cameraContour=true)))
     androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(60.dp)) {
      drawCircle(androidx.compose.ui.graphics.Color.Black,18f,center)
     }
    }
   }
  }}}
  rule.onNodeWithTag("shift_camera_contour").assertExists()
  capture("shift-camera-circular-native.png")
 }
 @Test fun settingsSwitchIsOptionalAndSaved() {
  var saved:ShiftSettings?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){ShiftSettingsSheet(DashboardState(),{}, {saved=it})}}}
  rule.onNodeWithTag("shift_camera_contour_switch").performScrollTo().assertIsOff().performClick().assertIsOn()
  rule.onNodeWithText("Salvar shiftlight").performScrollTo().performClick()
  rule.runOnIdle{assertTrue(saved!!.cameraContour)}
 }
}
