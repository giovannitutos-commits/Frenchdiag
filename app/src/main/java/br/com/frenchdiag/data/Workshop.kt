package br.com.frenchdiag.data

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class ReportValue(val title:String,val value:Double,val unit:String,val sampleAt:Long?=null,val ageMs:Long?=null,val quality:String="legacy")
data class WorkshopCapture(val id:String=UUID.randomUUID().toString(),val at:Long=System.currentTimeMillis(),val vehicle:String,val profile:String,val stage:String,val source:String,val codes:List<String>,val values:List<ReportValue>,val descriptions:Map<String,String> = emptyMap(),val rawFaults:List<PsaFault> = emptyList())

object WorkshopDescriptions {
    // Reuse the standard definitions already presented by the fault screen.
    private val standard=mapOf("P0401" to "Fluxo de recirculação de gases insuficiente", "P2452" to "Circuito do sensor de pressão do filtro de partículas")
    fun codeNumber(code:String):Int? {
        if(!Regex("[PCBU][0-3][0-9A-F]{3}").matches(code))return null
        return ("PCBU".indexOf(code[0]) shl 14) or (code[1].digitToInt() shl 12) or code.drop(2).toInt(16)
    }
    fun resolve(c:WorkshopCapture,definitions:Map<Int,Pair<String,String>>):WorkshopCapture {
        val descriptions=c.codes.mapNotNull{code->
            val recorded=c.descriptions[code]?.trim()?.takeIf{it.isNotEmpty()}
            val definition=codeNumber(code.substringBefore('-'))?.let{definitions[it]}
            val catalog=listOfNotNull(definition?.first,definition?.second).map{it.trim()}.filter{it.isNotEmpty()}.distinct().joinToString(" — ").takeIf{it.isNotEmpty()}
            (recorded ?: catalog ?: standard[code.substringBefore('-')])?.let{code to it}
        }.toMap()
        return c.copy(descriptions=descriptions)
    }
    fun faultMetadata(c:WorkshopCapture,code:String)=c.rawFaults.firstOrNull{it.fullCode==code}?.let{"Raw ${it.rawCode} · subtipo ${it.subtype.ifBlank{"—"}} · status ${it.status}"}.orEmpty()
    fun line(c:WorkshopCapture,code:String)=code+(c.descriptions[code]?.takeIf{it.isNotBlank()}?.let{" — $it"} ?: "")+faultMetadata(c,code).takeIf{it.isNotBlank()}.let{if(it==null)""else" · $it"}
}

object FreezeFrame {
    fun code(raw:String):String? {
        val b=Obd.bytes(raw,"420200") ?: return null
        if(b.size<2)return null
        val v=b[0]*256+b[1]
        return if(v==0)""else "${"PCBU"[(v shr 14) and 3]}${(v shr 12) and 3}${(v and 0xfff).toString(16).uppercase().padStart(3,'0')}"
    }
    fun value(raw:String,pid:String):Double? {
        val bytes=Obd.bytes(raw,"42${pid}00") ?: return null
        return Obd.pid("41$pid"+bytes.joinToString(""){"%02X".format(it)},pid)
    }
    fun supported(raw:String):Set<String>? {
        val b=Obd.bytes(raw,"420000") ?: return null
        return Obd.supported("4100"+b.joinToString(""){"%02X".format(it)},0)
    }
}

