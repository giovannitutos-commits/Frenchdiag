package br.com.frenchdiag.data

import android.content.res.Configuration
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
class LocalizationTest {
    private fun locale(value:Locale) {AppText.refresh(Configuration(RuntimeEnvironment.getApplication().resources.configuration).apply{setLocale(value)})}
    @Test fun languageIsSelectedFromSystemAndUnsupportedLanguagesUseUsEnglish() {
        locale(Locale("pt","BR"));assertEquals("pt-BR",AppText.tag)
        locale(Locale("pt","PT"));assertEquals("pt-BR",AppText.tag)
        locale(Locale.US);assertEquals("en-US",AppText.tag)
        locale(Locale.UK);assertEquals("en-US",AppText.tag)
        locale(Locale.FRANCE);assertEquals("fr-FR",AppText.tag)
        locale(Locale.JAPAN);assertEquals("en-US",AppText.tag)
    }
    @Test fun dynamicLabelsAndNestedValuesTranslateWithoutChangingIdentifiers() {
        locale(Locale.US)
        assertEquals("Settings",AppText.text("Configurações"))
        assertEquals("Alarm for Coolant",AppText.text("Alarme de Arrefecimento"))
        assertEquals("Vehicle: MED17_4_2",AppText.text("Veículo: MED17_4_2"))
        assertEquals("MED17_4_2",AppText.text("MED17_4_2"))
        assertEquals("P107A",AppText.text("P107A"))
        assertTrue(AppText.text("Conexão · Dados recentes · detalhes").contains("Recent data"))
        assertFalse(AppText.text("Histórico de alarmes · 3").contains("{0}"))
    }
    @Test fun portugueseElectricalFaultDescriptionsPreservePolarity() {
        locale(Locale("pt","BR"))
        assertEquals("Curto-circuito à massa",AppText.text("Short circuit to earth"))
        assertEquals("Curto-circuito ao positivo da bateria",AppText.text("Short circuit to battery positive"))
        assertEquals("Circuito aberto",AppText.text("Open circuit"))
        assertEquals("Short circuit to ground",AppText.withLanguage("en-US"){AppText.text("Short circuit to earth")})
        assertEquals("pt-BR",AppText.tag)
    }
    @Test fun allAvailableDtcDescriptionsHaveOfflinePortugueseAndEnglishEntries() {
        val app=RuntimeEnvironment.getApplication()
        fun read(name:String)=JSONObject(app.assets.open("i18n/$name.json").bufferedReader().use{it.readText()})
        val pt=read("catalog_pt-BR");val en=read("catalog_en-US");val catalog=PsaCatalog(app)
        var fields=0
        catalog.profiles.forEach{p->catalog.faultDefinitions(p.name).values.forEach{pair->listOf(pair.first,pair.second).filter{it.isNotBlank()}.forEach{raw->
            assertTrue("Portuguese missing: $raw",pt.has(raw));assertTrue("US English missing: $raw",en.has(raw))
            assertTrue(pt.getString(raw).isNotBlank());assertTrue(en.getString(raw).isNotBlank());fields++
        }}}
        assertTrue(fields>30000)
    }
    @Test fun reportLanguageIsPinnedForTheWholeExportAndThenRestored() {
        locale(Locale("pt","BR"))
        AppText.withLanguage("en-US") {
            assertEquals("Workshop report",AppText.text("Relatório para oficina"))
            assertEquals(Locale.US,AppText.locale)
            assertTrue(AppText.datePattern.startsWith("MM/dd"))
        }
        assertEquals("Relatório para oficina",AppText.text("Relatório para oficina"))
        assertTrue(AppText.datePattern.startsWith("dd/MM"))
    }
}
