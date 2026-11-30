package br.com.frenchdiag.ui

import androidx.compose.material3.MaterialTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Colored category badges mirror the visual hierarchy of system settings. */
internal fun hyperOsIconColor(icon:ImageVector):Color=when(icon.name.substringAfterLast('.')){
    "Bluetooth","Wifi","DirectionsCar","Link","LinkOff","Description"->Color(0xFF3478F6)
    "Speed","DashboardCustomize","School"->Color(0xFF7863F6)
    "NotificationsActive","VolumeUp","Save","History"->Color(0xFFFF9F0A)
    "Palette"->Color(0xFFEA5B8B)
    "Route","Eco","Traffic","TireRepair"->Color(0xFF30B94D)
    "Straighten"->Color(0xFF00B9AD)
    "WarningAmber"->Color(0xFFF05D55)
    else->Color(0xFF8B9BAA)
}
@Composable internal fun HyperOsIconBadge(icon:ImageVector,modifier:Modifier=Modifier,size:Dp=36.dp){
    Box(modifier.size(size).background(if(LocalNightPalette.current)androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer else hyperOsIconColor(icon),RoundedCornerShape(10.dp)),contentAlignment=Alignment.Center){Icon(icon,null,Modifier.size(size*.70f),tint=if(LocalNightPalette.current)MaterialTheme.colorScheme.onPrimaryContainer else contrastInk(hyperOsIconColor(icon)))}
}
