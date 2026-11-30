package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExpressiveDockTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    private lateinit var model:DashboardModel
    @Before fun prepare() {
        if(rule.onAllNodesWithText("Voltar ao painel").fetchSemanticsNodes().isNotEmpty())rule.onAllNodesWithText("Voltar ao painel").onLast().performScrollTo().performClick()
        rule.runOnIdle{model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model;model.setAutoConnect(false)}
        rule.waitUntil(10000){model.state.value.profiles.isNotEmpty()}
        rule.runOnIdle{val profile=model.state.value.profiles.first{it.name=="MED17_4_2"};model.configureProfile(profile.name,0,"CAN");model.setPinned(profile.usable.map{it.label});model.setPanel(PanelConfig(columns=4,fontSize=24))}
        if(rule.onAllNodesWithTag("reveal_dock").fetchSemanticsNodes().isNotEmpty())rule.onNodeWithTag("reveal_dock").performClick()
    }
    @Test fun scrollKeepsDockHiddenAndRevealPreservesPosition() {
        rule.onNodeWithTag("expressive_dock").assertIsDisplayed();capture("expressive-dock-visible.png")
        rule.onNodeWithTag("page_scroll_0").performTouchInput{swipeUp()}
        rule.onNodeWithTag("expressive_dock").assertDoesNotExist()
        rule.onNodeWithContentDescription("Mostrar navegação").assertIsDisplayed();capture("expressive-dock-hidden.png")
        rule.onNodeWithTag("page_scroll_0").performTouchInput{swipeDown()}
        rule.onNodeWithTag("expressive_dock").assertDoesNotExist()
        rule.onNodeWithTag("page_scroll_0").performTouchInput{swipeUp()}
        val scroll=rule.onNodeWithTag("page_scroll_0")
        assertTrue(scroll.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange].value()>0f)
        val position=scroll.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange].value()
        rule.onNodeWithContentDescription("Mostrar navegação").performClick()
        rule.onNodeWithTag("expressive_dock").assertIsDisplayed()
        rule.waitForIdle()
        assertEquals(position,scroll.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange].value(),1f)
    }
    @Test fun allFiveRoutesAndFullShiftReturnRemainAvailable() {
        listOf("Motor" to 1,"Falhas" to 2,"Registros" to 3).forEach{(tab,index)->rule.onNodeWithText(tab).performClick();rule.onNodeWithTag("page_title_$index").assertTextEquals(if(index==1)"Motor e centrais"else tab)}
        rule.onNodeWithText("Medidores").performClick();rule.onNodeWithTag("gauge_0").assertIsDisplayed();rule.onNodeWithText("SEM ROTAÇÃO ATUAL").assertDoesNotExist();rule.onNodeWithTag("expressive_dock").assertDoesNotExist()
        rule.onNodeWithTag("shift_screen").performTouchInput{click(center)}
        rule.onNodeWithContentDescription("Voltar").performClick();rule.onNodeWithTag("page_title_3").assertTextEquals("Registros");rule.onNodeWithTag("expressive_dock").assertIsDisplayed()
    }
    @Test fun fabMenuOpensRealPanelEditorAndItsBottomActionBar() {
        rule.onNodeWithContentDescription("Ações do painel").performClick()
        rule.onNodeWithTag("expressive_fab_menu").assertExists()
        val raised=rule.onNodeWithText("Freeze frame e relatório para oficina").fetchSemanticsNode().boundsInRoot.bottom
        rule.mainClock.advanceTimeBy(5500);rule.waitForIdle()
        rule.onNodeWithTag("expressive_dock").assertDoesNotExist()
        val lowered=rule.onNodeWithText("Freeze frame e relatório para oficina").fetchSemanticsNode().boundsInRoot.bottom
        assertTrue(lowered>raised+40f)
        rule.onAllNodesWithText("Personalizar painel e alarmes").onLast().performClick()
        rule.onNodeWithText("Seu painel").assertExists();rule.onNodeWithTag("expressive_editor_bar").assertExists()
        rule.onNodeWithText("Salvar").performClick();rule.onNodeWithTag("reveal_dock").performClick();rule.onNodeWithTag("expressive_dock").assertIsDisplayed()
    }
    @Test fun connectedThemeControlsAndPalettePreserveRealPreferences() {
        rule.onNodeWithContentDescription("Configurações").performClick()
        rule.onNodeWithText("Personalização").performClick();rule.onNodeWithText("Aparência e dock").performClick()
        rule.onNodeWithText("Claro").performScrollTo().performClick();rule.onNodeWithTag("personalization_preview").assertExists()
        rule.onNodeWithText("Aplicar personalização").performScrollTo().performClick();closePersonalization()
        rule.runOnIdle{assertEquals("Claro",model.state.value.theme)};capture("expressive-light.png")
    }
    @Test @Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[28]) fun androidNineLaunchesTheComposeDock() {
        rule.onNodeWithTag("expressive_dock").assertIsDisplayed();rule.onNodeWithText("Falhas").performClick();rule.onNodeWithTag("page_title_2").assertTextEquals("Falhas")
    }
    @Test @Config(qualifiers="pt-rBR-w900dp-h1000dp-port-mdpi") fun tabletKeepsBottomDock() {
        rule.onNodeWithTag("expressive_rail").assertDoesNotExist()
        rule.onNodeWithTag("expressive_dock").assertIsDisplayed()
        rule.onNodeWithTag("dock_settings").assertIsDisplayed()
    }
    @Test @Config(qualifiers="pt-rBR-w1280dp-h1000dp-land-mdpi") fun largeTabletKeepsBottomDock() {
        rule.onNodeWithTag("expressive_wide_rail").assertDoesNotExist()
        rule.onNodeWithTag("expressive_dock").assertIsDisplayed()
        rule.onNodeWithTag("dock_settings").assertIsDisplayed()
    }
    @Test fun configuredWifiUsesTheLargeConnectionActionWithoutConnecting() {
        rule.onNodeWithContentDescription("Configurações").performClick()
        rule.onNodeWithText("Conexão com o carro").performClick()
        rule.onNodeWithText("Wi‑Fi").performScrollTo().performClick()
        rule.onNodeWithTag("expressive_large_fab").performScrollTo().assertIsEnabled()
        rule.runOnIdle{assertFalse(model.state.value.connected);assertFalse(model.state.value.connecting)}
    }
    @Test fun splitReportButtonSeparatesExportFromComparisonAction() {
        var exports=0;var comparisons=0
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){ExpressiveReportAction("Exportar PDF",true,{exports++},{comparisons++})}}}
        rule.onNodeWithText("Exportar PDF").performClick();rule.runOnIdle{assertEquals(1,exports);assertEquals(0,comparisons)}
        rule.onNodeWithContentDescription("Opções do relatório").performClick()
        rule.onNodeWithText("Usar como antes").performClick();rule.runOnIdle{assertEquals(1,exports);assertEquals(1,comparisons)}
    }
    @Test @Config(qualifiers="pt-rBR-w873dp-h393dp-land-mdpi") fun landscapePhoneKeepsAllFiveDockDestinationsInsteadOfClippingARail() {
        rule.onNodeWithTag("expressive_dock").assertIsDisplayed();rule.onNodeWithTag("expressive_rail").assertDoesNotExist()
        rule.onNodeWithText("Registros").performClick();rule.onNodeWithTag("page_title_3").assertTextEquals("Registros")
    }
    @Test fun comparisonChoiceRemainsAvailableWhenExportIsIncompatible() {
        var selected=false
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){ExpressiveReportAction("Exportar PDF",false,{fail("Export must stay disabled")},{selected=true},compareEnabled=true)}}}
        rule.onNodeWithText("Exportar PDF").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Opções do relatório").performClick();rule.onNodeWithText("Usar como antes").performClick();rule.runOnIdle{assertTrue(selected)}
    }
    @Test fun separateDockActionOpensCustomizationAndPersistsAmoledAndAccent() {
        openAppearance()
        rule.onNodeWithTag("personalization_sheet").assertExists()
        rule.onNodeWithText("Escuro").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Preto AMOLED").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Cor de destaque: Lilás").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Cor de destaque: Personalizada").performScrollTo()
        capture("personalization-controls.png")
        rule.onNodeWithText("Aplicar personalização").performScrollTo().performClick()
        rule.runOnIdle{assertTrue(model.state.value.appearance.amoled);assertEquals("PURPLE",model.state.value.appearance.accent);assertFalse(model.state.value.dynamic)}
        closePersonalization()
        capture("expressive-amoled.png")
        rule.runOnIdle{model.savePersonalization("Claro",false,model.state.value.appearance)}
        capture("expressive-personalized-light.png")
        rule.onNodeWithTag("expressive_dock").assertIsDisplayed()
    }
    @Test fun disablingAutoHideKeepsDockVisibleWhileScrolling() {
        rule.runOnIdle{model.saveAppearance(model.state.value.appearance.copy(dockAutoHide=false,dockLabels=true))}
        rule.onNodeWithTag("page_scroll_0").performTouchInput{swipeUp()}
        rule.onNodeWithTag("expressive_dock").assertIsDisplayed()
        rule.onNodeWithText("Motor").performClick();rule.onNodeWithTag("page_title_1").assertTextEquals("Motor")
    }
    @Test fun cancellingCustomizationDoesNotApplyDraftColors() {
        val before=model.state.value.appearance
        openAppearance()
        rule.onNodeWithContentDescription("Cor de destaque: Rosa").performScrollTo().performClick()
        rule.onNodeWithText("Cancelar").performScrollTo().performClick()
        rule.runOnIdle{assertEquals(before,model.state.value.appearance)}
    }
    @Test fun dockSettingsGroupsEveryCustomizationAndReturnsFromEditors() {
        rule.onNodeWithTag("dock_settings").performClick()
        rule.onNodeWithText("Conexão com o carro").assertExists()
        rule.onNodeWithText("Aparência").assertDoesNotExist()
        rule.onNodeWithText("Personalização").performClick()
        rule.onNodeWithText("Painel e alarmes").performClick()
        rule.onNodeWithText("Seu painel").assertExists()
        rule.onNodeWithText("Salvar").performClick()
        rule.onNodeWithTag("personalization_hub").assertExists()
        rule.onNodeWithText("Aparência e dock").performClick()
        rule.onNodeWithTag("accent_swatch_PURPLE",useUnmergedTree=true).assertExists()
        rule.onNodeWithContentDescription("Cor de destaque: Personalizada").performScrollTo().performClick()
        rule.onNodeWithText("Cor hexadecimal (#RRGGBB)").performScrollTo().performTextReplacement("#ZZZZZZ")
        rule.onNodeWithText("Aplicar personalização").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithText("Cor hexadecimal (#RRGGBB)").performScrollTo().performTextReplacement("#1288AA")
        rule.onNodeWithText("Aplicar personalização").performScrollTo().performClick()
        rule.runOnIdle{assertEquals("CUSTOM",model.state.value.appearance.accent);assertEquals("#1288AA",model.state.value.appearance.customHex)}
    }
    @Test fun turningCompactOffRestoresTraditionalBarAndCanBeReversed() {
        openAppearance()
        rule.onNodeWithContentDescription("Dock compacta").performScrollTo().performClick()
        rule.onNodeWithText("Aplicar personalização").performScrollTo().performClick();closePersonalization()
        rule.onNodeWithTag("traditional_tab_0").assertIsDisplayed()
        rule.onNodeWithText("Motor").assertIsDisplayed().performClick()
        rule.onNodeWithTag("page_title_1").assertTextEquals("Motor")
        rule.onNodeWithText("Painel").performClick()
        rule.onNodeWithTag("reveal_dock").performClick()
        rule.runOnIdle{assertFalse(model.state.value.appearance.dockCompact)}
        val width=rule.onNodeWithTag("expressive_dock").fetchSemanticsNode().boundsInRoot.width
        rule.runOnIdle{assertEquals(rule.activity.window.decorView.width.toFloat(),width,1f)}
        capture("traditional-dock.png")
        openAppearance()
        rule.onNodeWithContentDescription("Dock compacta").performScrollTo().performClick()
        rule.onNodeWithText("Aplicar personalização").performScrollTo().performClick();closePersonalization()
        rule.onNodeWithTag("traditional_tab_0").assertDoesNotExist()
        rule.onNodeWithTag("dock_settings").assertIsDisplayed()
    }
    @Test fun rgbSlidersUpdateHexAndPersistTheChosenColor() {
        openAppearance()
        rule.onNodeWithContentDescription("Cor de destaque: Personalizada").performScrollTo().performClick()
        listOf(18f,52f,86f).forEachIndexed { index,value ->
            rule.onNodeWithTag("rgb_"+index).performScrollTo().performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress){it(value)}
        }
        rule.onAllNodesWithText("#123456").onFirst().assertExists()
        capture("rgb-picker.png")
        rule.onNodeWithText("Aplicar personalização").performScrollTo().performClick()
        rule.runOnIdle{assertEquals("#123456",model.state.value.appearance.customHex)}
        rule.onNodeWithText("Aparência e dock").performClick()
        rule.onNodeWithTag("rgb_0").performScrollTo().assertExists()
        rule.runOnIdle{assertEquals("CUSTOM",model.state.value.appearance.accent)}
    }
    @Test fun dismissingPersonalizationWithSwipeClosesAllSettings() {
        openAppearance()
        rule.onNodeWithTag("personalization_sheet").performTouchInput{swipeDown(startY=10f,endY=height-5f,durationMillis=500)}
        rule.onNodeWithTag("personalization_sheet").assertDoesNotExist()
        rule.onNodeWithTag("personalization_hub").assertDoesNotExist()
        rule.onNodeWithText("Conexão com o carro").assertDoesNotExist()
        rule.onNodeWithTag("dock_settings").assertIsDisplayed()
        rule.onNodeWithTag("dock_settings").performClick()
        rule.onNodeWithText("Personalização").performClick()
        rule.onNodeWithTag("personalization_hub").performTouchInput{swipeDown(startY=10f,endY=height-5f,durationMillis=500)}
        rule.onNodeWithTag("personalization_hub").assertDoesNotExist()
        rule.onNodeWithText("Conexão com o carro").assertDoesNotExist()
        rule.onNodeWithTag("dock_settings").assertIsDisplayed()
    }
    @Test fun recordsHaveDatesAndRecordingRequiresUserChoice() {
        rule.runOnIdle{assertFalse(model.state.value.recording);assertFalse(model.state.value.traceEnabled)}
        rule.onNodeWithText("Registros").performClick()
        rule.onNodeWithContentDescription("Gravar sessões CSV").performScrollTo().performClick()
        rule.runOnIdle{assertTrue(model.state.value.recording)}
        rule.onNodeWithContentDescription("Gravar sessões CSV").performClick()
        rule.onNodeWithContentDescription("Gravar log de comunicação").performScrollTo().performClick()
        rule.runOnIdle{assertFalse(model.state.value.recording);assertTrue(model.state.value.traceEnabled)}
        rule.onNodeWithContentDescription("Gravar log de comunicação").performClick()
        rule.runOnIdle{model.importSession("timestamp,parameter,value\n1000,RPM,800\n")}
        rule.waitUntil(10000){rule.waitForIdle();model.state.value.sessions.isNotEmpty() || model.state.value.error!=null}
        rule.runOnIdle{assertNull(model.state.value.error)}
        rule.onNodeWithText("Entendi").performClick()
        rule.onNodeWithTag("page_scroll_3").performScrollToNode(hasText("Importado em"));rule.onNodeWithText("Importado em").assertIsDisplayed()
        rule.onNodeWithTag("page_scroll_3").performTouchInput{swipeUp()}
        rule.onNodeWithText("Importado em").assertIsDisplayed()
        capture("records-dates.png")
    }
    @Test fun ecuMovesToTheTitleAndDisconnectedBannerIsRemoved() {
        val profile=model.state.value.profiles.first{it.name=="MED17_4_2"}
        val fixture=model.state.value.copy(activeProfile=profile,connected=false,theme="Escuro",dynamic=false,appearance=AppAppearance(amoled=true,accent="CUSTOM",customHex="#B97447"))
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme(fixture.theme,fixture.dynamic,fixture.appearance){FrenchDiagApp(model,fixture)}}}
        rule.onNodeWithTag("header_ecu").assertTextEquals("MED17.4.2").assertIsDisplayed()
        rule.onNodeWithText("Desconectado").assertDoesNotExist()
        rule.onNodeWithText("Carro desconectado").assertDoesNotExist();rule.onNodeWithTag("header_connection").assertIsDisplayed()
        capture("header-ecu.png")
        val generic=fixture.copy(activeProfile=null,selectedProfile="OBD-II")
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme(generic.theme,generic.dynamic,generic.appearance){FrenchDiagApp(model,generic)}}}
        rule.onNodeWithTag("header_ecu").assertDoesNotExist()
    }
    private fun openAppearance() {
        rule.onNodeWithTag("dock_settings").performClick()
        rule.onNodeWithText("Personalização").performClick()
        capture("personalization-hub.png")
        rule.onNodeWithText("Aparência e dock").performClick()
    }
    private fun closePersonalization() {
        rule.onNodeWithText("Voltar às configurações").performClick()
        rule.onNodeWithText("Salvar preferências").performScrollTo().performClick()
    }
    private fun capture(name:String) {rule.waitForIdle();rule.runOnIdle{val view=if(android.os.Build.VERSION.SDK_INT>=29)android.view.inspector.WindowInspector.getGlobalWindowViews().lastOrNull{it.isShown && it.width>0} ?: rule.activity.window.decorView else rule.activity.window.decorView;val b=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888);view.draw(Canvas(b));val f=File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
}
