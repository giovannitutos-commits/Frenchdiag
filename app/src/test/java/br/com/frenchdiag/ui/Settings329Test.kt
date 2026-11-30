package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Settings329Test {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    private fun content(){rule.runOnUiThread{rule.activity.setSystemBarsVisible(true);rule.activity.setContent{FrenchDiagTheme("Escuro",false){SettingsSheet(DashboardState(),{},{},{},{},{},{},{_,_,_,_,_->})}}}}
    private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0};val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()}}
    @Test fun fourCategoriesAndAdvancedDisclosureRemainNavigable(){
        content()
        rule.onNodeWithTag("settings_group_0").assertExists()
        rule.onNodeWithTag("settings_group_3").performScrollTo().assertExists()
        rule.onNodeWithTag("settings_group_4").assertDoesNotExist()
        capture("teste329-settings.png")
        rule.onNodeWithTag("settings_group_0").performScrollTo().performClick()
        rule.onNodeWithText("Unidades de medida").assertExists()
        rule.onNodeWithText("Modo avançado").assertExists()
        rule.onNodeWithText("Modo econômico").assertDoesNotExist()
        rule.onNodeWithTag("settings_back").performClick()
        rule.onNodeWithTag("settings_group_3").performScrollTo().performClick()
        rule.onNodeWithText("Sensores do Android Auto").performScrollTo().performClick()
        rule.onNodeWithText("Selecionados · 0/6").assertExists()
        capture("teste329-car-sensors.png")
    }
    @Test fun consolidatedShiftEditorOffersSimulation(){
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){ShiftSettingsSheet(DashboardState(),{},{},onFullShift={})}}}
        rule.onNodeWithText("Simular Shift Light Agora").performScrollTo().assertExists()
        rule.onNodeWithText("Cores e som do aviso de troca").performScrollTo().assertExists()
        capture("teste329-shift.png")
        rule.onNodeWithText("Simular Shift Light Agora").performScrollTo().performClick()
        rule.onNodeWithText("Simulação de shiftlight").assertExists()
    }
}
