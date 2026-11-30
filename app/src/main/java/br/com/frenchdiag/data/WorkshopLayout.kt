package br.com.frenchdiag.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

/** A4 vector report: real capture data only, with repeatable headers and table columns. */
internal class WorkshopLayout(private val capture:WorkshopCapture,private val before:WorkshopCapture?,private val logo:Bitmap?) {
    private val pdf=PdfDocument()
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    private var page:PdfDocument.Page?=null
    private lateinit var canvas:Canvas
    private var number=0
    private var y=0f
    private val left=36f
    private val right=559f
    private val bottom=780f
    private val navy=Color.rgb(12,20,33)
    private val ink=Color.rgb(29,43,62)
    private val muted=Color.rgb(89,105,123)
    private val blue=Color.rgb(23,102,220)
    private val coral=Color.rgb(225,83,68)
    private val green=Color.rgb(23,116,88)
    private val amber=Color.rgb(145,94,12)
    private val line=Color.rgb(222,230,239)
    private val pale=Color.rgb(242,246,252)
    private val locale=br.com.frenchdiag.data.AppText.locale
    private val date=SimpleDateFormat(AppText.datePattern,locale)
    private fun font(size:Float,bold:Boolean=false,color:Int=ink) {paint.textSize=size;paint.typeface=Typeface.create("sans-serif",if(bold)Typeface.BOLD else Typeface.NORMAL);paint.color=color;paint.style=Paint.Style.FILL}
    private fun text(value:String,x:Float,baseline:Float,size:Float=10f,bold:Boolean=false,color:Int=ink,raw:Boolean=false) {font(size,bold,color);canvas.drawText(if(raw)value else AppText.text(value),x,baseline,paint)}
    private fun rect(x:Float,top:Float,width:Float,height:Float,color:Int,radius:Float=0f) {paint.color=color;paint.style=Paint.Style.FILL;canvas.drawRoundRect(RectF(x,top,x+width,top+height),radius,radius,paint)}
    private fun stroke(x:Float,top:Float,width:Float,height:Float,color:Int,radius:Float=10f) {paint.color=color;paint.style=Paint.Style.STROKE;paint.strokeWidth=.7f;canvas.drawRoundRect(RectF(x,top,x+width,top+height),radius,radius,paint);paint.style=Paint.Style.FILL}
    private fun wrap(value:String,width:Float,size:Float=10f,bold:Boolean=false,raw:Boolean=false):List<String> {
        font(size,bold)
        return (if(raw)value else AppText.text(value)).replace('—','-').replace('–','-').split('\n').flatMap { original->
            var rest=original.trim();val lines=mutableListOf<String>()
            do {var count=paint.breakText(rest,true,width,null).coerceAtLeast(if(rest.isEmpty())0 else 1)
                if(count<rest.length){val space=rest.lastIndexOf(' ',count-1);if(space>0)count=space}
                lines+=rest.take(count);rest=rest.drop(count).trimStart()
            }while(rest.isNotEmpty());lines
        }
    }
    private fun newPage() {
        page?.let{pdf.finishPage(it)}
        page=pdf.startPage(PdfDocument.PageInfo.Builder(595,842,++number).create());canvas=page!!.canvas;canvas.drawColor(Color.WHITE)
        val first=number==1;val header=if(first)122f else 82f
        rect(0f,0f,595f,header,navy)
        if(logo!=null){canvas.drawBitmap(logo,null,RectF(left,24f,left+44f,68f),paint.apply{color=Color.WHITE;style=Paint.Style.FILL})}
        else {rect(left,24f,44f,44f,blue,10f);text("FD",left+6f,54f,22f,true,Color.WHITE)}
        text("FrenchDiag",94f,47f,23f,true,Color.WHITE)
        text("DIAGNÓSTICO AUTOMOTIVO",95f,65f,8.5f,true,Color.rgb(187,206,232))
        if(first)text("Relatório para oficina",left,102f,18f,true,Color.WHITE)
        rect(0f,header,405f,3f,blue);rect(405f,header,190f,3f,coral)
        rect(left,801f,right-left,.7f,line)
        text("FrenchDiag  |  ${capture.id.take(8)}",left,817f,8f,color=muted)
        text("Página $number",right-48f,817f,8f,color=muted)
        y=header+22f
    }
    private fun ensure(height:Float):Boolean {if(y+height<=bottom)return false;newPage();return true}
    private fun paragraph(value:String,size:Float=9.5f,color:Int=muted) {
        wrap(value,right-left,size).forEach{ensure(size+6);text(it,left,y+size,size,color=color);y+=size+5}
    }
    private fun section(title:String,subtitle:String?=null) {
        ensure(140f);y+=5f;text(title,left,y+16f,16f,true);y+=26f
        if(subtitle!=null)paragraph(subtitle,9f)
        y+=7f
    }
    private fun metadata() {
        val vehicle=wrap(capture.vehicle,242f,12f,true,raw=true);val profile=wrap(capture.profile,242f,12f,true)
        val source=wrap("Origem: ${capture.source}",495f,9f)
        val firstRow=max(vehicle.size,profile.size)*15f
        val height=firstRow+84f+source.size*13f
        ensure(height);rect(left,y,right-left,height,pale,12f)
        text("VEÍCULO",left+14,y+20,8f,true,muted);text("CENTRAL",left+274,y+20,8f,true,muted)
        vehicle.forEachIndexed{i,s->text(s,left+14,y+39+i*15f,12f,true,raw=true)}
        profile.forEachIndexed{i,s->text(s,left+274,y+39+i*15f,12f,true)}
        val row=y+firstRow+41
        text("ETAPA",left+14,row,8f,true,muted);text("DATA DA CONSULTA",left+274,row,8f,true,muted)
        text(capture.stage,left+14,row+17,11f,true);text(date.format(Date(capture.at)),left+274,row+17,11f)
        source.forEachIndexed{i,s->text(s,left+14,row+38+i*13f,9f,color=muted)}
        y+=height+12
        val width=(right-left-12)/2
        fun summary(x:Float,value:Int,label:String,color:Int) {rect(x,y,width,64f,Color.WHITE,11f);stroke(x,y,width,64f,line);text(value.toString(),x+14,y+43,30f,true,color);text(label,x+65,y+35,10f,true,muted)}
        ensure(76f);summary(left,capture.codes.size,"DTCs retornados",if(capture.codes.isEmpty())green else coral);summary(left+width+12,capture.values.size,"leituras salvas",blue);y+=80
    }
    private fun badge(label:String,color:Int) {font(8f,true);val width=paint.measureText(AppText.text(label))+16;rect(right-width-12,y+12,width,18f,Color.argb(23,Color.red(color),Color.green(color),Color.blue(color)),8f);text(label,right-width-4,y+24,8f,true,color)}
    private fun fault(c:WorkshopCapture,code:String,status:String,color:Int,oldDescription:String?=null) {
        val description=listOf(c.descriptions[code].orEmpty(),WorkshopDescriptions.faultMetadata(c,code)).filter{it.isNotBlank()}.joinToString("\n")
        val lines=if(description.isBlank())emptyList()else wrap(description,493f,10.5f)
        val old=oldDescription?.takeIf{it.isNotBlank() && it!=description}?.let{wrap("Na captura anterior: $it",493f,9f)}.orEmpty()
        val content=lines.map{it to false}+old.map{it to true}
        var index=0
        do {
            ensure(62f)
            val capacity=((bottom-y-48)/14f).toInt().coerceAtLeast(1)
            val chunk=content.drop(index).take(capacity)
            val height=if(chunk.isEmpty())47f else 47f+chunk.size*14f
            ensure(height)
            rect(left,y,right-left,height,Color.WHITE,10f);stroke(left,y,right-left,height,line)
            rect(left,y+9,3f,height-18,color,1.5f)
            text(code+if(index>0)" (continuação)"else"",left+14,y+28,13f,true,color)
            badge(status,color)
            chunk.forEachIndexed{i,(s,previous)->text(s,left+14,y+47+i*14f,if(previous)9f else 10.5f,color=if(previous)muted else ink)}
            index+=chunk.size;y+=height+9
        }while(index<content.size)
    }
    private fun faults() {
        section("Falhas da consulta", "Descrições disponíveis para o perfil selecionado.")
        if(capture.codes.isEmpty()) {ensure(54f);rect(left,y,right-left,45f,Color.rgb(235,247,242),10f);text("Nenhum DTC retornado nesta consulta",left+14,y+27,11f,true,green);y+=58f}
        else capture.codes.forEach{code->val existing=before?.codes?.contains(code)==true;fault(capture,code,if(before==null)"REGISTRADO"else if(existing)"PERSISTENTE"else"NOVO",if(before==null)blue else if(existing)amber else coral,if(existing)before?.descriptions?.get(code)else null)}
        if(before!=null) {
            section("Comparação antes e depois", "Captura anterior: ${date.format(Date(before.at))} | ${before.stage}")
            val new=capture.codes-before.codes.toSet();val persistent=capture.codes.intersect(before.codes.toSet());val absent=before.codes-capture.codes.toSet()
            ensure(52f)
            val width=(right-left-16)/3
            listOf(Triple("NOVOS",new.size,coral),Triple("PERSISTENTES",persistent.size,amber),Triple("NÃO RETORNARAM",absent.size,green)).forEachIndexed{i,(label,count,color)->val x=left+i*(width+8);rect(x,y,width,46f,pale,8f);text(label,x+10,y+17,7.5f,true,muted);text(count.toString(),x+10,y+36,17f,true,color)}
            y+=61
            absent.forEach{fault(before,it,"NÃO RETORNOU",green)}
        }
    }
    private fun number(value:Double)=if(!value.isFinite())"-"else if(abs(value-kotlin.math.round(value))<.000001)String.format(locale,"%.0f",value)else String.format(locale,"%.2f",value)
    private fun value(v:ReportValue?)=v?.let{number(it.value)+(if(it.unit.isBlank())""else " ${it.unit}")+(if(it.sampleAt==null)""else "\n"+java.text.SimpleDateFormat("HH:mm:ss.SSS",locale).format(java.util.Date(it.sampleAt))+"\n${it.ageMs ?: 0} ms · ${AppText.text(it.quality)}")} ?: "-"
    private fun table() {
        section("Leituras da central", "Valores nas unidades de origem. Campo ausente não equivale a zero.")
        fun header() {
            rect(left,y,right-left,27f,navy,5f);text("PARÂMETRO",left+12,y+18,8f,true,Color.WHITE)
            if(before!=null)text("ANTES",left+277,y+18,8f,true,Color.WHITE)
            text(if(before!=null)"DEPOIS"else"VALOR",left+400,y+18,8f,true,Color.WHITE);y+=27
        }
        val rows=(capture.values+before?.values.orEmpty()).distinctBy{it.title to it.unit}
        if(rows.isEmpty()){paragraph("Nenhuma leitura numérica disponível nesta captura.");y+=10;return}
        header()
        rows.forEachIndexed{index,row->
            val title=wrap(row.title,if(before==null)360f else 246f,10f)
            val current=wrap(value(capture.values.firstOrNull{it.title==row.title && it.unit==row.unit}),if(before==null)122f else 107f,10f,true)
            val old=if(before!=null)wrap(value(before.values.firstOrNull{it.title==row.title && it.unit==row.unit}),107f,10f)else emptyList()
            val height=max(title.size,max(current.size,old.size))*14f+15
            if(ensure(height)){text("Leituras da central - continuação",left,y+14,13f,true);y+=24;header()}
            rect(left,y,right-left,height,if(index%2==0)pale else Color.WHITE)
            title.forEachIndexed{i,s->text(s,left+12,y+19+i*14f,10f)}
            old.forEachIndexed{i,s->text(s,left+277,y+19+i*14f,10f,color=muted)}
            current.forEachIndexed{i,s->text(s,left+400,y+19+i*14f,10f,true,blue)}
            rect(left,y+height-.6f,right-left,.6f,line);y+=height
        }
        y+=17
    }
    private fun notes() {
        section("Como interpretar este relatório")
        val notes=listOf("Um código que não retornou não comprova que houve reparo.","A data indicada é a consulta. O instante original da falha não é informado no freeze frame.","Leituras ao vivo não representam o quadro gravado pela ECU no momento da falha.")
        notes.forEach{paragraph("- ${AppText.text(it)}",9f);y+=3}
    }
    fun write(file:File):File {
        require(before==null || WorkshopPdf.compatible(before,capture)){"Escolha capturas do mesmo veículo, perfil e origem, em ordem de data."}
        try {newPage();metadata();faults();table();notes();page?.let{pdf.finishPage(it)};page=null;file.parentFile?.mkdirs();file.outputStream().use{pdf.writeTo(it)};return file}
        finally {page?.let{pdf.finishPage(it)};pdf.close()}
    }
}
