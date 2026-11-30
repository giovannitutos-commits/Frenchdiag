package br.com.frenchdiag.data
import br.com.frenchdiag.car.CarTestApplication
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(application=CarTestApplication::class,sdk=[34])
class PanelInitialLayoutTest {
    @Test fun firstUseIsCompactWithTwoColumnsAndMinimumValues() {
        val c=PanelCodec.decode(null)
        assertEquals(2,c.columns);assertEquals(16,c.fontSize);assertTrue(c.dense)
        assertTrue(c.showExtrema);assertTrue(c.showUnits)
        assertEquals(4,PanelCodec.decode("{\"columns\":4}").columns)
    }
    @Test fun migrationNormalizesOldLayoutOnceAndPreservesLaterManualChoiceAndParameterStyles() {
        val prefs=RuntimeEnvironment.getApplication().getSharedPreferences("initial-layout-test",0)
        prefs.edit().clear().commit()
        val original=PanelConfig(columns=4,fontSize=40,dense=false,spans=mapOf("Coolant" to 2),styles=mapOf("Revs" to "bar","Coolant" to "text"),alarms=mapOf("Coolant" to AlarmRule(true,103.0)),ranges=mapOf("Revs" to PanelRange(0.0,6000.0)))
        prefs.edit().putString("panel_TEST",PanelCodec.encode(original)).putString("grant","untouched").commit()
        migrateCompactPanelLayout(prefs)
        val compact=PanelCodec.decode(prefs.getString("panel_TEST",null))
        assertEquals(2,compact.columns);assertEquals(16,compact.fontSize);assertTrue(compact.dense)
        assertEquals(original.styles,compact.styles);assertEquals(original.alarms,compact.alarms);assertEquals(original.ranges,compact.ranges)
        assertEquals("untouched",prefs.getString("grant",null))
        val chosen=compact.copy(columns=4,fontSize=24)
        prefs.edit().putString("panel_TEST",PanelCodec.encode(chosen)).commit()
        migrateCompactPanelLayout(prefs)
        assertEquals(chosen,PanelCodec.decode(prefs.getString("panel_TEST",null)))
    }
}
