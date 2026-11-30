package br.com.frenchdiag.car

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.frenchdiag.FrenchDiagApplication
import br.com.frenchdiag.MainActivity
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

class ExpiredPreferencesApplication:FrenchDiagApplication(){
    override fun onCreate(){
        getSharedPreferences("trial_clock",0).edit().putBoolean("expired",true).putLong("deadline",1L).commit()
        getSharedPreferences("device_activation",0).edit().putString("grant","obsolete-expired-grant").commit()
        super.onCreate()
    }
}
@RunWith(RobolectricTestRunner::class)
@Config(application=FrenchDiagApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UnrestrictedAccessTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    private fun noGates(){rule.onNodeWithTag("activation_gate").assertDoesNotExist();rule.onNodeWithTag("trial_gate").assertDoesNotExist();rule.onNodeWithText("Código de liberação").assertDoesNotExist()}
    @Test fun freshInstallOpensWithoutCreatingAnActivationRequest(){
        noGates();val app=rule.activity.application as FrenchDiagApplication
        assertTrue(app.getSharedPreferences("device_activation",0).all.isEmpty());assertTrue(app.getSharedPreferences("trial_clock",0).all.isEmpty())
    }
    @Test @Config(application=ExpiredPreferencesApplication::class)
    fun expiredSavedLicenseDoesNotBlockTheUpdatedApp(){
        noGates();val app=rule.activity.application as FrenchDiagApplication
        assertTrue(app.getSharedPreferences("trial_clock",0).getBoolean("expired",false));assertEquals("obsolete-expired-grant",app.getSharedPreferences("device_activation",0).getString("grant",null))
    }
    @Test fun activityRecreationStillRequiresNeitherCodeNorClockValidation(){
        noGates();rule.activityRule.scenario.recreate();noGates()
        val app=rule.activity.application as FrenchDiagApplication
        assertTrue(app.getSharedPreferences("device_activation",0).all.isEmpty());assertTrue(app.getSharedPreferences("trial_clock",0).all.isEmpty())
    }
}
