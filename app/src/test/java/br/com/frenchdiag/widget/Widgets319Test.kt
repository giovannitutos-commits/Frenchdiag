package br.com.frenchdiag.widget
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.test.core.app.ApplicationProvider
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import br.com.frenchdiag.R
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class Widgets319Test {
 @Test fun favoritesAreIndependentBoundedAndCanBeEmpty(){
  assertEquals(listOf("A","B","C"),WidgetSnapshot319.configuredKeys("A|A|B|C|D",listOf("X")))
  assertEquals(emptyList<String>(),WidgetSnapshot319.configuredKeys("",listOf("X")))
  assertEquals(listOf("X"),WidgetSnapshot319.configuredKeys(null,listOf("X")))
 }
 @Test fun monitorRendersRetainedValuesAndOpensPanelWithoutConnecting(){
  val context=ApplicationProvider.getApplicationContext<android.app.Application>()
  val manager=AppWidgetManager.getInstance(context);val shadow=org.robolectric.Shadows.shadowOf(manager)
  val id=shadow.createWidget(MonitorWidget::class.java,R.layout.frenchdiag_widget)
  shadow.putWidgetInfo(id,android.appwidget.AppWidgetProviderInfo().apply{provider=ComponentName(context,MonitorWidget::class.java)})
  val state=br.com.frenchdiag.data.DashboardState(selectedProfile="OBD-II",selectionSaved=true,pinned=listOf("0C"),lastPanelProfile="OBD-II",lastPanelAt=1700000000000,lastPanelValues=mapOf("0C" to ("2500" to "rpm")))
  WidgetSnapshot319.publish(context,state)
  val view=shadow.getViewFor(id)
  assertTrue(view.findViewById<android.widget.TextView>(R.id.widget_values).text.contains("2500"))
  assertEquals("Desconectado",view.findViewById<android.widget.TextView>(R.id.widget_status).text.toString())
  view.findViewById<android.view.View>(R.id.widget_open).performClick()
  assertEquals(0,org.robolectric.Shadows.shadowOf(context).nextStartedActivity.getIntExtra("widget_page319",-1))
  assertFalse(state.connected)
 }
 @Test fun allWidgetReceiversAndConfigurationAreDeclared(){
  val c=ApplicationProvider.getApplicationContext<android.content.Context>()
  listOf(CompactWidget::class.java,MonitorWidget::class.java,SummaryWidget::class.java).forEach{klass->assertTrue(c.packageManager.getReceiverInfo(ComponentName(c,klass),android.content.pm.PackageManager.GET_META_DATA).metaData.getInt("android.appwidget.provider")!=0)}
  assertNotNull(c.packageManager.getActivityInfo(ComponentName(c,WidgetConfigurationActivity::class.java),0))
  val v=android.widget.RemoteViews(c.packageName,R.layout.frenchdiag_widget).apply(c,null)
  assertNotNull(v.findViewById<android.view.View>(R.id.widget_open))
 }
}
