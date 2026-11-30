package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.AppAppearance
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Review316Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun capture(name:String):android.graphics.Bitmap {
  rule.waitForIdle()
  return rule.runOnIdle {
   val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0}
   val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b))
   val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b
  }
 }
 @Test fun compactColorOsDoesNotClipLabelsAtPhoneWidths(){
  var width by mutableIntStateOf(393)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Box(Modifier.width(width.dp)){ExpressiveDock(2,{},appearance=AppAppearance(dockStyle="COLOROS",dockLabels=true))}}}}
  for(w in listOf(393,360,320)){
   rule.runOnIdle{width=w}
   rule.onNodeWithTag("expressive_dock").assertHeightIsEqualTo(64.dp)
   for(label in expressiveTabs.take(5)+"Config."){
    val results=mutableListOf<TextLayoutResult>()
    rule.onNodeWithTag("dock_label_$label",useUnmergedTree=true).performSemanticsAction(SemanticsActions.GetTextLayoutResult){it(results)}
    assertTrue("No text layout for $label",results.isNotEmpty());assertFalse("Clipped $label at $w",results.single().hasVisualOverflow)
   }
   capture("coloros316-$w.png").recycle()
  }
 }
 private fun contrast(a:Color,b:Color):Float {val x=a.luminance();val y=b.luminance();return (maxOf(x,y)+.05f)/(minOf(x,y)+.05f)}
 @Test fun recordingCardUsesReadableColorsAndExplainsDisabledMarker(){
  var theme by mutableStateOf("Escuro");var accent by mutableStateOf("#FFAFA0");var recording by mutableStateOf(false)
  var colors:ColorScheme?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme(theme,false,AppAppearance(accent="CUSTOM",customHex=accent)){
   colors=MaterialTheme.colorScheme
   Column(Modifier.width(320.dp)){CsvRecordingCard(recording,0,false,{recording=!recording},{},{}){}}
  }}}
  for(t in listOf("Escuro","Claro"))for(a in listOf("#FFAFA0","#FFFFFF","#000000","#C0DC0B")){
   rule.runOnIdle{theme=t;accent=a;recording=false}
   rule.onNodeWithText("Opções de gravação").assertIsDisplayed()
   rule.onNodeWithTag("records_mark_event").assertIsNotEnabled()
   rule.runOnIdle{val c=colors!!;assertTrue(contrast(c.primary,c.surfaceContainerHigh)>=4.5f);assertTrue(contrast(c.onSurface,c.surfaceContainerHigh)>=4.5f);assertTrue(contrast(c.onSurfaceVariant,c.surfaceContainerHigh)>=4.5f);assertTrue(contrast(contrastInk(c.primary),c.primary)>=4.5f)}
   if(a=="#FFAFA0")capture("csv316-$t.png").recycle()
   rule.onNodeWithTag("records_record_control").performClick()
   rule.onNodeWithTag("records_mark_event").assertIsEnabled()
  }
 }
 @Test fun vectorIconsInheritActualContainerForeground(){
  var ink by mutableStateOf(Color.Black)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){CompositionLocalProvider(LocalContentColor provides ink){Box(Modifier.size(48.dp).background(Color(0xFFFFAFA0))){Icon(AppMaterialIcons.FiberManualRecord,null,Modifier.size(48.dp).testTag("inherit_icon"))}}}}}
  for(c in listOf(Color.Black,Color.White)){
   rule.runOnIdle{ink=c}
   val bounds=rule.onNodeWithTag("inherit_icon").fetchSemanticsNode().boundsInRoot
   val image=capture("icon-inherit-${c.toArgb()}.png")
   assertEquals(c.toArgb(),image.getPixel(bounds.center.x.toInt(),bounds.center.y.toInt()));image.recycle()
  }
 }
 @Test fun guideFollowsEveryDockDestination(){val order=introSteps.map{it.destination};assertEquals(order.sorted(),order);assertEquals((0..5).toSet(),order.toSet())}
}
