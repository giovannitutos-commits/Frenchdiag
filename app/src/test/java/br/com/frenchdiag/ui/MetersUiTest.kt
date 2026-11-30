package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.*
import androidx.compose.ui.semantics.SemanticsActions
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import android.os.SystemClock
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import java.io.File
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MetersUiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun sample():DashboardState {val p=PsaCatalog(rule.activity).profiles.first{it.name=="MED17_4_2"};val now=SystemClock.elapsedRealtime();return DashboardState(connected=true,selectedProfile=p.name,activeProfile=p,values=mapOf("0C" to 4200.0),rpmAt=now,fullShift=FullShiftSettings(sound=false,vibration=false),pressureUnit="bar",readings=mapOf("Coolant" to Reading(92.0,"92",now),"TurboPress" to Reading(1800.0,"1800",now)))}
 private fun show(state:DashboardState,scale:Float=1f){rule.runOnUiThread{rule.activity.setContent{val d=LocalDensity.current;CompositionLocalProvider(LocalDensity provides Density(d.density,scale)){FrenchDiagTheme("Escuro",false){FullShiftScreen(state,{},{})}}}}}
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 @Test @Config(qualifiers="pt-rBR-w873dp-h393dp-land-mdpi") fun landscapeAlignsAllThreeDialsWithAndWithoutSignal(){
  val sample=sample();show(sample)
  val bounds=(0..2).map{rule.onNodeWithTag("gauge_$it").getUnclippedBoundsInRoot()}
  bounds.forEach{assertEquals((bounds[0].top+bounds[0].bottom)/2,(it.top+it.bottom)/2)};assertEquals(bounds[0].height,bounds[2].height);assertTrue(bounds[1].height>bounds[0].height*2)
  capture("medidores-paisagem.png")
  show(sample.copy(connected=false))
  (0..2).forEach{assertEquals(bounds[it],rule.onNodeWithTag("gauge_$it").getUnclippedBoundsInRoot())}
  rule.onNodeWithText("SEM ROTAÇÃO ATUAL").assertDoesNotExist();rule.onNodeWithText("Conecte o carro nas configurações.").assertDoesNotExist()
  capture("medidores-paisagem-sem-sinal.png")
 }
 @Test fun portraitKeepsMainDialAboveBothAuxiliaryDials(){
  show(sample().copy(connected=false))
  val a=rule.onNodeWithTag("gauge_0").getUnclippedBoundsInRoot();val b=rule.onNodeWithTag("gauge_1").getUnclippedBoundsInRoot();val c=rule.onNodeWithTag("gauge_2").getUnclippedBoundsInRoot()
  assertTrue(b.top>=a.bottom);assertEquals(b.top,c.top);assertTrue(b.right<c.left)
  rule.onNodeWithText("SEM ROTAÇÃO ATUAL").assertDoesNotExist();rule.onNodeWithText("Conecte o carro nas configurações.").assertDoesNotExist();capture("medidores-retrato.png")
 }
 @Test fun editorChangesOnlyChosenSlotAndKeepsItsColorAndScale(){
  val s=sample();var saved:MeterSettings?=null
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){MeterSettingsEditor(s,{}, {saved=it})}}}
  rule.onNodeWithTag("edit_meter_1").performScrollTo().performClick();rule.onNodeWithTag("meter_tab_2").performClick();rule.onNodeWithTag("choose_meter_parameter").performClick()
  rule.onNodeWithTag("meter_search").performTextInput("Tensão");rule.onNodeWithTag("meter_pick_Battery").performClick()
  rule.onNodeWithTag("meter_max").performScrollTo().performTextReplacement("18")
  rule.onNodeWithTag("meter_tab_3").performClick()
  rule.onAllNodesWithTag("shift_color_0000FF")[0].performScrollTo().performClick();capture("medidores-configuracao.png")
  rule.onNodeWithTag("save_meter_slot").performClick();rule.onNodeWithTag("save_meters").performClick()
  rule.runOnIdle{val result=requireNotNull(saved);assertEquals(s.meters.slots[0],result.slots[0]);assertEquals(s.meters.slots[2],result.slots[2]);assertEquals("Battery",result.slots[1].parameter);assertEquals(18.0,result.slots[1].max!!,0.0);assertEquals("#0000FF",result.slots[1].colors[0].color)}
 }
 @Test fun preferencesStayWithEcuAndReadingsUseChosenUnitsAndPrecision(){
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  val config=MeterSettings(listOf(MeterSlot("Battery",0.0,18.0,listOf(MeterColor(0.0,"#0000FF"))),MeterSlot("Coolant"),MeterSlot("TurboPress")))
  model.configureProfile("MED17_4_2",0,"CAN");model.configureMeters(config)
  model.configureProfile("AL4",1,"CAN");assertEquals(MeterSettings(),model.state.value.meters)
  model.configureProfile("MED17_4_2",0,"CAN");assertEquals(config,model.state.value.meters)
  val s=sample().copy(meters=config,fullShiftVisible=true);assertTrue(pollingPriority(s,emptySet()).contains("Battery"))
  val now=SystemClock.elapsedRealtime();assertEquals(1.8,meterReading(s,config.slots[2],now).value!!,.001);assertEquals(197.6,meterReading(s.copy(celsius=false),config.slots[1],now).value!!,.001)
  val p=PsaParam("Inj.1Time","","21C1","ms",0,1,"double","text",.001,100,0,0,emptyMap(),0,0,1)
  val precise=s.copy(activeProfile=PsaProfile("PRECISION",0,listOf(p)),readings=mapOf(p.label to Reading(2.789,"",now)))
  assertTrue(meterReading(precise,MeterSlot(p.label),now).text.endsWith("789"))
 }
 @Test @Config(qualifiers="pt-rBR-w640dp-h320dp-land-mdpi") fun largeFontsAndLongTitlesKeepTheCenterLargerAndAllowScrolling(){
  val s=sample();val p=requireNotNull(s.activeProfile).usable.first{it.label=="Coolant"}.copy(label="Temperatura do fluido de arrefecimento e do coletor")
  show(s.copy(activeProfile=s.activeProfile!!.copy(parameters=s.activeProfile!!.parameters+p),meters=MeterSettings(listOf(MeterSlot("Revs"),MeterSlot(p.label),MeterSlot("TurboPress")))),1.5f)
  val b=(0..2).map{rule.onNodeWithTag("gauge_$it").getUnclippedBoundsInRoot()}
  b.forEach{assertEquals((b[0].top+b[0].bottom)/2,(it.top+it.bottom)/2)};assertEquals(b[0].height,b[2].height);assertTrue(b[1].height>b[0].height*2)
  rule.onNodeWithText(p.label).performScrollTo().assertIsDisplayed()
  rule.onNodeWithTag("gauge_value_2").performScrollTo().assertIsDisplayed();capture("medidores-fonte-grande.png")
 }
 @Test fun dockLabelIsCompleteEvenWithLargeFonts(){
  rule.runOnUiThread{rule.activity.setContent{val d=LocalDensity.current;CompositionLocalProvider(LocalDensity provides Density(d.density,1.5f)){FrenchDiagTheme("Escuro",false){ExpressiveDock(4,{},appearance=AppAppearance().copy(dockLabels=true))}}}}
  val layouts=mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
  rule.onNodeWithText("Medidores").assertIsDisplayed().performSemanticsAction(SemanticsActions.GetTextLayoutResult){it(layouts)}
  capture("dock-medidores.png");assertFalse("${layouts.single().layoutInput} size=${layouts.single().size} width=${layouts.single().didOverflowWidth} height=${layouts.single().didOverflowHeight}",layouts.single().hasVisualOverflow)
 }
}
