package br.com.frenchdiag.data

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
class WorkshopDescriptionsTest {
    private fun capture()=WorkshopCapture(at=1,vehicle="Carro A",profile="MED17_4_2",stage="Antes",source="Leituras ao vivo",codes=listOf("P107A","P2222"),values=emptyList())
    @Test fun descriptionsUseSelectedCatalogAndUnknownCodesRemainUnchanged() {
        val c=WorkshopDescriptions.resolve(capture(),mapOf(0x107A to ("Descrição da central" to "Condição da falha")))
        assertEquals("Descrição da central — Condição da falha",c.descriptions["P107A"])
        assertEquals("P2222",WorkshopDescriptions.line(c,"P2222"))
        assertTrue(WorkshopPdf.lines(c).contains("P107A — Descrição da central — Condição da falha"))
        assertTrue(WorkshopDescriptions.resolve(capture(),emptyMap()).descriptions.isEmpty())
        assertEquals(0x107A,WorkshopDescriptions.codeNumber("P107A"))
        assertEquals(0xffff,WorkshopDescriptions.codeNumber("U3FFF"))
        assertNull(WorkshopDescriptions.codeNumber("P9999"))
    }
    @Test fun beforeAndAfterKeepTheirOwnDescriptionsIncludingCodesNoLongerReturned() {
        val before=capture().copy(descriptions=mapOf("P107A" to "Descrição na captura anterior"))
        val after=before.copy(id="after",at=2,stage="Depois",codes=listOf("P2222"),descriptions=mapOf("P2222" to "Outra descrição"))
        val lines=WorkshopPdf.lines(after,before)
        assertTrue(lines.contains("P107A — Descrição na captura anterior"))
        assertTrue(lines.contains("P2222 — Outra descrição"))
        assertTrue(lines.contains("Não retornaram: P107A"))
    }
    @Test fun savedDescriptionsSurviveCatalogChangesAndLegacyCapturesCanBeEnriched() {
        val dir=kotlin.io.path.createTempDirectory().toFile();val file=File(dir,"captures.json");val store=WorkshopStore(file)
        try {
            val c=capture().copy(descriptions=mapOf("P107A" to "Descrição preservada"))
            store.save(listOf(c));assertEquals(c,store.load().single())
            assertEquals("Descrição preservada",WorkshopDescriptions.resolve(c,mapOf(0x107A to ("Nova descrição" to ""))).descriptions["P107A"])
            val json=JSONArray(file.readText());json.getJSONObject(0).remove("descriptions");file.writeText(json.toString())
            val legacy=store.load().single();assertTrue(legacy.descriptions.isEmpty())
            assertEquals("Descrição do perfil",WorkshopDescriptions.resolve(legacy,mapOf(0x107A to ("Descrição do perfil" to ""))).descriptions["P107A"])
        }finally{dir.deleteRecursively()}
    }
}
