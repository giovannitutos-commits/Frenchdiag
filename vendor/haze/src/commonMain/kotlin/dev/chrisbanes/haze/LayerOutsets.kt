package dev.chrisbanes.haze
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
/** Compatibility value for Compose 1.9; FrenchDiag uses Never sharing and zero outsets. */
data class LayerOutsets(val left:Dp,val top:Dp,val right:Dp,val bottom:Dp) {
 companion object { val Zero=LayerOutsets(0.dp,0.dp,0.dp,0.dp) }
}
