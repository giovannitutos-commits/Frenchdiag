package br.com.frenchdiag.ui

import android.content.Context
import android.media.*
import android.os.Build
import android.speech.tts.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.resume

/** One utterance at a time; ducking is requested and abandoned, never a permanent volume edit. */
object VoiceAlerts320 {
 private val mutex=Mutex()
 suspend fun speak(context:Context,message:String,duck:Boolean){mutex.withLock{withContext(Dispatchers.Main){
  var tts:TextToSpeech?=null;val audio=context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
  var focus:AudioFocusRequest?=null;val listener=AudioManager.OnAudioFocusChangeListener{change->if(change<0)tts?.stop()}
  try{
   val ready=withTimeoutOrNull(5000){suspendCancellableCoroutine<Boolean>{c->tts=TextToSpeech(context.applicationContext){status->if(c.isActive)c.resume(status==TextToSpeech.SUCCESS)}}} ?: false
   if(!ready)return@withContext
   val engine=tts ?: return@withContext;engine.language=java.util.Locale("pt","BR");engine.setSpeechRate(.95f)
   val attributes=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build();engine.setAudioAttributes(attributes)
   if(duck){val granted=if(Build.VERSION.SDK_INT>=26){focus=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(attributes).setOnAudioFocusChangeListener(listener).build();audio?.requestAudioFocus(focus!!)}else{@Suppress("DEPRECATION") audio?.requestAudioFocus(listener,AudioManager.STREAM_MUSIC,AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)};if(granted!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED)return@withContext}
   withTimeoutOrNull(12000){suspendCancellableCoroutine<Unit>{c->
    engine.setOnUtteranceProgressListener(object:UtteranceProgressListener(){override fun onStart(id:String?){};override fun onStop(id:String?,interrupted:Boolean){if(c.isActive)c.resume(Unit)};override fun onDone(id:String?){if(c.isActive)c.resume(Unit)};@Deprecated("API") override fun onError(id:String?){if(c.isActive)c.resume(Unit)}})
    if(engine.speak(message.take(400),TextToSpeech.QUEUE_FLUSH,null,"alarm320")==TextToSpeech.ERROR && c.isActive)c.resume(Unit)
    c.invokeOnCancellation{engine.stop()}
   }}
  }finally{tts?.stop();tts?.shutdown();if(duck){if(Build.VERSION.SDK_INT>=26)focus?.let{audio?.abandonAudioFocusRequest(it)}else{@Suppress("DEPRECATION") audio?.abandonAudioFocus(listener)}}}
 }}}
}
