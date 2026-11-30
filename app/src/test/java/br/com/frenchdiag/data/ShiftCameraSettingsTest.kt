package br.com.frenchdiag.data
import br.com.frenchdiag.car.CarRuntime
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class ShiftCameraSettingsTest {
    @Test fun oldLayoutsDefaultOffAndNewLayoutsKeepTheChoiceAndBothRpmPlacements() {
        val original=ShiftSettings(enabled=true,cameraContour=true,portraitRpm=RpmPlacement("left",true),landscapeRpm=RpmPlacement("right",false))
        val encoded=LayoutFileCodec.encode(LayoutFileCodec.snapshot(DashboardState(shift=original)))
        assertEquals(original,LayoutFileCodec.decode(encoded).shift)
        val legacy=org.json.JSONObject(encoded);legacy.getJSONObject("shift").remove("cameraContour")
        assertFalse(LayoutFileCodec.decode(legacy.toString()).shift.cameraContour)
    }
    @Test fun preferenceSurvivesRestartAndLayoutImportAndCanBeDisabledAgain() {
        val app=RuntimeEnvironment.getApplication()
        app.getSharedPreferences("settings",0).edit().clear().commit()
        val first=CarRuntime(app)
        first.model.configureShift(ShiftSettings(enabled=true,cameraContour=true))
        val layout=first.model.savedLayout();first.close()
        val second=CarRuntime(app)
        try {
            assertTrue(second.model.state.value.shift.cameraContour)
            second.model.configureShift(second.model.state.value.shift.copy(cameraContour=false))
            assertFalse(second.model.state.value.shift.cameraContour)
            second.model.applySavedLayout(layout)
            assertTrue(second.model.state.value.shift.cameraContour)
        }finally{second.close()}
        val third=CarRuntime(app)
        try{assertTrue(third.model.state.value.shift.cameraContour)}finally{third.close()}
    }
}
