package br.com.frenchdiag.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.*
import android.view.View
import android.widget.RemoteViews
import br.com.frenchdiag.R
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.data.*
import org.json.*

/** Render persisted snapshots, never start a connection or issue OBD requests. */
open class FrenchDiagWidget:AppWidgetProvider(){
 override fun onUpdate(context:Context,manager:AppWidgetManager,ids:IntArray){ids.forEach{WidgetSnapshot319.render(context,manager,it)}}
 override fun onAppWidgetOptionsChanged(context:Context,manager:AppWidgetManager,id:Int,options:android.os.Bundle){WidgetSnapshot319.render(context,manager,id)}
 override fun onDeleted(context:Context,ids:IntArray){val prefs=context.getSharedPreferences("widgets319",0);ids.forEach{prefs.edit().remove("keys_$it").apply()}}
}
class CompactWidget:FrenchDiagWidget()
class MonitorWidget:FrenchDiagWidget()
class SummaryWidget:FrenchDiagWidget()
object WidgetSnapshot319 {
 private val providers=listOf(CompactWidget::class.java,MonitorWidget::class.java,SummaryWidget::class.java)
 fun configuredKeys(raw:String?,fallback:List<String>):List<String> = if(raw==null)fallback.distinct().take(3) else raw.split('|').filter{it.isNotBlank()}.distinct().take(3)
 fun publish(context:Context,state:DashboardState,force:Boolean=false){
  if(state.demo)return
  val manager=AppWidgetManager.getInstance(context)
  val ids=providers.flatMap{manager.getAppWidgetIds(ComponentName(context,it)).toList()}
  // No periodic disk writes or formatting if there is no widget on this launcher.
  if(ids.isEmpty() && !force)return
  val prefs=context.getSharedPreferences("widgets319",0);val before=runCatching{JSONObject(prefs.getString("snapshot","{}")!!)}.getOrDefault(JSONObject())
  val profile=state.activeProfile?.name ?: state.selectedProfile
  val sameProfile=before.optString("profile")==profile
  val params=panelParameters(state)
  val rows=JSONArray();val now=android.os.SystemClock.elapsedRealtime()
  params.forEach{p->
   val sample=state.readings[p.label]?.takeIf{state.connected && ReadingFreshness.fresh(p.label,it.time,now)}
   val retained=state.lastPanelValues[p.label].takeIf{state.lastPanelProfile==(state.activeProfile?.name ?: state.selectedProfile)}
   val oldRows=before.optJSONArray("rows") ?: JSONArray()
   val previous=if(sameProfile && !state.connected)(0 until oldRows.length()).map{oldRows.getJSONObject(it)}.firstOrNull{it.optString("key")==p.label}else null
   val value=if(sample!=null)br.com.frenchdiag.ui.displayReading(p,panelRelativePressure(p,sample,state,now),state)else if(!state.connected)retained ?: previous?.let{it.optString("value") to it.optString("unit")} else null
   rows.put(JSONObject().put("key",p.label).put("title",parameterTitle(p,state)).put("value",value?.first ?: "—").put("unit",value?.second ?: p.unit).put("at",sample?.acquiredAt ?: if(retained!=null)state.lastPanelAt else previous?.optLong("at") ?: 0))
  }
  val name=context.getSharedPreferences("workshop-draft",0).getString("vehicle","").orEmpty().ifBlank{state.activeProfile?.name ?: state.selectedProfile}
  val keys=(if(state.selectionSaved)state.pinned else params.map{it.label}).filter{key->params.any{it.label==key}}.take(3)
  val session=state.sessions.maxByOrNull{it.modified}
  val stamp=if(state.connected)state.readings.values.maxOfOrNull{it.acquiredAt} ?: 0 else state.lastPanelAt.takeIf{it>0} ?: if(sameProfile)before.optLong("at")else 0
  val j=JSONObject().put("profile",profile).put("vehicle",name).put("connected",state.connected).put("recording",state.recording && state.connected).put("at",stamp).put("rows",rows).put("keys",JSONArray(keys))
   .put("dtcs",if(state.dtcRead || state.modules.values.any{it.faults!=null})combinedDtcCodes(state).size else if(sameProfile)before.optInt("dtcs",-1)else -1)
   .put("dtcAt",state.dtcUpdatedAt.takeIf{it>0} ?: if(sameProfile)before.optLong("dtcAt",0)else 0).put("alarms",state.alarmEvents.count{!it.simulated && it.profile==(state.activeProfile?.name ?: state.selectedProfile)})
   .put("session",session?.title?.ifBlank{session.name} ?: "Nenhuma sessão salva")
  val seed=when(state.appearance.accent){"CUSTOM"->state.appearance.customHex;"PURPLE"->"#B9A2FF";"BLUE"->"#82B1FF";"PINK"->"#F4A1CE";"ORANGE"->"#FFB774";"GREEN"->"#A4D781";"GRAY"->"#BCCAD2";else->"#C0DC0B"}
  val accent=runCatching{android.graphics.Color.parseColor(seed)}.getOrDefault(0xFFC0DC0B.toInt())
  j.put("accent",if(androidx.core.graphics.ColorUtils.calculateLuminance(accent)<.2)androidx.core.graphics.ColorUtils.blendARGB(accent,android.graphics.Color.WHITE,.55f)else accent)
  prefs.edit().putString("snapshot",j.toString()).apply()
  ids.forEach{render(context,manager,it)}
 }
 fun render(context:Context,manager:AppWidgetManager,id:Int){
  val prefs=context.getSharedPreferences("widgets319",0)
  val j=runCatching{JSONObject(prefs.getString("snapshot","{}")!!)}.getOrDefault(JSONObject())
  val kind=manager.getAppWidgetInfo(id)?.provider?.className.orEmpty()
  val compact=kind.endsWith("CompactWidget");val summary=kind.endsWith("SummaryWidget")
  val views=RemoteViews(context.packageName,R.layout.frenchdiag_widget)
  fun text(view:Int,value:String){views.setTextViewText(view,value)}
  fun date(at:Long)=if(at>0)java.text.SimpleDateFormat("dd/MM HH:mm:ss",AppText.locale).format(java.util.Date(at))else "sem leitura"
  text(R.id.widget_vehicle,j.optString("vehicle","FrenchDiag"))
  views.setTextColor(R.id.widget_status,j.optInt("accent",0xFFC0DC0B.toInt()))
  text(R.id.widget_status,if(j.optBoolean("connected"))"Conectado na atualização"else"Desconectado")
  text(R.id.widget_updated,"Última leitura: "+date(j.optLong("at")))
  text(R.id.widget_record,if(j.optBoolean("recording"))"● CSV ativo na atualização"else"CSV pausado")
  views.setViewVisibility(R.id.widget_record,if(compact)View.GONE else View.VISIBLE)
  val rows=j.optJSONArray("rows") ?: JSONArray();val available=(0 until rows.length()).map{rows.getJSONObject(it)}
  val fallback=j.optJSONArray("keys")?.let{a->(0 until a.length()).map{a.getString(it)}}.orEmpty()
  val keys=configuredKeys(prefs.getString("keys_$id",null),fallback)
  val content=if(summary){"Última sessão: ${j.optString("session","Nenhuma sessão salva")}\n"+(if(j.optInt("dtcs",-1)<0)"DTCs: consulta ainda não realizada"else"${j.optInt("dtcs")} DTCs na consulta de ${date(j.optLong("dtcAt"))}")+"\n${j.optInt("alarms")} alertas no histórico deste perfil"}else keys.joinToString("\n"){key->available.firstOrNull{it.optString("key")==key}?.let{"${it.optString("title")}: ${it.optString("value")} ${it.optString("unit")}"} ?: "$key: indisponível"}.ifBlank{if(available.isEmpty())"Conecte o carro no app para escolher suas leituras."else"Nenhum parâmetro selecionado. Reconfigure o widget."}
  text(R.id.widget_values,content);views.setViewVisibility(R.id.widget_values,if(compact)View.GONE else View.VISIBLE)
  views.setViewVisibility(R.id.widget_shortcuts,if(summary)View.VISIBLE else View.GONE)
  fun open(page:Int):PendingIntent=PendingIntent.getActivity(context,id*10+page,Intent(context,MainActivity::class.java).setAction("br.com.frenchdiag.widget.$page").putExtra("widget_page319",page).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
  views.setOnClickPendingIntent(R.id.widget_open,open(0));views.setOnClickPendingIntent(R.id.widget_panel,open(0));views.setOnClickPendingIntent(R.id.widget_dtc,open(2));views.setOnClickPendingIntent(R.id.widget_records,open(3))
  manager.updateAppWidget(id,views)
 }
}
