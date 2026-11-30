@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package br.com.frenchdiag.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.window.DialogProperties

/** Scroll gestures do not change system-bar visibility; explicit taps may resize the viewport. */
internal fun Modifier.clearClosedInputOnScroll():Modifier=composed {
    val focus=LocalFocusManager.current
    val density=LocalDensity.current
    val ime=WindowInsets.ime
    val clearClosedInput=remember(focus,density,ime){object:NestedScrollConnection {
        override fun onPreScroll(available:Offset,source:NestedScrollSource):Offset {
            if(source==NestedScrollSource.UserInput && available.y!=0f && ime.getBottom(density)==0)focus.clearFocus(force=true)
            return Offset.Zero
        }
    }}
    nestedScroll(clearClosedInput)
}
internal fun Modifier.stableDrawingPadding():Modifier=composed {
    background(MaterialTheme.colorScheme.background).windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout).union(WindowInsets.ime)).toggleBarsOnlyOnBlankSpace().clearClosedInputOnScroll()
}
internal fun Modifier.stableNavigationPadding():Modifier=composed {
    windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)).only(WindowInsetsSides.Bottom+WindowInsetsSides.Horizontal))
}
/** Floating controls are outside Scaffold's content: reserve raw visible insets even if an ancestor consumed them. */
internal fun Modifier.floatingNavigationPadding():Modifier=composed {
    padding(WindowInsets.navigationBars.union(WindowInsets.ime).union(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)).asPaddingValues())
}
/** A fixed dialog, with an internal scrolling body and no draggable sheet anchors. */
@Composable internal fun StableModal(onDismiss:()->Unit,title:String?=null,content:@Composable ()->Unit) {
    ScreenDialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        ImmersiveWindow()
        AppSurface(Modifier.fillMaxSize().stableDrawingPadding(),color=MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=8.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){ExpressiveBackButton(onDismiss,Modifier.testTag("stable_modal_close"));if(title!=null)Text(title,Modifier.weight(1f),style=MaterialTheme.typography.headlineSmall)}
                Box(Modifier.weight(1f).fillMaxWidth().testTag("stable_modal_body")){content()}
            }
        }
    }
}
