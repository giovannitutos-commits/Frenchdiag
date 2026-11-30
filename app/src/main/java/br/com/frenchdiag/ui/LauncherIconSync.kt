package br.com.frenchdiag.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import br.com.frenchdiag.data.*

internal fun launcherDark(theme:String,systemDark:Boolean)=when(theme){"Claro"->false;"Sistema"->systemDark;else->true}
@Composable internal fun LauncherIconSync(state:DashboardState) {
    val context=LocalContext.current
    val systemDark=isSystemInDarkTheme()
    LaunchedEffect(state.theme,systemDark){
        LauncherIconController.stage(context,0,launcherDark(state.theme,systemDark))
        LauncherIconController.applyPending(context)
    }
}
