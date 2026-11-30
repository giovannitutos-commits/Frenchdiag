package br.com.frenchdiag

import android.app.Instrumentation
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.graphics.pdf.PdfRenderer
import br.com.frenchdiag.data.*
import java.io.File

/** Runs against ART, the real Android PDF engine. No car writes. */
class RuntimeCheck:Instrumentation() {
    override fun onCreate(arguments:Bundle?){super.onCreate(arguments);start()}
    override fun onStart() {
        Thread {
            val result=Bundle()
            try {
                val activity=startActivitySync(Intent(targetContext,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                waitForIdleSync()
                check(!activity.isFinishing){"MainActivity closed unexpectedly"}
                result.putString("launch","PASS")
                var kept=false
                runOnMainSync{kept=activity.window.attributes.flags and android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON!=0}
                check(kept){"Screen-on flag missing"}
                check(targetContext.packageManager.getPackageInfo(targetContext.packageName,android.content.pm.PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty().none{it==android.Manifest.permission.CAMERA}){"Camera permission still present"}
                result.putString("screen_and_camera","PASS")
                val dir=File(targetContext.cacheDir,"runtime-check").apply{mkdirs()}
                val before=WorkshopCapture(at=1,vehicle="Runtime fixture",profile="OBD-II",stage="Antes",source="Leituras ao vivo",codes=listOf("P0133"),descriptions=mapOf("P0133" to "Descrição de teste do DTC para validação do PDF"),values=(1..70).map{ReportValue("Leitura $it",it.toDouble(),"°C")})
                val after=before.copy(id="after",at=2,stage="Depois",codes=emptyList())
                val logo=android.graphics.BitmapFactory.decodeResource(targetContext.resources,R.drawable.frenchdiag_launcher,android.graphics.BitmapFactory.Options().apply{inSampleSize=8})
                val pdf=WorkshopPdf.write(File(dir,"oficina.pdf"),after,before,logo)
                ParcelFileDescriptor.open(pdf,ParcelFileDescriptor.MODE_READ_ONLY).use{fd->PdfRenderer(fd).use{renderer->check(renderer.pageCount>=2){"Expected multiple PDF pages, got ${renderer.pageCount}"};renderer.openPage(0).use{page->val bitmap=android.graphics.Bitmap.createBitmap(595,842,android.graphics.Bitmap.Config.ARGB_8888);bitmap.eraseColor(android.graphics.Color.WHITE);page.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);var ink=0;for(y in 35 until 770)for(x in 35 until 560){val c=bitmap.getPixel(x,y);if(android.graphics.Color.red(c)<100 && android.graphics.Color.green(c)<100 && android.graphics.Color.blue(c)<100)ink++};check(ink>100){"PDF page missing visible text: $ink pixels"};bitmap.recycle()}}}
                result.putString("pdf","PASS (${pdf.length()} bytes, multiple pages)")
                val exampleBefore=WorkshopDescriptions.resolve(WorkshopCapture(at=System.currentTimeMillis()-600000,vehicle="EXEMPLO - dados fictícios",profile="OBD-II",stage="Antes",source="Leituras ao vivo",codes=listOf("P0401","P2452"),values=listOf(ReportValue("Rotação",850.0,"rpm"),ReportValue("Arrefecimento",102.0,"°C"),ReportValue("Velocidade",0.0,"km/h"),ReportValue("Carga do motor",25.0,"%"),ReportValue("Tensão da ECU",14.2,"V"),ReportValue("Temperatura da admissão",45.0,"°C"),ReportValue("Pressão MAP",100.0,"kPa"),ReportValue("Fluxo de ar",3.1,"g/s"),ReportValue("Borboleta",2.0,"%"),ReportValue("Nível de combustível",65.0,"%"),ReportValue("Vazão de combustível",1.2,"l/h"))),emptyMap())
                val exampleAfter=exampleBefore.copy(id="exemplo-depois",at=exampleBefore.at+600000,stage="Depois",codes=listOf("P0401"),values=exampleBefore.values.map{when(it.title){"Rotação"->it.copy(value=780.0);"Arrefecimento"->it.copy(value=89.0);"Tensão da ECU"->it.copy(value=14.4);else->it}})
                check(AppText.tag=="en-US"){"Expected automatic English on English system: ${AppText.tag}"}
                val preview=AppText.withLanguage("pt-BR"){WorkshopPdf.write(File(dir,"oficina-pt.pdf"),exampleAfter,exampleBefore,logo)}
                AppText.withLanguage("en-US"){WorkshopPdf.write(File(dir,"oficina-en.pdf"),exampleAfter.copy(vehicle="EXAMPLE - fictional data"),exampleBefore.copy(vehicle="EXAMPLE - fictional data"),logo)}
                check(AppText.withLanguage("pt-BR"){AppText.text("Inlet air circuit")}=="Circuito de ar de admissão")
                result.putString("automatic_language_and_dtc","PASS")
                logo?.recycle()
                result.putString("preview","PASS (${preview.length()} bytes; fictional example)")
                runOnMainSync{activity.finish()}
                finish(Activity.RESULT_OK,result)
            }catch(e:Throwable){result.putString("failure",e.stackTraceToString());finish(Activity.RESULT_CANCELED,result)}
        }.start()
    }
}
