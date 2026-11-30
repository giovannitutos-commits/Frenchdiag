package br.com.frenchdiag.ui
import br.com.frenchdiag.MainActivity
import br.com.frenchdiag.R
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[31],qualifiers="night")
class StartupTheme336Test {
 @Test fun explicitAppThemeSelectsMatchingNativeLaunchIconEvenWhenSystemIsDark(){
  val app=RuntimeEnvironment.getApplication()
  for((choice,icon)in listOf("Claro" to R.drawable.frenchdiag_launch_light,"Escuro" to R.drawable.frenchdiag_launch_dark)){
   app.getSharedPreferences("settings",0).edit().putString("theme",choice).commit()
   val controller=Robolectric.buildActivity(MainActivity::class.java).create()
   val attr=android.util.TypedValue()
   assertTrue(controller.get().theme.resolveAttribute(android.R.attr.windowSplashScreenAnimatedIcon,attr,true))
   assertEquals(icon,attr.resourceId)
   controller.destroy()
  }
 }
}
