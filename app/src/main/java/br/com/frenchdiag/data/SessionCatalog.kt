package br.com.frenchdiag.data
import java.io.File
import java.text.Normalizer
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.json.JSONObject
import org.json.JSONArray

data class SessionMetadata(val title:String="",val note:String="")
data class SessionFilter(val query:String="",val startDay:Long?=null,val endDay:Long?=null,val startMinute:Int?=null,val endMinute:Int?=null,val kind:String="all",val oldestFirst:Boolean=false):java.io.Serializable {
 fun valid()=startDay==null || endDay==null || startDay<=endDay
 fun matches(s:SessionInfo,zone:TimeZone=TimeZone.getDefault()):Boolean {
  if(!valid())return false
  val c=Calendar.getInstance(zone).apply{timeInMillis=s.created};val minute=c.get(Calendar.HOUR_OF_DAY)*60+c.get(Calendar.MINUTE)
  fun day(t:Long)=Calendar.getInstance(zone).apply{timeInMillis=t;set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)}
  if(startDay!=null && s.created<day(startDay).timeInMillis)return false
  if(endDay!=null && s.created>=day(endDay).apply{add(Calendar.DAY_OF_MONTH,1)}.timeInMillis)return false
  if(startMinute!=null && endMinute!=null){if(startMinute<=endMinute){if(minute !in startMinute..endMinute)return false}else if(minute<startMinute && minute>endMinute)return false}
  else if(startMinute!=null && minute<startMinute)return false else if(endMinute!=null && minute>endMinute)return false
  if(kind=="imported" && !s.name.startsWith("IMPORTADO-"))return false
  if(kind=="simulated" && !s.name.startsWith("SIMULADO-"))return false
  if(kind=="real" && (s.name.startsWith("IMPORTADO-") || s.name.startsWith("SIMULADO-")))return false
  fun key(v:String)=Normalizer.normalize(v,Normalizer.Form.NFD).replace(Regex("\\p{M}+"),"").lowercase(Locale.ROOT)
  val hay=key("${s.title} ${s.note} ${s.name}")
  return key(query).trim().split(Regex("\\s+")).all{it in hay}
 }
 fun apply(sessions:List<SessionInfo>)=sessions.filter{matches(it)}.let{if(oldestFirst)it.sortedBy{it.created}else it.sortedByDescending{it.created}}
}
internal fun SessionStore.metadataFile(name:String)=File(file(name).parentFile,name+".meta.json")
internal fun SessionStore.readMetadata(name:String):SessionMetadata=runCatching{val j=JSONObject(metadataFile(name).readText());SessionMetadata(j.optString("title").take(80),j.optString("note").take(2000))}.getOrDefault(SessionMetadata())
internal fun SessionStore.writeMetadata(name:String,title:String,note:String){
 val target=metadataFile(name);require(title.length<=80 && note.length<=2000){"Nome ou nota muito longos."}
 val temporary=File(target.parentFile,target.name+".tmp")
 temporary.writeText(JSONObject().put("title",title.trim()).put("note",note.trim()).toString())
 check(temporary.renameTo(target)){"Não foi possível salvar a identificação do registro."}
}
internal fun sessionExportName(original:String,title:String):String {
 if(title.isBlank())return original
 val clean=Normalizer.normalize(title,Normalizer.Form.NFD).replace(Regex("\\p{M}+"),"").replace(Regex("[^A-Za-z0-9_-]+"),"-").trim('-','_').take(80).ifBlank{"registro"}
 return "$clean-${original.removeSuffix(".csv")}.csv"
}
/** Individual snapshots are copied under the store lock; ZIP compression holds no recording lock. */
fun SessionStore.exportArchive(names:List<String>,destination:File):File {
 require(names.isNotEmpty()){"Nenhum CSV selecionado."};destination.mkdirs()
 val staging=File(destination,"snapshot-${java.util.UUID.randomUUID()}").apply{mkdirs()}
 val target=File(destination,"FrenchDiag-registros-${System.currentTimeMillis()}.zip");val partial=File(destination,target.name+".tmp")
 try {
  val manifest=JSONArray();val notes=StringBuilder("FrenchDiag · Registros exportados\nOs CSV preservam os dados originais.\n\n");val info=synchronized(this){list().associateBy{it.name}};val files=names.distinct().map{name->
   val copied=synchronized(this){val source=file(name);val meta=readMetadata(name);val snapshot=snapshot(name,staging)
    notes.append(snapshot.name).append("\nNome: ").append(meta.title.ifBlank{name}).append("\nData: ").append(java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss z",Locale.getDefault()).format(java.util.Date(info[name]?.created ?: source.lastModified()))).append("\nNota: ").append(meta.note.ifBlank{"Sem nota"}).append("\n\n")
    manifest.put(JSONObject().put("original",name).put("csv",snapshot.name).put("title",meta.title).put("note",meta.note).put("bytes",snapshot.length()).put("created",info[name]?.created ?: source.lastModified()));snapshot}
   copied
  }
  ZipOutputStream(partial.outputStream().buffered()).use{zip->
   files.forEach{csv->zip.putNextEntry(ZipEntry(csv.name));csv.inputStream().use{it.copyTo(zip)};zip.closeEntry()}
   zip.putNextEntry(ZipEntry("notas-dos-registros.txt"));zip.write(notes.toString().toByteArray(Charsets.UTF_8));zip.closeEntry()
   zip.putNextEntry(ZipEntry("registros.json"));zip.write(JSONObject().put("version",1).put("sessions",manifest).toString(2).toByteArray(Charsets.UTF_8));zip.closeEntry()
  }
  check(partial.renameTo(target)){"Não foi possível concluir a exportação."};return target
 }finally{partial.delete();staging.deleteRecursively()}
}
