package br.com.frenchdiag.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PanelTextFitTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    private val labels=listOf("Temperatura do fluido de arrefecimento","Pressão solicitada do combustível","Temperatura externa do coletor de admissão","Correção da injeção do cilindro quatro")
    private fun fixture(style:String,dense:Boolean=true,font:Int=24):DashboardState {
        val params=labels.map{PsaParam(it,it,"21C1","bar",0,1,"double","text",1.0,2000,0,0,emptyMap(),0,0,1)}
        val now=android.os.SystemClock.elapsedRealtime()
        return DashboardState(activeProfile=PsaProfile("TEST",0,params),selectedProfile="TEST",connected=true,
            selectionSaved=true,pinned=labels,panel=PanelConfig(shortLabels=false,columns=4,dense=dense,fontSize=font,styles=labels.associateWith{style}),
            readings=labels.associateWith{Reading(1000.25,"1000.25",now)},extrema=labels.associateWith{.01 to 1234.56})
    }
    private fun show(state:DashboardState,scale:Float=1f) {
        val shown=state.copy(panel=state.panel.copy(landscape=state.panel.copy(landscape=null)))
        rule.runOnUiThread{rule.activity.setContent{
            val density=LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density,scale)) {
                FrenchDiagTheme("Escuro",false){Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())){DensePanel(shown)}}
            }
        }}
    }
    private fun assertTextsFit(style:String) {
        for(label in labels) {
            val tag="panel_${label}_$style"
            rule.onNodeWithText(label,useUnmergedTree=true).assertExists()
            val texts=rule.onAllNodes(hasAnyAncestor(hasTestTag(tag)) and hasText("",substring=true),useUnmergedTree=true)
            val count=texts.fetchSemanticsNodes().size
            assertTrue(count>0)
            for(index in 0 until count) {
                val text=texts[index]
                text.performScrollTo()
                val layouts=mutableListOf<TextLayoutResult>()
                text.performSemanticsAction(SemanticsActions.GetTextLayoutResult){it(layouts)}
                assertTrue(layouts.isNotEmpty())
                layouts.forEach{layout->
                    assertFalse("Text too tall: ${layout.layoutInput.text.text}",layout.didOverflowHeight)
                    for(line in 0 until layout.lineCount) {
                        assertFalse("Ellipsized text: ${layout.layoutInput.text.text}",layout.isLineEllipsized(line))
                        // Cached paragraphs may retain spare width; inspect the actual line ink.
                        assertTrue("Text too wide: ${layout.layoutInput.text.text}",layout.getLineRight(line)<=layout.size.width+1f)
                    }
                }
                val child=text.getUnclippedBoundsInRoot()
                val tile=rule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
                assertTrue("Text below tile: $label",child.bottom<=tile.bottom+1.dp)
                assertTrue("Text outside tile: $label",child.right<=tile.right+1.dp)
            }
        }
    }
    @Test fun denseCardsWrapCompleteTitlesAndExtremaAtFourColumns() {
        show(fixture("card"));assertTextsFit("card");capture("text-fit-cards.png")
    }
    @Test fun textAndBarLayoutsGrowForTitlesExtremaAndLargeCustomValues() {
        for(style in listOf("text","bar")) {
            show(fixture(style,font=40));assertTextsFit(style)
            if(style=="bar")for(label in labels) {
                val bar=rule.onNodeWithTag("panel_${label}_progress").performScrollTo().assertIsDisplayed().fetchSemanticsNode()
                val tile=rule.onNodeWithTag("panel_${label}_bar").fetchSemanticsNode().boundsInRoot
                // Progress accessibility bounds extend to 24 dp; the painted bar is 4 dp.
                val strokeBottom=bar.positionInRoot.y+bar.size.height/2f+2f*rule.activity.resources.displayMetrics.density
                assertTrue("Painted bar clipped: $strokeBottom > ${tile.bottom}",strokeBottom<=tile.bottom+1f)
                assertTrue(bar.size.height>0)
            }
            capture("text-fit-$style.png")
        }
    }
    @Test fun twoColumnThinHeadersKeepLongTitlesLargeValuesAndUnitsVisible() {
        for(style in listOf("text","bar")) {
            val state=fixture(style,font=40)
            show(state.copy(panel=state.panel.copy(columns=2)))
            assertTextsFit(style)
        }
    }
    @Test fun enlargedSystemFontAndNormalDensityDoNotClipTextOrBars() {
        for(style in listOf("text","bar")) {
            show(fixture(style,dense=false,font=40),1.6f);assertTextsFit(style)
        }
    }
    @Test @Config(qualifiers="pt-rBR-w800dp-h400dp-land-mdpi")
    fun landscapeWrapsLongTitlesAndExtremaAcrossMixedStyles() {
        val state=fixture("text");show(state.copy(panel=state.panel.copy(styles=labels.mapIndexed{i,k->k to listOf("text","bar","card","text")[i]}.toMap())))
        for((i,label)in labels.withIndex()) {
            val style=listOf("text","bar","card","text")[i]
            rule.onNodeWithText(label).performScrollTo()
            val layouts=mutableListOf<TextLayoutResult>()
            rule.onNodeWithText(label).performSemanticsAction(SemanticsActions.GetTextLayoutResult){it(layouts)}
            assertFalse(layouts.single().hasVisualOverflow)
            rule.onNodeWithTag("panel_${label}_$style").assertExists()
        }
        capture("text-fit-landscape.png")
    }
    private fun capture(name:String) {
        rule.waitForIdle();rule.runOnIdle{
            val view=rule.activity.window.decorView
            val bitmap=android.graphics.Bitmap.createBitmap(view.width,view.height,android.graphics.Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(bitmap))
            val file=File(System.getProperty("screenshotDir"),name);file.parentFile?.mkdirs()
            file.outputStream().use{bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()
        }
    }
}
