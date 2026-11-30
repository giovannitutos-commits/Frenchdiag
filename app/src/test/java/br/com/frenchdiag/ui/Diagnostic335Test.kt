package br.com.frenchdiag.ui
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import br.com.frenchdiag.data.PsaFault
import org.junit.Assert.*
import org.junit.Test
class Diagnostic335Test {
 @Test fun psaStatusBytesAreNotInterpretedAsUdsOrPermanent(){
  for(status in listOf("01","08","FF"))assertEquals(DiagnosticStatus.UNKNOWN,diagnosticStatus(PsaFault("P0001",status,"",""),false))
 }
 @Test fun udsActivePendingConfirmedRemainDistinctAndUnknownIsNeutral(){
  fun status(value:String)=diagnosticStatus(PsaFault("P0001",value,"",""),true)
  assertEquals(DiagnosticStatus.ACTIVE,status("09"));assertEquals(DiagnosticStatus.PENDING,status("04"));assertEquals(DiagnosticStatus.STORED,status("08"));assertEquals(DiagnosticStatus.UNKNOWN,status("40"));assertEquals(DiagnosticStatus.UNKNOWN,status("invalid"))
 }
 @Test fun wallpaperCannotChangeErrorMeaning(){
  val themed=diagnosticColorScheme(lightColorScheme(error=Color.Blue,errorContainer=Color.Green),false)
  assertEquals(Color(0xFFBA1A1A),themed.error);assertEquals(Color(0xFFFFDAD6),themed.errorContainer)
 }
 @Test fun glassCalibrationIsMoreTransparentThanSavedTintAndRespondsToIntensity(){
  assertTrue(expressiveDockTint(.72f)<.5f)
  assertTrue(expressiveDockTint(.25f)<expressiveDockTint(.85f))
 }
}
