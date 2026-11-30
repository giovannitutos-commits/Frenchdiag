package br.com.frenchdiag

import android.content.pm.PackageManager
import android.view.WindowManager
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DisplayLifecycleTest {
    @Test fun displayStaysOnInForegroundAndIsReleasedInBackground() {
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup()
        fun kept()=controller.get().window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON!=0
        try {
            assertTrue(kept())
            controller.pause().stop();assertFalse(kept())
            controller.restart().start().resume().visible();assertTrue(kept())
        }finally{controller.pause().stop().destroy()}
    }
    @Test fun appDoesNotDeclareCameraPermissionOrHardwareRequirement() {
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            val app=controller.get()
            val info=app.packageManager.getPackageInfo(app.packageName,PackageManager.GET_PERMISSIONS or PackageManager.GET_CONFIGURATIONS)
            assertFalse(info.requestedPermissions.orEmpty().contains(android.Manifest.permission.CAMERA))
            assertFalse(info.reqFeatures.orEmpty().any{it.name==PackageManager.FEATURE_CAMERA})
        }finally{controller.pause().stop().destroy()}
    }
}
