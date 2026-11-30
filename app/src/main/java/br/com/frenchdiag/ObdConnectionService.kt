package br.com.frenchdiag

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.os.*
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import br.com.frenchdiag.ui.dockDtcCount321
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

/** Owns the lifetime of the shared OBD socket while the phone UI is hidden. */
class ObdConnectionService:Service() {
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private var finishing=false
    private var wake:PowerManager.WakeLock?=null
    private val runtime get()=(application as FrenchDiagApplication).carRuntime
    override fun onBind(intent:Intent?)=null
    override fun onCreate() {
        super.onCreate()
        if(Build.VERSION.SDK_INT>=26)getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CHANNEL,"Conexão OBD2",NotificationManager.IMPORTANCE_LOW))
        enterForeground()
        wake=(getSystemService(POWER_SERVICE) as PowerManager).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"FrenchDiag:OBD").apply {setReferenceCounted(false);acquire()}
        runtime.backgroundStarted()
        scope.launch {runtime.model.state.map{Triple(it.connected,it.connecting,it.reconnecting) to (Triple(it.status,dockDtcCount321(it),it.recording))}.distinctUntilChanged().collect {(s,_)->
            if(!s.first && !s.second && !s.third){finishing=true;stopSelf();return@collect}
            if(Build.VERSION.SDK_INT<33 || ContextCompat.checkSelfPermission(this@ObdConnectionService,android.Manifest.permission.POST_NOTIFICATIONS)==android.content.pm.PackageManager.PERMISSION_GRANTED)
                getSystemService(NotificationManager::class.java).notify(41,notification())
        }}
    }
    /** Location type is added only when the permission exists, so trip GPS keeps running with the screen off. */
    private fun enterForeground() {
        if(Build.VERSION.SDK_INT<29){ServiceCompat.startForeground(this,41,notification(),0);return}
        val base=ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
        val withLocation=ContextCompat.checkSelfPermission(this,android.Manifest.permission.ACCESS_FINE_LOCATION)==android.content.pm.PackageManager.PERMISSION_GRANTED
        try{ServiceCompat.startForeground(this,41,notification(),if(withLocation)base or ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else base)}
        catch(e:Exception){if(withLocation)ServiceCompat.startForeground(this,41,notification(),base) else throw e}
    }
    private fun notification():Notification {
        val open=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val stop=PendingIntent.getService(this,1,Intent(this,ObdConnectionService::class.java).setAction(STOP),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val state = runtime.model.state.value
        val recording = state.recording
        val count = dockDtcCount321(state)
        val faults = PendingIntent.getActivity(
            this, 2,
            Intent(this, MainActivity::class.java).setAction(MainActivity.OPEN_DTC)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val builder = NotificationCompat.Builder(this,CHANNEL)
            .setSmallIcon(if (count > 0) R.drawable.ic_status_dtc else if(recording) R.drawable.ic_status_recording else android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle(if(recording)"FrenchDiag · gravando CSV"else if(state.reconnecting)"FrenchDiag · reconectando"else"FrenchDiag · OBD2 ativo").setContentText(if(runtime.model.state.value.reconnecting)runtime.model.state.value.status else "Leituras e alarmes continuam em segundo plano")
            .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true).setSilent(true)
        if (count > 0) {
            builder.setContentText(if (count == 1) "1 código de falha detectado" else "$count códigos de falha detectados")
                .addAction(R.drawable.ic_status_dtc, "Ver falhas", faults)
        }
        return builder.addAction(android.R.drawable.ic_menu_close_clear_cancel,"Desconectar",stop).build()
    }
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
        if(intent?.action==STOP){finishing=true;runtime.model.stop();stopSelf()}
        else try{enterForeground()}catch(_:Exception){}
        return START_NOT_STICKY
    }
    override fun onDestroy(){scope.cancel();wake?.let{if(it.isHeld)it.release()};if(!finishing)runtime.model.stop();runtime.backgroundStopped();super.onDestroy()}
    companion object {
        private const val CHANNEL="obd_session"
        private const val STOP="br.com.frenchdiag.STOP_OBD"
        fun start(context:Context){ContextCompat.startForegroundService(context,Intent(context,ObdConnectionService::class.java))}
    }
}
