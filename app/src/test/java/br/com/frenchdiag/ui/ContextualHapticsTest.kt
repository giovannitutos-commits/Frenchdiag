package br.com.frenchdiag.ui
import android.content.Context
import android.os.Vibrator
import android.os.VibrationEffect
import android.provider.Settings
import br.com.frenchdiag.data.UiFeedbackEvent
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class ContextualHapticsTest {
 @Test fun systemAndAppOptOutBothSuppressContextualVibration(){
  val app=RuntimeEnvironment.getApplication();val v=app.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
  val shadow=Shadows.shadowOf(v);shadow.setHasVibrator(true)
  Settings.System.putInt(app.contentResolver,Settings.System.HAPTIC_FEEDBACK_ENABLED,0)
  ContextualHaptics.play(app,UiFeedbackEvent.BLUETOOTH_READY);assertFalse(shadow.isVibrating)
  Settings.System.putInt(app.contentResolver,Settings.System.HAPTIC_FEEDBACK_ENABLED,1)
  app.getSharedPreferences("contextual_haptics",0).edit().putBoolean("enabled",false).commit()
  ContextualHaptics.play(app,UiFeedbackEvent.DTC_CLEAR_CONFIRMED);assertFalse(shadow.isVibrating)
 }
 @Test fun connectionAndConfirmedClearUseDifferentEffects(){
  val app=RuntimeEnvironment.getApplication();val v=app.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
  val shadow=Shadows.shadowOf(v);shadow.setHasVibrator(true)
  Settings.System.putInt(app.contentResolver,Settings.System.HAPTIC_FEEDBACK_ENABLED,1)
  app.getSharedPreferences("contextual_haptics",0).edit().putBoolean("enabled",true).commit()
  ContextualHaptics.play(app,UiFeedbackEvent.BLUETOOTH_READY);assertTrue(shadow.isVibrating);assertNotNull(shadow.pattern);assertEquals(-1,shadow.repeat)
  v.cancel()
  ContextualHaptics.play(app,UiFeedbackEvent.DTC_CLEAR_CONFIRMED);assertEquals(VibrationEffect.EFFECT_CLICK,shadow.effectId)
 }
}