class WorkshopStore(private val file:File) {
    fun load():List<WorkshopCapture> {
        val atomic=AtomicFile(file)
        if(!file.exists() && !File(file.path+".bak").exists())return emptyList()
        val array=JSONArray(atomic.openRead().bufferedReader().use{it.readText()})
        return (0 until array.length()).map{index->val o=array.getJSONObject(index);WorkshopCapture(o.getString("id"),o.getLong("at"),o.getString("vehicle"),o.getString("profile"),o.getString("stage"),o.getString("source"),o.getJSONArray("codes").let{a->(0 until a.length()).map{a.getString(it)}},o.getJSONArray("values").let{a->(0 until a.length()).map{val v=a.getJSONObject(it);ReportValue(v.getString("title"),v.getDouble("value"),v.getString("unit"),if(v.has("sampleAt") && !v.isNull("sampleAt"))v.getLong("sampleAt")else null,if(v.has("ageMs") && !v.isNull("ageMs"))v.getLong("ageMs")else null,v.optString("quality","legacy"))}},o.optJSONObject("descriptions")?.let{d->d.keys().asSequence().mapNotNull{k->d.optString(k).takeIf{it.isNotBlank()}?.let{k to it}}.toMap()}.orEmpty(),o.optJSONArray("rawFaults")?.let{a->(0 until a.length()).map{val f=a.getJSONObject(it);PsaFault(f.getString("code"),f.getString("status"),f.optString("description"),f.optString("detail"),f.getString("rawCode"),f.optString("subtype"))}}.orEmpty())}
    }
    fun save(items:List<WorkshopCapture>) {
        file.parentFile?.mkdirs();val atomic=AtomicFile(file);val stream=atomic.startWrite()
        try{val array=JSONArray();items.take(100).forEach{c->array.put(JSONObject().put("id",c.id).put("at",c.at).put("vehicle",c.vehicle).put("profile",c.profile).put("stage",c.stage).put("source",c.source).put("codes",JSONArray(c.codes)).put("descriptions",JSONObject(c.descriptions)).put("rawFaults",JSONArray().also{a->c.rawFaults.forEach{f->a.put(JSONObject().put("code",f.code).put("rawCode",f.rawCode).put("subtype",f.subtype).put("status",f.status).put("description",f.description).put("detail",f.detail))}}).put("values",JSONArray().also{a->c.values.forEach{v->a.put(JSONObject().put("title",v.title).put("value",v.value).put("unit",v.unit).put("sampleAt",v.sampleAt ?: JSONObject.NULL).put("ageMs",v.ageMs ?: JSONObject.NULL).put("quality",v.quality))}}))};stream.write(array.toString().toByteArray());atomic.finishWrite(stream)}catch(e:Exception){atomic.failWrite(stream);throw e}
    }
}

object WorkshopPdf {
    fun compatible(a:WorkshopCapture,b:WorkshopCapture)=a.vehicle==b.vehicle && a.profile==b.profile && a.source==b.source && a.id!=b.id && a.at<=b.at
    fun lines(c:WorkshopCapture,before:WorkshopCapture?=null):List<String> {
        require(before==null || compatible(before,c)){"Escolha capturas do mesmo veículo, perfil e origem, em ordem de data."}
        val rows=mutableListOf("FrenchDiag • Relatório para oficina", "Veículo: ${c.vehicle}","Central: ${c.profile}","Etapa: ${c.stage}","Origem: ${c.source}","Leitura: ${java.util.Date(c.at)}", "", "Códigos retornados: ${c.codes.joinToString().ifEmpty{"nenhum nesta consulta"}}")
        if(before!=null){rows+="Comparação com ${java.util.Date(before.at)} • ${before.stage}";rows+="Não retornaram: ${(before.codes-c.codes.toSet()).joinToString().ifEmpty{"nenhum"}}";rows+="Novos: ${(c.codes-before.codes.toSet()).joinToString().ifEmpty{"nenhum"}}";rows+="Persistentes: ${c.codes.intersect(before.codes.toSet()).joinToString().ifEmpty{"nenhum"}}"}
        fun details(capture:WorkshopCapture,label:String) {
            if(capture.codes.isEmpty())return
            rows+="";rows+=label
            capture.codes.forEach{rows+=WorkshopDescriptions.line(capture,it)}
        }
        details(c,"Detalhes dos DTCs desta captura")
        if(before!=null)details(before,"Detalhes dos DTCs da captura anterior")
        rows+="";rows+="Leituras disponíveis (unidades da ECU)"
        c.values.forEach{v->val old=before?.values?.firstOrNull{it.title==v.title && it.unit==v.unit};rows+="${v.title}: ${"%.2f".format(v.value)} ${v.unit} · aquisição ${v.sampleAt?.let{java.util.Date(it)} ?: "—"} · idade ${v.ageMs ?: "—"} ms · ${v.quality}"+(if(before!=null)" | antes: ${old?.let{"%.2f %s".format(it.value,it.unit)} ?: "—"}"else"")}
        rows+="";rows+="Ausente não equivale a zero. Não retornar um código não comprova reparo."
        rows+="Freeze frame: data acima é a consulta; instante da falha não é informado."
        rows+="Leituras ao vivo não são o estado gravado pela ECU no momento da falha."
        return rows
    }
    fun write(file:File,c:WorkshopCapture,before:WorkshopCapture?=null,logo:android.graphics.Bitmap?=null):File=AppText.withLanguage(AppText.tag){WorkshopLayout(c,before,logo).write(file)}
}
