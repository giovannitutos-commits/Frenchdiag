package br.com.frenchdiag.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.frenchdiag.FrenchDiagApplication
import br.com.frenchdiag.data.*
import br.com.frenchdiag.ui.AppMaterialIcons
import br.com.frenchdiag.ui.FrenchDiagTheme
import br.com.frenchdiag.ui.SettingsBackHeader
import kotlinx.coroutines.*
import org.json.*

data class WidgetOption320(val key:String,val title:String)
/** The first widget must not depend on an already installed widget or on polling its sensors. */
fun widgetOptions320(state:DashboardState,profiles:List<PsaProfile>,cached:String?):List<WidgetOption320>{
 val params=panelParameters(state).ifEmpty{profiles.firstOrNull{it.name==state.selectedProfile}?.usable.orEmpty()}
 if(params.isNotEmpty())return params.map{WidgetOption320(it.label,parameterTitle(it,state))}.distinctBy{it.key}
 val json=runCatching{JSONObject(cached ?: "{}")} .getOrDefault(JSONObject())
 if(json.optString("profile")!=(state.activeProfile?.name ?: state.selectedProfile))return emptyList()
 val rows=json.optJSONArray("rows") ?: JSONArray()
 return (0 until rows.length()).mapNotNull{i->rows.optJSONObject(i)?.let{row->row.optString("key").takeIf{it.isNotBlank()}?.let{WidgetOption320(it,row.optString("title",it))}}}.distinctBy{it.key}
}
class WidgetConfigurationActivity:ComponentActivity(){
 override fun attachBaseContext(base:android.content.Context){super.attachBaseContext(AppText.context(base))}
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState);setResult(RESULT_CANCELED)
  val id=intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID)
  if(id==AppWidgetManager.INVALID_APPWIDGET_ID){finish();return}
  enableEdgeToEdge()
  val model=(application as FrenchDiagApplication).carRuntime.model
  val prefs=getSharedPreferences("widgets319",0)
  setContent {
   val state by model.state.collectAsStateWithLifecycle()
   var profiles by remember{mutableStateOf<List<PsaProfile>>(emptyList())}
   var loading by remember{mutableStateOf(true)}
   var loadError by remember{mutableStateOf<String?>(null)}
   LaunchedEffect(Unit){try{profiles=withContext(Dispatchers.IO){PsaCatalog(applicationContext).profiles}}catch(e:CancellationException){throw e}catch(e:Exception){loadError="Não foi possível carregar o catálogo: ${e.message}"}finally{loading=false}}
   val options=remember(state.activeProfile,state.selectedProfile,profiles){widgetOptions320(state,profiles,prefs.getString("snapshot",null))}
   val saved=remember{id.let{prefs.getString("keys_$it",null)}}
   var selected by rememberSaveable{mutableStateOf<List<String>?>(saved?.split('|')?.filter{it.isNotBlank()})}
   val currentSelection=selected ?: (if(state.selectionSaved)state.pinned.filter{k->options.any{it.key==k}}else options.map{it.key}).take(3)
   val scope=rememberCoroutineScope();var saving by remember{mutableStateOf(false)};var saveError by remember{mutableStateOf<String?>(null)}
   FrenchDiagTheme(state.theme,state.dynamic,state.appearance){
    WidgetConfigurationScreen320(options,currentSelection,loading,saving,saveError ?: loadError,state.connected,state.activeProfile?.name ?: state.selectedProfile,{finish()},{slot,key->selected=(0..2).map{i->if(i==slot)key else currentSelection.getOrNull(i).orEmpty()}},{
     scope.launch{saving=true;saveError=null;try{
      val snapshot=model.state.value
      val keys=currentSelection.filter{k->options.any{it.key==k}}.distinct().take(3)
      withContext(Dispatchers.IO){prefs.edit().putString("keys_$id",keys.joinToString("|")).commit();WidgetSnapshot319.publish(applicationContext,snapshot,force=true);WidgetSnapshot319.render(applicationContext,AppWidgetManager.getInstance(applicationContext),id)}
      setResult(RESULT_OK,Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id));finish()
     }catch(e:CancellationException){throw e}catch(e:Exception){saveError="Não foi possível salvar: ${e.message}"}finally{saving=false}}
    })
   }
  }
 }
}

@Composable internal fun WidgetConfigurationScreen320(options:List<WidgetOption320>,selected:List<String>,loading:Boolean,saving:Boolean,error:String?,connected:Boolean,profile:String,onBack:()->Unit,onChoose:(Int,String)->Unit,onSave:()->Unit){
 Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background,contentColor=MaterialTheme.colorScheme.onSurface){
  Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   SettingsBackHeader("Widget FrenchDiag",onBack)
   Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(16.dp)){
    Text(if(connected)"Conectado · $profile"else"Perfil · $profile",style=MaterialTheme.typography.titleMedium)
    Text("Escolha até três parâmetros. O widget usa as leituras que o app já consulta e mostra o horário da atualização. Um parâmetro sem leitura disponível aparece com um traço.")
    if(loading && options.isEmpty())LinearProgressIndicator(Modifier.fillMaxWidth())
    repeat(3){slot->
     var menu by remember{mutableStateOf(false)}
     Surface(shape=MaterialTheme.shapes.large,color=MaterialTheme.colorScheme.surfaceContainerHigh){Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
      Text("Parâmetro ${slot+1}",style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
      Box{OutlinedButton({menu=true},enabled=!saving && options.isNotEmpty(),modifier=Modifier.fillMaxWidth().heightIn(min=52.dp).testTag("widget_parameter_$slot")){
       Text(options.firstOrNull{it.key==selected.getOrNull(slot)}?.title ?: "Não exibir",Modifier.weight(1f));Icon(AppMaterialIcons.ExpandMore,null)
      }
      DropdownMenu(menu,{menu=false},modifier=Modifier.heightIn(max=360.dp)){
       DropdownMenuItem(text={Text("Não exibir")},onClick={onChoose(slot,"");menu=false})
       options.forEach{option->DropdownMenuItem(text={Text(option.title)},onClick={onChoose(slot,option.key);menu=false},modifier=Modifier.testTag("widget_choice_${slot}_${option.key}"))}
      }}
     }}
    }
    if(!loading && options.isEmpty())Text("Nenhum parâmetro encontrado neste perfil. Escolha a central no app e abra novamente a configuração do widget.",style=MaterialTheme.typography.bodyMedium)
    error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
   }
   Button(onSave,enabled=!saving && (!loading || options.isNotEmpty()),modifier=Modifier.fillMaxWidth().heightIn(min=56.dp).padding(bottom=8.dp).testTag("save_widget_configuration")){Text(if(saving)"Salvando…"else"Salvar widget")}
  }
 }
}
