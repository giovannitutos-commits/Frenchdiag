package br.com.frenchdiag.data

import org.junit.Test
import org.junit.Assert.*
import java.nio.file.Files
import java.io.File

class Experience320Test {
 @Test fun nightScheduleAndPreferencesRoundTrip(){
  assertTrue(nightHours(23,19,6));assertTrue(nightHours(5,19,6));assertFalse(nightHours(12,19,6));assertFalse(nightHours(6,19,6));assertTrue(nightHours(9,8,18))
  val c=ExperienceConfig(night="LIGHT",voice=true,trigger=true,triggerKind="ANY",pipKeys=listOf("Coolant","TurboPress"))
  assertEquals(c,ExperienceCodec.decode(ExperienceCodec.encode(c)));assertEquals(ExperienceConfig(),ExperienceCodec.decode("broken"));assertFalse(c.copy(lux=Float.NaN).valid())
 }
 @Test fun boardCoordinatesSnapToNeighborsWithoutEscapingCanvas(){
  val neighbor=MeterPlacement(x=.5f,y=.5f,width=.4f,height=.4f)
  val p=MeterPlacement(x=.498f,y=.499f,width=.2f,height=.2f)
  val q=snapMeter(p,listOf(neighbor));assertEquals(.4f,q.x*(1-q.width),.0001f);assertTrue(q.x in 0f..1f);assertTrue(q.y in 0f..1f)
  val free=MeterPlacement(x=.03f,y=.03f,width=.2f,height=.2f);assertEquals(free,snapMeter(free,emptyList(),tolerance=.001f))
 }
 @Test fun detachedLabelsAndResizeEdgesSnapInBoardCoordinates(){
  val label=MeterExtremaPosition(.6375f,.43333334f).snapToBoard(1000f,800f,200f,80f,.05f,.018f)
  assertEquals(.50f,label.x*.8f,.0001f)
  assertEquals(.40f,label.y*.9f,.0001f)
  val raw=MeterPlacement(.25f,.2f,.476f,.49f)
  val resized=raw.snapResizeToBoard(.05f,.018f)
  assertEquals(raw.x*(1f-raw.width),resized.x*(1f-resized.width),.0001f)
  assertEquals(raw.y*(1f-raw.height),resized.y*(1f-resized.height),.0001f)
  assertEquals(.60f,resized.width+resized.x*(1f-resized.width),.0001f)
  assertEquals(.60f,resized.height+resized.y*(1f-resized.height),.0001f)
  assertEquals(.35f,ExperienceConfig(gridPercent=7).meterGridPosition(.36f),.0001f)
  assertEquals(.36f,ExperienceConfig(grid=false).meterGridPosition(.36f),.0001f)
 }
 private fun frame(at:Long)=BufferedTelemetry(100000+at,at,"ECU",emptyMap())
 @Test fun automaticRecordingKeepsOnlyFiveSecondsAndStopsAfterTail(){
  val e=AutoLogTrigger();val c=ExperienceConfig(trigger=true,tailSeconds=2)
  for(t in 0L..6000L step 200)e.accept(frame(t),false,c)
  val start=e.accept(frame(6200),true,c).start;assertEquals(1200L,start.first().mono);assertEquals(6200L,start.last().mono);assertEquals(26,start.size)
  assertFalse(e.accept(frame(8000),false,c).stop);assertTrue(e.accept(frame(8200),false,c).stop)
  assertTrue(e.accept(frame(8400),false,c).start.isEmpty());assertTrue(e.accept(frame(8600),true,c).start.isNotEmpty())
 }
 @Test fun heldTriggerCannotCreateEndlessConsecutiveSessions(){
  val e=AutoLogTrigger();val c=ExperienceConfig(trigger=true,maxSeconds=10)
  assertTrue(e.accept(frame(0),true,c).start.isNotEmpty());assertTrue(e.accept(frame(10000),true,c).stop)
  assertTrue(e.accept(frame(11000),true,c).start.isEmpty());e.accept(frame(12000),false,c);assertTrue(e.accept(frame(13000),true,c).start.isNotEmpty())
 }
 @Test fun terminalRejectsMultipleCommandsAndDistinguishesReadsFromChanges(){
  assertEquals("22F190",TerminalPolicy.normalize("22 f1 90"));assertTrue(TerminalPolicy.readOnly("22F190"));assertFalse(TerminalPolicy.readOnly("14FFFFFF"));assertFalse(TerminalPolicy.readOnly("ATMA"));assertFalse(TerminalPolicy.readOnly("ATSH7E0"))
  for(raw in listOf("ATI\rATZ","010C\n","1","AT;RESET",""))assertTrue(runCatching{TerminalPolicy.normalize(raw)}.isFailure)
 }
 @Test fun tpmsNeedsHistoryRejectsOutOfOrderAndExpiresIt(){
  val d=TpmsDrop320();fun r(v:Double,t:Long)=Reading(v,"$v",t,100000+t,"valid")
  assertFalse(d.sample("FL",r(30.0,1000),1000,3.0));assertTrue(d.sample("FL",r(26.5,2000),2000,3.0));assertFalse(d.sample("FL",r(20.0,1500),2100,3.0));assertFalse(d.sample("FL",r(26.0,33000),33000,3.0));assertFalse(d.sample("FR",r(10.0,33000),33000,3.0))
 }
 @Test fun chartReadsWholeSessionKeepsSpikesGapsAndExportsBothFormats(){
  val dir=Files.createTempDirectory("chart320").toFile();val file=File(dir,"source.csv")
  file.bufferedWriter().use{w->w.appendLine(SessionStore.HEADER);for(i in 0..9999){w.appendLine(listOf("${1700000000000L+i}","real","ECU","RPM",if(i==4444)"9000"else"1000","rpm","","","","0",if(i==5000)"invalid"else"valid").joinToString(","))}}
  val catalog=logCatalog320(file);assertEquals(10000L,catalog.rows);val series=logSeries320(file,catalog.channels,catalog.start,catalog.end).single();assertTrue(series.points.size<=3000);assertTrue(series.points.any{it.value==9000.0});assertTrue(series.points.any{it.value==null})
  val excel=exportWide320(file,dir,true).readText();val mlv=exportWide320(file,dir,false).readText();assertTrue(excel.startsWith("\uFEFF\"Time\";"));assertTrue(excel.contains("\"0,001\""));assertTrue(mlv.startsWith("\"Time\","));assertTrue(mlv.contains("\"0.001\""));assertFalse(mlv.contains("\"5.0\",\"1000.0\""));assertEquals(10001,mlv.lines().filter{it.isNotBlank()}.size)
  dir.deleteRecursively()
 }
 @Test fun triggerDoesNotUseStalePedal(){
  val c=ExperienceConfig(trigger=true);val r=Reading(95.0,"95",1000,100000,"valid")
  assertTrue(autoTriggerHit(DashboardState(connected=true,experience=c,readings=mapOf("49" to r)),1000))
  assertFalse(autoTriggerHit(DashboardState(connected=true,experience=c,readings=mapOf("49" to r.copy(quality="stale"))),1000));assertFalse(autoTriggerHit(DashboardState(connected=false,experience=c,readings=mapOf("49" to r)),1000))
 }
}
