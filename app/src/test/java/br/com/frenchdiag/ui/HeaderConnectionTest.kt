package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HeaderConnectionTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 @Test fun healthyRequiresFreshEcuDataAndNeverMerelyAnAdapterResponse() {
  val off=DashboardState()
  assertEquals(HeaderLink.OFFLINE,headerLink(off,20000))
  assertEquals(HeaderLink.CONNECTING,headerLink(off.copy(connecting=true),20000))
  val connected=off.copy(connected=true)
  assertEquals(HeaderLink.NO_DATA,headerLink(connected,20000))
  assertEquals(HeaderLink.NO_DATA,headerLink(connected.copy(readings=mapOf("x" to Reading(Double.NaN,"",19000))),20000))
  assertEquals(HeaderLink.NO_DATA,headerLink(connected.copy(readings=mapOf("x" to Reading(95.0,"",1))),20000))
  assertEquals(HeaderLink.LIVE,headerLink(connected.copy(readings=mapOf("x" to Reading(95.0,"",19000))),20000))
  assertEquals(HeaderLink.FAILED,headerLink(off.copy(autoNotice="O adaptador respondeu, sem dados da ECU"),20000))
 }
 @Test fun panelStartsWithoutDockOrStatusParagraphsAndDetailsStayAccessible() {
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  val notice="O adaptador respondeu, mas a ECU não forneceu parâmetros válidos."
  val state=DashboardState(autoNotice=notice,selectionSaved=true,pinned=listOf("05"))
  rule.runOnUiThread{model.markInitialConnectionShown();rule.activity.setContent{FrenchDiagTheme("Escuro",false){FrenchDiagApp(model,state)}}}
  rule.onNodeWithTag("expressive_dock").assertDoesNotExist()
  rule.onNodeWithText("Carro desconectado").assertDoesNotExist();rule.onNodeWithText(notice).assertDoesNotExist()
  rule.onNodeWithContentDescription("Falha na conexão").performClick();rule.onNodeWithText(notice).assertIsDisplayed()
  rule.onNodeWithText("Fechar").performClick()
  rule.onNodeWithTag("reveal_dock").performClick();rule.onNodeWithTag("expressive_dock").assertIsDisplayed()
  rule.mainClock.advanceTimeBy(5500);rule.waitForIdle();rule.onNodeWithTag("expressive_dock").assertDoesNotExist()
 }
}
