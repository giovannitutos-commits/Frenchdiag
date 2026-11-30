package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import dev.chrisbanes.haze.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HyperOsHazeThemeTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun neutral(c:Color){assertEquals(c.red,c.green,0.00001f);assertEquals(c.green,c.blue,0.00001f)}
 @Test fun hyperOsBackgroundContainersAndHazeTintsAreNeutralWhileAccentAndAlertsRemain(){
  for(dark in listOf(true,false))for(amoled in listOf(true,false)){
   val base=(if(dark)darkColorScheme()else lightColorScheme()).copy(primary=Color.Green,error=Color.Red)
   val c=styledNeutralColors(base,"HYPEROS",dark,amoled)
   listOf(c.background,c.surface,c.surfaceDim,c.surfaceBright,c.surfaceContainerLowest,c.surfaceContainerLow,c.surfaceContainer,c.surfaceContainerHigh,c.surfaceContainerHighest,c.surfaceVariant,c.outline,c.outlineVariant).forEach{neutral(it)}
   assertEquals(base.primary,c.primary);assertEquals(base.error,c.error)
   if(dark)assertEquals(Color.Black,c.background)
  }
 }
 @Test fun hyperOsDockAndArrowUseTheSharedSourceAndLeaveNeutralScreenPixels(){
  val backdrop=HazeState();var page=-1;var reveal=0;var scale=1f
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false,AppAppearance(dockStyle="HYPEROS")){
   scale=LocalDensity.current.density
   Box(Modifier.fillMaxSize()){
    Column(Modifier.fillMaxSize().background(appScreenBrush()).hazeSource(backdrop).padding(16.dp)){
     Text("FrenchDiag · HyperOS",style=MaterialTheme.typography.headlineSmall)
     AppSurface(Modifier.padding(top=16.dp).width(300.dp).height(100.dp).testTag("neutral_hyperos_card"),shape=RoundedCornerShape(12.dp),color=MaterialTheme.colorScheme.surfaceContainer){Text("Parâmetro",Modifier.padding(12.dp))}
    }
    CompositionLocalProvider(LocalDockBackdrop provides backdrop){Column(Modifier.align(Alignment.BottomCenter).padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally){ExpressiveDock(0,{page=it},appearance=AppAppearance(dockStyle="HYPEROS"));Spacer(Modifier.height(12.dp));DockRevealButton{reveal++}}}
   }
  }}}
  rule.waitForIdle();rule.runOnIdle{assertTrue(rule.activity.window.decorView.height>0)}
  val card=rule.onNodeWithTag("neutral_hyperos_card").fetchSemanticsNode().boundsInRoot;val dock=rule.onNodeWithTag("dock_surface_HYPEROS").fetchSemanticsNode().boundsInRoot
  rule.runOnIdle{val v=rule.activity.window.decorView;val bitmap=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(bitmap))
   val points=listOf(2 to (v.height/2),card.center.x.toInt() to (card.top+card.height*.8f).toInt(),dock.center.x.toInt() to (dock.top+3*scale).toInt())
   points.forEach{(x,y)->val c=bitmap.getPixel(x,y);assertTrue(kotlin.math.abs(android.graphics.Color.red(c)-android.graphics.Color.green(c))<=1);assertTrue(kotlin.math.abs(android.graphics.Color.green(c)-android.graphics.Color.blue(c))<=1)}
   assertEquals(android.graphics.Color.BLACK,bitmap.getPixel(2,v.height/2))
   val f=File(System.getProperty("screenshotDir"),"hyperos-haze-neutral.png");f.parentFile.mkdirs();f.outputStream().use{bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()
  }
  rule.onNodeWithText("Motor").performClick();rule.onNodeWithContentDescription("Mostrar navegação").performClick();rule.runOnIdle{assertEquals(1,page);assertEquals(1,reveal)}
 }
}
