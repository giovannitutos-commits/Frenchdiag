package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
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

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppVisualStyleTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun capture(name:String){rule.runOnIdle{val views=android.view.inspector.WindowInspector.getGlobalWindowViews();val v=views.last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=File(System.getProperty("screenshotDir"),name);f.parentFile.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
 @Test fun selectingAStyleChangesTheSharedThemeWhilePreservingAccentAndOtherChoices(){
  val current=mutableStateOf(AppAppearance(accent="CUSTOM",customHex="#1565C0",amoled=false,dockLabels=false))
  var style="";var primary=Color.Unspecified;var background=Color.Unspecified;var heading=0f
  val seen=mutableSetOf<Color>()
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false,current.value,updateSystemBars=false){
   val s=LocalAppVisualStyle.current;val c=MaterialTheme.colorScheme;val h=MaterialTheme.typography.headlineLarge.fontSize.value
   SideEffect{style=s;primary=c.primary;background=c.background;heading=h}
   Column(Modifier.fillMaxWidth()){DockStylePicker(current.value){current.value=it};AppSurface(Modifier.fillMaxWidth(),shape=RoundedCornerShape(28.dp),color=c.surfaceContainer){Column(Modifier.padding(12.dp)){Text("Cartão do aplicativo",style=MaterialTheme.typography.headlineSmall);Button({}){Text("Ação do aplicativo")}}}}
  }}}
  var accent:Color?=null
  AppearanceCodec.dockStyles.forEach{key->
   rule.onNodeWithTag("dock_style_$key").performClick();rule.runOnIdle{assertEquals(key,style);if(accent==null)accent=primary else assertEquals(accent,primary);assertFalse(current.value.dockLabels);assertEquals("#1565C0",current.value.customHex);seen+=background;if(key=="CLASSIC")assertEquals(28f,heading)}
   capture("global-style-$key.png")
  }
  assertTrue(seen.size>=3)
 }
 @Test fun allScreensAndSettingsInheritTheSelectedStyleAndKeepTheirActions(){
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  model.markInitialConnectionShown();model.setAutoConnect(false)
  val state=mutableStateOf(DashboardState())
  rule.runOnUiThread{rule.activity.setSystemBarsVisible(true);rule.activity.setContent{FrenchDiagTheme("Escuro",false,state.value.appearance){FrenchDiagApp(model,state.value)}}}
  for(style in AppearanceCodec.dockStyles){
   rule.runOnUiThread{state.value=state.value.copy(appearance=AppAppearance(dockStyle=style,circularHeader=style =="HYPEROS",headerGradient=style =="HYPEROS"))}
   if(rule.onAllNodesWithTag("reveal_dock").fetchSemanticsNodes().isNotEmpty())rule.onNodeWithTag("reveal_dock").performClick()
   rule.onNode(hasText("Motor") and hasAnyAncestor(hasTestTag("expressive_dock"))).performClick();rule.onNodeWithTag("page_title_1").assertExists();capture("global-main-$style.png")
   rule.onNodeWithTag("dock_settings").performClick();rule.onNodeWithTag("settings_group_0").assertExists();capture("global-settings-$style.png")
   rule.onNodeWithTag("settings_back").performClick()
  }
 }
 @Test fun persistedStyleBackupsAndLightDarkNeutralTextRemainUsable(){
  val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
  for(style in AppearanceCodec.dockStyles){
   val appearance=AppAppearance(dockStyle=style,accent="CUSTOM",customHex="#4488CC",dockLabels=false)
   rule.runOnIdle{model.saveAppearance(appearance);assertEquals(style,model.state.value.appearance.effectiveDockStyle)}
   val backup=LayoutFileCodec.decode(LayoutFileCodec.encode(model.savedLayout()))
   assertEquals(appearance,backup.appearance)
   for(dark in listOf(true,false)){
    val c=styledNeutralColors(if(dark)darkColorScheme()else lightColorScheme(),style,dark,false)
    val ratio=(maxOf(c.surfaceContainer.luminance(),c.onSurface.luminance())+.05f)/(minOf(c.surfaceContainer.luminance(),c.onSurface.luminance())+.05f)
    assertTrue("$style/$dark",ratio>=4.5f)
   }
  }
 }
}
