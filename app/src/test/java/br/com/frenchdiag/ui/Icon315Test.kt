package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import br.com.frenchdiag.MainActivity
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Icon315Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun icons()=AppMaterialIcons::class.java.methods.filter{it.name.startsWith("get") && it.parameterCount==0 && it.returnType==ImageVector::class.java}.map{it.name.removePrefix("get") to (it.invoke(AppMaterialIcons) as ImageVector)}.sortedBy{it.first}
 private fun visible(group:VectorGroup):Boolean=group.any { when(it){is VectorPath->it.pathData.isNotEmpty() && (it.fill!=null && it.fillAlpha>0 || it.stroke!=null && it.strokeAlpha>0);is VectorGroup->visible(it);else->false} }
 @Test fun everyImportedIconContainsVisibleGeometryAndGalleryRenders(){
  val icons=icons();assertTrue(icons.size>=92)
  icons.forEach{(name,vector)->assertTrue("Empty vector: $name",visible(vector.root))}
  assertNotEquals(tabIcons[0].name,tabIcons[1].name)
  rule.runOnUiThread{rule.activity.setContent {MaterialTheme {Column(Modifier.fillMaxSize().background(Color(0xFF202020)).padding(8.dp)){
   icons.chunked(8).forEach {row->Row {row.forEach{(name,vector)->Box(Modifier.size(44.dp)){Icon(vector,name,Modifier.size(28.dp).testTag("icon_$name"),tint=Color.White)}}}}
  }}}}
  icons.forEach{rule.onNodeWithTag("icon_${it.first}").assertIsDisplayed()}
  rule.runOnIdle {
   val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0}
   val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b))
   val f=java.io.File(System.getProperty("screenshotDir"),"material315-gallery.png");f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()
  }
 }
 @Test @Config(qualifiers="pt-rBR-w320dp-h700dp-port-mdpi") fun recordingDescriptionStaysInsidePaddedCard(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Surface(Modifier.width(320.dp).testTag("recording_card")){RecordingScopeControl(true){}}}}}
  val parent=rule.onNodeWithTag("recording_card").fetchSemanticsNode().boundsInRoot
  val text=rule.onNodeWithTag("recording_scope_description").fetchSemanticsNode().boundsInRoot
  assertTrue("left: $text inside $parent",text.left>=parent.left+15);assertTrue("right: $text inside $parent",text.right<=parent.right-15);assertTrue("bottom: $text inside $parent",text.bottom<=parent.bottom)
 }
}
