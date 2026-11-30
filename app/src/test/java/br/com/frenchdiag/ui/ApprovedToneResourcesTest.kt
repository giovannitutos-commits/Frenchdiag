package br.com.frenchdiag.ui
import android.net.Uri
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
class ApprovedToneResourcesTest {
    @Test fun allApprovedTonesOpenThroughThePlaybackResourceUri() {
        val context=RuntimeEnvironment.getApplication()
        assertEquals(5,bundledTones.size)
        for(tone in bundledTones) {
            val uri=Uri.parse("android.resource://${context.packageName}/${tone.resource}")
            context.contentResolver.openAssetFileDescriptor(uri,"r").use{descriptor->
                assertNotNull(descriptor)
                assertTrue(descriptor!!.length>1000)
            }
        }
    }
    @Test fun ds3RepeatingToneIsSeparateFromTheUnchangedOriginalDouble() {
        assertEquals(1,bundledTones.count{it.label=="Service DS3"})
        val original=bundledTones.single{it.id=="builtin:double"}
        assertEquals("Duplo",original.label)
        assertEquals(br.com.frenchdiag.R.raw.alarm_double,original.resource)
        assertEquals(br.com.frenchdiag.R.raw.alarm_ds3_double,bundledTones.single{it.id=="builtin:ds3service"}.resource)
    }
}
