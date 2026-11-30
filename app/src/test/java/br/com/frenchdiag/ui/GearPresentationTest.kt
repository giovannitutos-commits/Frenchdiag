package br.com.frenchdiag.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.activity.compose.setContent
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GearPresentationTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    private val gear=PsaParam("Gear","Gear","21CA8001","",57,58,"integer","icontext",1.0,15,0,0,mapOf(0 to "N",8 to "D",9 to "R",10 to "P"),0,0,1)
    private val profile=PsaProfile("MED17_4_2",0,listOf(gear))
    private fun dashboard(connected:Boolean,automatic:Boolean,reading:Reading?=null)=DashboardState(connected=connected,transmissionAutomatic=automatic,selectedProfile=profile.name,profiles=listOf(profile),activeProfile=profile,selectionSaved=true,pinned=listOf("Gear"),readings=reading?.let{mapOf("Gear" to it)}.orEmpty())
    @Test fun disconnectedProfileUsesNeutralTitleEvenWhenItSupportsPrnd(){
        val state=dashboard(false,false)
        assertEquals("Marcha",parameterTitle(gear,state))
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){DensePanel(state)}}}
        rule.onNodeWithContentDescription("Marcha").assertExists()
        rule.onNodeWithContentDescription("Seletor P/R/N/D").assertDoesNotExist()
        rule.onNodeWithText("—").assertExists()
    }
    @Test fun manualReadingKeepsTheRealGearNumber(){
        val reading=Reading(3.0,"3",android.os.SystemClock.elapsedRealtime());val state=dashboard(true,false,reading)
        assertEquals("Marcha",parameterTitle(gear,state));assertEquals("3",displayReading(gear,reading,state).first)
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){DensePanel(state)}}}
        rule.onNodeWithContentDescription("Marcha").assertExists();rule.onNodeWithText("3").assertExists()
        rule.onNodeWithContentDescription("Seletor P/R/N/D").assertDoesNotExist()
    }
    @Test fun automaticTitleRequiresAnActiveConfirmedConnectionAndUsesRealLetters(){
        val reading=Reading(8.0,"D",android.os.SystemClock.elapsedRealtime());val state=dashboard(true,true,reading)
        assertEquals("Seletor P/R/N/D",parameterTitle(gear,state));assertEquals("D",displayReading(gear,reading,state).first)
        assertEquals("Marcha",parameterTitle(gear,state.copy(connected=false)))
        rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){DensePanel(state)}}}
        rule.onNodeWithContentDescription("Seletor P/R/N/D").assertExists();rule.onNodeWithText("D").assertExists()
    }
}
