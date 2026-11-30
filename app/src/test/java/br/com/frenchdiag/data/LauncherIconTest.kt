package br.com.frenchdiag.data

import android.content.ComponentName
import android.content.pm.PackageManager
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
class LauncherIconTest {
    @Test fun everyVariantExistsAndThemeChangesTheChoice() {
        val app=RuntimeEnvironment.getApplication()
        LauncherIconController.aliases.forEach{alias->
            val info=app.packageManager.getActivityInfo(ComponentName(app.packageName,alias),PackageManager.GET_DISABLED_COMPONENTS)
            assertTrue(info.icon!=0);assertNotNull(app.resources.getDrawable(info.icon,app.theme))
        }
        renderPreview()
        assertNotEquals(LauncherIconController.candidate(0x6750A4,true),LauncherIconController.candidate(0x6750A4,false))
    }
    @Test fun originalIconIgnoresOldPalettePreferences(){
        val app=RuntimeEnvironment.getApplication()
        listOf(true to android.graphics.Color.BLACK,false to android.graphics.Color.rgb(96,98,103)).forEach{(dark,color)->
            val alias=LauncherIconController.candidate(0x6750A4,dark)
            assertEquals(alias,LauncherIconController.candidate(0x2962B5,dark))
            val info=app.packageManager.getActivityInfo(ComponentName(app.packageName,alias),PackageManager.GET_DISABLED_COMPONENTS)
            val icon=app.resources.getDrawable(info.icon,app.theme) as android.graphics.drawable.AdaptiveIconDrawable
            assertEquals(color,(icon.background as android.graphics.drawable.ColorDrawable).color)
        }
    }
    @Test fun configurationChangesKeepOnlyTheOriginalIcon(){
        val app=RuntimeEnvironment.getApplication() as br.com.frenchdiag.FrenchDiagApplication
        app.getSharedPreferences("launcher_choice",0).edit().putInt("rgb",0x6750A4).putString("background","Escuro").commit()
        app.getSharedPreferences("settings",0).edit().putString("theme","Sistema").commit()
        val config=android.content.res.Configuration(app.resources.configuration)
        config.uiMode=(config.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK.inv()) or android.content.res.Configuration.UI_MODE_NIGHT_YES
        app.onConfigurationChanged(config)
        val query=android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER).setPackage(app.packageName)
        val active=app.packageManager.queryIntentActivities(query,0)
        assertEquals(1,active.size)
        assertEquals("br.com.frenchdiag.launcher.Icon0D",active.single().activityInfo.name)
    }
    @Test fun switchingRetainsExactlyOneLaunchableIcon() {verifySwitch()}
    @Test @Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[28]) fun legacyAndroidAlsoRetainsOneLaunchableIcon(){verifySwitch()}
    private fun renderPreview() {
        val app=RuntimeEnvironment.getApplication()
        val bitmap=android.graphics.Bitmap.createBitmap(840,180,android.graphics.Bitmap.Config.ARGB_8888)
        val canvas=android.graphics.Canvas(bitmap);canvas.drawColor(android.graphics.Color.rgb(24,24,24))
        val text=android.graphics.Paint().apply{color=android.graphics.Color.WHITE;textSize=14f;isAntiAlias=true}
        val examples=listOf(0x456526 to true,0x456526 to false)
        examples.forEachIndexed{index,(color,dark)->
            val alias=LauncherIconController.candidate(color,dark)
            val info=app.packageManager.getActivityInfo(ComponentName(app.packageName,alias),PackageManager.GET_DISABLED_COMPONENTS)
            val drawable=app.resources.getDrawable(info.icon,app.theme)
            drawable.setBounds(index*140+14,14,index*140+126,126);drawable.draw(canvas)
            canvas.drawText("#%06X".format(color),index*140+16f,148f,text)
            canvas.drawText(if(dark)"Dark" else "Light",index*140+16f,167f,text)
        }
        val file=java.io.File(System.getProperty("screenshotDir"),"launcher-variants.png");file.parentFile?.mkdirs()
        file.outputStream().use{bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()
    }
    private fun verifySwitch() {
        val app=RuntimeEnvironment.getApplication()
        listOf(0x6750A4 to true,0x2962B5 to false,0x123456 to true).forEach{(color,dark)->
            LauncherIconController.stage(app,color,dark);assertTrue(LauncherIconController.applyPending(app))
            val enabled=LauncherIconController.aliases.filter{val state=app.packageManager.getComponentEnabledSetting(ComponentName(app.packageName,it));state==1 || state==0 && app.packageManager.getActivityInfo(ComponentName(app.packageName,it),PackageManager.GET_DISABLED_COMPONENTS).enabled}
            assertEquals(listOf(LauncherIconController.candidate(color,dark)),enabled)
        }
        assertTrue(LauncherIconController.applyPending(app))
    }
}
