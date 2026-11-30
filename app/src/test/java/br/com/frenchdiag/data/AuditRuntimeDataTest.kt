package br.com.frenchdiag.data
import android.os.SystemClock
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock
import java.nio.file.Files
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class AuditRuntimeDataTest {
    private fun p()=PsaParam("RPM","","21C18001","rpm",6,10,"integer","text",1.0,6000,0,0,emptyMap(),0,0,1)
    @Test fun snapshotTimestampDoesNotReplaceChannelAcquisitionAndStaleSamplesAreExcluded() {
        val store=SessionStore(Files.createTempDirectory("quality").toFile());val file=store.start("real","MED17_4_2")
        val r=Reading(800.0,"800",SystemClock.elapsedRealtime(),1700000000000)
        ShadowSystemClock.advanceBy(Duration.ofSeconds(3));store.append("real","MED17_4_2",mapOf(p() to r))
        val first=store.samples(file.name).single()
        assertEquals("1700000000000",first[7]);assertEquals("3000",first[9]);assertEquals("valid",first[10])
        ShadowSystemClock.advanceBy(Duration.ofSeconds(16));store.append("real","MED17_4_2",mapOf(p() to r))
        assertEquals("stale",store.samples(file.name).last()[10]);assertEquals(1,store.stats(file.name).single().count)
    }
    @Test fun learningProgressSurvivesRecreationAndCannotSkipTheIgnitionInterval() {
        val prefs=RuntimeEnvironment.getApplication().getSharedPreferences("audit-learning",0);prefs.edit().clear().commit()
        val state=LearningWorkflow("EDC17C10_BR2","Reset",mapOf("EGR" to "Aprendido"),phase="ignition_off",acknowledgedAt=100,ignitionOffAt=200,offElapsed=1000)
        LearningWorkflowStore(prefs).save(state)
        val restored=LearningWorkflowStore(prefs).load()!!
        assertEquals(state,restored);assertFalse(restored.canReconnect(30999));assertTrue(restored.canReconnect(31000));assertFalse(restored.canReconnect(500))
    }
    @Test fun workshopPersistsRawDtcSubtypeStatusAndSampleMetadata() {
        val fault=PsaFault("P1234","28","Descrição","Detalhe","123456","56")
        val capture=WorkshopCapture(vehicle="Teste",profile="MED17_4_4v2",stage="Antes",source="Leituras ao vivo",codes=listOf(fault.fullCode),values=listOf(ReportValue("Rotação",800.0,"rpm",1700000000000,120,"valid")),rawFaults=listOf(fault))
        val store=WorkshopStore(java.io.File(Files.createTempDirectory("faults").toFile(),"workshop.json"));store.save(listOf(capture))
        val restored=store.load().single();assertEquals(capture,restored)
        assertTrue(WorkshopPdf.lines(restored).any{it.contains("123456") && it.contains("28")})
        assertEquals("56",restored.rawFaults.single().subtype)
    }
    @Test fun activeSessionSnapshotsContainOnlyWholeCsvRecords() {
        val store=SessionStore(Files.createTempDirectory("snapshot-lock").toFile());val source=store.start("real","P")
        val writer=Thread{repeat(100){store.append("real","P",mapOf(p() to Reading(it.toDouble(),"a\nb,\"c\"",SystemClock.elapsedRealtime())))}}
        writer.start()
        repeat(10){val copy=store.snapshot(source.name,Files.createTempDirectory("copy").toFile());val reader=SessionStore.CsvRecords(copy.inputStream());assertEquals(SessionStore.HEADER,reader.next());while(true){val line=reader.next() ?: break;assertEquals(11,SessionStore.parse(line).size)}}
        writer.join();assertEquals(100,store.stats(source.name).single().count)
    }
}
