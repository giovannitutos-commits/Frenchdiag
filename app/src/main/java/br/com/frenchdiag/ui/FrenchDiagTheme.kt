@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
package br.com.frenchdiag.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import android.app.Activity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import br.com.frenchdiag.data.AppAppearance
import br.com.frenchdiag.data.AppearanceCodec
import br.com.frenchdiag.data.effectiveDockStyle

// Dominant interior color sampled from the user-provided Peugeot Sport bars.
internal val PeugeotSport323=Color(0xFFC0DC0B)

private val Dark=darkColorScheme(
    primary=PeugeotSport323, onPrimary=Color(0xFF252B00), primaryContainer=Color(0xFF30380D), onPrimaryContainer=PeugeotSport323,
    secondary=PeugeotSport323, onSecondary=Color(0xFF252B00), secondaryContainer=Color(0xFF30380D), onSecondaryContainer=PeugeotSport323, surfaceTint=PeugeotSport323,
    tertiary=Color(0xFFADC9F6), onTertiary=Color(0xFF0F3158), tertiaryContainer=Color(0xFF29476D), onTertiaryContainer=Color(0xFFD7E3FF),
    background=Color(0xFF10140F), onBackground=Color(0xFFE1E5D9), surface=Color(0xFF10140F), onSurface=Color(0xFFE1E5D9),
    surfaceContainer=Color(0xFF1C2119), surfaceContainerHigh=Color(0xFF262C22), surfaceContainerLow=Color(0xFF181D15),
    onSurfaceVariant=Color(0xFFC2C9B7), outline=Color(0xFF8D9583), outlineVariant=Color(0xFF414937))
private val Light=lightColorScheme(
    primary=Color(0xFF526000), onPrimary=Color.White, primaryContainer=PeugeotSport323, onPrimaryContainer=Color(0xFF252B00),
    secondary=Color(0xFF526000), secondaryContainer=Color(0xFFE5F2A2), onSecondaryContainer=Color(0xFF252B00), surfaceTint=Color(0xFF526000),
    tertiary=Color(0xFF405F88), tertiaryContainer=Color(0xFFD7E3FF),
    background=Color(0xFFF6F9ED), surface=Color(0xFFF6F9ED), surfaceContainer=Color(0xFFEBEFDF),
    surfaceContainerHigh=Color(0xFFE5E9D9), surfaceContainerLow=Color(0xFFF0F4E5))

