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
class TelemetryPages334Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 @Test fun motorGraphsStartClosedAndRegisterOnlyWhenExpanded(){
  var graphs=false
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){AppSurface(color=MaterialTheme.colorScheme.background){Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){MotorTelemetryPage(DashboardState(),{},{},{_,_->},{graphs=it},{})}}}}}
  rule.waitForIdle();rule.runOnIdle{assertFalse(graphs)}
  capture("motor334.png")
  rule.onNodeWithTag("motor_graph_toggle").performClick();rule.waitForIdle();rule.runOnIdle{assertTrue(graphs)}
  rule.runOnUiThread{rule.activity.setContent{}};rule.waitForIdle();rule.runOnIdle{assertFalse(graphs)}
 }
 @Test fun faultsReadUsesExistingCallbackAndExpandsCanonicalCode(){
  var reads=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){AppSurface(color=MaterialTheme.colorScheme.background){Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){FaultsPage(DashboardState(connected=true,dtcRead=true,codes=listOf("P107A")),{reads++},{},{},{},{},{})}}}}}
  rule.onNodeWithTag("read_faults").performClick();rule.runOnIdle{assertEquals(1,reads)}
  rule.onNodeWithTag("fault_P107A").performClick()
  rule.onNodeWithText("Código bruto: P107A · Status ECU: —").assertExists()
  capture("faults334.png")
 }
 @Test @Config(qualifiers="de-rDE-w852dp-h393dp-land-mdpi") fun germanMotorLandscapeKeepsControlsVisible(){
  AppText.install(rule.activity);AppText.choose(rule.activity,"de-DE")
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Claro",false){AppSurface(color=MaterialTheme.colorScheme.background){Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){MotorTelemetryPage(DashboardState(),{},{},{_,_->},{},{})}}}}}
  rule.onNodeWithTag("motor_graph_toggle").performScrollTo().assertIsDisplayed()
  rule.onNodeWithText("Diagramme").assertExists()
  capture("motor334-de-landscape.png")
  AppText.choose(rule.activity,"pt-BR")
 }

}
