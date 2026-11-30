package br.com.frenchdiag.ui
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Test
class PreviewClockTest {
 @Test fun freshPacketsBetweenPreviewTicksNeverBlinkAndExpiredPacketsDisappear(){
  var latest=0L
  repeat(60){i->val frame=1000L+i*50;latest=frame
   val s=DashboardState(connected=true,values=mapOf("0C" to 2450.0),rpmAt=frame)
   val timer=frame/200*200
   assertEquals(2450.0,meterPreviewReading(s,MeterSlot("0C"),timer,frame+1).value!!,0.0)
  }
  val stopped=DashboardState(connected=true,values=mapOf("0C" to 2450.0),rpmAt=latest)
  assertNull(meterPreviewReading(stopped,MeterSlot("0C"),latest,latest+1501).value)
  assertNull(meterPreviewReading(stopped.copy(connected=false),MeterSlot("0C"),latest,latest+1).value)
 }
}