@Composable fun FrenchDiagTheme(theme: String, dynamic: Boolean, appearance:AppAppearance=AppAppearance(),updateSystemBars:Boolean=true,content: @Composable () -> Unit) {
    val night=rememberNightMode()
    val reduced=rememberReducedVisuals319()
    val dark=if(night)true else when(theme) { "Claro"->false; "Sistema"->isSystemInDarkTheme(); else->true }
    val context=LocalContext.current
    val base=if(dynamic && Build.VERSION.SDK_INT>=31) {
        if(dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if(dark) Dark else Light
    val style=if(appearance.effectiveDockStyle in listOf("COLOROS","PHOTOS")) "EXPRESSIVE" else appearance.effectiveDockStyle
    val accentColors=personalizedColors(base,dark,appearance,useAccent=!(dynamic && Build.VERSION.SDK_INT>=31))
    val surfaces = styledNeutralColors(accentColors,style,dark,appearance.amoled)
    val controls = readableControlColors(surfaces)
    val colors = diagnosticColorScheme(if (night) nightPalette(controls) else controls, dark)
    val view=LocalView.current
    if(updateSystemBars && !view.isInEditMode) SideEffect {
        val window=(view.context as? Activity)?.window
        if(window!=null) {
            @Suppress("DEPRECATION")
            window.statusBarColor=android.graphics.Color.TRANSPARENT
            @Suppress("DEPRECATION")
            window.navigationBarColor=android.graphics.Color.TRANSPARENT
            if(Build.VERSION.SDK_INT>=29){window.isStatusBarContrastEnforced=false;window.isNavigationBarContrastEnforced=false}
            WindowCompat.getInsetsController(window,view).apply {
            isAppearanceLightStatusBars=!dark
            isAppearanceLightNavigationBars=!dark
            }
        }
    }
    val themedContent:@Composable ()->Unit={androidx.compose.runtime.CompositionLocalProvider(LocalReducedVisuals319 provides reduced,LocalNightPalette provides night,LocalAppVisualStyle provides style,androidx.compose.foundation.LocalOverscrollFactory provides null){content()}}
    if(style=="EXPRESSIVE")MaterialExpressiveTheme(colorScheme=colors,shapes=appShapes(style),content=themedContent)
    else MaterialTheme(colorScheme=colors,shapes=appShapes(style),typography=appTypography(style),content=themedContent)
}

internal val accentSeeds=mapOf("PURPLE" to Color(0xFF6750A4),"GREEN" to Color(0xFF4D7C31),"BLUE" to Color(0xFF2962B5),"PINK" to Color(0xFFB43C86),"ORANGE" to Color(0xFFBE651D),"GRAY" to Color(0xFF607080))
internal fun contrastInk(background:Color)=if(background.luminance()>.179f)Color.Black else Color.White
internal fun personalizedColors(base:ColorScheme,dark:Boolean,value:AppAppearance,useAccent:Boolean):ColorScheme {
    val a=AppearanceCodec.sanitize(value)
    val seed=if(a.accent=="CUSTOM")Color(android.graphics.Color.parseColor(a.customHex)) else accentSeeds[a.accent]
    var c=base
    if(useAccent && seed!=null) {
        val primary = when {
            dark && seed.luminance() < .30f -> lerp(seed, Color.White, .42f)
            !dark && seed.luminance() > .20f -> lerp(seed, Color.Black, .38f)
            else -> seed
        }
        val pc=lerp(seed,if(dark)Color.Black else Color.White,if(dark).58f else .68f)
        val tc=lerp(Color(seed.blue,seed.red,seed.green),if(dark)Color.Black else Color.White,if(dark).5f else .64f)
        val tertiary=lerp(tc,if(dark)Color.White else Color.Black,.35f)
        c=c.copy(primary=primary,onPrimary=contrastInk(primary),primaryContainer=pc,onPrimaryContainer=contrastInk(pc),secondary=primary,onSecondary=contrastInk(primary),secondaryContainer=pc,onSecondaryContainer=contrastInk(pc),tertiary=tertiary,onTertiary=contrastInk(tertiary),tertiaryContainer=tc,onTertiaryContainer=contrastInk(tc),surfaceTint=primary,inversePrimary=lerp(seed,if(dark)Color.Black else Color.White,.35f))
    }
    if(dark && a.amoled)c=c.copy(background=Color.Black,surface=Color.Black,surfaceDim=Color.Black,surfaceBright=Color(0xFF202020),surfaceContainerLowest=Color.Black,surfaceContainerLow=Color(0xFF080808),surfaceContainer=Color(0xFF111111),surfaceContainerHigh=Color(0xFF191919),surfaceContainerHighest=Color(0xFF242424),onBackground=Color(0xFFF2F2F2),onSurface=Color(0xFFF2F2F2),onSurfaceVariant=Color(0xFFCCCCCC),outline=Color(0xFF8A8A8A),outlineVariant=Color(0xFF343434))
    return c
}

internal fun hyperOsDefaultAccent(c:ColorScheme,dark:Boolean)=c.copy(primary=if(dark)Color(0xFF82B1FF)else Color(0xFF0066CC),onPrimary=if(dark)Color(0xFF002F63)else Color.White,primaryContainer=if(dark)Color(0xFF1C3154)else Color(0xFFDDEBFF),onPrimaryContainer=if(dark)Color(0xFFDDEBFF)else Color(0xFF082B56))


/** Keep selectable accents readable on every neutral control surface, including white custom seeds. */
internal fun readableControlColors(c:ColorScheme):ColorScheme {
    val backgrounds=listOf(c.background,c.surface,c.surfaceContainer,c.surfaceContainerHigh)
    fun contrast(a:Color,b:Color):Float {val x=a.luminance();val y=b.luminance();return (maxOf(x,y)+.05f)/(minOf(x,y)+.05f)}
    fun readable(color:Color):Color {
        if(backgrounds.all{contrast(color,it)>=4.5f})return color
        val target=contrastInk(c.background)
        var low=0f;var high=1f
        repeat(20){val mid=(low+high)/2;val value=lerp(color,target,mid);if(backgrounds.all{contrast(value,it)>=4.5f})high=mid else low=mid}
        return lerp(color,target,high)
    }
    val p=readable(c.primary);val s=readable(c.secondary);val t=readable(c.tertiary)
    return c.copy(primary=p,onPrimary=contrastInk(p),secondary=s,onSecondary=contrastInk(s),tertiary=t,onTertiary=contrastInk(t))
}
