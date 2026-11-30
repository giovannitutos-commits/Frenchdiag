package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.*
import kotlin.math.*

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w400dp-h400dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GaugeLatencyReferenceTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    @Test fun sportPointerAndNumberFollowTheLatestPacket(){
        val number=mutableStateOf(0.0)
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){val v=number.value;SportMeterDial(InstrumentReading("test","Teste",v,"${v.toInt()}","",0.0,100.0,v,null),0,Color.Red,240.dp,MeterSlot("test",style="sport"))}}}
        rule.waitForIdle()
        fun redAtTarget():Int {
            var count=0
            val b=rule.onNodeWithTag("gauge_0").fetchSemanticsNode().boundsInRoot
            rule.runOnIdle{val view=rule.activity.window.decorView;val bitmap=android.graphics.Bitmap.createBitmap(view.width,view.height,android.graphics.Bitmap.Config.ARGB_8888);view.draw(android.graphics.Canvas(bitmap))
                val file=java.io.File(System.getProperty("screenshotDir"),"latency-${number.value.toInt()}.png");file.parentFile.mkdirs();file.outputStream().use{bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)}
                val cx=b.center.x;val cy=b.center.y;val radius=b.width*.48f
                for(y in b.top.toInt() until b.bottom.toInt())for(x in b.left.toInt() until b.right.toInt()){
                    val dx=x-cx;val dy=y-cy;val distance=sqrt(dx*dx+dy*dy);val angle=atan2(dy,dx)*180f/PI.toFloat()
                    if(distance in radius*.60f..radius*.75f && angle in 40f..50f){val c=bitmap.getPixel(x,y);if(android.graphics.Color.red(c)>180 && android.graphics.Color.green(c)<100 && android.graphics.Color.blue(c)<150)count++}
                };bitmap.recycle()
            };return count
        }
        assertEquals(0,redAtTarget())
        rule.runOnUiThread{number.value=100.0}
        rule.waitForIdle()
        rule.onNodeWithTag("gauge_value_0").onChild().assertTextContains("100")
        assertTrue("Pointer must agree with the latest numeric sample",redAtTarget()>2)
    }
    @Test fun aReferenceOnlyAtmospherePidIsNotRequestedOnEveryTurboFrame(){
        val app=RuntimeEnvironment.getApplication();val p=PsaCatalog(app).profiles.first{it.name=="MED17_4_4"};val now=10000L
        val s=DashboardState(connected=true,fullShiftVisible=true,selectedProfile=p.name,activeProfile=p,meters=MeterSettings(listOf(MeterSlot("Turbopress"))),readings=mapOf("AtmosphPress" to Reading(1000.0,"1000",now)))
        assertFalse(pollingPriority(s,emptySet(),now+999).contains("AtmosphPress"))
        assertTrue(pollingPriority(s,emptySet(),now+1000).contains("AtmosphPress"))
        assertTrue(pollingPriority(s.copy(readings=emptyMap()),emptySet(),now).contains("AtmosphPress"))
        assertTrue(pollingPriority(s.copy(meters=MeterSettings(listOf(MeterSlot("Turbopress"),MeterSlot("AtmosphPress")))),emptySet(),now).contains("AtmosphPress"))
        assertFalse(pollingPriority(s.copy(recording=true),emptySet(),now).contains("AtmosphPress"))
        assertTrue(pollingPriority(s.copy(readings=mapOf("AtmosphPress" to Reading(0.0,"0",now))),emptySet(),now).contains("AtmosphPress"))
    }
}
