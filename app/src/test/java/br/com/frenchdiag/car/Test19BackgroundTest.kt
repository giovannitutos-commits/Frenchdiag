package br.com.frenchdiag.car
import br.com.frenchdiag.FrenchDiagApplication
import kotlinx.coroutines.Job
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(application=CarTestApplication::class,sdk=[34])
class Test19BackgroundTest {
 @Test fun endingProjectedSessionKeepsFeedbackUntilBackgroundSessionAlsoEnds(){
  val runtime=CarRuntime(RuntimeEnvironment.getApplication() as FrenchDiagApplication)
  val field=CarRuntime::class.java.getDeclaredField("feedback").apply{isAccessible=true}
  val car=Any()
  try {
   runtime.backgroundStarted();runtime.autoStarted(car)
   val monitor=field.get(runtime) as Job;assertTrue(monitor.isActive)
   runtime.autoStopped(car)
   assertSame(monitor,field.get(runtime));assertTrue(monitor.isActive)
   runtime.backgroundStopped();assertFalse(monitor.isActive);assertNull(field.get(runtime))
  }finally{runtime.close()}
 }
}
