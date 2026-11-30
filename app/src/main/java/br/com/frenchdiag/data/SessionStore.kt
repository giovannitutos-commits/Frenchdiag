package br.com.frenchdiag.data

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SessionInfo(val name:String,val bytes:Long,val modified:Long,val created:Long=modified,val title:String="",val note:String="")
data class SamplePage(val rows:List<List<String>>,val nextOffset:Long,val hasMore:Boolean)
data class Stat(val parameter:String,val count:Int,val min:Double,val max:Double,val average:Double,val unit:String)

/** Long-format CSV, shared by generic OBD and every manufacturer profile. */
class SessionStore(private val directory:File) {
    init { directory.mkdirs() }
    var current:File?=null;private set
    @Synchronized fun start(mode:String,profile:String):File {
        val prefix=if(mode=="simulado")"SIMULADO-" else ""
        val name=prefix+SimpleDateFormat("yyyyMMdd-HHmmss-SSS",Locale.US).format(Date())+".csv"
        return File(directory,name).also {it.writeText(HEADER+"\n");current=it}
    }
    @Synchronized fun append(mode:String,profile:String,readings:Map<PsaParam,Reading>)=appendBatch(mode,listOf(profile to readings))
    /** Primary ECU and optional modules share one append per recording interval. */
    @Synchronized fun appendBatch(mode:String,frames:List<Pair<String,Map<PsaParam,Reading>>>) {
        appendAt(mode,frames,System.currentTimeMillis(),android.os.SystemClock.elapsedRealtime())
    }
    @Synchronized fun appendAt(mode:String,frames:List<Pair<String,Map<PsaParam,Reading>>>,time:Long,now:Long) {
        val file=current ?: return
        val text=buildString { frames.forEach{(profile,readings)->readings.forEach{(p,r)->
            append(listOf(time.toString(),mode,profile,p.label,r.value?.toString() ?: "",p.unit,r.display,
                r.acquiredAt.toString(),r.time.toString(),(now-r.time).coerceAtLeast(0).toString(),
                if(r.quality=="unavailable")"unavailable"else if(!ReadingFreshness.fresh(p.label,r.time,now))"stale"else r.quality).joinToString(",",transform=::quote));append('\n')
        }}}
        if(text.isNotEmpty())file.appendText(text)
    }
    @Synchronized fun appendEvent(mode:String,profile:String,note:String):Boolean {
        val file=current ?: return false;val wall=System.currentTimeMillis();val mono=android.os.SystemClock.elapsedRealtime()
        file.appendText(listOf(wall,mode,profile,"__event__","","",note.take(200),wall,mono,0,"event").joinToString(","){quote(it.toString())}+"\n");return true
    }
    @Synchronized fun identify(name:String,title:String,note:String){writeMetadata(name,title,note)}
    @Synchronized fun list()=directory.listFiles()?.filter{it.isFile && it.extension=="csv"}?.sortedByDescending{it.lastModified()}?.map{readMetadata(it.name).let{meta->SessionInfo(it.name,it.length(),it.lastModified(),createdAt(it),meta.title,meta.note)}} ?: emptyList()
    private fun createdAt(file:File):Long {
        val name=file.nameWithoutExtension.removePrefix("SIMULADO-")
        if(name.startsWith("IMPORTADO-"))return name.removePrefix("IMPORTADO-").toLongOrNull() ?: file.lastModified()
        return try{SimpleDateFormat("yyyyMMdd-HHmmss-SSS",Locale.US).apply{isLenient=false}.parse(name)?.time ?: file.lastModified()}catch(_:Exception){file.lastModified()}
    }
    fun file(name:String):File {
        require(File(name).name==name){"Nome de sessão inválido."}
        return File(directory,name).also{require(it.isFile){"Sessão não encontrada."}}
    }
    @Synchronized fun delete(name:String) { val f=file(name);check(f!=current){"Encerre a sessão antes de excluí-la."};check(f.delete()){ "Não foi possível excluir a sessão." };File(directory,f.name+".index").delete();File(directory,f.nameWithoutExtension+".original").delete();File(directory,f.name+".meta.json").delete() }
    @Synchronized fun deleteAll(names:List<String>) {
        val targets=names.distinct().map(::file)
        check(targets.none{it==current}){"Encerre a sessão ativa antes de excluir o grupo."}
        targets.forEach{delete(it.name)}
    }
    @Synchronized fun finish(){current=null}
    @Synchronized fun exportOriginal(name:String,destination:File):File {
        val normalized=file(name)
        val source=File(directory,normalized.nameWithoutExtension+".original")
        require(source.isFile){"Esta sessão não possui um arquivo original importado."}
        destination.mkdirs()
        return File(destination,normalized.nameWithoutExtension+"-original.csv").also{source.copyTo(it,overwrite=true)}
    }
    /** Copy while holding the same monitor used by append: a complete immutable CSV snapshot. */
    @Synchronized fun snapshot(name:String?,destination:File):File {
        val source=name?.let(::file) ?: current ?: list().firstOrNull()?.let{file(it.name)} ?: error("Nenhuma sessão disponível.")
        destination.mkdirs()
        val target=File(destination,sessionExportName(source.name,readMetadata(source.name).title))
        source.inputStream().use{input->target.outputStream().use{input.copyTo(it)}}
        val digest=java.security.MessageDigest.getInstance("SHA-256")
        target.inputStream().use{input->val buffer=ByteArray(8192);while(true){val n=input.read(buffer);if(n<0)break;digest.update(buffer,0,n)}}
        File(destination,target.name+".sha256").writeText(digest.digest().joinToString(""){"%02x".format(it)})
        return target
    }
    fun importText(text:String):File=importStream(text.byteInputStream())
    /** Stream both the untouched source and the normalized records; memory is bounded per record. */
    @Synchronized fun importStream(input:java.io.InputStream):File {
        var stamp=System.currentTimeMillis()
        while(File(directory,"IMPORTADO-$stamp.original").exists() || File(directory,"IMPORTADO-$stamp.csv").exists())stamp++
        val original=File(directory,"IMPORTADO-$stamp.original")
        val target=File(directory,"IMPORTADO-$stamp.csv")
        val temporary=File(directory,target.name+".pending")
        input.use{source->original.outputStream().use{source.copyTo(it)}}
        var valid=0L
        try {
            original.inputStream().use { source->
                val records=CsvRecords(source)
                val first=records.next()?.removePrefix("\uFEFF") ?: error("Arquivo vazio.")
                val separator=delimiter(first)
                var header=parse(first,separator)
                val longFormat=header.containsAll(listOf("timestamp","parameter","value"))
                temporary.bufferedWriter().use { writer->
                    writer.appendLine(HEADER)
                    val indexes=HEADER.split(',').map{header.indexOf(it)}
                    while(true) {
                        val line=records.next() ?: break
                        if(line.isBlank())continue
                        val a=parse(line,separator)
                        if(longFormat) {
                            val row=indexes.map{a.getOrNull(it).orEmpty()}.toMutableList()
                            if(row[3].isBlank() || metadata(row[3]))continue
                            val measured=measurement(row[4]);val numeric=measured.first
                            if(row[6].isBlank())row[6]=row[4]
                            if(numeric!=null)row[4]=numeric.toString()else row[4]=""
                            if(row[5].isBlank())row[5]=measured.second
                            val present=row[6].trim().lowercase() !in absent
                            if(row[10].isEmpty())row[10]=if(numeric!=null)"legacy" else if(present)"text"else"unavailable"
                            if((numeric!=null || present) && row[10] !in listOf("invalid","unavailable","stale"))valid++
                            writer.appendLine(row.joinToString(",",transform=::quote))
                        } else {
                            require(header.size>=2){"Formato de log não reconhecido."}
                            if(a.take(2).map{it.lowercase()}==listOf("date","time")){header=a;continue}
                            val dateTime=header.take(2).map{it.lowercase()}==listOf("date","time")
                            val timestamp=if(dateTime)a.take(2).joinToString(" ")else a.firstOrNull().orEmpty()
                            for(i in (if(dateTime)2 else 1) until minOf(a.size,header.size)) {
                                val label=header[i].trim()
                                if(label.isBlank() || metadata(label))continue
                                val raw=a[i]
                                val measured=measurement(raw);val number=measured.first
                                // Recognized text-only channels are valid too; metadata never becomes a sensor.
                                val present=raw.trim().lowercase() !in absent
                                if(number!=null || present && textChannel(label))valid++
                                val unit=if('[' in label)label.substringAfter('[').substringBefore(']') else if('(' in label)label.substringAfter('(').substringBefore(')') else ""
                                val row=listOf(timestamp,"importado","legado",label,number?.toString().orEmpty(),unit.ifBlank{measured.second},raw,"","","",if(number!=null)"legacy"else if(raw.isBlank() || raw=="—")"unavailable"else"text")
                                writer.appendLine(row.joinToString(",",transform=::quote))
                            }
                        }
                    }
                }
            }
            require(valid>0){"Nenhum sensor válido reconhecido. O arquivo original foi preservado."}
            check(temporary.renameTo(target)){"Não foi possível concluir a importação."}
            ensureIndex(target)
            return target
        } finally {temporary.delete()}
    }
    @Synchronized fun stats(name:String,from:Long?=null,to:Long?=null):List<Stat> {
        data class Acc(var count:Int=0,var average:Double=0.0,var min:Double=Double.POSITIVE_INFINITY,var max:Double=Double.NEGATIVE_INFINITY,var unit:String="")
        val accum=linkedMapOf<String,Acc>()
        fun accept(a:List<String>) {
            if(a.size<7 || a.getOrNull(10) in listOf("unavailable","stale","invalid"))return
            val value=a[4].toDoubleOrNull()?.takeIf{it.isFinite()} ?: return
            require(a[2].length<=256 && a[3].length<=1024){"Identificação de canal excessivamente longa. O original foi preservado."}
            val key=a[2]+" · "+a[3]+'\u0000'+a[5]
            require(key in accum || accum.size<4096){"A análise comporta até 4096 canais distintos por sessão."}
            val acc=accum.getOrPut(key){Acc(unit=a[5])}
            acc.count++;acc.average=acc.average*((acc.count-1).toDouble()/acc.count)+value/acc.count
            acc.min=minOf(acc.min,value);acc.max=maxOf(acc.max,value)
        }
        if(from!=null || to!=null) {
            var cursor=0L
            do{val selected=page(name,cursor,2000,from,to);selected.rows.forEach(::accept);cursor=selected.nextOffset}while(selected.hasMore)
        } else file(name).inputStream().use {input->val records=CsvRecords(input);records.next()
            while(true){val line=records.next() ?: break;accept(parse(line))}
        }
        return accum.map{(key,a)->Stat(key.substringBefore('\u0000'),a.count,a.min,a.max,a.average,a.unit)}
    }
    /** Sparse byte offsets bound page memory even for multi-gigabyte sessions. */
    private fun ensureIndex(source:File):File {
        val index=File(directory,source.name+".index")
        val signature="v2,${source.length()},${source.lastModified()},${java.util.TimeZone.getDefault().id}"
        if(index.isFile && index.bufferedReader().use{it.readLine()}==signature)return index
        val pending=File(directory,index.name+".pending")
        source.inputStream().use{input->val records=CsvRecords(input);records.next();var row=0L
            pending.bufferedWriter().use{out->
                out.appendLine(signature)
                var firstRow=0L;var firstOffset=records.offset;var low=Long.MAX_VALUE;var high=Long.MIN_VALUE
                fun flush(){out.appendLine("$firstRow,$firstOffset,$row,$low,$high");firstRow=row;firstOffset=records.offset;low=Long.MAX_VALUE;high=Long.MIN_VALUE}
                while(true){val line=records.next() ?: break;val fields=parse(line)
                    val at=timestamp(fields.getOrNull(7)) ?: timestamp(fields.firstOrNull())
                    if(at!=null){low=minOf(low,at);high=maxOf(high,at)}
                    row++;if(row%512==0L)flush()
                }
                if(row>firstRow)flush()
            }
        }
        check(pending.renameTo(index)){"Não foi possível salvar o índice de períodos."}
        return index
    }
    fun samples(name:String,start:Long=0,limit:Int=200,from:Long?=null,to:Long?=null)=page(name,start,limit,from,to).rows
    @Synchronized fun page(name:String,start:Long=0,limit:Int=200,from:Long?=null,to:Long?=null):SamplePage {
        require(start>=0 && limit in 1..2000)
        require(from==null || to==null || from<=to){"O início do período deve anteceder o fim."}
        val source=file(name);val index=ensureIndex(source)
        val result=ArrayList<List<String>>(limit)
        var cursor=start;var bytes=0;var more=false
        source.inputStream().use {input->
            index.useLines {lines->
                for(line in lines.drop(1)) {
                    val block=line.split(',').map{it.toLong()}
                    if(block[2]<=start)continue
                    if(from!=null && block[4]<from || to!=null && block[3]>to){cursor=maxOf(cursor,block[2]);continue}
                    input.channel.position(block[1]);val records=CsvRecords(input);var row=block[0]
                    while(row<block[2]) {
                        val record=records.next() ?: break
                        row++;cursor=row
                        if(row<=start)continue
                        val a=parse(record);val at=timestamp(a.getOrNull(7)) ?: timestamp(a.firstOrNull())
                        if(from!=null && (at==null || at<from) || to!=null && (at==null || at>to))continue
                        result+=a;bytes+=record.toByteArray(Charsets.UTF_8).size
                        if(result.size==limit || bytes>=2_097_152){more=true;break}
                    }
                    if(more)break
                }
            }
        }
        return SamplePage(result,cursor,more)
    }
    class CsvRecords(input:java.io.InputStream) {
        private val input=java.io.BufferedInputStream(input)
        var offset=0L;private set
        fun next():String? {
            val bytes=java.io.ByteArrayOutputStream();var quoted=false
            while(true){val c=input.read();if(c<0){check(!quoted){"CSV possui aspas sem fechamento."};return if(bytes.size()==0)null else bytes.toString("UTF-8").removeSuffix("\r")}
                offset++
                if(c==34)quoted=!quoted
                if(c==10 && !quoted)return bytes.toString("UTF-8").removeSuffix("\r")
                check(bytes.size()<1_048_576){"Um registro CSV excede 1 MB."};bytes.write(c)
            }
        }
    }
    companion object {
        fun timestamp(text:String?):Long? {
            if(text.isNullOrBlank())return null
            text.toLongOrNull()?.let{return it}
            for(pattern in listOf("yyyy-MM-dd HH:mm:ss","yyyy-MM-dd HH:mm","yyyy-MM-dd'T'HH:mm:ss.SSSXXX","dd/MM/yyyy HH:mm:ss")) {
                val position=java.text.ParsePosition(0)
                val value=SimpleDateFormat(pattern,Locale.US).apply{isLenient=false}.parse(text,position)
                if(value!=null && position.index==text.length)return value.time
            }
            return null
        }
        const val HEADER="timestamp,mode,profile,parameter,value,unit,display,sample_timestamp,sample_elapsed_ms,age_ms,quality"
        private val absent=setOf("","—","-","n/a","null","none","invalid","unavailable","indisponível","não disponível")
        private val units=setOf("v","mv","rpm","°c","℃","°f","bar","mbar","kpa","pa","psi","%","km/h","mph","km","mi","l","ms","s","g/s","kg/h","mg/imp","a","ma","nm","°","deg","l/h")
        private fun measurement(raw:String):Pair<Double?,String> {
            raw.replace(',','.').toDoubleOrNull()?.takeIf{it.isFinite()}?.let{return it to ""}
            val match=Regex("""^\s*([+-]?\d+(?:[.,]\d+)?(?:[eE][+-]?\d+)?)\s*(.+?)\s*$""").matchEntire(raw) ?: return null to ""
            val unit=match.groupValues[2]
            if(unit.lowercase() !in units)return null to ""
            return match.groupValues[1].replace(',','.').toDoubleOrNull()?.takeIf{it.isFinite()} to unit
        }
        private fun textChannel(label:String):Boolean {
            val key=label.substringBefore('[').substringBefore('(').trim().lowercase()
            return key in setOf("gear","geara","gearb","gearlever","gearpos","autoselector","enginestatus","regen","oil","cl","br","inj","equip") || key.contains("learning") || key.contains("programming")
        }
        private fun metadata(label:String):Boolean {
            val key=label.lowercase().replace(' ','_')
            return Regex("(^|[_. ():-])(idade|age)([_ .(-]*ms)?($|[_ .):\\-])").containsMatchIn(key) || key in setOf("timestamp","date","time","mode","profile","perfil","idade_ms","age_ms","quality","qualidade","sample_timestamp","sample_elapsed_ms","updated","status","vin","ecu","adapter","adaptador","protocol","protocolo","source","origem") || key.endsWith("_idade_ms") || key.endsWith("_age_ms")
        }
        fun delimiter(record:String):Char {
            var quoted=false;var comma=0;var semi=0
            for(c in record){if(c=='"')quoted=!quoted else if(!quoted){if(c==',')comma++;if(c==';')semi++}}
            return if(semi>comma)';'else ','
        }
        fun quote(text:String)="\""+text.replace("\"","\"\"")+"\""
        fun parse(line:String,separator:Char=','):List<String> {
            val values=mutableListOf<String>();val current=StringBuilder();var quote=false;var i=0
            while(i<line.length) {
                val c=line[i]
                if(c=='"') {if(quote && i+1<line.length && line[i+1]=='"'){current.append('"');i++}else quote=!quote}
                else if(c==separator && !quote){values+=current.toString();current.clear()}
                else current.append(c)
                i++
            }
            values+=current.toString();return values
        }
    }
}
