package br.com.frenchdiag.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import br.com.frenchdiag.data.AppText

/** All product text passes through one presentation boundary; raw user/protocol data is explicit. */
@Composable fun Text(text:String,modifier:Modifier=Modifier,color:Color=Color.Unspecified,fontSize:TextUnit=TextUnit.Unspecified,fontStyle:FontStyle?=null,fontWeight:FontWeight?=null,fontFamily:FontFamily?=null,letterSpacing:TextUnit=TextUnit.Unspecified,textDecoration:TextDecoration?=null,textAlign:TextAlign?=null,lineHeight:TextUnit=TextUnit.Unspecified,overflow:TextOverflow=TextOverflow.Clip,softWrap:Boolean=true,maxLines:Int=Int.MAX_VALUE,minLines:Int=1,onTextLayout:((TextLayoutResult)->Unit)?=null,style:TextStyle=LocalTextStyle.current) {
    androidx.compose.material3.Text(text=AppText.text(text),modifier=modifier,color=color,fontSize=fontSize,fontStyle=fontStyle,fontWeight=fontWeight,fontFamily=fontFamily,letterSpacing=letterSpacing,textDecoration=textDecoration,textAlign=textAlign,lineHeight=lineHeight,overflow=overflow,softWrap=softWrap,maxLines=maxLines,minLines=minLines,onTextLayout=onTextLayout,style=style)
}
@Composable fun RawText(text:String,modifier:Modifier=Modifier,style:TextStyle=LocalTextStyle.current,fontFamily:FontFamily?=null) {androidx.compose.material3.Text(text,modifier,style=style,fontFamily=fontFamily)}
@Composable fun Icon(imageVector:ImageVector,contentDescription:String?,modifier:Modifier=Modifier,tint:Color=appIconTint()) {androidx.compose.material3.Icon(imageVector,contentDescription?.let(AppText::text),modifier,tint)}
@Composable fun Icon(painter:Painter,contentDescription:String?,modifier:Modifier=Modifier,tint:Color=LocalContentColor.current) {androidx.compose.material3.Icon(painter,contentDescription?.let(AppText::text),modifier,tint)}
@Composable fun Icon(bitmap:ImageBitmap,contentDescription:String?,modifier:Modifier=Modifier,tint:Color=LocalContentColor.current) {androidx.compose.material3.Icon(bitmap,contentDescription?.let(AppText::text),modifier,tint)}

@Composable private fun appIconTint(): Color {
    return LocalContentColor.current
}
