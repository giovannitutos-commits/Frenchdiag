package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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
class Material314Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 @Test fun selectionStaysAboveLabelsAndNavigationWorksForEveryStyleAndTheme() {
  var page by mutableIntStateOf(0)
  var style by mutableStateOf("EXPRESSIVE")
  var theme by mutableStateOf("Escuro")
  rule.runOnUiThread {rule.activity.setContent {FrenchDiagTheme(theme,false) {
   Box(Modifier.width(393.dp).height(100.dp)) {
    if(style=="CLASSIC") ClassicDock(page,{page=it},{})
    else ExpressiveDock(page,{page=it},appearance=AppAppearance(dockStyle=style,dockLabels=true))
   }
  }}}
  for(t in listOf("Escuro","Claro")) for(s in listOf("CLASSIC","EXPRESSIVE","COLOROS")) {
   rule.runOnIdle{theme=t;style=s;page=0}
   rule.waitForIdle()
   val indicator=rule.onNodeWithTag("dock_icon_selected",useUnmergedTree=true).fetchSemanticsNode().boundsInRoot
   val label=rule.onNodeWithText("Painel",useUnmergedTree=true).fetchSemanticsNode().boundsInRoot
   assertTrue("$s $t: label must be below icon selection",indicator.bottom<=label.top)
   assertTrue(indicator.height<=if(s=="COLOROS")41f else 33f)
   if(s=="COLOROS")assertEquals(indicator.width,indicator.height,.1f)
   val tab=if(s=="CLASSIC")"traditional_tab_2" else "dock_tab_2"
   rule.onNodeWithTag(tab).performClick().assertIsSelected()
   rule.runOnIdle{assertEquals(2,page)}
   rule.onNodeWithTag("dock_icon_selected",useUnmergedTree=true).assertExists()
  }
 }
}
