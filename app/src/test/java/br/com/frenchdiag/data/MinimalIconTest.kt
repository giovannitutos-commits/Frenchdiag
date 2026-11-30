package br.com.frenchdiag.data

import android.content.ComponentName
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.AdaptiveIconDrawable
import java.io.File
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MinimalIconTest {
 @Test fun everyLauncherAliasHasTheNewAdaptiveAndMonochromeSymbol(){
  val app=RuntimeEnvironment.getApplication();assertEquals(142,LauncherIconController.aliases.size)
  LauncherIconController.aliases.forEach{alias->val info=app.packageManager.getActivityInfo(ComponentName(app.packageName,alias),PackageManager.GET_DISABLED_COMPONENTS);val drawable=app.resources.getDrawable(info.icon,app.theme) as AdaptiveIconDrawable;assertNotNull(alias,drawable.monochrome)}
  val info=app.packageManager.getActivityInfo(ComponentName(app.packageName,LauncherIconController.candidate(0x456526,true)),PackageManager.GET_DISABLED_COMPONENTS)
  val drawable=app.resources.getDrawable(info.icon,app.theme);val b=Bitmap.createBitmap(512,512,Bitmap.Config.ARGB_8888);drawable.setBounds(0,0,512,512);drawable.draw(Canvas(b))
  assertTrue(Color.alpha(b.getPixel(256,256))>0)
  val file=File(System.getProperty("screenshotDir"),"teste12-icone.png");file.parentFile?.mkdirs();file.outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)};b.recycle()
 }
}
