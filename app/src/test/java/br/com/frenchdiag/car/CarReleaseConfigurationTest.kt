package br.com.frenchdiag.car

import android.content.Intent
import android.content.pm.PackageManager
import androidx.car.app.CarAppService
import androidx.car.app.validation.HostValidator
import br.com.frenchdiag.BuildConfig
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application=CarTestApplication::class,sdk=[34])
class CarReleaseConfigurationTest {
    @Test fun releaseTestPackageUsesExplicitDevelopmentHostValidator(){
        assertEquals("br.com.frenchdiag.teste",BuildConfig.APPLICATION_ID)
        assertFalse("Must actually run the release variant",BuildConfig.DEBUG)
        val controller=Robolectric.buildService(FrenchDiagCarService::class.java).create()
        try {
            val service=controller.get()
            assertTrue(service is CarAppService)
            assertSame(HostValidator.ALLOW_ALL_HOSTS_VALIDATOR,service.createHostValidator())
            assertTrue(service.onCreateSession() is FrenchDiagCarSession)
        }finally{controller.destroy()}
    }
    @Test fun installedReleaseManifestExposesTheIotTemplateService(){
        val app=RuntimeEnvironment.getApplication()
        val query=Intent("androidx.car.app.CarAppService").addCategory("androidx.car.app.category.IOT").setPackage(app.packageName)
        val services=app.packageManager.queryIntentServices(query,PackageManager.GET_META_DATA)
        assertEquals(1,services.size)
        assertEquals("br.com.frenchdiag.car.FrenchDiagCarService",services.single().serviceInfo.name)
        assertTrue(services.single().serviceInfo.exported)
    }
}
