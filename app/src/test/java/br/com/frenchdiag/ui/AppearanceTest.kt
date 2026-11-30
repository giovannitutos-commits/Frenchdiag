package br.com.frenchdiag.ui

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class AppearanceTest {
    @Test fun oldOrDamagedPreferencesRemainUsable() {
        assertEquals(AppAppearance(),AppearanceCodec.decode(null))
        assertEquals(AppAppearance(),AppearanceCodec.decode("broken"))
        assertEquals(AppAppearance(),AppearanceCodec.decode("{}"))
        val a=AppearanceCodec.decode("""{"accent":"UNKNOWN","customHex":"bad","amoled":true}""")
        assertEquals("ORIGINAL",a.accent);assertEquals("#6750A4",a.customHex);assertTrue(a.amoled)
    }
    @Test fun allAppearanceOptionsSurvivePersistenceRoundTrip() {
        val a=AppAppearance(true,"CUSTOM","#aabbcc",true,false,false)
        assertEquals(a.copy(customHex="#AABBCC"),AppearanceCodec.decode(AppearanceCodec.encode(a)))
        assertNull(AppearanceCodec.normalizeHex("#12345Z"));assertNull(AppearanceCodec.normalizeHex("#AABBCCDD"))
    }
    @Test fun amoledOverridesDarkDynamicBackgroundButNeverLightMode() {
        val a=AppAppearance(amoled=true,accent="PURPLE")
        val dark=personalizedColors(darkColorScheme(),true,a,false)
        assertEquals(Color.Black,dark.background);assertEquals(Color.Black,dark.surface)
        assertEquals(darkColorScheme().primary,dark.primary)
        val light=lightColorScheme()
        assertEquals(light.background,personalizedColors(light,false,a,false).background)
    }
    @Test fun customAndPresetColorsKeepActionTextContrast() {
        for(dark in listOf(true,false))for(key in AppearanceCodec.accents.filter{it!="ORIGINAL"})for(hex in listOf("#000000","#FFFFFF","#FF0000")) {
            val c=personalizedColors(if(dark)darkColorScheme() else lightColorScheme(),dark,AppAppearance(accent=key,customHex=hex),true)
            for((bg,fg) in listOf(c.primary to c.onPrimary,c.primaryContainer to c.onPrimaryContainer,c.tertiary to c.onTertiary,c.tertiaryContainer to c.onTertiaryContainer)) {
                val x=bg.luminance();val y=fg.luminance();assertTrue("$key/$dark contrast",(maxOf(x,y)+.05f)/(minOf(x,y)+.05f)>=4.5f)
            }
        }
    }
}
