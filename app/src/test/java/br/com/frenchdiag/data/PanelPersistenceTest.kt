package br.com.frenchdiag.data
import android.app.Application
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
class PanelPersistenceTest {
    @Test fun orderSizesAndAlarmsSurviveModelRecreationAndStayPerProfile() {
        val app=RuntimeEnvironment.getApplication()
        app.getSharedPreferences("settings",0).edit().clear().commit()
        val model=DashboardModel(app)
        val config=PanelConfig(columns=4,dense=true,sizes=mapOf("05" to 3),alarms=mapOf("05" to AlarmRule(true,100.0)),styles=mapOf("05" to "bar"),textSizes=mapOf("05" to 36),spans=mapOf("05" to 2),extremaVisible=mapOf("05" to false),ranges=mapOf("05" to PanelRange(0.0,120.0)))
        model.setPinned(listOf("05","0C"));model.setPanel(config)
        val restored=DashboardModel(app)
        assertEquals(listOf("05","0C"),restored.state.value.pinned)
        assertEquals(config,restored.state.value.panel)
        restored.configureProfile("MED17_4_2",0,"CAN")
        assertEquals(PanelConfig(),restored.state.value.panel)
        assertFalse(restored.state.value.selectionSaved)
        restored.configureProfile("OBD-II",0,"CAN")
        assertEquals(config,restored.state.value.panel)
        restored.setPinned(emptyList())
        assertTrue(DashboardModel(app).state.value.selectionSaved)
        assertTrue(DashboardModel(app).state.value.pinned.isEmpty())
    }
    @Test fun existingReadingSelectionsAndNewLayoutEditsRemainUntouched() {
        val app=RuntimeEnvironment.getApplication();val prefs=app.getSharedPreferences("settings",0)
        val old=PanelConfig(alarms=mapOf("Coolant" to AlarmRule(true,103.0)))
        prefs.edit().clear().putString("profile","MED17_4_2").putString("pinned_MED17_4_2","Revs|Coolant").putString("panel_MED17_4_2",PanelCodec.encode(old)).putString("pressureUnit","bar").commit()
        val model=DashboardModel(app)
        fun waitFor(condition:()->Boolean){val end=System.currentTimeMillis()+10000;while(System.currentTimeMillis()<end){org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();if(condition())return;Thread.sleep(10)};assertTrue(condition())}
        waitFor{model.state.value.profiles.isNotEmpty()}
        assertTrue(model.state.value.panel.dense);assertEquals(old.showExtrema,model.state.value.panel.showExtrema);assertEquals(listOf("Revs","Coolant"),model.state.value.pinned);assertEquals(old.alarms,model.state.value.panel.alarms);assertEquals("bar",model.state.value.pressureUnit)
        model.setPanel(model.state.value.panel.copy(dense=false));model.setPinned(listOf("Revs"))
        val restored=DashboardModel(app);waitFor{restored.state.value.profiles.isNotEmpty()}
        assertFalse(restored.state.value.panel.dense);assertEquals(listOf("Revs"),restored.state.value.pinned)
    }

}
