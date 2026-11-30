package br.com.frenchdiag.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

/** One style is inherited by every screen, dialog and editor in the application. */
internal val LocalNightPalette=staticCompositionLocalOf{false}
internal val LocalAppVisualStyle=staticCompositionLocalOf{"EXPRESSIVE"}
internal fun appShapes(style:String):Shapes=when(style){
    "CLASSIC"->Shapes(RoundedCornerShape(2.dp),RoundedCornerShape(4.dp),RoundedCornerShape(4.dp),RoundedCornerShape(6.dp),RoundedCornerShape(8.dp))
    "HYPEROS"->Shapes(RoundedCornerShape(8.dp),RoundedCornerShape(12.dp),RoundedCornerShape(20.dp),RoundedCornerShape(28.dp),RoundedCornerShape(32.dp))
    else->Shapes(RoundedCornerShape(12.dp),RoundedCornerShape(16.dp),RoundedCornerShape(24.dp),RoundedCornerShape(32.dp),RoundedCornerShape(40.dp))
}
internal fun appTypography(style:String):Typography {
    val t=Typography()
    return when(style){
        "CLASSIC"->t.copy(headlineLarge=t.headlineLarge.copy(fontSize=28.sp,lineHeight=34.sp,fontWeight=FontWeight.Normal),headlineSmall=t.headlineSmall.copy(fontSize=22.sp,lineHeight=28.sp,fontWeight=FontWeight.Medium),titleLarge=t.titleLarge.copy(fontSize=20.sp,lineHeight=26.sp,fontWeight=FontWeight.Medium))
        "HYPEROS"->t.copy(headlineLarge=t.headlineLarge.copy(fontSize=34.sp,lineHeight=42.sp,fontWeight=FontWeight.Normal,letterSpacing=(-.4).sp),headlineSmall=t.headlineSmall.copy(fontSize=24.sp,lineHeight=30.sp,fontWeight=FontWeight.Normal),titleLarge=t.titleLarge.copy(fontSize=22.sp,lineHeight=28.sp,fontWeight=FontWeight.Medium),titleMedium=t.titleMedium.copy(fontSize=18.sp,lineHeight=24.sp,fontWeight=FontWeight.Normal),bodyLarge=t.bodyLarge.copy(fontSize=17.sp,lineHeight=24.sp),bodyMedium=t.bodyMedium.copy(fontSize=15.sp,lineHeight=21.sp),bodySmall=t.bodySmall.copy(fontSize=13.sp,lineHeight=18.sp))
        else->t
    }
}
internal fun styledNeutralColors(c:ColorScheme,style:String,dark:Boolean,amoled:Boolean):ColorScheme {
    if(style=="EXPRESSIVE")return c
    if(style=="HYPEROS")return c.copy(
        background=if(dark)Color.Black else Color(0xFFF5F5F5),surface=if(dark)Color.Black else Color(0xFFF5F5F5),
        surfaceDim=if(dark)Color(0xFF080808)else Color(0xFFD9D9D9),surfaceBright=if(dark)Color(0xFF303030)else Color.White,
        surfaceContainerLowest=if(dark)Color.Black else Color.White,surfaceContainerLow=if(dark)Color(0xFF161616)else Color(0xFFFAFAFA),
        surfaceContainer=if(dark)Color(0xFF232323)else Color.White,surfaceContainerHigh=if(dark)Color(0xFF232323)else Color.White,
        surfaceContainerHighest=if(dark)Color(0xFF333333)else Color(0xFFE8E8E8),surfaceVariant=if(dark)Color(0xFF1C1C1C)else Color(0xFFF0F0F0),
        onBackground=if(dark)Color(0xFFF4F4F4)else Color(0xFF1B1B1B),onSurface=if(dark)Color(0xFFF4F4F4)else Color(0xFF1B1B1B),
        onSurfaceVariant=if(dark)Color(0xFF9C9C9C)else Color(0xFF707070),outline=if(dark)Color(0xFF969696)else Color(0xFF777777),
        outlineVariant=if(dark)Color(0xFF404040)else Color(0xFFD4D4D4),inverseSurface=if(dark)Color(0xFFE5E5E5)else Color(0xFF303030),inverseOnSurface=if(dark)Color(0xFF303030)else Color(0xFFE5E5E5))
    val bg=when(style){"CLASSIC"->if(dark)Color(0xFF121212)else Color(0xFFF5F5F5);else->if(dark)Color.Black else Color(0xFFF5F5F5)}
    val surface=when(style){"CLASSIC"->if(dark)Color(0xFF202020)else Color.White;else->if(dark)Color(0xFF181818)else Color.White}
    val high=if(dark)Color(0xFF292929)else Color.White
    val ink=if(dark)Color(0xFFF3F4F5)else Color(0xFF181A1C)
    return c.copy(background=if(dark && amoled)Color.Black else bg,surface=if(dark && amoled)Color.Black else bg,surfaceContainer=surface,surfaceContainerLow=surface,surfaceContainerHigh=high,surfaceContainerHighest=if(dark)Color(0xFF353A3D)else Color(0xFFE5E8EA),surfaceVariant=surface,onBackground=ink,onSurface=ink,onSurfaceVariant=if(dark)Color(0xFFCED1D4)else Color(0xFF4D5258),outline=if(dark)Color(0xFF929AA0)else Color(0xFF70777D),outlineVariant=if(dark)Color(0xFF3C454C)else Color(0xFFD4DCE1))
}
@Composable internal fun appShape(original:Shape):Shape {
    val style=LocalAppVisualStyle.current
    if(style=="EXPRESSIVE" || original==RectangleShape || original==CircleShape || original !is CornerBasedShape)return original
    val cap=if(style=="CLASSIC")4.dp else 28.dp
    val density=LocalDensity.current
    fun corner(c:CornerSize):Dp=with(density){minOf(c.toPx(Size(100.dp.toPx(),100.dp.toPx()),density).toDp(),cap)}
    return RoundedCornerShape(corner(original.topStart),corner(original.topEnd),corner(original.bottomEnd),corner(original.bottomStart))
}
@Composable internal fun appButtonShape():Shape=when(LocalAppVisualStyle.current){"CLASSIC"->RoundedCornerShape(4.dp);else->CircleShape}
@Composable internal fun appScreenBrush():Brush {
    val c=MaterialTheme.colorScheme
    return Brush.verticalGradient(listOf(c.background,c.background))
}
@Composable internal fun AppSurface(modifier:Modifier=Modifier,shape:Shape=RectangleShape,color:Color=MaterialTheme.colorScheme.surface,contentColor:Color=contentColorFor(color),tonalElevation:Dp=0.dp,shadowElevation:Dp=0.dp,border:BorderStroke?=null,decorate:Boolean=true,content:@Composable ()->Unit){
    androidx.compose.material3.Surface(modifier=modifier,shape=appShape(shape),color=color,contentColor=contentColor,tonalElevation=tonalElevation,shadowElevation=if(LocalAppVisualStyle.current=="CLASSIC")0.dp else shadowElevation,border=border,content=content)
}
@Composable internal fun AppSurface(onClick:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true,shape:Shape=RectangleShape,color:Color=MaterialTheme.colorScheme.surface,contentColor:Color=contentColorFor(color),tonalElevation:Dp=0.dp,shadowElevation:Dp=0.dp,border:BorderStroke?=null,interactionSource:MutableInteractionSource?=null,decorate:Boolean=true,content:@Composable ()->Unit){
    androidx.compose.material3.Surface(onClick=onClick,modifier=modifier,enabled=enabled,shape=appShape(shape),color=color,contentColor=contentColor,tonalElevation=tonalElevation,shadowElevation=if(LocalAppVisualStyle.current=="CLASSIC")0.dp else shadowElevation,border=border,interactionSource=interactionSource,content=content)
}

