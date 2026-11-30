package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import java.io.File
import java.util.zip.ZipFile
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Records355UiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 @Test fun recordSearchAndExportAllIncludeNotesAndEveryCsv(){
  val dir=File(rule.activity.filesDir,"sessions").apply{mkdirs()};dir.listFiles()?.forEach{it.delete()}
  listOf("20261117-090000-000.csv","20261117-110000-000.csv").forEach{File(dir,it).writeText(SessionStore.HEADER+"\n")}
  val store=SessionStore(dir);store.identify("20261117-090000-000.csv","Motor frio","Etanol · 3ª marcha")
  val model=DashboardModel(rule.activity.application);var shared:File?=null
  val s=DashboardState(sessions=store.list())
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){RecordsPage(model,s,rememberLazyListState(),{},{},{f,_->shared=f},{})}}}
  rule.onNodeWithTag("records_search").performTextInput("frio")
  rule.onNodeWithText("1 de 2 registros").assertExists();capture("records355-filtered.png")
  rule.onNodeWithTag("records_export").performClick();rule.onNodeWithTag("export_all_csv").performClick()
  rule.waitUntil(10000){shared!=null}
  ZipFile(shared!!).use{assertEquals(2,it.entries().asSequence().count{e->e.name.endsWith(".csv")});assertNotNull(it.getEntry("registros.json"))}
 }
 @Test fun identifyingSessionSavesConditionAndName(){
  var saved:Pair<String,String>?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){SessionIdentityDialog(SessionInfo("test.csv",1,1),{ }){title,note->saved=title to note}}}}
  rule.onNodeWithTag("session_title").performTextInput("Partida fria")
  rule.onNodeWithTag("session_note").performTextInput("Etanol, motor a 30 °C")
  rule.onNodeWithTag("session_identify_save").performClick();rule.waitUntil{saved!=null}
  assertEquals("Partida fria" to "Etanol, motor a 30 °C",saved)
 }
 @Test fun motorCompactViewCanPinSensor(){
  val profile=PsaCatalog(rule.activity).profiles.first{it.name=="MED17_4_2"};var key:String?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())){PsaGrid(DashboardState(activeProfile=profile,selectedProfile=profile.name,selectionSaved=true),onPin={key=it})}}}}
  rule.onNodeWithTag("motor_compact").performClick()
  val first=profile.usable.first().label;rule.onNodeWithTag("motor_pin_$first").performScrollTo().performClick()
  assertEquals(first,key)
 }
 @Test fun gForcePreviewRendersWithoutEcuAndZeroButtonExists(){
  val slot=MeterSlot(G_FORCE_KEY,style="g_force")
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){MeterDial(InstrumentReading(G_FORCE_KEY,"Força G",.43,"0,43","g",0.0,1.0,.43,G_FORCE_PARAMETER,note="g_demo"),0,Color.White,Color.Green,300.dp,slot.style,slot)}}}
  rule.onNodeWithTag("g_force_meter_0").assertExists();rule.onNodeWithTag("g_force_zero_0").assertIsEnabled().performClick();capture("gforce355-preview.png")
 }
 @Test fun choosingGStyleResetsRpmScaleToGScale(){
  var saved:MeterSlot?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){MeterSlotEditor(DashboardState(),MeterSlot("Revs",min=0.0,max=6000.0),0,{},{saved=it})}}}
  rule.onNodeWithTag("meter_style_row").performScrollTo()
  rule.onNodeWithTag("meter_style_g_force").performScrollTo()
  capture("g355-before-style.png")
  rule.onNodeWithTag("meter_style_g_force").performClick()
  capture("g355-after-style.png")
  rule.onNodeWithTag("save_meter_slot").performClick()
  rule.runOnIdle{assertNotNull(saved);assertEquals(G_FORCE_KEY,saved!!.parameter);assertEquals("g_force",saved!!.style);assertEquals(1.0,saved!!.max!!,.001)}
 }

}

