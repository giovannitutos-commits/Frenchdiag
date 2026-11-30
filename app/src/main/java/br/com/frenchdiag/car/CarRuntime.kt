package br.com.frenchdiag.car

import android.app.Application
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import br.com.frenchdiag.data.*
import br.com.frenchdiag.ui.AlarmFeedback
import android.os.SystemClock
import kotlinx.coroutines.*

/** One model/socket shared by the phone activity and all projected sessions. Main thread only. */
class CarRuntime(private val app:Application):ViewModelStoreOwner {
    override val viewModelStore=ViewModelStore()
    private val modelLazy=lazy {ViewModelProvider(this,ViewModelProvider.AndroidViewModelFactory(app))[DashboardModel::class.java]}
    val model:DashboardModel get()=modelLazy.value
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private var feedback:Job?=null
    var activeAlarms:Set<String> = emptySet()
        private set
    private var backgroundSession=false
    fun backgroundStarted(){backgroundSession=true;handler.removeCallbacks(idle);ensureFeedback()}
    fun backgroundStopped(){backgroundSession=false;if(cars.isEmpty()){feedback?.cancel();feedback=null};scheduleIdle()}
    private val phones=mutableSetOf<Any>()
    private val cars=mutableSetOf<Any>()
    private val visible=mutableMapOf<Any,Set<String>>()
    private val handler=Handler(Looper.getMainLooper())
    private val idle=Runnable{if(phones.isEmpty() && cars.isEmpty() && !backgroundSession)model.onAppBackgrounded()}
    val phoneVisible get()=phones.isNotEmpty()
    val carActive get()=cars.isNotEmpty()
    var hostInfo:String=""
        internal set
    fun phoneStarted(owner:Any){handler.removeCallbacks(idle);phones.add(owner);model.onAppOpened()}
    fun phoneStopped(owner:Any){phones.remove(owner);scheduleIdle()}
    fun autoStarted(owner:Any){handler.removeCallbacks(idle);cars.add(owner);model.onAppOpened();ensureFeedback()}
    fun autoStopped(owner:Any){cars.remove(owner);visible.remove(owner);syncVisible();if(cars.isEmpty() && !backgroundSession){feedback?.cancel();feedback=null;activeAlarms=emptySet()};scheduleIdle()}
    fun setVisible(owner:Any,labels:Set<String>){if(labels.isEmpty())visible.remove(owner)else visible[owner]=labels;syncVisible()}
    private fun syncVisible(){model.setCarParametersVisible(visible.values.flatten().toSet())}
    private fun scheduleIdle(){handler.removeCallbacks(idle);if(phones.isEmpty() && cars.isEmpty() && !backgroundSession)handler.postDelayed(idle,700)}
    private fun ensureFeedback(){
        if(feedback?.isActive==true)return
        feedback=scope.launch {
            val latched=mutableSetOf<String>();val lastSound=mutableMapOf<String,Long>()
            var parameterSound:Job?=null;var dtcSound:Job?=null;var fingerprint=""
            try {while(isActive) {
                val s=model.state.value;val now=SystemClock.elapsedRealtime()
                val nextFingerprint="${s.activeProfile?.name ?: s.selectedProfile}:${s.panel.alarms}"
                if(nextFingerprint!=fingerprint){latched.clear();lastSound.clear();fingerprint=nextFingerprint}
                val next=s.panel.alarms.filter{(key,rule)->AlarmEvaluator.active(rule,s.readings[key],s.connected,now,key in latched,key)}.keys
                latched.retainAll(next);latched.addAll(next);activeAlarms=next.filter{s.panel.alarms[it]?.visual==true}.toSet();lastSound.keys.retainAll(next)
                if(phoneVisible || !s.connected){parameterSound?.cancel();dtcSound?.cancel();lastSound.clear()}
                else {
                    if(next.isEmpty())parameterSound?.cancel()
                    val audible=next.filter{key->val rule=s.panel.alarms.getValue(key);(rule.sound || rule.vibration) && (lastSound[key]?.let{now-it>=rule.repeatSeconds*1000L} ?: true)}
                    if(audible.isNotEmpty() && parameterSound?.isActive!=true){
                        audible.forEach{lastSound[it]=now};val rules=audible.map{s.panel.alarms.getValue(it)}
                        parameterSound=launch{AlarmFeedback.play(app,rules.any{it.sound},rules.any{it.vibration},rules.firstOrNull{it.sound}?.soundUri.orEmpty())}
                    }
                    val event=s.pendingDtcAlert;val config=s.dtcSettings
                    if(event!=null && config.monitor && now-event.at in 0..15000 && dtcSound?.isActive!=true && model.consumeDtcAlert(event.id))dtcSound=launch{AlarmFeedback.play(app,config.sound,config.vibration,config.tone,config.volume,queued=true)}
                }
                delay(500)
            }}finally{parameterSound?.cancel();dtcSound?.cancel();activeAlarms=emptySet()}
        }
    }
    fun close(){handler.removeCallbacks(idle);phones.clear();cars.clear();visible.clear();scope.cancel();if(modelLazy.isInitialized())model.onAppBackgrounded();viewModelStore.clear()}
}
