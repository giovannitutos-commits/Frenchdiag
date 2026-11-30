package br.com.frenchdiag.ui
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalWindowInfo
internal fun landscapeWindow(width:Int,height:Int,fallback:Int):Boolean=if(width>0&&height>0)width>height else fallback==android.content.res.Configuration.ORIENTATION_LANDSCAPE
@Composable internal fun landscapeWindow():Boolean {val size=LocalWindowInfo.current.containerSize;return landscapeWindow(size.width,size.height,LocalConfiguration.current.orientation)}
