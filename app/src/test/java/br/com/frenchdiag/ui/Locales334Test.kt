package br.com.frenchdiag.ui
import br.com.frenchdiag.data.AppText
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class Locales334Test {
 @Test fun eachOfflineLocaleTranslatesAndPreservesCodesAndTemplateValues(){
  val context=RuntimeEnvironment.getApplication()
  AppText.install(context)
  val expected=mapOf("en-US" to "Charts","es-ES" to "Gráficos","fr-FR" to "Graphiques","de-DE" to "Diagramme","it-IT" to "Grafici")
  expected.forEach{(tag,label)->
   AppText.choose(context,tag)
   assertEquals(label,AppText.text("Gráficos"))
   assertEquals(tag,AppText.locale.toLanguageTag())
   assertEquals("P107A(00)",AppText.text("P107A(00)"))
   assertTrue(AppText.text("12 códigos retornados").contains("12"))
   AppText.install(context);assertEquals(tag,AppText.tag)
  }
  AppText.choose(context,"pt-BR")
 }
}
