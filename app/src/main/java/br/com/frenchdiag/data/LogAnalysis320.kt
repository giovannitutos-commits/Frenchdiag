package br.com.frenchdiag.data

import java.io.File
import java.util.Locale

data class LogChannel320(val key:String,val label:String,val unit:String)
data class LogCatalog320(val channels:List<LogChannel320>,val start:Long,val end:Long,val rows:Long)
data class LogPoint320(val at:Long,val value:Double?)
data class LogSeries320(val channel:LogChannel320,val points:List<LogPoint320>)
private fun logKey320(a:List<String>)=a.getOrNull(2).orEmpty()+"\u001f"+a.getOrNull(3).orEmpty()+"\u001f"+a.getOrNull(5).orEmpty()
private fun logAt320(a:List<String>)=SessionStore.timestamp(a.firstOrNull()) ?: SessionStore.timestamp(a.getOrNull(7))
private fun scanLog320(file:File,accept:(List<String>)->Unit){file.inputStream().use{input->val records=SessionStore.CsvRecords(input);records.next();while(true){val line=records.next() ?: break;accept(SessionStore.parse(line))}}}
fun logCatalog320(file:File):LogCatalog320 {
 val channels=linkedMapOf<String,LogChannel320>();var start=Long.MAX_VALUE;var end=Long.MIN_VALUE;var rows=0L
 scanLog320(file){a->val at=logAt320(a);val number=a.getOrNull(4)?.toDoubleOrNull();if(at!=null && number?.isFinite()==true){rows++;start=minOf(start,at);end=maxOf(end,at);val key=logKey320(a);if(key in channels || channels.size<1024)channels[key]=LogChannel320(key,a.getOrNull(2).orEmpty()+" · "+a.getOrNull(3).orEmpty(),a.getOrNull(5).orEmpty())}}
 require(rows>0){"O arquivo não contém amostras numéricas com horário reconhecido."};return LogCatalog320(channels.values.toList(),start,end,rows)
}
/** Each bucket retains its first, minimum, maximum and last sample, including invalid gaps. */
fun logSeries320(file:File,selected:List<LogChannel320>,from:Long,to:Long):List<LogSeries320> {
 require(selected.size<=4 && from<=to)
 data class Bucket(var first:LogPoint320?=null,var low:LogPoint320?=null,var high:LogPoint320?=null,var last:LogPoint320?=null,var gap:LogPoint320?=null){
  fun add(p:LogPoint320){if(first==null)first=p;last=p;if(p.value==null){gap=p;return};if(low?.value==null || p.value<low!!.value!!)low=p;if(high?.value==null || p.value>high!!.value!!)high=p}
  fun points()=listOfNotNull(first,low,high,last,gap).distinct().sortedBy{it.at}
 }
 val buckets=selected.associate{it.key to sortedMapOf<Int,Bucket>()};val span=(to-from).coerceAtLeast(1)
 scanLog320(file){a->val at=logAt320(a) ?: return@scanLog320;if(at !in from..to)return@scanLog320;val map=buckets[logKey320(a)] ?: return@scanLog320;val index=(((at-from).toDouble()/span)*599).toInt().coerceIn(0,599)
  val value=a.getOrNull(4)?.toDoubleOrNull()?.takeIf{it.isFinite() && a.getOrNull(10) !in listOf("invalid","stale","unavailable")};map.getOrPut(index){Bucket()}.add(LogPoint320(at,value))}
 return selected.map{LogSeries320(it,buckets.getValue(it.key).values.flatMap{b->b.points()}.sortedBy{p->p.at})}
}
fun exportWide320(source:File,destination:File,excel:Boolean):File {
 val catalog=logCatalog320(source);val columns=catalog.channels;require(columns.size<=1024)
 destination.mkdirs();val target=File(destination,source.nameWithoutExtension+if(excel)"-excel.csv"else"-megalogviewer.csv");val pending=File(destination,target.name+".tmp")
 val separator=if(excel)';'else','
 fun quote(s:String)="\""+s.replace("\"","\"\"")+"\""
 fun number(v:Double)=if(excel)v.toString().replace('.',',')else v.toString()
 try{pending.bufferedWriter(Charsets.UTF_8).use{out->
  if(excel)out.write("\uFEFF")
  out.appendLine((listOf("Time")+columns.map{it.label+" ["+it.unit+"]"}+listOf("Event")).joinToString(separator.toString(),transform=::quote))
  var stamp:Long?=null;val values=mutableMapOf<String,String>()
  fun flush(){val at=stamp ?: return;out.appendLine((listOf(number((at-catalog.start)/1000.0))+columns.map{values[it.key].orEmpty()}+listOf(values["__event__"].orEmpty())).joinToString(separator.toString(),transform=::quote));values.clear()}
  scanLog320(source){a->val at=logAt320(a) ?: return@scanLog320;if(stamp!=at){flush();stamp=at}
   val v=a.getOrNull(4)?.toDoubleOrNull()?.takeIf{it.isFinite() && a.getOrNull(10) !in listOf("stale","invalid","unavailable")}
   if(a.getOrNull(3)=="__event__" && a.getOrNull(10)=="event")values["__event__"]=a.getOrNull(6).orEmpty()else values[logKey320(a)]=v?.let(::number).orEmpty()
  };flush()
 };check(pending.renameTo(target)){"Não foi possível concluir a exportação."};return target}finally{pending.delete()}
}
