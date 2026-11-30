package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class ShiftLightTest {
    private val settings=ShiftSettings(true,6000,500)
    @Test fun thresholdAndPreWarning() {
        assertEquals(ShiftStage.NORMAL,ShiftLight.evaluate(settings,5499.0,1000,1100))
        assertEquals(ShiftStage.PREPARE,ShiftLight.evaluate(settings,5500.0,1000,1100))
        assertEquals(ShiftStage.SHIFT,ShiftLight.evaluate(settings,6000.0,1000,1100))
    }
    @Test fun missingDisconnectedOrStaleRpmNeverTriggers() {
        for(rpm in listOf(null,Double.NaN,-1.0))assertEquals(ShiftStage.NO_SIGNAL,ShiftLight.evaluate(settings,rpm,1000,1100))
        assertEquals(ShiftStage.NO_SIGNAL,ShiftLight.evaluate(settings,8000.0,1000,2501,ShiftStage.SHIFT))
        assertEquals(ShiftStage.NO_SIGNAL,ShiftLight.evaluate(settings,8000.0,0,1000))
        assertEquals(ShiftStage.NO_SIGNAL,ShiftLight.evaluate(settings,8000.0,2000,1000))
    }
    @Test fun hysteresisPreventsFlickerButReleases() {
        assertEquals(ShiftStage.SHIFT,ShiftLight.evaluate(settings,5950.0,1000,1100,ShiftStage.SHIFT))
        assertEquals(ShiftStage.PREPARE,ShiftLight.evaluate(settings,5800.0,1000,1100,ShiftStage.SHIFT))
        assertEquals(ShiftStage.NORMAL,ShiftLight.evaluate(settings,5300.0,1000,1100,ShiftStage.PREPARE))
    }
    @Test fun disabledAndZeroLead() {
        assertEquals(ShiftStage.DISABLED,ShiftLight.evaluate(settings.copy(enabled=false),9000.0,1000,1100))
        assertEquals(ShiftStage.NORMAL,ShiftLight.evaluate(settings.copy(lead=0),5900.0,1000,1100))
    }
}
