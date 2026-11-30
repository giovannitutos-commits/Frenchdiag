package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files
class SessionStoreTest {
    @Test fun creationDateIsStableWhenRecordingModifiesTheFile() {
        val store=SessionStore(Files.createTempDirectory("dates").toFile())
        val file=store.start("real","OBD-II")
        val expected=java.text.SimpleDateFormat("yyyyMMdd-HHmmss-SSS",java.util.Locale.US).parse(file.nameWithoutExtension)!!.time
        file.setLastModified(expected+86400000)
        assertEquals(expected,store.list().single().created)
        val imported=store.importText("timestamp,parameter,value\n1000,RPM,800\n")
        assertEquals(imported.nameWithoutExtension.removePrefix("IMPORTADO-").toLong(),store.list().first{it.name==imported.name}.created)
    }
    @Test fun recordsKeepSeparateSessionsAndRejectPathTraversal() {
        val store=SessionStore(Files.createTempDirectory("sessions").toFile())
        store.start("real","EDC17C60");Thread.sleep(3);store.start("simulado","EDC17C60")
        assertEquals(2,store.list().size)
        try{store.file("../outside.csv");fail()}catch(_:IllegalArgumentException){}
    }
    @Test fun importsLegacyAndCalculatesStatsWithoutInventingUnits() {
        val store=SessionStore(Files.createTempDirectory("sessions").toFile())
        val file=store.importText("Time;Revs;FAPtemp\n10:00;1000;200,5\n10:01;2000;300,5\n")
        val stats=store.stats(file.name).associateBy{it.parameter.substringAfter(" · ")}
        assertEquals(1500.0,stats.getValue("Revs").average,.01)
        assertEquals(250.5,stats.getValue("FAPtemp").average,.01)
        assertEquals("",stats.getValue("Revs").unit)
    }
    @Test fun originalDateTimeHeadersCanChangeWithinLog() {
        val store=SessionStore(Files.createTempDirectory("sessions").toFile())
        val file=store.importText("Date;Time;Revs;\n2026-10-31;12:00;1000;\nDate;Time;FAPtemp;\n2026-10-31;12:01;250;\n")
        assertTrue(file.readText().contains("2026-10-31 12:00"))
        assertEquals(2,store.stats(file.name).size)
    }
    @Test fun quotedCsvRoundTrip() {
        val values=listOf("quote\"s","a,b","", "value")
        assertEquals(values,SessionStore.parse(values.joinToString(",",transform=SessionStore::quote)))
    }
    @Test fun cannotDeleteActiveSession() {
        val store=SessionStore(Files.createTempDirectory("sessions").toFile())
        val file=store.start("real","OBD-II")
        try{store.delete(file.name);fail()}catch(_:IllegalStateException){}
        store.finish();store.delete(file.name);assertEquals(0,store.list().size)
    }
}
