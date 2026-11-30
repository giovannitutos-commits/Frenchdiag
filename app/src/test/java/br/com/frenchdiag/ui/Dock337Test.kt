package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.AppAppearance
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-280dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Dock337Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 @Test fun allLabelsFitTheirNaturalGlyphWidthAtDeviceDensityAndLargeFontScales(){
  var scale by mutableFloatStateOf(1f)
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Claro",false){
   val density=LocalDensity.current
   CompositionLocalProvider(LocalDensity provides Density(density.density,scale)){
    AppSurface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background){Box(Modifier.fillMaxSize().padding(12.dp),contentAlignment=Alignment.BottomCenter){ExpressiveDock(0,{},appearance=AppAppearance(dockLabels=true))}}
   }
  }}}
  for(value in listOf(1f,1.3f,1.6f)){
   rule.runOnIdle{scale=value}
   (expressiveTabs+"Configurações").forEach{label->
    val result=mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
    rule.onNodeWithText(label).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult){it(result)}
    val layout=result.single()
    assertFalse("$label at $value",layout.hasVisualOverflow)
    assertTrue("Natural glyph width of $label at $value",layout.multiParagraph.maxIntrinsicWidth<=layout.size.width-1)
   }
  }
  rule.runOnIdle{
   val view=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0}
   val image=android.graphics.Bitmap.createBitmap(view.width,view.height,android.graphics.Bitmap.Config.ARGB_8888)
   view.draw(android.graphics.Canvas(image))
   val file=java.io.File(System.getProperty("screenshotDir"),"dock337-large-font.png");file.parentFile?.mkdirs()
   file.outputStream().use{image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};image.recycle()
  }
 }
}
