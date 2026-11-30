package br.com.frenchdiag.ui

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import br.com.frenchdiag.R
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlin.coroutines.resume

data class BundledTone(val id:String,val label:String,val resource:Int)
val bundledTones=listOf(BundledTone("builtin:soft","Suave",R.raw.alarm_soft),BundledTone("builtin:double","Duplo",R.raw.alarm_double),BundledTone("builtin:triple","Triplo",R.raw.alarm_triple),BundledTone("builtin:c4service","Service C4",R.raw.alarm_c4_service),BundledTone("builtin:ds3service","Service DS3",R.raw.alarm_ds3_double))

object AlarmFeedback {
    private val lock=Mutex()
    @Suppress("DEPRECATION") private fun vibrator(context:Context)=context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    @Suppress("DEPRECATION") fun vibrate(context:Context) {
        val v=vibrator(context) ?: return
        if(!v.hasVibrator())return
        val pattern=longArrayOf(0,170,90,170,90,280)
        if(Build.VERSION.SDK_INT>=26)v.vibrate(VibrationEffect.createWaveform(pattern,-1))else v.vibrate(pattern,-1)
    }
    suspend fun play(context:Context,sound:Boolean,vibration:Boolean,uri:String="",volume:Float=1f,queued:Boolean=false) {
        if(queued)lock.lock()else if(!lock.tryLock())return
        try {
            if(vibration)vibrate(context)
            if(sound) {
                if(uri.isBlank())ServiceChime.play(volume)
                else if(!playFile(context,uri,volume))ServiceChime.play(volume)
            }else if(vibration)delay(850)
        }finally{if(vibration)vibrator(context)?.cancel();lock.unlock()}
    }
    private suspend fun playFile(context:Context,uri:String,volume:Float):Boolean {
        val player=MediaPlayer()
        return try {
            withTimeout(6000) {
                player.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                val resource=bundledTones.firstOrNull{it.id==uri}?.resource
                val source=if(resource!=null)Uri.parse("android.resource://${context.packageName}/$resource")else Uri.parse(uri)
                player.setDataSource(context,source)
                val prepared=suspendCancellableCoroutine<Boolean>{c->
                    player.setOnPreparedListener{if(c.isActive)c.resume(true)}
                    player.setOnErrorListener{_,_,_->if(c.isActive)c.resume(false);true}
                    player.prepareAsync()
                }
                if(!prepared)return@withTimeout false
                player.setVolume(volume.coerceIn(0f,1f),volume.coerceIn(0f,1f));player.start();val start=android.os.SystemClock.elapsedRealtime()
                while(player.isPlaying && android.os.SystemClock.elapsedRealtime()-start<3000)delay(50)
                true
            }
        }catch(e:CancellationException){throw e}catch(_:Exception){false}finally{player.release()}
    }
}

/** Service chimes and synthesized alternatives, shared by parameter and DTC alarms. */
@OptIn(ExperimentalLayoutApi::class)
@Composable fun SoundPicker(uri:String,onChange:(String)->Unit) {
    val context=LocalContext.current
    val previewScope=rememberCoroutineScope()
    var previewJob by remember{mutableStateOf<Job?>(null)}
    fun selectSound(value:String){onChange(value);previewJob?.cancel();previewJob=previewScope.launch{AlarmFeedback.play(context,true,false,value,queued=true)}}
    var error by remember{mutableStateOf<String?>(null)}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){selected->
        if(selected!=null)try {
            context.contentResolver.takePersistableUriPermission(selected,Intent.FLAG_GRANT_READ_URI_PERMISSION)
            selectSound(selected.toString());error=null
        }catch(_:Exception){error="Não foi possível manter o acesso ao áudio. Escolha outro arquivo."}
    }
    Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Text("Som do alerta",style=MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            ExpressiveFilterChip(uri.isBlank(),{selectSound("")},label={Text("Bip atual")})
            bundledTones.forEach{tone->ExpressiveFilterChip(uri==tone.id,{selectSound(tone.id)},label={Text(tone.label)})}
            ExpressiveFilterChip(uri.isNotBlank() && !uri.startsWith("builtin:"),{picker.launch(arrayOf("audio/*"))},label={Text("Meu áudio")})
        }
        if(uri.isNotBlank() && !uri.startsWith("builtin:"))TextButton(onClick={picker.launch(arrayOf("audio/*"))}){Text("Trocar arquivo de áudio")}
        Text("Arquivo pessoal: reprodução de até 3 s. Usa o volume de mídia.",style=MaterialTheme.typography.labelSmall)
        error?.let{Text(it,color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)}
    }
}
