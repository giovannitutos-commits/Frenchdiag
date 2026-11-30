package br.com.frenchdiag.ui

import androidx.compose.runtime.*
import androidx.compose.material3.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import br.com.frenchdiag.data.PsaFault
import br.com.frenchdiag.data.PsaProfile

/** Diagnostic meaning is independent of wallpaper/accent palettes. */
internal fun diagnosticColorScheme(c:ColorScheme,dark:Boolean)=c.copy(
 error=if(dark)Color(0xFFFF6B5A)else Color(0xFFBA1A1A),
 onError=if(dark)Color(0xFF690005)else Color.White,
 errorContainer=if(dark)androidx.compose.ui.graphics.lerp(c.surfaceContainerHigh,Color(0xFFB42318),.4f)else Color(0xFFFFDAD6),
 onErrorContainer=if(dark)Color(0xFFFFDAD6)else Color(0xFF410002))
@Immutable internal data class DiagnosticPalette(val warning:Color,val warningContainer:Color,val success:Color,val successContainer:Color)
@Composable internal fun diagnosticPalette():DiagnosticPalette {
 val dark=MaterialTheme.colorScheme.background.luminance()<.5f
 return if(dark)DiagnosticPalette(Color(0xFFFFB547),androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surfaceContainerHigh,Color(0xFFFFB547),.18f),Color(0xFFA6D8C1),Color(0xFF123C2E))
 else DiagnosticPalette(Color(0xFF775200),Color(0xFFFFDDAA),Color(0xFF166449),Color(0xFFB9EBD2))
}
internal enum class DiagnosticStatus(val label:String){ACTIVE("Ativa nesta leitura"),PENDING("Pendente"),STORED("Confirmada pela ECU"),UNKNOWN("Status não classificado")}
/** Only UDS 0x19 has standardized status bits here. PSA 0x17 bytes stay unclassified.
 * Confirmed is never renamed permanent; bit 0 is testFailed, not severity or repair advice.
 */
internal fun diagnosticStatus(fault:PsaFault,uds:Boolean):DiagnosticStatus {
 if(!uds)return DiagnosticStatus.UNKNOWN
 val value=fault.status.takeIf{it.matches(Regex("[0-9A-Fa-f]{2}"))}?.toIntOrNull(16) ?: return DiagnosticStatus.UNKNOWN
 return when{value and 1!=0->DiagnosticStatus.ACTIVE;value and 4!=0->DiagnosticStatus.PENDING;value and 8!=0->DiagnosticStatus.STORED;else->DiagnosticStatus.UNKNOWN}
}

internal fun usesUdsFaultStatus(profile:PsaProfile?)=profile?.parameters?.firstOrNull{it.label=="Errors"}?.command?.startsWith("19")==true

internal fun diagnosticFilterMatches320(filter:Int,status:DiagnosticStatus)=when(filter){1->status==DiagnosticStatus.ACTIVE;2->status==DiagnosticStatus.PENDING;3->status==DiagnosticStatus.STORED;else->true}