@Composable internal fun AppOutlinedCard(modifier:Modifier=Modifier,shape:Shape=CardDefaults.outlinedShape,content:@Composable ColumnScope.()->Unit){
    if(LocalAppVisualStyle.current=="EXPRESSIVE")androidx.compose.material3.Card(modifier,shape=shape,colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainerLow),content=content)
    else AppSurface(modifier,shape=shape,color=MaterialTheme.colorScheme.surfaceContainerLow,border=if(LocalAppVisualStyle.current=="HYPEROS")null else BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)){Column(content=content)}
}
@Composable internal fun AppOutlinedCard(onClick:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true,shape:Shape=CardDefaults.outlinedShape,content:@Composable ColumnScope.()->Unit){
    if(LocalAppVisualStyle.current=="EXPRESSIVE")androidx.compose.material3.Card(onClick,modifier,enabled,shape=shape,colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainerLow),content=content)
    else AppSurface(onClick,modifier,enabled,shape=shape,color=MaterialTheme.colorScheme.surfaceContainerLow,contentColor=MaterialTheme.colorScheme.onSurface.copy(alpha=if(enabled)1f else .38f),border=if(LocalAppVisualStyle.current=="HYPEROS")null else BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)){Column(content=content)}
}
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable internal fun AppLoadingIndicator(modifier:Modifier=Modifier){
    androidx.compose.material3.LoadingIndicator(modifier)
}
