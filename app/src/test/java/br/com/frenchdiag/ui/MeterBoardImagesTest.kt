package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.semantics.SemanticsActions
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
class MeterBoardImagesTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun image():String {val b=android.graphics.Bitmap.createBitmap(20,10,android.graphics.Bitmap.Config.ARGB_8888);b.eraseColor(android.graphics.Color.RED);val out=java.io.ByteArrayOutputStream();b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);b.recycle();return android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP)}
 @Test fun freeImageOpacityAndPlacementsSurviveLayoutRoundTripWithoutPolling(){
  val slot=newFreeImageSlot().copy(imageData=image(),imageAlpha=.25f,portraitPlacement=MeterPlacement(.2f,.3f,.4f,.3f))
  val config=MeterSettings(slots=listOf(slot));assertTrue(MeterCodec.valid(config));assertEquals(config,MeterCodec.decodeStrict(MeterCodec.encode(config)));assertTrue(meterDependencies(slot,DashboardState()).isEmpty())
  assertEquals(FREE_IMAGE_KEY,meterReading(DashboardState(),slot,1000).key)
 }
 @Test fun freeImageEditorAppliesOpacityAndKeepsArtwork(){
  var saved:MeterSlot?=null;val slot=newFreeImageSlot().copy(imageData=image())
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){FreePanelImageEditor(slot,{},{saved=it})}}}
  rule.onNodeWithTag("free_image_opacity").performScrollTo().performSemanticsAction(SemanticsActions.SetProgress){it(.25f)}
  rule.onNodeWithTag("apply_free_image").performClick();assertEquals(.25f,saved!!.imageAlpha,.001f);assertEquals(slot.imageData,saved!!.imageData)
 }
 @Test fun backgroundCanBeDimmedAndRemovedWithoutChangingOtherPreferences(){
  var saved:ExperienceConfig?=null;val c=ExperienceConfig(voice=true,meterBackground=image())
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){MeterBackgroundEditor(c,{},{saved=it})}}}
  rule.onNodeWithTag("board_background_dim").performScrollTo().performSemanticsAction(SemanticsActions.SetProgress){it(.7f)}
  rule.onNodeWithTag("apply_board_background").performClick();assertEquals(.7f,saved!!.meterBackgroundDim,.001f);assertTrue(saved!!.voice)
  rule.onNodeWithTag("remove_board_background").performScrollTo().performClick();rule.onNodeWithTag("apply_board_background").performClick();assertEquals("",saved!!.meterBackground)
 }
 @Test fun galleryImportCopiesAndBoundsTheImage(){
  val file=java.io.File(rule.activity.cacheDir,"image-test.png");file.writeBytes(android.util.Base64.decode(image(),0))
  val encoded=readPanelImage(rule.activity,android.net.Uri.fromFile(file),true);assertTrue(encoded.length<=1400000);val b=android.util.Base64.decode(encoded,0);val bitmap=android.graphics.BitmapFactory.decodeByteArray(b,0,b.size);assertEquals(20,bitmap.width);assertEquals(10,bitmap.height);bitmap.recycle();file.delete()
  val c=ExperienceConfig(meterBackground=encoded,meterBackgroundFit="FIT",meterBackgroundDim=.6f);assertEquals(c,ExperienceCodec.decode(ExperienceCodec.encode(c)));assertFalse(c.copy(meterBackgroundDim=Float.NaN).valid())
 }
 @Test fun addMenuHasDedicatedFreeImageOption(){
  var type="";rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){AddMeterTypeDialog({},{type=it})}}}
  rule.onNodeWithTag("add_image_type").performClick();assertEquals("image",type)
 }
}
