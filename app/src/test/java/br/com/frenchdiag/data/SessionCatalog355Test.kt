package br.com.frenchdiag.data
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import java.io.File
import java.util.*
import java.util.zip.ZipFile
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class SessionCatalog355Test {
 private fun store():SessionStore {val dir=File(RuntimeEnvironment.getApplication().cacheDir,"catalog355-${System.nanoTime()}").apply{mkdirs()};for(name in listOf("20261117-090000-000.csv","20261117-220000-000.csv"))File(dir,name).writeText(SessionStore.HEADER+"\n");return SessionStore(dir)}
 private fun at(day:Int,hour:Int=0,min:Int=0)=Calendar.getInstance().apply{clear();set(2026,10,day,hour,min)}.timeInMillis
 @Test fun titleAndNotesDoNotAlterCsvOrRecordingDate(){
  val s=store();val first=s.list().first();val original=s.file(first.name).readBytes()
  s.identify(first.name,"Etanol · motor frio","3ª marcha, 70 °C\nSem ar-condicionado")
  val changed=s.list().first{it.name==first.name};assertEquals(first.created,changed.created);assertEquals("Etanol · motor frio",changed.title);assertTrue(changed.note.contains("70"));assertArrayEquals(original,s.file(first.name).readBytes())
  val export=s.snapshot(first.name,File(RuntimeEnvironment.getApplication().cacheDir,"export355"));assertTrue(export.name.startsWith("Etanol-motor-frio"));assertArrayEquals(original,export.readBytes())
 }
 @Test fun zipContainsEachCsvAndMetadataWithCollisionSafeNames(){
  val s=store();val names=s.list().map{it.name};names.forEach{s.identify(it,"Mesmo nome","Condição teste")}
  val archive=s.exportArchive(names+names.first(),File(RuntimeEnvironment.getApplication().cacheDir,"zip355"))
  ZipFile(archive).use{zip->val entries=zip.entries().asSequence().map{it.name}.toList();assertEquals(2,entries.count{it.endsWith(".csv")});assertEquals(4,entries.size)
   val j=org.json.JSONObject(zip.getInputStream(zip.getEntry("registros.json")).bufferedReader().readText());assertEquals(2,j.getJSONArray("sessions").length());assertTrue(j.toString().contains("Condição teste"))
  }
  val one=s.exportArchive(listOf(names.first()),archive.parentFile!!);ZipFile(one).use{assertEquals(1,it.entries().asSequence().count{e->e.name.endsWith(".csv")})}
 }
 @Test fun metadataMissingOrDamagedDoesNotHideOldLogsAndDeleteRemovesIt(){
  val s=store();val name=s.list().first().name;File(s.file(name).parentFile,name+".meta.json").writeText("corrupt")
  assertEquals(2,s.list().size);assertEquals("",s.list().first{it.name==name}.title)
  s.identify(name,"Teste","Nota");val meta=File(s.file(name).parentFile,name+".meta.json");s.delete(name);assertFalse(meta.exists());assertEquals(1,s.list().size)
 }
 @Test fun filtersCombineNameNoteDatesAndHourAndSupportMidnight(){
  val logs=listOf(SessionInfo("a.csv",1,at(17,9),at(17,9),"Etanol frio","Terceira marcha"),SessionInfo("b.csv",1,at(17,23),at(17,23),"Quente",""),SessionInfo("c.csv",1,at(18,1),at(18,1),"Quente",""))
  assertEquals(listOf("a.csv"),SessionFilter(query="etanol terceira",startDay=at(17),endDay=at(17),startMinute=8*60,endMinute=10*60).apply(logs).map{it.name})
  assertEquals(setOf("b.csv","c.csv"),SessionFilter(startMinute=22*60,endMinute=2*60).apply(logs).map{it.name}.toSet())
  assertTrue(SessionFilter(startDay=at(18),endDay=at(17)).apply(logs).isEmpty())
  assertEquals(3,SessionFilter().apply(logs).size)
 }
 @Test fun inclusiveLastMinuteAndAccentedSearchAreCorrect(){
  val row=SessionInfo("a.csv",1,at(17,10,30)+59000,at(17,10,30)+59000,"Aceleração","Gasolina")
  assertTrue(SessionFilter(query="aceleracao",endDay=at(17),endMinute=630).matches(row))
  assertFalse(SessionFilter(endMinute=629).matches(row))
 }
 @Test fun exportAndMetadataRejectUnsafePathsAndEmptySelections(){
  val s=store();val name=s.list().first().name;s.identify(name,"../../Teste","Nota")
  assertFalse(sessionExportName(name,"../../Teste").contains('/'))
  assertThrows(IllegalArgumentException::class.java){s.identify("../escape.csv","x","")}
  assertThrows(IllegalArgumentException::class.java){s.exportArchive(emptyList(),File(RuntimeEnvironment.getApplication().cacheDir,"empty355"))}
 }
}
