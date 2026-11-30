package br.com.frenchdiag.ui
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.inspector.WindowInspector
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import androidx.lifecycle.ViewModelProvider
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
class InterfaceTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    @Before fun baseline() {
        if(rule.onAllNodesWithTag("skip_intro").fetchSemanticsNodes().isNotEmpty())rule.onNodeWithTag("skip_intro").performClick()
        if(rule.onAllNodesWithText("Voltar ao painel").fetchSemanticsNodes().isNotEmpty())rule.onAllNodesWithText("Voltar ao painel").onLast().performScrollTo().performClick()

        // Robolectric changes cacheDir between cases; FileProvider keeps a static root cache.
        val cache=androidx.core.content.FileProvider::class.java.getDeclaredField("sCache")
        cache.isAccessible=true
        (cache.get(null) as MutableMap<*,*>).clear()

        rule.runOnIdle {
            val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
            org.junit.Assert.assertEquals(rule.activity.application.cacheDir,model.getApplication<android.app.Application>().cacheDir)
            model.configureProfile("OBD-II",0,"CAN")
            model.setPinned(metrics.map{it.id})
            model.setAutoConnect(false)
            model.setPanel(PanelConfig())
            model.setUnits(true,true);model.setPressureUnit("ECU");model.setGraphKeys(emptyList())
            model.configureShift(ShiftSettings())
            model.configureFullShift(FullShiftSettings())
        }
        if(rule.onAllNodesWithTag("reveal_dock").fetchSemanticsNodes().isNotEmpty())rule.onNodeWithTag("reveal_dock").performClick()
    }

    @Test fun dashboardAndShiftLightSettingsRender() {
        rule.onNodeWithContentDescription("Personalizar painel e alarmes").assertDoesNotExist()
        rule.onNodeWithContentDescription("Ações do painel").assertIsDisplayed()
        rule.onNode(hasText("Shiftlight") and SemanticsMatcher.expectValue(SemanticsProperties.Role,Role.Button)).assertDoesNotExist()
        rule.onNodeWithContentDescription("Configurações").performClick()
        rule.onNodeWithText("Personalização").performClick()
        rule.onNodeWithText("Shiftlight").performClick()
        rule.onNodeWithText("Sua hora de trocar").assertIsDisplayed()
        rule.onNodeWithText("Ativar shiftlight").assertIsDisplayed()
        rule.onAllNodes(isToggleable()).onLast().performClick()
        rule.onNodeWithText("Salvar shiftlight").performScrollTo().performClick()
        rule.onNodeWithText("Voltar às configurações").performClick()
        rule.onNodeWithText("Salvar preferências").performClick()
        rule.runOnIdle{val m=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model;m.setPanel(m.state.value.panel.copy(shiftPosition=0))}
        rule.onNodeWithText("Shiftlight").assertDoesNotExist()
        rule.onNodeWithText("— rpm").assertIsDisplayed()
        val file=File(System.getProperty("screenshotDir"),"shiftlight.png");file.parentFile?.mkdirs()
        rule.runOnIdle {
            val view=WindowInspector.getGlobalWindowViews().last()
            val image=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            view.draw(Canvas(image));file.outputStream().use{image.compress(Bitmap.CompressFormat.PNG,100,it)}
        }
    }
    @Test fun panelEditorAllowsCatalogAndAlarmConfiguration() {
        rule.onNodeWithContentDescription("Ações do painel").performClick()
        rule.onNodeWithText("Personalizar painel e alarmes").performClick()
        rule.onNodeWithText("Seu painel").assertIsDisplayed()
        rule.onNode(hasText("4") and hasClickAction()).performClick()
        rule.onNodeWithContentDescription("Alarme de Arrefecimento").performScrollTo().performClick()
        rule.onNodeWithText("Alarme · Arrefecimento").assertIsDisplayed()
        rule.onNodeWithText("Limite · °C").performTextReplacement("100")
        rule.onNodeWithText("Aplicar").performClick()
        rule.onNodeWithText("Salvar").performClick()
        rule.onNodeWithContentDescription("Ações do painel").performClick()
        rule.onNodeWithText("Personalizar painel e alarmes").performClick()
        rule.onNodeWithContentDescription("Alarme de Arrefecimento").performScrollTo().performClick()
        rule.onNodeWithText("100.0").assertExists()
        rule.onAllNodesWithText("Cancelar").onLast().performClick()
    }
    @Test fun dockOpensFullShiftAndSettings() {
        if(rule.onAllNodesWithTag("reveal_dock").fetchSemanticsNodes().isNotEmpty())rule.onNodeWithTag("reveal_dock").performClick()
        rule.onNodeWithText("Medidores").performClick()
        rule.onNodeWithText("SEM ROTAÇÃO ATUAL").assertDoesNotExist()
        rule.onNodeWithTag("shift_screen").performTouchInput{click(center)}
        rule.onNodeWithContentDescription("Configurar medidores").performClick()
        rule.onNodeWithTag("edit_shift_colors").assertDoesNotExist()
        rule.onNodeWithTag("edit_meter_0").performClick()
        rule.onNodeWithTag("meter_max").performTextReplacement("6500")
        rule.onNodeWithTag("save_meter_slot").performClick();rule.onNodeWithTag("save_meters").performClick()
        rule.onNodeWithContentDescription("Voltar").performClick()
        rule.runOnIdle{val m=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model;org.junit.Assert.assertEquals(6500.0,m.state.value.meters.slots[0].max!!,0.0)}
        rule.onNodeWithContentDescription("Ações do painel").assertIsDisplayed()
    }
    @Test fun approvedToneSelectionIsSaved() {
        rule.onNodeWithContentDescription("Ações do painel").performClick()
        rule.onNodeWithText("Personalizar painel e alarmes").performClick()
        rule.onNodeWithContentDescription("Alarme de Arrefecimento").performScrollTo().performClick()
        rule.onNodeWithText("Duplo").performScrollTo().performClick()
        rule.onNodeWithText("Aplicar").performClick()
        rule.onNodeWithText("Salvar").performClick()
        rule.runOnIdle {
            val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
            org.junit.Assert.assertEquals("builtin:double",model.state.value.panel.alarms.getValue("05").soundUri)
        }
    }
    @Test fun uniformTitlesAndValueRows() {
        val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
        rule.waitUntil(15000){model.state.value.profiles.isNotEmpty()}
        rule.runOnIdle {
            model.configureProfile("MED17_4_2",0,"CAN")
            model.setPinned(listOf("Revs","TurboInstr","TurboPress","OilPressInstr","OilPress","Battery","Coolant","AirCPress"))
            model.setPanel(PanelConfig(columns=4,styles=listOf("Revs","TurboInstr","TurboPress","OilPressInstr","OilPress","Battery","Coolant","AirCPress").associateWith{"card"}))
        }
        val names=listOf("Rotação","Turbo solicitado","Pressão do turbo","Óleo solicitado")
        val boxes=names.map{rule.onNodeWithContentDescription(it).getUnclippedBoundsInRoot()}
        org.junit.Assert.assertTrue(boxes.all{kotlin.math.abs(it.top.value-boxes[0].top.value)<.5f && kotlin.math.abs(it.bottom.value-boxes[0].bottom.value)<.5f})
        val values=rule.onAllNodesWithText("—").fetchSemanticsNodes().take(4).map{it.boundsInRoot}
        org.junit.Assert.assertTrue(values.all{kotlin.math.abs(it.bottom-values[0].bottom)<1f})
        val file=File(System.getProperty("screenshotDir"),"painel-alinhado.png");file.parentFile?.mkdirs()
        rule.runOnIdle {
            val view=WindowInspector.getGlobalWindowViews().last()
            val image=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            view.draw(Canvas(image));file.outputStream().use{image.compress(Bitmap.CompressFormat.PNG,100,it)}
        }
    }
    @Test fun autoConnectionSettingAndHeader() {
        rule.onNodeWithText("PSA").assertDoesNotExist()
        rule.onNodeWithText("FrenchDiag").assertIsDisplayed()
        rule.runOnIdle{(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model.setAutoConnect(true)}
        rule.onNodeWithContentDescription("Configurações").performClick()
        rule.onNodeWithText("Conexão com o carro").performClick()
        rule.onNodeWithText("Conectar automaticamente ao abrir").performScrollTo()
        rule.onAllNodes(isToggleable()).onLast().performClick()
        rule.onAllNodesWithText("Voltar às configurações").onLast().performScrollTo().performClick()
        rule.onNodeWithText("Salvar preferências").performClick()
        rule.runOnIdle{org.junit.Assert.assertFalse((rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model.state.value.autoConnect)}
    }
    @Test fun unitsMenuSavesPressureAndTemperature() {
        rule.onNodeWithContentDescription("Configurações").performClick()
        rule.onNodeWithText("Unidades de medida").performScrollTo().performClick()
        rule.onNodeWithText("°F").performClick()
        rule.onNodeWithText("psi").performClick()
        rule.onNodeWithText("Salvar unidades").performClick()
        rule.runOnIdle {
            val state=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model.state.value
            org.junit.Assert.assertFalse(state.celsius)
            org.junit.Assert.assertEquals("psi",state.pressureUnit)
        }
    }
    @Test fun connectionGraphsAndAlarmHistoryAreAccessible() {
        rule.onNodeWithContentDescription("Configurações").performClick()
        rule.onNodeWithText("Conexão com o carro").performClick()
        rule.onNode(hasText("Conexão ·",substring=true)).performScrollTo().performClick()
        rule.onNodeWithText("Qualidade da conexão").assertIsDisplayed()
        rule.onNodeWithText("Fechar").performClick()
        rule.onAllNodesWithText("Voltar às configurações").onLast().performScrollTo().performClick()
        rule.onNodeWithText("Salvar preferências").performClick()
        rule.onNodeWithText("Motor").performClick()
        rule.onNodeWithText("Comparar leituras").assertIsDisplayed()
        rule.onNodeWithText("Escolher até 4").performClick()
        rule.onNodeWithText("Salvar curvas").performClick()
        rule.onNodeWithText("Registros").performClick()
        rule.onNode(hasText("Histórico de alarmes ·",substring=true)).performScrollTo().performClick()
        rule.onNodeWithText("Histórico de alarmes").assertIsDisplayed()
        rule.onNodeWithText("Reais").assertIsDisplayed()
        val file=File(System.getProperty("screenshotDir"),"historico-alarmes.png");file.parentFile?.mkdirs()
        rule.runOnIdle {
            val view=WindowInspector.getGlobalWindowViews().last()
            val image=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            view.draw(Canvas(image));file.outputStream().use{image.compress(Bitmap.CompressFormat.PNG,100,it)}
        }
    }
    @Test fun supportPreparesEmailWithLogAndCorrectRecipient() {
        rule.runOnIdle {
            val model=(rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model
            model.error("Falha controlada na ECU de teste",IllegalStateException("diagnostic-test"));model.clearError()
        }
        rule.onNodeWithContentDescription("Configurações").performClick()
        rule.onNodeWithText("Ajuda e suporte").performScrollTo().performClick()
        rule.onNodeWithText("Destino: giovannibstocco@gmail.com").assertDoesNotExist()
        rule.onNodeWithText("Enviar log por e-mail").performScrollTo().performClick()
        var chooser:android.content.Intent?=null
        val shadow=org.robolectric.Shadows.shadowOf(rule.activity)
        try{rule.waitUntil(15000){if(chooser==null)chooser=shadow.nextStartedActivity;chooser!=null}}catch(e:Throwable){println(rule.onAllNodes(isRoot()).onLast().printToString());throw e}
        val outgoing=chooser!!.getParcelableExtra<android.content.Intent>(android.content.Intent.EXTRA_INTENT)!!
        org.junit.Assert.assertEquals("giovannibstocco@gmail.com",outgoing.getStringArrayExtra(android.content.Intent.EXTRA_EMAIL)!!.single())
        val uri=outgoing.getParcelableExtra<android.net.Uri>(android.content.Intent.EXTRA_STREAM)!!
        val contents=java.util.zip.ZipInputStream(rule.activity.contentResolver.openInputStream(uri)).use{zip->
            val result=mutableMapOf<String,String>();var entry=zip.nextEntry
            while(entry!=null){result[entry.name]=zip.readBytes().toString(Charsets.UTF_8);entry=zip.nextEntry};result
        }
        org.junit.Assert.assertTrue(contents.getValue("diagnostico.txt").contains("Falha controlada"))
        org.junit.Assert.assertTrue(contents.getValue("diagnostico.txt").contains("diagnostic-test"))
        org.junit.Assert.assertTrue(contents.containsKey("leituras.json"))
    }
    @Test fun connectionIsOnlyInSettingsAndDemoWasRemoved() {
        rule.onNodeWithText("Demonstração").assertDoesNotExist()
        rule.onNodeWithText("Conectar").assertDoesNotExist()
        rule.onNode(hasText("Conexão ·",substring=true)).assertDoesNotExist()
        rule.onNodeWithText("Conexão em Configurações").assertDoesNotExist();rule.onNodeWithTag("header_connection").assertIsDisplayed()
        rule.onNodeWithContentDescription("Configurações").performClick()
        rule.onNodeWithText("Conexão com o carro").performClick()
        rule.onNodeWithText("Vamos conectar em 3 passos.").assertExists()
        rule.onNodeWithText("Conectar ao carro").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithText("Wi‑Fi").performScrollTo().performClick()
        rule.onNodeWithText("Conectar ao carro").performScrollTo().assertIsEnabled()
        rule.onNodeWithText("Porta").performScrollTo().performTextReplacement("0")
        rule.onNodeWithText("Conectar ao carro").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithText("Demonstração").assertDoesNotExist()
        val file=File(System.getProperty("screenshotDir"),"conexao-guiada.png");file.parentFile?.mkdirs()
        rule.runOnIdle {val view=WindowInspector.getGlobalWindowViews().last();val image=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888);view.draw(Canvas(image));file.outputStream().use{image.compress(Bitmap.CompressFormat.PNG,100,it)}}
    }
    @Test fun newToolsExplainMissingDataWithoutVideoAndDoNotStartGpsOnOpen() {
        rule.onNodeWithText("Motor").performClick()
        rule.onNodeWithText("Vídeo com dados").assertDoesNotExist()
        rule.onNodeWithText("HUD espelhado").assertDoesNotExist()
        rule.runOnIdle{org.junit.Assert.assertTrue(rule.activity.window.attributes.flags and android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON!=0)}
        rule.onNodeWithText("Falhas").performClick()
        rule.onNodeWithText("Freeze frame e relatório para oficina").performScrollTo().performClick()
        rule.onNodeWithText("Capturar falhas e leituras ao vivo").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithText("Voltar").performScrollTo().performClick()
        rule.onNodeWithText("Registros").performClick()
        rule.onNodeWithText("Viagens, mapa e consumo").performScrollTo().performClick()
        rule.onNodeWithText("Iniciar viagem").assertIsNotEnabled()
        rule.runOnIdle{org.junit.Assert.assertNull((rule.activity.application as br.com.frenchdiag.FrenchDiagApplication).carRuntime.model.state.value.currentTrip)}
    }
}
