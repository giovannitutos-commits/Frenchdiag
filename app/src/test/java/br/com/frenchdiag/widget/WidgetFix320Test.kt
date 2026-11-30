package br.com.frenchdiag.widget
import android.appwidget.AppWidgetManager
import androidx.test.core.app.ApplicationProvider
import br.com.frenchdiag.data.*
import org.json.JSONObject
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class WidgetFix320Test {
 private fun profile()=PsaProfile("MED17_4_2",0,listOf(PsaParam("FuelPress","Pressão combustível","22F001","bar",0,0,"double","text",1.0,100,0,0,emptyMap(),0,0,1)))
 @Test fun connectedFirstWidgetCanListParametersWithoutAnyCachedSnapshot(){
  val s=DashboardState(connected=true,activeProfile=profile(),selectedProfile="MED17_4_2")
  assertEquals(listOf("FuelPress"),widgetOptions320(s,emptyList(),null).map{it.key})
 }
 @Test fun offlineProfileCanUseTheCatalogAndNeverUsesAnotherProfilesCache(){
  val s=DashboardState(selectedProfile="MED17_4_2")
  assertEquals("FuelPress",widgetOptions320(s,listOf(profile()),null).single().key)
  assertTrue(widgetOptions320(s,emptyList(),"""{"profile":"AL4","rows":[{"key":"GearOil","title":"Óleo"}]}""").isEmpty())
 }
 @Test fun configurationCanPublishBeforeThereIsAnyInstalledWidget(){
  val c=ApplicationProvider.getApplicationContext<android.content.Context>()
  assertTrue(AppWidgetManager.getInstance(c).getAppWidgetIds(android.content.ComponentName(c,MonitorWidget::class.java)).isEmpty())
  val prefs=c.getSharedPreferences("widgets319",0);prefs.edit().clear().commit()
  val s=DashboardState(activeProfile=profile(),selectedProfile="MED17_4_2")
  WidgetSnapshot319.publish(c,s);assertNull(prefs.getString("snapshot",null))
  WidgetSnapshot319.publish(c,s,force=true)
  val snapshot=JSONObject(prefs.getString("snapshot",null)!!)
  assertEquals("FuelPress",snapshot.getJSONArray("rows").getJSONObject(0).getString("key"))
 }
}
