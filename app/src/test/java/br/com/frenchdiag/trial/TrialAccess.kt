package br.com.frenchdiag.trial

import android.app.Application
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import br.com.frenchdiag.BuildConfig
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.URL
import javax.net.ssl.HttpsURLConnection

fun interface TrustedClock {suspend fun now():Long}
class NetworkTrustedClock:TrustedClock {
    override suspend fun now():Long=withContext(Dispatchers.IO) {
        for(base in listOf("https://www.google.com/generate_204","https://connectivitycheck.gstatic.com/generate_204")) {
            currentCoroutineContext().ensureActive()
            var connection:HttpsURLConnection?=null
            try {
                val begin=SystemClock.elapsedRealtime()
                connection=URL(base+"?trial_time="+java.util.UUID.randomUUID()).openConnection() as HttpsURLConnection
                connection.connectTimeout=6000;connection.readTimeout=6000;connection.useCaches=false
                connection.instanceFollowRedirects=false;connection.setRequestProperty("Cache-Control","no-cache, no-store")
                val status=connection.responseCode
                val date=connection.getHeaderFieldDate("Date",0)
                if(status in 200..299 && date>0)return@withContext date+(SystemClock.elapsedRealtime()-begin)+1000
            }catch(e:CancellationException){throw e}catch(_:Exception){}finally{connection?.disconnect()}
        }
        throw java.io.IOException("Trusted network time unavailable")
    }
}

enum class TrialPhase {CHECKING,ACTIVE,NEEDS_NETWORK,EXPIRED,INVALID_TIME}
data class TrialState(val phase:TrialPhase,val expiresAt:Long,val message:String)
private data class Anchor(val epoch:Long,val elapsed:Long,val boot:Int)

/** Signed license deadline. Wall-clock changes cannot extend an already verified same-boot session. */
class TrialAccess(
    private val app:Application,
    private val clock:TrustedClock=NetworkTrustedClock(),
    var issuedAt:Long=br.com.frenchdiag.trial.LegacyAccessFixture.ISSUED,
    var expiresAt:Long=br.com.frenchdiag.trial.LegacyAccessFixture.EXPIRES,
    private val elapsed:()->Long={SystemClock.elapsedRealtime()},
    private val boot:()->Int={if(Build.VERSION.SDK_INT>=24)runCatching{Settings.Global.getInt(app.contentResolver,Settings.Global.BOOT_COUNT,-1)}.getOrDefault(-1)else -1}
) {
    private val prefs=app.getSharedPreferences("trial_clock",0)
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val mutable=MutableStateFlow(TrialState(TrialPhase.CHECKING,expiresAt,"Verificando a validade do teste…"))
    val state=mutable.asStateFlow()
    private var anchor:Anchor?=null
    private var checking:Job?=null
    private var watcher:Job?=null
    private var started=false
    private var permanentlyExpired=false
    val authorized:Boolean get()=trustedNow()?.let{it>=issuedAt-300000 && it<expiresAt}==true && !permanentlyExpired
    private fun trustedNow():Long? {
        val a=anchor ?: return null;val delta=elapsed()-a.elapsed
        if(delta<0 || boot()!=a.boot)return null
        return a.epoch+delta
    }
    fun configure(issued:Long,expires:Long) {
        require(issued>0 && expires>issued && expires-issued<=86400000L)
        if(issuedAt==issued && expiresAt==expires){start();return}
        checking?.cancel();watcher?.cancel();checking=null;watcher=null
        started=false;permanentlyExpired=false;anchor=null
        issuedAt=issued;expiresAt=expires
        mutable.value=TrialState(TrialPhase.CHECKING,expiresAt,"Verificando a validade do teste…")
        start()
    }
    fun start(){
        if(started)return;started=true
        if(prefs.getLong("deadline",0)==expiresAt && prefs.getBoolean("expired",false)){expire();return}
        val currentBoot=boot()
        if(currentBoot>=0 && prefs.getLong("deadline",0)==expiresAt && prefs.getInt("boot",-2)==currentBoot) {
            val cached=Anchor(prefs.getLong("epoch",0),prefs.getLong("elapsed",Long.MAX_VALUE),currentBoot)
            if(cached.epoch>=issuedAt-300000 && elapsed()>=cached.elapsed){anchor=cached;tick();if(authorized){watch();return};if(permanentlyExpired)return}
        }
        verify()
    }
    fun verify(){
        if(permanentlyExpired){expire();return}
        if(checking?.isActive==true)return
        checking=scope.launch {
            mutable.value=TrialState(TrialPhase.CHECKING,expiresAt,"Verificando a validade do teste…")
            try {
                val server=clock.now()
                val previous=if(prefs.getLong("deadline",0)==expiresAt)prefs.getLong("epoch",0)else 0
                if(server<issuedAt-300000 || server<previous-1000){anchor=null;mutable.value=TrialState(TrialPhase.INVALID_TIME,expiresAt,"Não foi possível confirmar um horário válido. Verifique sua conexão e tente novamente.");return@launch}
                anchor=Anchor(server,elapsed(),boot())
                prefs.edit().putLong("deadline",expiresAt).putLong("epoch",server).putLong("elapsed",elapsed()).putInt("boot",boot()).apply()
                tick();if(authorized)watch()
            }catch(e:CancellationException){throw e}catch(_:Exception){
                anchor=null;mutable.value=TrialState(TrialPhase.NEEDS_NETWORK,expiresAt,"Conecte o celular à internet para validar esta versão de teste.")
            }
        }
    }
    private fun watch(){if(watcher?.isActive==true)return;watcher=scope.launch{while(isActive){tick();if(!authorized)break;delay(500)}}}
    private fun tick(){
        val now=trustedNow()
        when {
            now==null -> {anchor=null;mutable.value=TrialState(TrialPhase.NEEDS_NETWORK,expiresAt,"Conecte o celular à internet para validar esta versão de teste.")}
            now>=expiresAt -> expire()
            now<issuedAt-300000 -> {anchor=null;mutable.value=TrialState(TrialPhase.INVALID_TIME,expiresAt,"Não foi possível confirmar um horário válido. Verifique sua conexão e tente novamente.")}
            else -> mutable.value=TrialState(TrialPhase.ACTIVE,expiresAt,"Versão de teste válida")
        }
    }
    private fun expire(){permanentlyExpired=true;anchor=null;prefs.edit().putLong("deadline",expiresAt).putBoolean("expired",true).apply();mutable.value=TrialState(TrialPhase.EXPIRED,expiresAt,"Sua liberação expirou. Solicite uma renovação ao responsável pelo teste.")}
    fun close(){scope.cancel()}
}
