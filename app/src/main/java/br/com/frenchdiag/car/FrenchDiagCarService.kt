package br.com.frenchdiag.car

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.car.app.CarAppService
import androidx.car.app.Session
import androidx.car.app.SessionInfo
import androidx.car.app.validation.HostValidator
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import br.com.frenchdiag.BuildConfig
import br.com.frenchdiag.FrenchDiagApplication
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.R
import br.com.frenchdiag.data.AppText

/** Experimental connected-device display. No navigation/media masquerading; publication is unvalidated. */
class FrenchDiagCarService:CarAppService() {
    private val owners=mutableSetOf<Any>()
    private val runtime get()=(application as FrenchDiagApplication).carRuntime
    override fun createHostValidator():HostValidator {
        // Explicitly restricted to the separately installed development/test package,
        // including its non-debuggable release build. Production keeps its allowlist.
        if(BuildConfig.APPLICATION_ID=="br.com.frenchdiag.teste")return HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
        return HostValidator.Builder(this).addAllowedHosts(androidx.car.app.R.array.hosts_allowlist_sample).build()
    }
    override fun onCreateSession():Session=FrenchDiagCarSession(runtime,{owner->attach(owner)},{owner->detach(owner)})
    override fun onCreateSession(sessionInfo:SessionInfo):Session=onCreateSession()
    private fun attach(owner:Any):String? {
        return try {
            val manager=getSystemService(NotificationManager::class.java)
            if(Build.VERSION.SDK_INT>=26)manager.createNotificationChannel(NotificationChannel("android_auto",AppText.text("Conexão Android Auto"),NotificationManager.IMPORTANCE_LOW))
            val open=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val notification=NotificationCompat.Builder(this,"android_auto").setSmallIcon(R.drawable.car_gauge)
                .setContentTitle("FrenchDiag").setContentText(AppText.text("Leituras do OBD disponíveis no Android Auto"))
                .setContentIntent(open).setOngoing(true).setCategory(Notification.CATEGORY_SERVICE).build()
            ServiceCompat.startForeground(this,4001,notification,if(Build.VERSION.SDK_INT>=29)ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE else 0)
            owners.add(owner);runtime.autoStarted(owner);null
        }catch(e:RuntimeException){AppText.text("Não foi possível manter a conexão em segundo plano. Abra o aplicativo no celular.")+" "+e.javaClass.simpleName}
    }
    private fun detach(owner:Any){owners.remove(owner);runtime.autoStopped(owner);if(owners.isEmpty())ServiceCompat.stopForeground(this,ServiceCompat.STOP_FOREGROUND_REMOVE)}
    override fun onDestroy(){owners.toList().forEach{detach(it)};super.onDestroy()}
}
