package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.TelemetryConsumers
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TelemetryVisibility327Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 @Test fun repeatedLayoutAndDisposalOfOverlappingCardsDoNotLoseOrLeakPriority(){
  val first=mutableStateOf(true);val second=mutableStateOf(true);val width=mutableIntStateOf(100);val c=TelemetryConsumers()
  rule.runOnUiThread{rule.activity.setContent{Column{
   if(first.value)Box(Modifier.size(width.intValue.dp).telemetryVisible("Revs",c::report))
   if(second.value)Box(Modifier.size(80.dp).telemetryVisible("Revs",c::report))
  }}}
  rule.waitForIdle();rule.runOnIdle{assertEquals(setOf("Revs"),c.snapshot())}
  for(w in listOf(120,130,140)){rule.runOnIdle{width.intValue=w};rule.waitForIdle()}
  rule.runOnIdle{first.value=false};rule.waitForIdle();rule.runOnIdle{assertEquals(setOf("Revs"),c.snapshot())}
  rule.runOnIdle{second.value=false};rule.waitForIdle();rule.runOnIdle{assertTrue(c.snapshot().isEmpty())}
 }
}
