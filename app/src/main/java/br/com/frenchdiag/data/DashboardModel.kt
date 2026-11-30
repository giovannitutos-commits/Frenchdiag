package br.com.frenchdiag.data

import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.BluetoothManager
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DashboardState(
    val trips:List<Trip> = emptyList(),val currentTrip:Trip?=null,val fuelFactor:Double=1.0,val workshop:List<WorkshopCapture> = emptyList(),val autoConnect:Boolean=true,val autoTarget:AutoTarget?=null,val autoNotice:String?=null,
    val transmissionAutomatic:Boolean=false, val pressureUnit:String="ECU",val health:ConnectionHealth=ConnectionHealth(),val series:Map<String,List<TracePoint>> = emptyMap(),val graphKeys:List<String> = emptyList(),val alarmEvents:List<AlarmEvent> = emptyList(),val historyError:String?=null,val fullShiftVisible:Boolean=false,val phonePollingManaged:Boolean=false,val motorScreenVisible:Boolean=false,val motorGraphsVisible:Boolean=false,
    val status:String="Pronto para conectar",val connected:Boolean=false,val connecting:Boolean=false,val demo:Boolean=false,
    val adapter:String="Nenhum adaptador",val values:Map<String,Double?> = emptyMap(),val rpmAt:Long=0,
    val rpmHistory:List<Float> = emptyList(),val codes:List<String> = emptyList(),val faults:List<PsaFault> = emptyList(),
    val dtcRead:Boolean=false,val dtcLoading:Boolean=false,val dtcSettings:DtcAlertSettings=DtcAlertSettings(),val dtcUpdatedAt:Long=0,val dtcPollError:String?=null,val pendingDtcAlert:DtcEvent?=null,val dtcNotice:DtcEvent?=null,val trace:List<String> = emptyList(),val samples:Int=0,
    val error:String?=null,val message:String?=null,val theme:String="Escuro",val dynamic:Boolean=false,val appearance:AppAppearance=AppAppearance(),
    val wifiHost:String="192.168.0.10",val wifiPort:String="35000",val lastUpdate:String="—",val interval:Long=1000,val recording:Boolean=false,val recordAllParameters:Boolean=false,val traceEnabled:Boolean=false,
    val selectedProfile:String="OBD-II",val category:Int=0,val protocol:String="CAN",val profiles:List<PsaProfile> = emptyList(),
    val activeProfile:PsaProfile?=null,val readings:Map<String,Reading> = emptyMap(),val extrema:Map<String,Pair<Double,Double>> = emptyMap(),
    val meters:MeterSettings=MeterSettings(),val fullShift:FullShiftSettings=FullShiftSettings(),val panel:PanelConfig=PanelConfig(),val selectionSaved:Boolean=false,
    val shift:ShiftSettings=ShiftSettings(),val pinned:List<String> = emptyList(),val formats:Map<String,String> = emptyMap(),val celsius:Boolean=true,val km:Boolean=true,
    val sessions:List<SessionInfo> = emptyList(),val stats:List<Stat> = emptyList(),val statsName:String="",val historyRows:List<List<String>> = emptyList(),val historyOffset:Long=0,val historyNextOffset:Long=0,val historyHasMore:Boolean=false,val comparison:List<Stat> = emptyList(),val historyBusy:Boolean=false,
    val learning:LearningWorkflow?=null,
    val reconnecting:Boolean=false,val reconnectAttempt:Int=0,val reconnectOnLoss:Boolean=true,val lossBeep:Boolean=true,val economy:Boolean=false,val fastCommunication:Boolean=true,val fastStatus:String="Modo normal",val lastTelemetryAt:Long=0,val ecuLastValidAt:Long=0,
    val tpmsEnabled:Boolean=false,val tpmsScreenVisible:Boolean=false,val recordOtherModules:Boolean=false,val tpmsRevision:Int=0,val tpmsTrace:List<String> = emptyList(),val tpmsNotice:String?=null,val modules:Map<Int,ModuleReadings> = emptyMap(),
    val panelOrientationApplied:Boolean=false,val actions:List<PsaAction> = emptyList(),val operationBusy:Boolean=false,val operationStatus:String="",val actionRunning:Boolean=false,val experience:ExperienceConfig=ExperienceConfig(),val terminalLines:List<String> = emptyList(),val autoRecording:Boolean=false,val pipParameters:Set<String> = emptySet(),val focusedGraph:Set<String> = emptySet(),val meterLandscape:Boolean=false,val actionProgress:Float?=null,val actionCompleted:Boolean=false,val telemetryCount:Long=0,val recordingStartedAt:Long=0,val adapterReady:Boolean=false,val recordingLastSampleAt:Long=0,val lastPanelValues:Map<String,Pair<String,String>> = emptyMap(),val lastPanelAt:Long=0,val lastPanelProfile:String=""
)
data class PairedDevice(val name:String,val address:String)
private sealed interface Operation {
    data class Terminal(val command:String,val monitor:Boolean,val confirmed:Boolean,val connection:ElmClient):Operation
    data object ReadFaults:Operation
    data object ReadLearning:Operation
    data class Capture(val vehicle:String,val stage:String,val freeze:Boolean):Operation
    data class ReadModuleFaults(val category:Int,val connection:ElmClient):Operation
    data class ClearModuleFaults(val category:Int,val connection:ElmClient):Operation
    data object ClearFaults:Operation
    data class Run(val action:PsaAction,val oilValue:Int?):Operation
}
class DashboardModel(app:Application):AndroidViewModel(app) {
    private val prefs=app.getSharedPreferences("settings",0).also(::applyPhotosDock322)
    // Capture the install state before migrations and catalog defaults write preferences.
    private val initialSetupNeeded=prefs.all.isEmpty()
    init {migrateCompactPanelLayout(prefs)}
    init {viewModelScope.launch{while(kotlinx.coroutines.currentCoroutineContext().isActive){kotlinx.coroutines.delay(3000);val snapshot=state.value;kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){runCatching{br.com.frenchdiag.widget.WidgetSnapshot319.publish(getApplication(),snapshot)}}}}}
    private val learningStore=LearningWorkflowStore(app.getSharedPreferences("learning-workflow",0))
    private fun storedFormats(profile:String):Map<String,String>{val prefix="format_$profile:";return prefs.all.entries.filter{it.key.startsWith(prefix) && it.value is String}.associate{it.key.removePrefix(prefix) to (it.value as String)}}
    private val mutable=MutableStateFlow(DashboardState(experience=ExperienceCodec.decode(prefs.getString("experience320",null)),formats=storedFormats(prefs.getString("profile","OBD-II") ?: "OBD-II"),reconnectOnLoss=prefs.getBoolean("reconnectOnLoss",true),lossBeep=prefs.getBoolean("lossBeep",true),economy=prefs.getBoolean("economy",false),fastCommunication=prefs.getBoolean("fastCommunication",true),tpmsEnabled=false,recordOtherModules=prefs.getBoolean("recordOtherModules",false),learning=learningStore.load(),dtcSettings=DtcSettingsCodec.decode(prefs.getString("dtcSettings",null)),
        fuelFactor=prefs.getFloat("fuelFactor",1f).toDouble(),autoConnect=prefs.getBoolean("autoConnect",true),autoTarget=AutoTargetCodec.decode(prefs.getString("autoTarget",null)),
        graphKeys=prefs.getString("graphs_"+prefs.getString("profile","OBD-II"),"")!!.split('|').filter{it.isNotBlank()},pressureUnit=prefs.getString("pressureUnit","ECU") ?: "ECU",theme=prefs.getString("theme","Escuro")!!,dynamic=prefs.getBoolean("dynamic",false),appearance=AppearanceCodec.decode(prefs.getString("appAppearance",null)),wifiHost=prefs.getString("host","192.168.0.10")!!,
        wifiPort=prefs.getString("port","35000")!!,interval=prefs.getLong("interval",1000),recording=prefs.getBoolean("recording",false),recordAllParameters=prefs.getBoolean("recordAllParameters",false),traceEnabled=prefs.getBoolean("traceEnabled",false),
        selectedProfile=prefs.getString("profile","OBD-II")!!,category=prefs.getInt("category",0),protocol=prefs.getString("protocol","CAN")!!,
        meters=MeterCodec.decode(prefs.getString("meters_"+prefs.getString("profile","OBD-II"),null)),
        fullShift=FullShift.decode(prefs.getString("fullShift",null),prefs.getInt("shiftTarget",6000)),
        panel=PanelCodec.decode(prefs.getString("panel_"+prefs.getString("profile","OBD-II"),null)),
        selectionSaved=prefs.contains("pinned_"+prefs.getString("profile","OBD-II")),
        shift=ShiftSettings(cameraContour=prefs.getBoolean("shiftCameraContour",false),enabled=prefs.getBoolean("shiftEnabled",false),target=prefs.getInt("shiftTarget",6000),lead=prefs.getInt("shiftLead",500),scale=prefs.getFloat("shiftScale",1f).takeIf{it.isFinite()}?.coerceIn(.6f,1.6f) ?: 1f,widthPercent=prefs.getInt("shiftWidth",100).coerceIn(25,100),compact=prefs.getBoolean("shiftCompact",false),portraitRpm=RpmPlacementCodec.decode(prefs.getString("shiftPortraitRpm",null)),landscapeRpm=RpmPlacementCodec.decode(prefs.getString("shiftLandscapeRpm",null))),
        pinned=prefs.getString("pinned_"+prefs.getString("profile","OBD-II"),"")!!.split('|').filter{it.isNotBlank()},celsius=prefs.getBoolean("celsius",true),km=prefs.getBoolean("km",true)))
    val state=mutable.asStateFlow()
    private val feedbackEvents=MutableSharedFlow<UiFeedbackEvent>(extraBufferCapacity=4)
    val contextualFeedback=feedbackEvents.asSharedFlow()
    private val catalog=PsaCatalog(app)
    private val catalogReady=CompletableDeferred<Unit>()
    @Volatile private var manuallyStopped=false
    private val lossWatch=CommunicationLossWatch()
    private var lossSoundJob:Job?=null
    private fun playLossBeep(){if(mutable.value.lossBeep && lossSoundJob?.isActive!=true)lossSoundJob=viewModelScope.launch{br.com.frenchdiag.ui.AlarmFeedback.play(getApplication(),true,false,"builtin:double",.7f,queued=true)}}
    fun setReconnectOnLoss(enabled:Boolean){prefs.edit().putBoolean("reconnectOnLoss",enabled).apply();mutable.update{it.copy(reconnectOnLoss=enabled)};if(!enabled && mutable.value.reconnecting)stop()}
    fun setLossBeep(enabled:Boolean){prefs.edit().putBoolean("lossBeep",enabled).apply();lossWatch.reset();if(!enabled)lossSoundJob?.cancel();mutable.update{it.copy(lossBeep=enabled)}}
    fun setEconomy(enabled:Boolean){prefs.edit().putBoolean("economy",enabled).apply();mutable.update{it.copy(economy=enabled)}}
    fun setFastCommunication(enabled:Boolean){prefs.edit().putBoolean("fastCommunication",enabled).apply();mutable.update{it.copy(fastCommunication=enabled)}}
    private val autoGate=AutoOpenGate()
    private var autoJob:Job?=null
    private var voiceJob:Job?=null
    private val voiceAt=mutableMapOf<String,Long>()
    private val historyStore=AlarmHistoryStore(File(app.filesDir,"alarm-history.json"))
    private var alarmRecorder=AlarmRecorder()
    private val historyWrites=Channel<List<AlarmEvent>>(Channel.CONFLATED)
    init {
        viewModelScope.launch(Dispatchers.IO){for(events in historyWrites)try{historyStore.save(events);mutable.update{it.copy(historyError=null)}}catch(e:Exception){mutable.update{it.copy(historyError="Não foi possível salvar os alarmes: ${e.message}")}}}
        viewModelScope.launch {
            try{alarmRecorder=AlarmRecorder(withContext(Dispatchers.IO){historyStore.load()});mutable.update{it.copy(alarmEvents=alarmRecorder.events)}}catch(e:Exception){mutable.update{it.copy(historyError="Histórico indisponível: ${e.message}")}}
            var lastWrite=0L;var fingerprint=""
            while(isActive) {
                val s=mutable.value;val now=SystemClock.elapsedRealtime()
                if(lossWatch.poll(s.connected && !s.operationBusy && !s.actionRunning,s.lastTelemetryAt,now))playLossBeep()
                val rules=s.panel.alarms.toMutableMap();val readings=s.readings.toMutableMap();val units=panelParameters(s).associate{it.label to it.unit}.toMutableMap()
                val shift=s.shift.enabled || s.fullShiftVisible
                if(shift){rules["__shift__"]=AlarmRule(enabled=true,limit=s.fullShift.target.toDouble(),hysteresis=100.0);readings["__shift__"]=Reading(s.values["0C"],"",s.rpmAt);units["__shift__"]="rpm"}
                alarmRecorder.update(s.activeProfile?.name ?: s.selectedProfile,s.demo,rules,readings,units,s.connected,now,System.currentTimeMillis(),shift)
                val events=alarmRecorder.events
                val voiceEvents=events.filter{it.ended==null && it.parameter!="__shift__" && rules[it.parameter]?.enabled==true && readings[it.parameter]?.let{r->ReadingFreshness.fresh(it.parameter,r.time,now)}==true}
                voiceAt.keys.retainAll(voiceEvents.map{it.parameter}.toSet())
                if(!s.experience.voice || !s.connected || s.demo || voiceEvents.isEmpty())voiceJob?.cancel()
                else if(voiceJob?.isActive!=true){voiceEvents.firstOrNull{e->now-(voiceAt[e.parameter] ?: -100000L)>=maxOf(10000L,(rules[e.parameter]?.repeatSeconds ?: 10)*1000L)}?.let{event->
                    voiceAt[event.parameter]=now
                    val p=panelParameters(s).firstOrNull{it.label==event.parameter};val value=p?.let{panelRelativePressure(it,readings[event.parameter],s,now)?.value} ?: readings[event.parameter]?.value
                    val unit=when(p?.unit){"°C","℃"->"graus";"rpm"->"rotações por minuto";else->p?.unit.orEmpty()}
                    val shown=value?.let{String.format(java.util.Locale("pt","BR"),if(p?.unit in listOf("°C","℃","rpm"))"%.0f"else"%.1f",it)} ?: "sem leitura"
                    voiceJob=viewModelScope.launch{try{br.com.frenchdiag.ui.VoiceAlerts320.speak(getApplication(),"Atenção: ${p?.let{parameterTitle(it,s)} ?: event.parameter} em $shown $unit",s.experience.duck)}catch(e:CancellationException){throw e}catch(e:Exception){trace("Alerta de voz indisponível: ${e.message}")}}
                }}
                if(events!=s.alarmEvents)mutable.update{it.copy(alarmEvents=events)}
                val next=events.joinToString{it.id+":"+it.ended}
                if(next!=fingerprint || events.any{it.ended==null} && now-lastWrite>=5000){historyWrites.trySend(events);lastWrite=now;fingerprint=next}
                delay(500)
            }
        }
    }
    private val visibleConsumers=TelemetryConsumers()
    private val motorConsumers=TelemetryConsumers()
    private val visibleParameters get()=phonePollingConsumers(mutable.value,visibleConsumers.snapshot(),motorConsumers.snapshot())
    fun setMotorParameterVisible(label:String,visible:Boolean){motorConsumers.report(label,visible)}
    fun setMotorScreenVisible(visible:Boolean){mutable.update{it.copy(phonePollingManaged=true,motorScreenVisible=visible)}}
    fun setMotorGraphsVisible(visible:Boolean){mutable.update{it.copy(motorGraphsVisible=visible)}}
    private val carVisibleParameters=java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<String,Boolean>())
    fun setCarParametersVisible(labels:Set<String>){carVisibleParameters.clear();carVisibleParameters.addAll(labels)}
    fun setParameterVisible(label:String,visible:Boolean){visibleConsumers.report(label,visible)}
    fun needsInitialConnection():Boolean = initialSetupNeeded && !prefs.getBoolean("connectionIntroShown",false) && !prefs.contains("profile") && !prefs.contains("autoTarget") && !prefs.contains("host")
    fun markInitialConnectionShown(){prefs.edit().putBoolean("connectionIntroShown",true).apply()}
    fun setMeterLandscape(value:Boolean){mutable.update{it.copy(meterLandscape=value)}}
    fun configureMeters(settings:MeterSettings) {
        if(!MeterCodec.valid(settings))return
        val profile=mutable.value.activeProfile?.name ?: mutable.value.selectedProfile
        prefs.edit().putString("meters_$profile",MeterCodec.encode(settings)).apply()
        mutable.update{it.copy(meters=settings)}
    }
    fun setFullShiftVisible(visible:Boolean){mutable.update{it.copy(fullShiftVisible=visible)}}
    fun setGraphKeys(keys:List<String>) {
        val profile=mutable.value.activeProfile?.name ?: mutable.value.selectedProfile
        val valid=keys.distinct().take(4)
        prefs.edit().putString("graphs_$profile",valid.joinToString("|")).apply();mutable.update{it.copy(graphKeys=valid)}
    }
    private fun exchange(result:ExchangeResult) {mutable.update{it.copy(health=it.health.copy(exchanges=(it.health.exchanges+result).takeLast(300),attempts=it.health.attempts+1,failures=it.health.failures+if(result.usable)0 else 1,timeouts=it.health.timeouts+if(result.timeout)1 else 0))}}
    private fun invalidGroup(){mutable.update{it.copy(health=it.health.copy(invalidGroups=it.health.invalidGroups+1))}}
    suspend fun exportAlarms():File=withContext(Dispatchers.IO) {
        val file=File(getApplication<Application>().cacheDir,"exports/alarmes.csv");file.parentFile?.mkdirs()
        file.writeText("id,profile,simulated,parameter,unit,limit,direction,started,ended,duration_ms,initial,extreme,last,reason,context,context_units\n"+mutable.value.alarmEvents.joinToString(""){e->listOf(e.id,e.profile,e.simulated,e.parameter,e.unit,e.limit,if(e.below)"below"else"above",e.started,e.ended ?: "",e.durationMs,e.initial,e.extreme,e.last,e.reason,org.json.JSONObject(e.context).toString(),org.json.JSONObject(e.contextUnits).toString()).joinToString(","){v->"\""+v.toString().replace("\"","\"\"")+"\""}+"\n"})
        file
    }
    private val tripStore=TripStore(File(app.filesDir,"trips.json"))
    private var tripAccumulator:TripAccumulator?=null
    private var tripJob:Job?=null
    private var locationListener:android.location.LocationListener?=null
    fun setFuelFactor(value:Double){if(value.isFinite() && value in .5..2.0){prefs.edit().putFloat("fuelFactor",value.toFloat()).apply();mutable.update{it.copy(fuelFactor=value)}}}
    @SuppressLint("MissingPermission") fun startTrip(gps:Boolean) {
        if(tripAccumulator!=null)return
        if(!mutable.value.connected){error("Conecte ao carro nas configurações antes de iniciar a viagem.");return}
        val s=mutable.value;tripAccumulator=TripAccumulator(Trip(profile=s.activeProfile?.name ?: s.selectedProfile,factor=s.fuelFactor))
        mutable.update{it.copy(currentTrip=tripAccumulator!!.trip)}
        if(gps)try {
            val locations=getApplication<Application>().getSystemService(android.location.LocationManager::class.java)
            val listener=object:android.location.LocationListener {
                override fun onLocationChanged(location:android.location.Location){tripAccumulator?.let{a->val t=a.location(location.latitude,location.longitude,location.accuracy,System.currentTimeMillis());mutable.update{it.copy(currentTrip=t)}}}
                override fun onProviderEnabled(provider:String){}
                override fun onProviderDisabled(provider:String){}
                @Deprecated("Legacy callback") override fun onStatusChanged(provider:String?,status:Int,extras:android.os.Bundle?){}
            }
            locationListener=listener
            locations?.requestLocationUpdates(android.location.LocationManager.GPS_PROVIDER,5000L,5f,listener,android.os.Looper.getMainLooper())
            try{br.com.frenchdiag.ObdConnectionService.start(getApplication())}catch(_:Exception){}
        }catch(e:Exception){mutable.update{it.copy(message="Viagem iniciada sem mapa: ${e.message}")}}
        tripJob=viewModelScope.launch {
            var lastSave=0L
            while(isActive){
                val snapshot=mutable.value;val now=SystemClock.elapsedRealtime()
                fun fresh(key:String)=snapshot.readings[key]?.takeIf{now-it.time in 0..5000}?.value
                val speed=if(snapshot.activeProfile==null)fresh("0D")else fresh("Speed") ?: fresh("AvgFrontWheels")
                val fuel=if(snapshot.activeProfile==null)fresh("5E")else panelParameters(snapshot).firstOrNull{it.unit.lowercase() in listOf("l/h","l/hr") && it.label.contains("fuel",true)}?.let{fresh(it.label)}
                val trip=tripAccumulator?.sample(now,speed,fuel) ?: break
                mutable.update{it.copy(currentTrip=trip)}
                if(now-lastSave>15000){lastSave=now;try{withContext(Dispatchers.IO){tripStore.save(listOf(trip)+mutable.value.trips)}}catch(e:Exception){error("Não foi possível salvar a viagem.",e)}}
                delay(1000)
            }
        }
    }
    fun finishTrip(reason:String="Encerrada pelo usuário") {
        val trip=tripAccumulator?.finish(System.currentTimeMillis(),reason) ?: return
        tripAccumulator=null;tripJob?.cancel();tripJob=null
        locationListener?.let{getApplication<Application>().getSystemService(android.location.LocationManager::class.java)?.removeUpdates(it)};locationListener=null
        val trips=(listOf(trip)+mutable.value.trips).take(100);mutable.update{it.copy(currentTrip=null,trips=trips)}
        viewModelScope.launch{try{withContext(Dispatchers.IO){tripStore.save(trips)}}catch(e:Exception){error("Não foi possível salvar a viagem.",e)}}
    }
    suspend fun exportTrip(t:Trip):File=withContext(Dispatchers.IO){
        File(getApplication<Application>().cacheDir,"exports/viagem-${t.id}.gpx").apply{parentFile?.mkdirs();writeText("<?xml version=\"1.0\" encoding=\"UTF-8\"?><gpx version=\"1.1\" creator=\"FrenchDiag\" xmlns=\"http://www.topografix.com/GPX/1/1\"><trk><name>FrenchDiag</name><trkseg>"+t.route.joinToString(""){p->"<trkpt lat=\"${p.lat}\" lon=\"${p.lon}\"><time>${java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'",Locale.US).apply{timeZone=java.util.TimeZone.getTimeZone("UTC")}.format(Date(p.at))}</time></trkpt>"}+"</trkseg></trk></gpx>")}
    }
    private val workshopStore=WorkshopStore(File(app.filesDir,"workshop.json"))
    private val sessions=SessionStore(File(app.filesDir,"sessions"))
    private var job:Job?=null
    private var client:ElmClient?=null
    private val operations=Channel<Operation>(Channel.UNLIMITED)
    private var stopRequested=false
    private var disconnectAfterAction=false
    private var dtcMonitor:DtcMonitor?=null
    private var dtcEventId=0L
    private val dtcDefinitions=mutableMapOf<String,Map<Int,Pair<String,String>>>()
    @Volatile private var epoch=0L
    private var sampleCount=0
    private var mode="real"
    private var lastSaved=0L
    private val clock=SimpleDateFormat("HH:mm:ss",Locale.US)
    private val genericParams=metrics.map {PsaParam(it.title,it.hint,"01${it.id}",it.unit,0,0,"double","progress",1.0,it.max.toInt(),0,0,emptyMap(),0,0,1)}
    init {viewModelScope.launch {
        try {
            val profiles=withContext(Dispatchers.IO){catalog.profiles}
            mutable.update{it.copy(profiles=profiles)}
            migrateCompactLayouts()
            refreshSessions()
            val captures=withContext(Dispatchers.IO){workshopStore.load()};val trips=withContext(Dispatchers.IO){tripStore.load()}.map{if(it.ended==null)it.copy(ended=it.started+it.observedMs,reason="Interrompida pelo sistema")else it};mutable.update{it.copy(workshop=captures,trips=trips)}
        }catch(e:Exception){error("Não foi possível carregar o catálogo: ${e.message}")}finally{catalogReady.complete(Unit)}
    }}
    fun setAutoConnect(enabled:Boolean) {
        if(enabled)manuallyStopped=false
        prefs.edit().putBoolean("autoConnect",enabled).apply()
        mutable.update{it.copy(autoConnect=enabled,autoNotice=if(enabled)it.autoNotice else null)}
        if(!enabled)autoJob?.cancel()
    }
    fun forgetAutoTarget() {
        if(mutable.value.reconnecting)stop()
        prefs.edit().remove("autoTarget").apply();mutable.update{it.copy(autoTarget=null,autoNotice=null)}
        autoJob?.cancel()
    }
    private fun rememberTarget(target:AutoTarget) {
        if(!target.valid())return
        prefs.edit().putString("autoTarget",AutoTargetCodec.encode(target)).apply();mutable.update{it.copy(autoTarget=target,autoNotice=null)}
    }
    fun retrySavedConnection(){if(mutable.value.reconnecting)stop();if(!mutable.value.connected && !mutable.value.connecting){autoGate.background();onAppOpened(force=true)}}
    fun onAppOpened(force:Boolean=false) {
        val s=mutable.value
        if(s.reconnecting || manuallyStopped && !force)return
        if(!autoGate.take(force || s.autoConnect,s.autoTarget,s.connected || s.connecting || s.demo))return
        autoJob=viewModelScope.launch {
            catalogReady.await()
            val current=mutable.value;val target=current.autoTarget ?: return@launch
            if((!current.autoConnect && !force) || current.connected || current.connecting || current.demo)return@launch
            if(current.selectedProfile!="OBD-II" && current.profiles.isEmpty()){mutable.update{it.copy(autoNotice="Catálogo indisponível. Escolha o perfil e conecte manualmente.")};return@launch}
            if(target.kind=="bluetooth") {
                if(android.os.Build.VERSION.SDK_INT>=31 && androidx.core.content.ContextCompat.checkSelfPermission(getApplication(),android.Manifest.permission.BLUETOOTH_CONNECT)!=android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    mutable.update{it.copy(autoNotice="Permita Bluetooth em Configurações → Conexão com o carro para usar a conexão automática.")};return@launch
                }
                try {
                    val paired=pairedDevices().firstOrNull{it.address.equals(target.address,true)}
                    if(paired==null){mutable.update{it.copy(autoNotice="O adaptador salvo não está pareado. Escolha-o em Configurações → Conexão com o carro.")};return@launch}
                    connect(paired,automatic=true)
                }catch(e:Exception){mutable.update{it.copy(autoNotice=e.message ?: "Ative o Bluetooth para conectar.")}}
            }else {mutable.update{it.copy(wifiHost=target.host,wifiPort=target.port.toString())};connect(wifi=true,automatic=true)}
        }
    }
    fun onAppBackgrounded(){autoJob?.cancel();autoJob=null;stop(userRequested=false);autoGate.background()}
    fun clearError()=mutable.update{it.copy(error=null)}
    fun clearMessage()=mutable.update{it.copy(message=null)}
    @Volatile private var lastErrorReport:String?=null
    fun error(message:String,cause:Throwable?=null) {
        mutable.update{it.copy(error=message)}
        val detail=supportText(message)+"\n\n"+(cause?.stackTraceToString().orEmpty())
        lastErrorReport=detail
        viewModelScope.launch(Dispatchers.IO){try{File(getApplication<Application>().filesDir,"last-error.txt").writeText(detail)}catch(_:Exception){}}
    }
    fun setPressureUnit(unit:String){if(unit in MeasurementUnits.pressureOptions){prefs.edit().putString("pressureUnit",unit).apply();mutable.update{it.copy(pressureUnit=unit)}}}
    fun supportText(message:String?=mutable.value.error):String {
        val s=mutable.value;val app=getApplication<Application>()
        val version=try{app.packageManager.getPackageInfo(app.packageName,0).versionName}catch(_:Exception){"desconhecida"}
        return AppText.text("FrenchDiag $version\nData: ${Date()}\nAndroid: ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})\nAparelho: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}\nPerfil escolhido: ${s.selectedProfile}\nPerfil ativo: ${s.activeProfile?.name ?: "—"}\nCategoria: ${s.category}\nProtocolo: ${s.protocol}\nStatus: ${s.status}\nSimulação: ${s.demo}\nErro: ${message ?: "—"}\nTrocas: ${s.health.attempts} / falhas ${s.health.failures} / timeouts ${s.health.timeouts} / grupos inválidos ${s.health.invalidGroups}\nÚltima atualização: ${s.lastUpdate}\n\nComunicação:\n")+s.trace.joinToString("\n")+"\n\nTPMS: "+s.tpmsNotice.orEmpty()+"\n"+s.tpmsTrace.joinToString("\n")
    }
    suspend fun supportPreview():String=withContext(Dispatchers.IO) {
        val app=getApplication<Application>();val handled=File(app.filesDir,"last-error.txt");val crash=File(app.filesDir,"last-crash.txt")
        supportText()+AppText.text("\n\nÚltimo erro registrado:\n")+(lastErrorReport ?: if(handled.exists())handled.readText().take(80000)else"Nenhum")+AppText.text("\n\nÚltimo fechamento inesperado:\n")+(if(crash.exists())crash.readText().take(80000)else"Nenhum")
    }
    suspend fun exportSupport():File=withContext(Dispatchers.IO) {
        val directory=File(getApplication<Application>().cacheDir,"exports").apply{mkdirs()}
        File(directory,"FrenchDiag-diagnostico-${System.currentTimeMillis()}.zip").also{file->java.util.zip.ZipOutputStream(file.outputStream()).use{zip->
            zip.putNextEntry(java.util.zip.ZipEntry("diagnostico.txt"));zip.write(supportPreview().toByteArray(Charsets.UTF_8));zip.closeEntry()
            zip.putNextEntry(java.util.zip.ZipEntry("leituras.json"));val s=mutable.value;val j=org.json.JSONObject();s.readings.forEach{(key,r)->j.put(key,org.json.JSONObject().put("value",r.value ?: org.json.JSONObject.NULL).put("display",r.display).put("age_ms",(SystemClock.elapsedRealtime()-r.time).coerceAtLeast(0)).put("sample_timestamp",r.acquiredAt).put("sample_elapsed_ms",r.time).put("quality",if(SystemClock.elapsedRealtime()-r.time>15000)"stale"else r.quality))};zip.write(j.toString(2).toByteArray(Charsets.UTF_8));zip.closeEntry()
            zip.putNextEntry(java.util.zip.ZipEntry("falhas.json"))
            val faults=org.json.JSONArray();s.faults.forEach{f->faults.put(org.json.JSONObject().put("base_code",f.code).put("full_code",f.fullCode).put("raw_code",f.rawCode).put("subtype",f.subtype).put("status",f.status).put("description",f.description).put("detail",f.detail))}
            zip.write(faults.toString(2).toByteArray(Charsets.UTF_8));zip.closeEntry()
        }}
    }
    fun trace(line:String){if(mutable.value.traceEnabled)mutable.update{it.copy(trace=(it.trace+line).takeLast(200),tpmsTrace=if(line.startsWith("TPMS "))(it.tpmsTrace+line).takeLast(20)else it.tpmsTrace)}}
    fun setTraceEnabled(enabled:Boolean){prefs.edit().putBoolean("traceEnabled",enabled).apply();mutable.update{it.copy(traceEnabled=enabled,trace=if(enabled)it.trace else emptyList(),tpmsTrace=if(enabled)it.tpmsTrace else emptyList())}}
    private val experienceListener=android.content.SharedPreferences.OnSharedPreferenceChangeListener{p,key->if(key=="experience320")mutable.update{it.copy(experience=ExperienceCodec.decode(p.getString(key,null)))}}
    init{prefs.registerOnSharedPreferenceChangeListener(experienceListener)}
    fun setFocusedGraph(keys:Set<String>){mutable.update{it.copy(focusedGraph=keys)}}
    suspend fun markLogEvent(note:String):Boolean=withContext(Dispatchers.IO){if(!mutable.value.recording)false else sessions.appendEvent(mode,mutable.value.activeProfile?.name ?: mutable.value.selectedProfile,note.take(200))}
    fun setMiniParameters(keys:Set<String>){mutable.update{it.copy(pipParameters=keys)}}
    fun configureExperience(config:ExperienceConfig){
        require(config.valid());if(triggerSettingsChanged(config,mutable.value.experience)){triggerEngine.reset();if(mutable.value.autoRecording){synchronized(sessions){sessions.finish()};mutable.update{it.copy(recording=false,autoRecording=false)}}};prefs.edit().putString("experience320",ExperienceCodec.encode(config)).apply();mutable.update{it.copy(experience=config)}
        if(!config.trigger && mutable.value.autoRecording){mutable.update{it.copy(recording=false,autoRecording=false)};synchronized(sessions){sessions.finish()}}
    }
    fun terminalCommand(raw:String,confirmed:Boolean=false,monitor:Boolean=false){
        try{val command=if(monitor)"ATMA"else TerminalPolicy.normalize(raw);val connection=client ?: kotlin.error("Conecte o veículo.");check(confirmed || TerminalPolicy.readOnly(command)){"Confirme a operação técnica antes de enviar."};enqueue(Operation.Terminal(command,monitor || command=="ATMA",confirmed,connection))}catch(e:Exception){error(e.message ?: "Comando inválido.")}
    }
    fun setRecording(enabled:Boolean){
        triggerEngine.reset()
        if(!enabled && mutable.value.autoRecording)configureExperience(mutable.value.experience.copy(trigger=false))
        prefs.edit().putBoolean("recording",enabled).apply();mutable.update{it.copy(recording=enabled,autoRecording=false,recordingStartedAt=if(enabled)0 else it.recordingStartedAt)}
        if(!enabled)synchronized(sessions){sessions.finish()}
        viewModelScope.launch{refreshSessions()}
    }
    fun setRecordAllParameters(enabled:Boolean){
        if(enabled==mutable.value.recordAllParameters)return
        prefs.edit().putBoolean("recordAllParameters",enabled).apply()
        mutable.update{it.copy(recordAllParameters=enabled)}
        synchronized(sessions){sessions.finish()}
        lastSaved=0L
        viewModelScope.launch{refreshSessions()}
    }
    @SuppressLint("MissingPermission") fun pairedDevices():List<PairedDevice> {
        val adapter=getApplication<Application>().getSystemService(BluetoothManager::class.java)?.adapter ?: return emptyList()
        check(adapter.isEnabled){"Ative o Bluetooth no Android."}
        return adapter.bondedDevices.map{PairedDevice(it.name ?: "Adaptador",it.address)}.sortedBy{it.name}
    }
    fun saveAppearance(value:AppAppearance) {
        val appearance=AppearanceCodec.sanitize(value)
        prefs.edit().putString("appAppearance",AppearanceCodec.encode(appearance)).apply()
        mutable.update{it.copy(appearance=appearance)}
    }
    fun savePersonalization(theme:String,dynamic:Boolean,value:AppAppearance) {
        val appearance=AppearanceCodec.sanitize(value)
        val selectedTheme=theme.takeIf{it in listOf("Escuro","Claro","Sistema")} ?: "Sistema"
        prefs.edit().putString("theme",selectedTheme).putBoolean("dynamic",dynamic).putString("appAppearance",AppearanceCodec.encode(appearance)).apply()
        mutable.update{it.copy(theme=selectedTheme,dynamic=dynamic,appearance=appearance)}
    }
    fun saveSettings(theme:String,dynamic:Boolean,host:String,port:String,interval:Long,recording:Boolean) {
        prefs.edit().putString("theme",theme).putBoolean("dynamic",dynamic).putString("host",host).putString("port",port).putLong("interval",interval).putBoolean("recording",recording).apply()
        mutable.update{it.copy(theme=theme,dynamic=dynamic,wifiHost=host,wifiPort=port,interval=interval,recording=recording)}
        if(!recording)synchronized(sessions){sessions.finish()}
        if(mutable.value.autoTarget?.kind=="wifi")rememberTarget(AutoTarget("wifi",host=host.trim(),port=port.toIntOrNull() ?: 0))
    }
    fun setTpmsScreenVisible(visible:Boolean) {
        mutable.update{if(it.tpmsScreenVisible==visible)it else it.copy(tpmsScreenVisible=visible,tpmsEnabled=false,tpmsRevision=it.tpmsRevision+1,tpmsNotice=null,readings=if(visible)it.readings else it.readings-Tpms.profile.usable.map{p->p.label}.toSet())}
    }
    /** Retained for older callers; TPMS is now a transient screen subscription. */
    fun configureTpms(enabled:Boolean)=setTpmsScreenVisible(enabled)
    fun setRecordOtherModules(enabled:Boolean) {
        prefs.edit().putBoolean("recordOtherModules",enabled).apply()
        mutable.update{it.copy(recordOtherModules=enabled)}
    }
    fun reorderPanel(labels:List<String>,landscape:Boolean) {
        val available=panelParameters(mutable.value).map{it.label}.toSet();val ordered=labels.distinct().filter{it in available}
        setPinned(ordered)
    }
    fun configureProfile(name:String,category:Int,protocol:String) {
        if(mutable.value.connected || mutable.value.connecting || mutable.value.reconnecting)stop()
        if(mutable.value.connected || mutable.value.connecting){error("Desconecte antes de mudar a ECU ou o protocolo.");return}
        ensurePanelDefaults(name)
        prefs.edit().putString("profile",name).putInt("category",category).putString("protocol",protocol).apply()
        mutable.update{it.copy(meters=MeterCodec.decode(prefs.getString("meters_$name",null)),selectedProfile=name,category=category,protocol=protocol,formats=storedFormats(name),tpmsEnabled=false,tpmsNotice=null,modules=emptyMap(),activeProfile=null,codes=emptyList(),faults=emptyList(),dtcRead=false,dtcUpdatedAt=0,dtcPollError=null,pendingDtcAlert=null,dtcNotice=null,transmissionAutomatic=false,readings=emptyMap(),extrema=emptyMap(),series=emptyMap(),graphKeys=prefs.getString("graphs_$name","")!!.split('|').filter{p->p.isNotBlank()},actions=emptyList(),panel=PanelCodec.decode(prefs.getString("panel_$name",null)),selectionSaved=prefs.contains("pinned_$name"),pinned=prefs.getString("pinned_$name","")!!.split('|').filter{p->p.isNotBlank()})}
    }
    fun configureShift(settings:ShiftSettings) {
        val valid=settings.copy(portraitRpm=settings.portraitRpm.normalized(),landscapeRpm=settings.landscapeRpm.normalized(),scale=settings.scale.takeIf{it.isFinite()}?.coerceIn(.6f,1.6f) ?: 1f,widthPercent=settings.widthPercent.coerceIn(25,100),target=settings.target.coerceIn(500,12000),lead=settings.lead.coerceIn(0,settings.target.coerceIn(500,12000)-100))
        prefs.edit().putBoolean("shiftEnabled",valid.enabled).putInt("shiftTarget",valid.target).putInt("shiftLead",valid.lead).putFloat("shiftScale",valid.scale).putInt("shiftWidth",valid.widthPercent).putBoolean("shiftCompact",valid.compact).putBoolean("shiftCameraContour",valid.cameraContour).putString("shiftPortraitRpm",RpmPlacementCodec.encode(valid.portraitRpm)).putString("shiftLandscapeRpm",RpmPlacementCodec.encode(valid.landscapeRpm)).apply()
        mutable.update{it.copy(shift=valid)}
        if(mutable.value.fullShift.target!=valid.target) {
            val full=mutable.value.fullShift.copy(target=valid.target,zones=mutable.value.fullShift.zones.filter{it.rpm<valid.target})
            prefs.edit().putString("fullShift",FullShift.encode(full)).apply()
            mutable.update{it.copy(fullShift=full)}
        }
    }
    fun setUnits(celsius:Boolean,km:Boolean) {
        prefs.edit().putBoolean("celsius",celsius).putBoolean("km",km).apply();mutable.update{it.copy(celsius=celsius,km=km)}
    }
    private fun portableSnapshot(s:DashboardState)=LayoutFileCodec.snapshot(s).copy(carFavorites=CarFavorites.load(getApplication(),s))
    fun savedLayout():SavedLayout=portableSnapshot(mutable.value)
    /** Portable personalization only: no licenses, adapter identities or diagnostic records. */
    fun personalizationBackup():PersonalizationBackup {
        val current=mutable.value
        val active=current.activeProfile?.name ?: current.selectedProfile
        val names=(listOf(active)+prefs.all.keys.mapNotNull{key->listOf("panel_","meters_","pinned_").firstOrNull{key.startsWith(it)}?.let{key.removePrefix(it)}}).distinct()
        val layouts=names.mapNotNull{name->
            if(name==active)savedLayout() else {
                val profile=catalog.profiles.firstOrNull{it.name==name}?.let(catalog::withLearning)
                if(profile==null && name!="OBD-II")null else portableSnapshot(current.copy(
                    selectedProfile=name,activeProfile=profile,formats=storedFormats(name),panel=PanelCodec.decode(prefs.getString("panel_$name",null)),
                    pinned=prefs.getString("pinned_$name","").orEmpty().split('|').filter(String::isNotBlank),selectionSaved=prefs.contains("pinned_$name"),
                    meters=MeterCodec.decode(prefs.getString("meters_$name",null)),graphKeys=prefs.getString("graphs_$name","").orEmpty().split('|').filter(String::isNotBlank)))
            }
        }
        return PersonalizationBackup(System.currentTimeMillis(),layouts)
    }
    fun restorePersonalizationBackup(backup:PersonalizationBackup){
        require(backup.layouts.isNotEmpty())
        // Validate the entire archive and every profile before any preference is modified.
        val validated=PersonalizationBackupCodec.decode(PersonalizationBackupCodec.encode(backup))
        validated.layouts.forEach{layout->
            val profile=catalog.profiles.firstOrNull{it.name==layout.profile}?.let(catalog::withLearning)
            require(profile!=null || layout.profile=="OBD-II"){"ECU não disponível: ${layout.profile}"}
            val available=panelParameters(mutable.value.copy(activeProfile=profile,selectedProfile=layout.profile)).map{it.label}.toSet()+AutomaticTransmission.SELECTOR
            require(layout.carFavorites.orEmpty().all{it in available}){"Sensores do Android Auto incompatíveis."}
            require(layout.pinned.all{it in available}){"Parâmetros incompatíveis: ${layout.profile}"}
        }
        val current=savedLayout()
        val global=validated.layouts.last()
        val local=validated.layouts.firstOrNull{it.profile==current.profile} ?: current
        val refreshed=local.copy(fullShift=global.fullShift,shift=global.shift,appearance=global.appearance,theme=global.theme,dynamic=global.dynamic,celsius=global.celsius,km=global.km,pressureUnit=global.pressureUnit)
        val edit=prefs.edit()
        validated.layouts.forEach{writeLayout(edit,it)}
        writeLayout(edit,refreshed)
        edit.apply()
        updateLayoutState(refreshed)
    }
    fun applySavedLayout(layout:SavedLayout) {
        val current=mutable.value
        val profile=current.activeProfile?.name ?: current.selectedProfile
        require(layout.profile==profile){"Este layout é para ${layout.profile}. Selecione essa ECU antes de carregar."}
        val available=panelParameters(current).map{it.label}.toSet()+AutomaticTransmission.SELECTOR
        require(layout.carFavorites.orEmpty().all{it in available}){"Sensores do Android Auto incompatíveis."}
        require(layout.pinned.all{it in available}){"O layout contém parâmetros que este perfil não disponibiliza."}
        val edit=prefs.edit()
        writeLayout(edit,layout)
        edit.apply()
        updateLayoutState(layout)
    }
    private fun writeLayout(edit:android.content.SharedPreferences.Editor,layout:SavedLayout){
        val profile=layout.profile
        layout.carFavorites?.let{CarFavorites.saveProfile(getApplication(),profile,it)}
        edit.putString("panel_$profile",PanelCodec.encode(layout.panel)).putString("pinned_$profile",layout.pinned.joinToString("|"))
            .putBoolean("layout271_$profile",true).putString("meters_$profile",MeterCodec.encode(layout.meters)).putString("fullShift",FullShift.encode(layout.fullShift))
            .putString("appAppearance",AppearanceCodec.encode(layout.appearance)).putString("theme",layout.theme).putBoolean("dynamic",layout.dynamic)
            .putString("graphs_$profile",layout.graphKeys.joinToString("|")).putBoolean("celsius",layout.celsius).putBoolean("km",layout.km).putString("pressureUnit",layout.pressureUnit)
            .putBoolean("shiftEnabled",layout.shift.enabled).putInt("shiftTarget",layout.shift.target).putInt("shiftLead",layout.shift.lead).putFloat("shiftScale",layout.shift.scale).putInt("shiftWidth",layout.shift.widthPercent).putBoolean("shiftCompact",layout.shift.compact).putBoolean("shiftCameraContour",layout.shift.cameraContour).putString("shiftPortraitRpm",RpmPlacementCodec.encode(layout.shift.portraitRpm)).putString("shiftLandscapeRpm",RpmPlacementCodec.encode(layout.shift.landscapeRpm))
        prefs.all.keys.filter{it.startsWith("format_$profile:")}.forEach{edit.remove(it)}
        layout.formats.forEach{(k,v)->edit.putString("format_$profile:$k",v)}
    }
    private fun updateLayoutState(layout:SavedLayout){
        mutable.update{it.copy(panel=layout.panel,pinned=layout.pinned,formats=layout.formats,selectionSaved=true,meters=layout.meters,
            fullShift=layout.fullShift,shift=layout.shift,appearance=layout.appearance,theme=layout.theme,dynamic=layout.dynamic,graphKeys=layout.graphKeys,
            celsius=layout.celsius,km=layout.km,pressureUnit=layout.pressureUnit)}
    }
    fun setPinned(labels:List<String>) {
        prefs.edit().putString("pinned_"+(mutable.value.activeProfile?.name ?: mutable.value.selectedProfile),labels.joinToString("|")).putBoolean("layout271_"+(mutable.value.activeProfile?.name ?: mutable.value.selectedProfile),true).apply();mutable.update{it.copy(pinned=labels,selectionSaved=true)}
    }
    fun configureFullShift(config:FullShiftSettings) {
        if(!FullShift.valid(config)){error("Faixas inválidas: comece em 0, use rotações crescentes abaixo do máximo e cores #RRGGBB.");return}
        prefs.edit().putString("fullShift",FullShift.encode(config)).apply()
        mutable.update{it.copy(fullShift=config)}
        configureShift(mutable.value.shift.copy(target=config.target,lead=mutable.value.shift.lead.coerceAtMost(config.target-100)))
    }
    fun resetPanelExtrema() { mutable.update{it.copy(extrema=emptyMap())} }
    private fun ensurePanelDefaults(name:String,profile:PsaProfile?=mutable.value.profiles.firstOrNull{it.name==name}) {
        // Updates keep every existing layout, including intentionally empty selections.
        if(prefs.contains("panel_$name") || prefs.contains("pinned_$name"))return
        val available=panelParameters(mutable.value.copy(selectedProfile=name,activeProfile=profile,tpmsEnabled=false))
        if(available.isEmpty())return
        val preset=ReferencePanelDefaults.bothOrientations(available)
        prefs.edit().putString("panel_$name",PanelCodec.encode(preset.config)).putString("pinned_$name",preset.selected.joinToString("|")).putBoolean("layout271_$name",true).apply()
    }
    private fun migrateCompactLayouts() {
        val name=mutable.value.selectedProfile
        ensurePanelDefaults(name)
        mutable.update{it.copy(panel=PanelCodec.decode(prefs.getString("panel_$name",null)),pinned=prefs.getString("pinned_$name","")!!.split('|').filter(String::isNotBlank),selectionSaved=prefs.contains("pinned_$name"))}
    }
    fun setPanel(config:PanelConfig) {
        val profile=mutable.value.activeProfile?.name ?: mutable.value.selectedProfile
        prefs.edit().putString("panel_$profile",PanelCodec.encode(config)).putBoolean("layout271_$profile",true).apply()
        mutable.update{it.copy(panel=config)}
    }
    fun setFormats(formats:Map<String,String>) {
        val profile=mutable.value.activeProfile?.name ?: mutable.value.selectedProfile
        val edit=prefs.edit()
        formats.forEach{(name,style)->if(style in listOf("text","progress"))edit.putString("format_$profile:$name",style)}
        edit.apply();mutable.update{it.copy(formats=formats)}
    }
    private suspend fun startSession(demo:Boolean,profile:PsaProfile?) {
        ensurePanelDefaults(profile?.name ?: "OBD-II",profile)
        mode=if(demo)"simulado" else "real";sampleCount=0;lastSaved=0;bufferAt=0;triggerEngine.reset()
        withContext(Dispatchers.IO){synchronized(sessions){sessions.finish()}}
        mutable.update{it.copy(meters=MeterCodec.decode(prefs.getString("meters_"+(profile?.name ?: "OBD-II"),null)),activeProfile=profile,modules=emptyMap(),tpmsNotice=null,transmissionAutomatic=false,series=emptyMap(),graphKeys=prefs.getString("graphs_"+(profile?.name ?: "OBD-II"),"")!!.split('|').filter{p->p.isNotBlank()},panel=PanelCodec.decode(prefs.getString("panel_"+(profile?.name ?: "OBD-II"),null)),selectionSaved=prefs.contains("pinned_"+(profile?.name ?: "OBD-II")),formats=panelParameters(it.copy(activeProfile=profile)).associate{p->p.label to (prefs.getString("format_${profile?.name ?: "OBD-II"}:${p.label}",p.style) ?: p.style)},pinned=prefs.getString("pinned_"+(profile?.name ?: "OBD-II"),"")!!.split('|').filter{p->p.isNotBlank()},telemetryCount=0,recordingStartedAt=0,samples=0,values=emptyMap(),readings=emptyMap(),extrema=emptyMap(),codes=emptyList(),faults=emptyList(),dtcRead=false,dtcLoading=false,dtcUpdatedAt=0,dtcPollError=null,pendingDtcAlert=null,dtcNotice=null,rpmHistory=emptyList(),rpmAt=0,lastUpdate="—",actions=profile?.let{catalog.actions[it.name]}.orEmpty())}
        refreshSessions()
    }
    private fun decodedHasValues(values:Map<String,Reading>)=hasUsableTelemetry(values)
    private fun publish(values:Map<String,Reading>,profile:PsaProfile) {
        val now=SystemClock.elapsedRealtime()
        mutable.update{current->
            if(!current.connected && !current.connecting && !current.demo)return@update current
            val accepted=if(!current.tpmsScreenVisible && values.keys.any{it in Tpms.keys})values.filterKeys{it !in Tpms.keys}else values
            if(accepted.isEmpty())return@update current
            val merged=mergeTelemetry(current.readings,accepted,now)
            val legacy=linkedMapOf<String,Double?>()
            mapOf("Revs" to "0C","Coolant" to "05","Speed" to "0D","Battery" to "42","AirTemp" to "0F","AirFlow" to "10").forEach{(label,id)->legacy[id]=merged[label]?.value}
            val unified=unifiedAdvanceReading(current.copy(readings=merged,connected=true),now)
            val extremes=PanelExtrema.update(current.extrema,accepted + (unified?.let{mapOf(UNIFIED_ADVANCE_KEY to it)} ?: emptyMap()))
            val automatic=current.transmissionAutomatic || AutomaticTransmission.recognized(profile,accepted,now)
            current.copy(lastTelemetryAt=if(hasUsableTelemetry(accepted))now else current.lastTelemetryAt,transmissionAutomatic=automatic,activeProfile=if(automatic)profile else current.activeProfile,
                pinned=if(automatic && !current.transmissionAutomatic)AutomaticTransmission.pinned(current.pinned,profile,true)else current.pinned,
                telemetryCount=current.telemetryCount+accepted.count{(key,r)->r.value?.isFinite()==true && current.readings[key]?.time!=r.time},values=legacy,readings=merged,series=PlotSeries.append(current.series,accepted),extrema=extremes,status=if(!current.demo && decodedHasValues(accepted))"${profile.name} · leituras ao vivo"else current.status,lastUpdate=synchronized(clock){clock.format(Date())},
                rpmAt=merged["Revs"]?.time ?: 0,rpmHistory=if("Revs" in accepted && accepted["Revs"]?.value!=null)(current.rpmHistory+accepted.getValue("Revs").value!!.toFloat()).takeLast(60)else current.rpmHistory)
        }
    }
    private val triggerEngine=AutoLogTrigger()
    private var bufferAt=0L
    private suspend fun record(profile:PsaProfile?) {
        val now=SystemClock.elapsedRealtime()
        val config=mutable.value.experience
        if(config.trigger && now-bufferAt>=200 && !mutable.value.demo){
            bufferAt=now;val snapshot=mutable.value;val params=if(profile!=null)profile.usable.map{it to it.label} else genericParams.zip(metrics).map{(p,m)->p to m.id}
            val rows=params.mapNotNull{(p,key)->snapshot.readings[key]?.let{p to it}}.toMap()
            val frame=BufferedTelemetry(System.currentTimeMillis(),now,profile?.name ?: "OBD-II",rows)
            if(!snapshot.recording || snapshot.autoRecording){
                val decision=triggerEngine.accept(frame,autoTriggerHit(snapshot,now),config)
                if(decision.start.isNotEmpty() && mutable.value.connected && mutable.value.experience==config){
                    withContext(Dispatchers.IO){synchronized(sessions){sessions.finish();val f=sessions.start(mode,frame.profile);decision.start.forEach{pre->sessions.appendAt(mode,listOf(pre.profile to pre.rows),pre.wall,pre.mono)};sessions.identify(f.name,"Gatilho ${config.triggerKind}","Automático · 5 s anteriores disponíveis desde que armado; limite ${config.maxSeconds} s")}}
                    mutable.update{it.copy(recording=true,autoRecording=true,recordingLastSampleAt=now,recordingStartedAt=decision.start.first().mono)};lastSaved=now;refreshSessions()
                }else if(decision.stop){withContext(Dispatchers.IO){sessions.finish()};mutable.update{it.copy(recording=false,autoRecording=false)};refreshSessions()}
            }
        }
        if(!mutable.value.recording || now-lastSaved<mutable.value.interval)return
        val snapshot=mutable.value
        val keys=recordingKeys(snapshot,visibleParameters,carVisibleParameters,now)
        val parameters=if(profile!=null)(if(snapshot.recordAllParameters)profile.usable else panelParameters(snapshot)).map{it to it.label} else genericParams.zip(metrics).map{(p,m)->p to m.id}
        val rows=recordingRows(snapshot,parameters,keys,now)
        if(rows.isEmpty())return
        val tpmsRows=if(profile?.category!=Tpms.CATEGORY && snapshot.tpmsScreenVisible)Tpms.profile.usable.mapNotNull{p->snapshot.readings[p.label]?.takeIf{it.value!=null && now-it.time in 0..59999}?.let{p to it}}.toMap()else emptyMap()
        val saved=withContext(Dispatchers.IO){synchronized(sessions){
            if(!mutable.value.recording || mutable.value.recordAllParameters!=snapshot.recordAllParameters)false else {
                if(sessions.current==null){sessions.start(mode,profile?.name ?: "OBD-II");mutable.update{it.copy(recordingStartedAt=now)}}
                val frames=mutableListOf((profile?.name ?: "OBD-II") to (rows+tpmsRows))
                if(snapshot.recordOtherModules)snapshot.modules.values.forEach{m->m.profile?.let{mp->
                    val extra=mp.usable.mapNotNull{p->m.readings[p.label]?.takeIf{now-it.time in 0..59999}?.let{p.copy(label="${vehicleModuleName(m.category)}/${mp.name}:${p.label}") to it}}.toMap()
                    if(extra.isNotEmpty())frames+=mp.name to extra
                }}
                sessions.appendBatch(mode,frames)
                true
            }
        }}
        if(!saved)return
        lastSaved=now;sampleCount++;mutable.update{it.copy(samples=sampleCount,recordingLastSampleAt=now)}
        if(mutable.value.sessions.none{it.name==sessions.current?.name})refreshSessions()
    }
    fun connect(device:PairedDevice?=null,wifi:Boolean=false,automatic:Boolean=false) {
        if(mutable.value.connected || mutable.value.connecting || mutable.value.reconnecting)return
        if(!automatic)autoJob?.cancel()
        stop(cancelAuto=!automatic,userRequested=false);manuallyStopped=false;stopRequested=false;disconnectAfterAction=false
        val config=mutable.value
        val connectionEpoch=epoch
        lossWatch.reset()
        mutable.update{it.copy(lastTelemetryAt=0,ecuLastValidAt=0,reconnecting=false,reconnectAttempt=0,fastStatus="Preparando conexão",adapterReady=false,connecting=true,transmissionAutomatic=false,demo=false,status="Conectando ao ELM327…",trace=emptyList(),tpmsTrace=emptyList(),health=ConnectionHealth(),autoNotice=null,adapter=device?.name ?: "${config.wifiHost}:${config.wifiPort}",error=null,message=null)}
        try {br.com.frenchdiag.ObdConnectionService.start(getApplication())}
        catch(e:Exception){stop();error("Não foi possível manter a conexão em segundo plano.",e);return}
        job=viewModelScope.launch(Dispatchers.Default) {
            var retryCount=0
            var allowFast=true
            while(isActive) {
            var retryThis=false
            var connectedAt=0L
            var healthGraceAt=0L
            var waitingForEcu=false
            val elm=ElmClient(getApplication(),onExchange=::exchange,trace=::trace);client=elm
            try {
                if(wifi) {
                    val port=config.wifiPort.toIntOrNull();require(config.wifiHost.isNotBlank() && port!=null && port in 1..65535){"Endereço ou porta inválidos."}
                    elm.connectWifi(config.wifiHost.trim(),port)
                }else elm.connectBluetooth(requireNotNull(device).address)
                mutable.update{it.copy(adapterReady=true,status="Conectando à central…")}
                var profile:PsaProfile?=null;var psa:PsaSession?=null
                if(config.selectedProfile=="OBD-II"){elm.initialize();mutable.update{it.copy(fastStatus=if(mutable.value.fastCommunication && elm.canProtocol)"Aprendendo consultas CAN agrupadas"else"Modo normal · OBD-II genérico")}}
                else {
                    mutable.update{it.copy(status="Preparando protocolo ${config.protocol}…")}
                    val selected=catalog.profiles.firstOrNull{it.name==config.selectedProfile}
                    val category=selected?.category ?: config.category
                    psa=PsaSession(elm,catalog);psa.setup(category,config.protocol)
                    mutable.update{it.copy(status="Identificando ECU…")}
                    val detected=if(category==Tpms.CATEGORY)null else psa.identify(category)
                    if(selected!=null && detected!=null && selected.name!=detected.name)throw ConnectionConfigurationException("A ECU foi identificada como ${detected.name}, diferente do perfil selecionado. Escolha o perfil correto.")
                    if(selected==null && detected==null && !psa.identificationResponded)throw EcuUnavailableException()
                    profile=selected ?: detected ?: throw ConnectionConfigurationException("A ECU não está na tabela de identificação. Selecione o perfil correto manualmente; não foi feita uma escolha por aproximação.")
                    psa.configureFast(mutable.value.fastCommunication && allowFast){reason->allowFast=false;mutable.update{if(epoch!=connectionEpoch)it else it.copy(fastStatus=reason)}}
                }
                profile=profile?.let{catalog.withLearning(it)}
                startSession(false,profile)
                profile=profile?.let{AutomaticTransmission.withSelector(it)}
                val groups=profile?.usable?.groupBy{it.command}.orEmpty()
                val rpmCommand=profile?.usable?.firstOrNull{it.label=="Revs"}?.command
                val selector=profile?.usable?.firstOrNull{it.label==AutomaticTransmission.SELECTOR}
                val poller=TelemetryPoller(telemetryPollingCommands(groups.keys,rpmCommand,selector?.command),backgroundExcluded=telemetryBackgroundExclusions(groups.keys))
                var tpmsAt= -5000L;var tpmsIndex=0;var tpmsSuspended=false;var tpmsMisses=0;var tpmsRevision=config.tpmsRevision
                var moduleAt=0L;var moduleIndex=0
                var selectorDisabled=false;var selectorAt= -1000L;var selectorFailures=0;var selectorDelay=1000L
                if(profile!=null && psa!=null && (profile.category!=Tpms.CATEGORY || mutable.value.tpmsScreenVisible)) {
                    val candidates=(listOfNotNull(rpmCommand)+groups.keys.filter{it!=rpmCommand && !it.startsWith("17") && !it.startsWith("19")}).take(if(profile.category==Tpms.CATEGORY)8 else 3)
                    for(command in candidates) {
                        readGroup(psa,profile,command,groups.getValue(command))
                        if(mutable.value.readings.values.any{it.value!=null})break
                    }
                    check(mutable.value.readings.values.any{it.value!=null}) {
                        "O adaptador respondeu, mas não foi possível obter parâmetros válidos de ${profile.name}. Confira o perfil/protocolo e compartilhe o registro de comunicação."
                    }
                }
                if(profile==null){
                    val probe=metrics.firstOrNull{it.id=="0C" && it.id in elm.supportedPids} ?: metrics.firstOrNull{it.id in elm.supportedPids}
                    if(probe==null || !readGeneric(elm,probe))throw EcuUnavailableException()
                }
                rememberTarget(if(wifi)AutoTarget("wifi",host=config.wifiHost.trim(),port=config.wifiPort.toInt())else AutoTarget("bluetooth",device!!.name,device.address))
                connectedAt=SystemClock.elapsedRealtime()
                currentCoroutineContext().ensureActive()
                mutable.update{if(epoch!=connectionEpoch)it else it.copy(connected=true,connecting=false,reconnecting=false,reconnectAttempt=0,status=if(profile!=null)"${profile.name} · leituras ao vivo"else"OBD-II · aguardando dados da ECU")}
                if(!wifi && epoch==connectionEpoch)feedbackEvents.tryEmit(UiFeedbackEvent.BLUETOOTH_READY)
                dtcMonitor=DtcMonitor(SystemClock.elapsedRealtime())
                val faultCommand=DtcMonitor.command(profile,psa?.keepAlive=="3E00")
                val embeddedFaultRead=profile!=null && faultCommand in groups
                val genericBatch=CanReadBatch("01",mutable.value.fastCommunication && allowFast && elm.canProtocol)
                val genericSlow=metrics.filter{it.id in elm.supportedPids}
                val genericPoller=TelemetryPoller(genericSlow.map{it.id})
                while(isActive) {
                    if(profile?.category==Tpms.CATEGORY && !mutable.value.tpmsScreenVisible && !recordingAllTelemetry(mutable.value)){delay(100);continue}
                    val healthNow=SystemClock.elapsedRealtime()
                    val healthState=mutable.value
                    if(healthState.reconnectOnLoss && EcuRecovery.expired(healthNow,healthState.ecuLastValidAt,maxOf(connectedAt,healthGraceAt),healthState.operationBusy || healthState.actionRunning))throw EcuUnavailableException()
                    if(healthNow-maxOf(healthState.ecuLastValidAt,connectedAt,healthGraceAt)>=EcuRecovery.WARN_MS)mutable.update{it.copy(status="Adaptador conectado, ECU sem resposta")}
                    var faultReply:String?=null
                    val operation=operations.tryReceive().getOrNull()
                    if(operation!=null) {
                        try {execute(operation,elm,psa,profile,config.protocol)}
                        catch(cancel:CancellationException){throw cancel}
                        catch(e:Exception){error(e.message ?: "Operação não confirmada pela ECU.",e)}
                        finally{healthGraceAt=SystemClock.elapsedRealtime();lossWatch.reset();mutable.update{it.copy(lastTelemetryAt=0,operationBusy=false,actionRunning=false,dtcLoading=false)}}
                        if(disconnectAfterAction)break
                    }
                    val scanDue=profile?.category!=Tpms.CATEGORY && mutable.value.dtcSettings.monitor && dtcMonitor?.due(SystemClock.elapsedRealtime())==true
                    if(profile!=null && psa!=null) {
                        val priority=pollingPriority(mutable.value,pollingVisible(mutable.value,visibleParameters,carVisibleParameters),SystemClock.elapsedRealtime())
                        val heartbeat=rpmCommand ?: groups.keys.firstOrNull{it!=faultCommand && it!=selector?.command}
                        val commands=groups.filterValues{params->params.any{it.label in priority}}.keys+listOfNotNull(heartbeat)
                        val nextCommands=if(scanDue)listOfNotNull(if(embeddedFaultRead)faultCommand else null)
                            else poller.nextBatch(commands,SystemClock.elapsedRealtime(),if(psa.batchAvailable)3 else 1,foregroundOnly=telemetryForegroundOnly(mutable.value,visibleParameters,carVisibleParameters)){selected->psa.canCombine(selected.associateWith{groups.getValue(it)})}
                        val requested=nextCommands.distinct().associateWith{groups.getValue(it)}
                        psa.telemetryBatch(requested){command,raw->
                            if(command==faultCommand)faultReply=raw
                            val readings=publishGroup(psa,profile,command,groups.getValue(command),raw)
                            if(command in nextCommands)poller.complete(command,hasUsableTelemetry(readings),SystemClock.elapsedRealtime(),if(command==faultCommand)10000L else 0L)
                        }
                        if(mutable.value.fastStatus!=psa.fastStatus)mutable.update{it.copy(fastStatus=psa.fastStatus)}
                        if(selector!=null && !selectorDisabled && (!mutable.value.phonePollingManaged || selector.label in priority || recordingAllTelemetry(mutable.value)) && SystemClock.elapsedRealtime()-selectorAt>=selectorDelay) {
                            val result=readGroup(psa,profile,selector.command,listOf(selector)){raw->if(AutomaticTransmission.unsupported(raw))selectorDisabled=true}
                            selectorFailures=if(result[selector.label]?.value==null)selectorFailures+1 else 0
                            selectorDelay=if(selectorFailures>=3)10000L else 1000L
                            selectorAt=SystemClock.elapsedRealtime()
                            if(selectorDisabled)trace("Seletor automático: ECU recusou ${selector.command}; sem posição P/R/N/D disponível nesta conexão.")
                        }
                    } else {
                        val nextIds=if(scanDue)emptyList()else genericPoller.nextBatch(pollingPriority(mutable.value,pollingVisible(mutable.value,visibleParameters,carVisibleParameters),SystemClock.elapsedRealtime())+listOfNotNull("0C".takeIf{it in elm.supportedPids}),SystemClock.elapsedRealtime(),if(genericBatch.available)3 else 1,foregroundOnly=telemetryForegroundOnly(mutable.value,visibleParameters,carVisibleParameters)){ids->genericBatch.canCombine(ids.map{CanReadRequest("01$it")})}
                        val requested=nextIds.map{CanReadRequest("01$it")}
                        val wasFallback=genericBatch.fallback
                        genericBatch.read(requested,individual={elm.command(it)},grouped={wire->
                            try{elm.command(wire,1500,recoverTimeout=true)}
                            catch(e:CancellationException){throw e}
                            catch(e:Exception){allowFast=false;throw e}
                        }){command,raw->
                            val id=command.drop(2)
                            val valid=publishGeneric(elm,metrics.first{it.id==id},raw)
                            if(id in nextIds)genericPoller.complete(id,valid,SystemClock.elapsedRealtime())
                        }
                        if(genericBatch.fallback && !wasFallback)elm.noteOptimization("Agrupamento OBD-II recusado ou incompleto; consultas individuais nesta conexão")
                        val status=when{genericBatch.fallback->"Consultas individuais · agrupamento CAN indisponível";genericBatch.active->"Comunicação rápida · consultas CAN agrupadas";genericBatch.available->"Aprendendo consultas CAN agrupadas";else->"Modo normal · OBD-II genérico"}
                        if(mutable.value.fastStatus!=status)mutable.update{it.copy(fastStatus=status)}
                    }
                    if(psa!=null && profile?.category==0 && config.protocol.startsWith("CAN")) {
                        if(tpmsRevision!=mutable.value.tpmsRevision){tpmsRevision=mutable.value.tpmsRevision;tpmsSuspended=false;tpmsIndex=0;tpmsMisses=0;tpmsAt= -5000L}
                        if(mutable.value.tpmsScreenVisible && Tpms.compatible(mutable.value) && !tpmsSuspended && SystemClock.elapsedRealtime()-tpmsAt>=500) {
                            val p=Tpms.profile.usable[tpmsIndex++ % 8]
                            try {
                                val raw=psa.requestTpms(p.command);val now=SystemClock.elapsedRealtime()
                                val reading=PsaDecoder.canonical(raw,p.command)?.let{Tpms.decode(p,it,now)} ?: Reading(null,"—",now,quality="unavailable")
                                if(mutable.value.tpmsScreenVisible && mutable.value.tpmsRevision==tpmsRevision) {
                                    tpmsMisses=if(reading.value==null)tpmsMisses+1 else 0
                                    tpmsSuspended=tpmsMisses>=8
                                    publish(mapOf(p.label to reading),profile)
                                    mutable.update{it.copy(tpmsNotice=if(tpmsSuspended)"TPMS não respondeu aos oito PIDs em CAN 500 kbps. ECU continua ativa. Desative e ative TPMS para tentar novamente."else if(reading.value==null)"TPMS sem resposta para ${Tpms.shortTitle(p.label)}. ECU continua ativa."else null)}
                                }
                            }catch(e:CancellationException){throw e}
                            catch(e:Tpms.QueryException){tpmsSuspended=true;if(mutable.value.tpmsScreenVisible && mutable.value.tpmsRevision==tpmsRevision)mutable.update{it.copy(readings=it.readings-Tpms.profile.usable.map{p->p.label}.toSet(),tpmsNotice="TPMS pausado: ${e.message}. ECU continua ativa.")}}
                            tpmsAt=SystemClock.elapsedRealtime()
                        }
                        if(mutable.value.recording && mutable.value.recordOtherModules && !mutable.value.tpmsScreenVisible && SystemClock.elapsedRealtime()-moduleAt>=10000) {
                            val category=listOf(8,4)[moduleIndex++ % 2]
                            pollModule(psa,category,false)
                            moduleAt=SystemClock.elapsedRealtime()
                        }
                    }
                    val monitor=dtcMonitor
                    if(profile?.category!=Tpms.CATEGORY && mutable.value.dtcSettings.monitor && monitor?.due(SystemClock.elapsedRealtime())==true && (!embeddedFaultRead || faultReply!=null)) {
                        try{refreshFaults(elm,psa,profile,faultReply,includeModules=false)}
                        catch(e:CancellationException){throw e}
                        catch(e:Exception){monitor.failed(SystemClock.elapsedRealtime());mutable.update{it.copy(dtcPollError=e.message ?: "Consulta automática de falhas indisponível.")}}
                    }
                    record(profile)
                    // Responses and ELM prompts pace the serial link; recording cadence is independent.
                    val runtime=(getApplication<Application>() as br.com.frenchdiag.FrenchDiagApplication).carRuntime
                    delay(pollingPause(mutable.value.economy,runtime.phoneVisible,runtime.carActive,mutable.value.panel.alarms.values.any{it.enabled}))
                }
            }catch(cancel:CancellationException){throw cancel}
            catch(e:Exception){
                if(!isActive || epoch!=connectionEpoch)throw CancellationException("Conexão encerrada pelo usuário")
                waitingForEcu=e is EcuUnavailableException
                val message=e.message ?: "Conexão interrompida."
                if(connectedAt>0 && lossWatch.disconnected(mutable.value.lastTelemetryAt))playLossBeep()
                retryThis=isActive && mutable.value.reconnectOnLoss && !disconnectAfterAction && e !is SecurityException && e !is IllegalArgumentException && e !is ConnectionConfigurationException
                if(retryThis){
                    if(connectedAt>0 && SystemClock.elapsedRealtime()-connectedAt>=10000)retryCount=0
                    mutable.update{it.copy(error=null,autoNotice="Comunicação interrompida: $message")}
                }else{error(message,e);if(automatic)mutable.update{it.copy(error=null,autoNotice=message)}}
            }
            finally {
                elm.close()
                if(client===elm && epoch==connectionEpoch) {
                    client=null;dtcMonitor=null;sessions.finish();refreshSessions()
                    if(epoch==connectionEpoch)rememberPanelSnapshot319()
                    mutable.update{if(epoch!=connectionEpoch)it else it.copy(recording=if(it.autoRecording)false else it.recording,autoRecording=false,connected=false,connecting=false,reconnecting=retryThis,lastTelemetryAt=0,ecuLastValidAt=0,pendingDtcAlert=null,dtcNotice=null,transmissionAutomatic=false,activeProfile=AutomaticTransmission.withoutOptionalSelector(it.activeProfile),demo=false,status="Pronto para conectar",values=emptyMap(),readings=emptyMap(),rpmAt=0,rpmHistory=emptyList(),dtcLoading=false,operationBusy=false,actionRunning=false,lastUpdate="—")}
                }
            }
            currentCoroutineContext().ensureActive()
            if(!retryThis || epoch!=connectionEpoch)break
            retryCount=(retryCount+1).coerceAtMost(1000000)
            val pause=ReconnectBackoff.delayMillis(retryCount)
            mutable.update{if(epoch!=connectionEpoch)it else it.copy(reconnecting=true,reconnectAttempt=retryCount,status=if(waitingForEcu)"Aguardando ECU · nova tentativa em ${pause/1000} s"else"Aguardando adaptador · intervalo de ${pause/1000} s")}
            delay(pause)
            currentCoroutineContext().ensureActive()
            if(!mutable.value.reconnectOnLoss)break
            mutable.update{if(epoch!=connectionEpoch)it else it.copy(connecting=true,reconnecting=true,health=ConnectionHealth(),status="Reconectando ao adaptador · tentativa $retryCount")}
            }
        }
    }
    private suspend fun readGroup(session:PsaSession,profile:PsaProfile,command:String,params:List<PsaParam>,onResponse:((String)->Unit)?=null):Map<String,Reading> {
        val raw=session.telemetry(command,params);onResponse?.invoke(raw)
        return publishGroup(session,profile,command,params,raw)
    }
    private fun publishGroup(session:PsaSession,profile:PsaProfile,command:String,params:List<PsaParam>,raw:String):Map<String,Reading> {
        if(!session.belongsTo(client))return emptyMap()
        if(mutable.value.fastStatus!=session.fastStatus)mutable.update{it.copy(fastStatus=session.fastStatus)}
        val canonical=PsaDecoder.canonical(raw,command,allowPsaLocalIdFF=true)
        val now=SystemClock.elapsedRealtime();val decoded=params.mapNotNull{p->canonical?.let{TelemetryCompatibility.decode(profile.name,p,it,now,session.softwareVersion)}?.let{p.label to it}}.toMap()
        if(!hasUsableTelemetry(decoded))invalidGroup()
        val invalid=params.map{it.label}.filter{it !in decoded}.toSet()
        val readings=decoded+invalid.associateWith{Reading(null,"—",now,quality=if(canonical==null)"invalid"else"unavailable")}
        if(hasUsableTelemetry(decoded))mutable.update{it.copy(ecuLastValidAt=now)}
        publish(readings,profile)
        return readings
    }
    private suspend fun readGeneric(elm:ElmClient,metric:Metric):Boolean {
        return publishGeneric(elm,metric,elm.command("01${metric.id}"))
    }
    private fun publishGeneric(elm:ElmClient,metric:Metric,raw:String):Boolean {
        val value=Obd.pid(raw,metric.id);if(client!==elm)return false;val now=SystemClock.elapsedRealtime()
        if(value==null)invalidGroup()
        val incoming=mapOf(metric.id to Reading(value,value?.toString() ?: "—",now))
        mutable.update{current->
            if(!current.connected && !current.connecting && !current.demo)return@update current
            val merged=mergeTelemetry(current.readings,incoming,now)
            current.copy(telemetryCount=current.telemetryCount+if(value!=null)1 else 0,ecuLastValidAt=if(value!=null)now else current.ecuLastValidAt,lastTelemetryAt=if(value!=null)now else current.lastTelemetryAt,extrema=PanelExtrema.update(current.extrema,incoming),series=PlotSeries.append(current.series,incoming),readings=merged,values=current.values+(metric.id to merged[metric.id]?.value),status=if(value!=null)"OBD-II · leituras ao vivo"else current.status,lastUpdate=synchronized(clock){clock.format(Date())},
                rpmAt=if(metric.id=="0C")merged[metric.id]?.time ?: 0 else current.rpmAt,
                rpmHistory=if(metric.id=="0C" && value!=null)(current.rpmHistory+value.toFloat()).takeLast(60)else current.rpmHistory)
        }
        return value!=null
    }
    fun configureDtc(settings:DtcAlertSettings) {
        val valid=settings.copy(volume=settings.volume.takeIf{it.isFinite()}?.coerceIn(0f,1f) ?: .7f)
        prefs.edit().putString("dtcSettings",DtcSettingsCodec.encode(valid)).apply()
        if(valid.monitor && !mutable.value.dtcSettings.monitor)dtcMonitor?.requestNow(SystemClock.elapsedRealtime())
        mutable.update{it.copy(dtcSettings=valid,pendingDtcAlert=if(valid.monitor)it.pendingDtcAlert else null,dtcNotice=if(valid.monitor)it.dtcNotice else null)}
    }
    fun consumeDtcAlert(id:Long):Boolean {
        if(mutable.value.pendingDtcAlert?.id!=id)return false
        mutable.update{it.copy(pendingDtcAlert=null)};return true
    }
    fun dismissDtcNotice(id:Long){mutable.update{if(it.dtcNotice?.id==id)it.copy(dtcNotice=null)else it}}
    private val modulePollIndex=mutableMapOf<Int,Int>()
    private suspend fun pollModule(session:PsaSession,category:Int,readFaults:Boolean) {
        val previous=mutable.value.modules[category]
        if(previous!=null && previous.profile==null)return
        try {
            val next=session.withModule(category){secondary->
                val profile=previous?.profile ?: secondary.identify(category)
                if(profile==null)ModuleReadings(category,checkedAt=System.currentTimeMillis(),notice="Sem identificação exata; leituras indisponíveis nesta conexão.")
                else {
                    var m=previous ?: ModuleReadings(category,profile)
                    if(readFaults) {
                        val cmd=DtcMonitor.command(profile,secondary.keepAlive=="3E00")
                        val raw=secondary.request(cmd,10000)
                        val faults=PsaDecoder.faultCodes(raw,cmd,catalog.faultDefinitions(profile.name))
                        m=m.copy(faults=faults,checkedAt=System.currentTimeMillis(),dtcError=if(faults==null)"A central não confirmou a consulta de DTCs."else null)
                        if(faults!=null && mutable.value.recording)withContext(Dispatchers.IO){synchronized(sessions){
                            if(sessions.current!=null)for(f in faults)sessions.append(mode,profile.name,mapOf(PsaParam("DTC ${vehicleModuleName(category)} · ${f.fullCode}","","","",0,0,"text","text",1.0,0,0,0,emptyMap(),0,0,1) to Reading(null,f.description,SystemClock.elapsedRealtime())))
                        }}
                    }else {
                        val groups=profile.usable.filter{it.command.startsWith("21") || it.command.startsWith("22")}.groupBy{it.command}.entries.toList()
                        if(groups.isNotEmpty()) {
                            val index=(modulePollIndex[category] ?: 0);modulePollIndex[category]=index+1
                            val group=groups[index % groups.size];val raw=secondary.request(group.key)
                            val canonical=PsaDecoder.canonical(raw,group.key,allowPsaLocalIdFF=true);val now=SystemClock.elapsedRealtime()
                            val readings=group.value.associate{p->p.label to (canonical?.let{TelemetryCompatibility.decode(profile.name,p,it,now,secondary.softwareVersion)} ?: Reading(null,"—",now,quality="unavailable"))}
                            m=m.copy(readings=m.readings+readings,notice=if(readings.values.any{it.value!=null})null else "Grupo sem leitura válida.")
                        }
                    }
                    m
                }
            }
            mutable.update{it.copy(modules=it.modules+(category to next))}
        }catch(e:CancellationException){throw e}
        catch(e:Tpms.QueryException){mutable.update{it.copy(modules=it.modules+(category to (previous ?: ModuleReadings(category)).copy(notice=e.message,dtcError=if(readFaults)e.message else previous?.dtcError)))}}
    }
    private suspend fun refreshFaults(elm:ElmClient,psa:PsaSession?,profile:PsaProfile?,reply:String?=null,includeModules:Boolean=true) {
        val together=includeModules && psa!=null && profile?.category==0 && mutable.value.protocol.startsWith("CAN")
        val command=DtcMonitor.command(profile,psa?.keepAlive=="3E00")
        var primaryError:String?=null
        var faults=mutable.value.faults;var codes=mutable.value.codes
        try {
            val raw=reply ?: if(psa!=null)psa.request(command,10000)else elm.command(command,6000)
            faults=if(profile!=null && psa!=null) {
                val definitions=dtcDefinitions[profile.name] ?: withContext(Dispatchers.IO){catalog.faultDefinitions(profile.name)}.also{dtcDefinitions[profile.name]=it}
                PsaDecoder.faultCodes(raw,command,definitions) ?: kotlin.error("A ECU não confirmou a consulta de falhas.")
            }else emptyList()
            codes=if(profile!=null)faults.map{it.fullCode}else Obd.dtcs(raw,elm.canProtocol) ?: kotlin.error("Resposta de falhas OBD-II inválida.")
        }catch(e:CancellationException){throw e}
        catch(e:Exception){if(!together)throw e;primaryError="Motor: ${e.message}"}
        if(together)for(category in listOf(8,4,1,2))pollModule(psa!!,category,true)
        if(primaryError!=null && mutable.value.modules.values.none{it.faults!=null})kotlin.error(primaryError)
        val now=SystemClock.elapsedRealtime()
        val all=codes+(if(includeModules)mutable.value.modules.values else emptyList()).flatMap{m->m.faults.orEmpty().map{"${vehicleModuleName(m.category)} · ${it.fullCode}"}}
        val fresh=dtcMonitor?.success(all,now).orEmpty()
        val event=if(fresh.isNotEmpty() && mutable.value.dtcSettings.monitor)DtcEvent(++dtcEventId,fresh,now)else null
        val notice=event ?: if(!mutable.value.dtcRead && all.isNotEmpty() && mutable.value.dtcSettings.monitor)DtcEvent(++dtcEventId,all.distinct(),now)else null
        mutable.update{it.copy(codes=codes,faults=faults,dtcRead=true,dtcUpdatedAt=System.currentTimeMillis(),dtcPollError=primaryError,pendingDtcAlert=event ?: it.pendingDtcAlert,dtcNotice=if(all.isEmpty())null else notice ?: it.dtcNotice)}
    }
    fun requestCodes() {
        if(!mutable.value.connected){error("Conecte o adaptador antes de consultar.");return}
        enqueue(Operation.ReadFaults)
    }
    fun captureWorkshop(vehicle:String,stage:String,freeze:Boolean) {
        if(vehicle.isBlank()){error("Informe um nome ou placa para identificar o veículo.");return}
        enqueue(Operation.Capture(vehicle.trim().take(80),stage,freeze))
    }
    private fun describedCapture(capture:WorkshopCapture):WorkshopCapture=WorkshopDescriptions.resolve(capture,if(capture.profile=="OBD-II")emptyMap()else catalog.faultDefinitions(capture.profile))
    suspend fun exportWorkshop(capture:WorkshopCapture,before:WorkshopCapture?):File=withContext(Dispatchers.IO){
        val app=getApplication<Application>()
        val logo=android.graphics.BitmapFactory.decodeResource(app.resources,br.com.frenchdiag.R.drawable.frenchdiag_launcher,android.graphics.BitmapFactory.Options().apply{inSampleSize=8})
        try{WorkshopPdf.write(File(app.cacheDir,"exports/oficina-${capture.id}.pdf"),describedCapture(capture),before?.let{describedCapture(it)},logo)}finally{logo?.recycle()}
    }
    fun clearCodes(confirmed:Boolean){if(confirmed)clearCodes(true,primaryDtcCategory(mutable.value))}
    fun requestCodes(category:Int){
        if(!dtcTargetSupported(mutable.value,category)){error("Escolha um perfil PSA CAN compatível para consultar esta central.");return}
        val connection=client ?: run{error("Conecte o adaptador antes de consultar.");return}
        enqueue(Operation.ReadModuleFaults(category,connection))
    }
    fun clearCodes(confirmed:Boolean,category:Int){
        if(!confirmed)return
        if(!dtcTargetSupported(mutable.value,category)){error("Esta conexão não permite apagar falhas da central escolhida.");return}
        val connection=client ?: run{error("Conecte o adaptador antes de apagar falhas.");return}
        enqueue(Operation.ClearModuleFaults(category,connection))
    }
    private suspend fun readSelectedDtc(category:Int,elm:ElmClient,psa:PsaSession?,profile:PsaProfile?){
        check(dtcTargetSupported(mutable.value,category)){"A central selecionada não está disponível nesta conexão."}
        if(category==(profile?.category ?: mutable.value.category)){refreshFaults(elm,psa,profile,includeModules=false);return}
        check(psa!=null && profile?.category==0 && mutable.value.protocol.startsWith("CAN")){"É necessário um perfil de motor PSA CAN para consultar outras centrais."}
        try{
            psa.withModule(category){module->
                val identified=module.identify(category) ?: kotlin.error("${vehicleModuleName(category)}: não foi possível identificar o perfil exato da central.")
                check(identified.category==category){"A identificação não corresponde à central escolhida."}
                val command=DtcMonitor.command(identified,module.keepAlive=="3E00")
                val faults=PsaDecoder.faultCodes(module.request(command,10000),command,catalog.faultDefinitions(identified.name)) ?: kotlin.error("A central não confirmou a leitura dos DTCs.")
                mutable.update{state->val old=state.modules[category];state.copy(modules=state.modules+(category to ModuleReadings(category,identified,old?.readings.orEmpty(),faults,System.currentTimeMillis())))}
            }
        }catch(e:CancellationException){throw e}catch(e:Exception){
            mutable.update{state->val old=state.modules[category] ?: ModuleReadings(category);state.copy(modules=state.modules+(category to old.copy(dtcError=e.message ?: "Falha na consulta.",checkedAt=System.currentTimeMillis())))}
            throw e
        }
    }
    private suspend fun clearSelectedDtc(category:Int,elm:ElmClient,psa:PsaSession?,profile:PsaProfile?,protocol:String){
        check(dtcTargetSupported(mutable.value,category)){"A central selecionada não está disponível nesta conexão."}
        val primary=category==(profile?.category ?: mutable.value.category)
        if(primary && category==0){execute(Operation.ClearFaults,elm,psa,profile,protocol);return}
        stationary(elm,psa,profile,allowUnavailableForClear=true)
        check(psa!=null && profile!=null){"Sessão PSA indisponível para a central selecionada."}
        mutable.update{it.copy(operationStatus="Apagando falhas de ${vehicleModuleName(category)}…",rpmAt=0)}
        if(primary){clearRoutedDtc(psa.keepAlive=="3E00",psa::request)}else{
            check(profile.category==0 && protocol.startsWith("CAN")){"Conecte ao motor com um perfil PSA CAN compatível."}
            psa.withModule(category){module->
                val identified=module.identify(category) ?: kotlin.error("A central selecionada não foi identificada; apagamento não enviado.")
                check(identified.category==category){"A identificação não corresponde à central escolhida."}
                clearRoutedDtc(module.keepAlive=="3E00",module::request)
                mutable.update{invalidateDtcTarget(it,category,identified)}
            }
        }
        if(primary)mutable.update{invalidateDtcTarget(it,category)}
        dtcMonitor?.cleared(SystemClock.elapsedRealtime(),combinedDtcCodes(mutable.value))
        feedbackEvents.tryEmit(UiFeedbackEvent.DTC_CLEAR_CONFIRMED)
        mutable.update{it.copy(message="${vehicleModuleName(category)}: apagamento confirmado. Faça uma nova leitura para verificar as falhas presentes.",operationStatus="",pendingDtcAlert=null,dtcNotice=null)}
    }

    fun confirmLearningIgnitionOff() {
        val w=mutable.value.learning ?: return
        if(w.phase !in listOf("reset_acknowledged","ignition_off"))return
        if(mutable.value.connected){error("Desconecte o adaptador antes de confirmar a ignição desligada.");return}
        saveLearning(w.copy(phase="ignition_off",ignitionOffAt=System.currentTimeMillis(),offElapsed=SystemClock.elapsedRealtime()))
    }
    private fun saveLearning(w:LearningWorkflow){learningStore.save(w);mutable.update{it.copy(learning=w)}}
    fun readLearningAfter(){enqueue(Operation.ReadLearning)}
    private suspend fun learningValues(psa:PsaSession,profile:PsaProfile):Map<String,String> {
        val parameters=catalog.withLearning(profile).usable.filter{it.style=="learning"}.distinctBy{it.label}
        check(parameters.isNotEmpty()){"Este perfil não declara estados LEARN."}
        val readings=parameters.groupBy{it.command}.flatMap{(command,params)->
            val raw=psa.request(command,6000)
            params.map{p->p.label to (PsaDecoder.canonical(raw,command,allowPsaLocalIdFF=true)?.let{PsaDecoder.decode(p,it,SystemClock.elapsedRealtime())}?.display ?: "—")}
        }.toMap()
        check(readings.values.any{it!="—"}){"A ECU não retornou estados de aprendizado válidos."}
        return readings
    }
    fun runAction(action:PsaAction,confirmed:Boolean,oilValue:Int?=null){if(confirmed)enqueue(Operation.Run(action,oilValue))}
    fun stopAction(){stopRequested=true;mutable.update{it.copy(operationStatus="Solicitando parada…")}}
    private fun enqueue(operation:Operation) {
        if(mutable.value.activeProfile?.category==Tpms.CATEGORY){error("Os PIDs TPMS fornecidos incluem apenas leituras de pressão e temperatura.");return}
        if(!mutable.value.connected || mutable.value.demo || mutable.value.operationBusy){error("É necessária uma conexão real livre para esta operação.");return}
        stopRequested=false;mutable.update{it.copy(actionProgress=null,actionCompleted=false,operationBusy=true,dtcLoading=operation==Operation.ReadFaults || operation is Operation.ReadModuleFaults)};operations.trySend(operation)
    }
    private suspend fun stationary(elm:ElmClient,psa:PsaSession?,profile:PsaProfile?,allowUnavailableForClear:Boolean=false) {
        val unknown=if(profile==null) {
            val rpm=Obd.pid(elm.command("010C"),"0C")
            val speed=Obd.pid(elm.command("010D"),"0D")
            OperationPreconditions.stopped(rpm,speed,allowUnavailableForClear)
        }else {
            check(psa!=null){"Sessão da ECU indisponível."}
            val rpm=profile.usable.firstOrNull{it.label=="Revs"}
            val speed=profile.usable.firstOrNull{it.label=="Speed" || it.label=="AvgFrontWheels"}
            val fresh=mutableMapOf<String,Reading>()
            listOfNotNull(rpm,speed).map{it.command}.distinct().forEach{command->
                fresh.putAll(readGroup(psa,profile,command,profile.usable.filter{it.command==command}))
            }
            OperationPreconditions.stopped(rpm?.let{fresh[it.label]?.value},speed?.let{fresh[it.label]?.value},
                allowUnavailableForClear,requireRpm=rpm!=null,requireSpeed=speed!=null)
        }
        if(unknown && allowUnavailableForClear)trace("Apagamento: telemetria de parada incompleta; usuário confirmou veículo imobilizado, motor desligado e ignição ligada. A ECU deve autorizar o pedido.")
    }
    private suspend fun execute(operation:Operation,elm:ElmClient,psa:PsaSession?,profile:PsaProfile?,protocol:String) {
        when(operation) {
            is Operation.Terminal->{
                check(client===operation.connection){"A conexão mudou; envie novamente."}
                if(!TerminalPolicy.readOnly(operation.command)){check(operation.confirmed);stationary(elm,psa,profile)}
                mutable.update{it.copy(terminalLines=(it.terminalLines+"> ${operation.command}").takeLast(400))}
                val reply=if(operation.monitor)elm.monitorCan(3000)else if(operation.command.startsWith("AT") || psa==null)elm.command(operation.command,6000)else psa.request(operation.command,6000)
                mutable.update{it.copy(terminalLines=(it.terminalLines+reply.take(32768).lines().map{line->"< $line"}).takeLast(400))}
                if(!TerminalPolicy.readOnly(operation.command) && !operation.monitor){disconnectAfterAction=true;mutable.update{it.copy(message="Comando técnico enviado. Reconecte para restaurar o perfil de comunicação.")}}
            }

            Operation.ReadLearning->{
                val w=mutable.value.learning ?: kotlin.error("Nenhum acompanhamento em andamento.")
                check(psa!=null && profile!=null && profile.name==w.profile){"Reconecte à mesma central do reset."}
                check(w.canReconnect()){"Confirme ignição desligada e aguarde pelo menos 30 segundos. Depois religue e reconecte."}
                val after=learningValues(psa,profile)
                saveLearning(w.copy(phase="reread_confirmed",after=after))
                mutable.update{it.copy(message="Estados LEARN relidos e salvos. A confirmação de reset não comprova adaptação mecânica concluída.")}
            }
            is Operation.ReadModuleFaults->{check(operation.connection===elm){"A conexão mudou; consulte novamente a central escolhida."};readSelectedDtc(operation.category,elm,psa,profile)}
            is Operation.ClearModuleFaults->{check(operation.connection===elm){"A conexão mudou; confirme novamente o apagamento na central escolhida."};clearSelectedDtc(operation.category,elm,psa,profile,protocol)}
            Operation.ReadFaults->refreshFaults(elm,psa,profile)
            is Operation.Capture->{
                val values:List<ReportValue>
                val codes:List<String>
                if(operation.freeze) {
                    check(profile==null){"Freeze frame padrão exige o perfil OBD-II. Altere em Configurações → Conexão com o carro → Selecionar injeção / central."}
                    mutable.update{it.copy(operationStatus="Lendo dados gravados da falha…")}
                    val code=FreezeFrame.code(elm.command("020200",6000)) ?: kotlin.error("A ECU não disponibilizou um freeze frame padrão válido.")
                    check(code.isNotEmpty()){"A ECU não informou um freeze frame associado a uma falha."}
                    codes=listOf(code)
                    val supported=FreezeFrame.supported(elm.command("020000",6000))
                    values=metrics.filter{it.id.toInt(16)<=0x20 && (supported==null || it.id in supported)}.mapNotNull{m->FreezeFrame.value(elm.command("02${m.id}00",6000),m.id)?.takeIf{it.isFinite()}?.let{ReportValue(m.title,it,m.unit,System.currentTimeMillis(),0,"freeze_frame_query")}}
                }else {
                    mutable.update{it.copy(operationStatus="Atualizando falhas e leituras para o relatório…")}
                    execute(Operation.ReadFaults,elm,psa,profile,protocol)
                    if(profile!=null && psa!=null)profile.usable.filter{it.label in listOf("Revs","Speed","Coolant","Battery","TurboPress")}.groupBy{it.command}.forEach{(command,params)->readGroup(psa,profile,command,params)}
                    else metrics.filter{it.id in elm.supportedPids}.forEach{readGeneric(elm,it)}
                    val snapshot=mutable.value;val now=SystemClock.elapsedRealtime()
                    codes=snapshot.codes
                    values=(profile?.usable ?: genericParams.mapIndexed{index,p->p.copy(label=metrics[index].id)}).distinctBy{it.label}.mapNotNull{p->snapshot.readings[p.label]?.takeIf{now-it.time in 0..15000}?.let{r->r.value?.takeIf{it.isFinite()}?.let{ReportValue(parameterTitle(p),it,p.unit,r.acquiredAt,(now-r.time).coerceAtLeast(0),r.quality)}}}
                }
                val capture=WorkshopCapture(vehicle=operation.vehicle,profile=profile?.name ?: "OBD-II",stage=operation.stage,source=if(operation.freeze)"Freeze frame OBD-II • quadro 0"else"Leituras ao vivo",codes=codes,values=values,rawFaults=if(operation.freeze)emptyList()else mutable.value.faults)
                val described=withContext(Dispatchers.IO){describedCapture(capture)}
                val all=(listOf(described)+mutable.value.workshop).take(100)
                withContext(Dispatchers.IO){workshopStore.save(all)}
                mutable.update{it.copy(workshop=all,message="Captura salva no relatório para oficina.",operationStatus="")}
            }
            Operation.ClearFaults->{
                stationary(elm,psa,profile,allowUnavailableForClear=true)
                mutable.update{it.copy(operationStatus="Solicitando apagamento à ECU…",rpmAt=0)}
                val result=if(psa!=null)PsaOperations.clearPsa(psa,elm,psa.keepAlive=="3E00",protocol)else {
                    check(Obd.messages(elm.command("04",15000)).any{it.startsWith("44")}){"A ECU não confirmou o apagamento."}
                    "ECU confirmou o apagamento OBD-II. Os monitores de emissões também podem ter sido reiniciados."
                }
                feedbackEvents.tryEmit(UiFeedbackEvent.DTC_CLEAR_CONFIRMED)
                dtcMonitor?.cleared(SystemClock.elapsedRealtime(),mutable.value.modules.values.flatMap{m->m.faults.orEmpty().map{"${vehicleModuleName(m.category)} · ${it.fullCode}"}})
                mutable.update{it.copy(message=result,codes=emptyList(),faults=emptyList(),dtcRead=false,operationStatus="",pendingDtcAlert=null,dtcNotice=null)}
            }
            is Operation.Run->{
                check(psa!=null && profile!=null){"Escolha uma ECU PSA para testar atuadores."}
                check(operation.action in catalog.actions[profile.name].orEmpty()){"Rotina não pertence ao perfil ativo."}
                stationary(elm,psa,profile)
                mutable.update{it.copy(actionRunning=true,rpmAt=0,operationStatus=operation.action.name,actionProgress=null,actionCompleted=false)}
                if(operation.action.condition==3)saveLearning(LearningWorkflow(profile.name,operation.action.name,learningValues(psa,profile)))
                val message=PsaOperations.runWithProgress(operation.action,psa,operation.oilValue,{stopRequested},onFraction={fraction->mutable.update{it.copy(actionProgress=fraction)}}){status->mutable.update{it.copy(operationStatus=status)}}
                if(operation.action.condition==3)mutable.value.learning?.let{saveLearning(it.copy(phase="reset_acknowledged",acknowledgedAt=System.currentTimeMillis()))}
                mutable.update{it.copy(message=message,operationStatus="",actionProgress=1f,actionCompleted=true)}
                if(operation.action.poll=="GEAROILWRITEAM6" || operation.action.condition==3)disconnectAfterAction=true
            }
        }
    }
    private fun rememberPanelSnapshot319(){
        val s=mutable.value;if(!s.connected || s.demo)return
        val now=SystemClock.elapsedRealtime();val shown=panelParameters(s).mapNotNull{p->s.readings[p.label]?.takeIf{ReadingFreshness.fresh(p.label,it.time,now)}?.let{p.label to br.com.frenchdiag.ui.displayReading(p,panelRelativePressure(p,it,s,now),s)}}.toMap()
        if(shown.isNotEmpty())mutable.update{it.copy(lastPanelValues=shown,lastPanelAt=System.currentTimeMillis(),lastPanelProfile=s.activeProfile?.name ?: s.selectedProfile)}
    }
    fun stop(cancelAuto:Boolean=true,userRequested:Boolean=true) {
        rememberPanelSnapshot319()
        if(userRequested)manuallyStopped=true
        lossWatch.reset();lossSoundJob?.cancel();voiceJob?.cancel();triggerEngine.reset()
        finishTrip("Conexão encerrada")
        if(cancelAuto)autoJob?.cancel()
        autoGate.suppress()
        if(mutable.value.actionRunning){stopRequested=true;disconnectAfterAction=true;mutable.update{it.copy(status="Encerrando teste antes de desconectar…")};return}
        val snapshot=mutable.value
        alarmRecorder.update(snapshot.activeProfile?.name ?: snapshot.selectedProfile,snapshot.demo,emptyMap(),emptyMap(),emptyMap(),false,SystemClock.elapsedRealtime(),System.currentTimeMillis())
        mutable.update{it.copy(alarmEvents=alarmRecorder.events)};historyWrites.trySend(alarmRecorder.events)
        epoch++;job?.cancel();job=null;client?.close();client=null;dtcMonitor=null;stopRequested=true
        while(operations.tryReceive().isSuccess){}
        sessions.finish()
        mutable.update{it.copy(recording=if(it.autoRecording)false else it.recording,autoRecording=false,connected=false,connecting=false,reconnecting=false,reconnectAttempt=0,lastTelemetryAt=0,ecuLastValidAt=0,pendingDtcAlert=null,dtcNotice=null,transmissionAutomatic=false,activeProfile=AutomaticTransmission.withoutOptionalSelector(it.activeProfile),demo=false,status="Pronto para conectar",values=emptyMap(),readings=emptyMap(),rpmAt=0,rpmHistory=emptyList(),lastUpdate="—",dtcLoading=false,operationBusy=false,actionRunning=false)}
        viewModelScope.launch{refreshSessions()}
    }
    suspend fun refreshSessions(){val rows=withContext(Dispatchers.IO){sessions.list()};mutable.update{it.copy(sessions=rows)}}
    val activeSessionName:String? get()=sessions.current?.name
    suspend fun identifySession(name:String,title:String,note:String){withContext(Dispatchers.IO){sessions.identify(name,title,note)};refreshSessions()}
    suspend fun exportSessions(names:List<String>):File=withContext(Dispatchers.IO){sessions.exportArchive(names,File(getApplication<Application>().cacheDir,"exports"))}
    fun openStats(name:String){mutable.update{it.copy(statsName=name)};loadHistory(0,null,null,null)}
    private var historyJob:Job?=null
    fun loadHistory(offset:Long,from:Long?,to:Long?,compare:String?) {
        historyJob?.cancel()
        val name=mutable.value.statsName
        historyJob=viewModelScope.launch{mutable.update{it.copy(historyBusy=true)}
            try {
                val data=withContext(Dispatchers.IO){Triple(sessions.stats(name,from,to),sessions.page(name,offset,200,from,to),compare?.let{sessions.stats(it,from,to)}.orEmpty())}
                mutable.update{it.copy(stats=data.first,historyRows=data.second.rows,historyOffset=offset,historyNextOffset=data.second.nextOffset,historyHasMore=data.second.hasMore,comparison=data.third,historyBusy=false)}
            }catch(e:CancellationException){throw e}catch(e:Exception){mutable.update{it.copy(historyBusy=false)};error(e.message ?: "Não foi possível ler a sessão.",e)}
        }
    }
    fun closeStats(){historyJob?.cancel();mutable.update{it.copy(statsName="",stats=emptyList(),historyRows=emptyList(),comparison=emptyList(),historyBusy=false)}}
    fun deleteSessions(names:List<String>){viewModelScope.launch{try{withContext(Dispatchers.IO){sessions.deleteAll(names)};refreshSessions()}catch(e:Exception){error(e.message ?: "Não foi possível excluir os registros.",e)}}}
    fun deleteSession(name:String){viewModelScope.launch{try{withContext(Dispatchers.IO){sessions.delete(name)};refreshSessions()}catch(e:Exception){error(e.message ?: "Não foi possível excluir.",e)}}}
    suspend fun importSession(input:java.io.InputStream){
        try{withContext(Dispatchers.IO){sessions.importStream(input)};refreshSessions();mutable.update{it.copy(message="Registro importado. Original preservado.")}}
        catch(e:Exception){error(e.message ?: "Importação inválida.",e)}
    }
    fun importSession(text:String){viewModelScope.launch{try{withContext(Dispatchers.IO){sessions.importText(text)};refreshSessions();mutable.update{it.copy(message="Registro importado.")}}catch(e:Exception){error(e.message ?: "Importação inválida.",e)}}}
    suspend fun exportCsv(name:String?=null):File=withContext(Dispatchers.IO) {
        val source=name?.let{sessions.file(it)} ?: sessions.current ?: sessions.list().firstOrNull()?.let{sessions.file(it.name)} ?: kotlin.error("Nenhuma sessão disponível.")
        val directory=File(getApplication<Application>().cacheDir,"exports").apply{mkdirs()}
        sessions.snapshot(source.name,directory)
    }
    private suspend fun <T> withLogSnapshot320(name:String,block:(File)->T):T=withContext(Dispatchers.IO){
        val directory=File(getApplication<Application>().cacheDir,"analysis320/"+java.util.UUID.randomUUID().toString());val file=sessions.snapshot(name,directory)
        try{block(file)}finally{directory.deleteRecursively()}
    }
    suspend fun logCatalog(name:String):LogCatalog320=withLogSnapshot320(name,::logCatalog320)
    suspend fun logSeries(name:String,channels:List<LogChannel320>,from:Long,to:Long):List<LogSeries320> = withLogSnapshot320(name){logSeries320(it,channels,from,to)}
    suspend fun exportWide(name:String,excel:Boolean):File=withLogSnapshot320(name){exportWide320(it,File(getApplication<Application>().cacheDir,"exports"),excel)}
    suspend fun exportTerminal():File=withContext(Dispatchers.IO){File(getApplication<Application>().cacheDir,"terminal-${System.currentTimeMillis()}.txt").also{it.writeText("FrenchDiag · ${mutable.value.selectedProfile}\n"+mutable.value.terminalLines.joinToString("\n"))}}
    suspend fun exportOriginal(name:String):File=withContext(Dispatchers.IO){sessions.exportOriginal(name,File(getApplication<Application>().cacheDir,"exports"))}
    fun exportTrace():File {
        val directory=File(getApplication<Application>().cacheDir,"exports").apply{mkdirs()}
        return File(directory,"FrenchDiag-comunicacao.txt").apply{writeText(mutable.value.trace.joinToString("\n"))}
    }
    override fun onCleared(){prefs.unregisterOnSharedPreferenceChangeListener(experienceListener);locationListener?.let{getApplication<Application>().getSystemService(android.location.LocationManager::class.java)?.removeUpdates(it)};client?.close();super.onCleared()}
}
