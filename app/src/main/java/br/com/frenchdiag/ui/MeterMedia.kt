package br.com.frenchdiag.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import br.com.frenchdiag.data.*
import kotlinx.coroutines.*
import org.json.JSONObject
import org.json.JSONArray

@Composable internal fun MeterImageLayer(slot:MeterSlot){
    val bitmap=remember(slot.imageData){runCatching{val bytes=android.util.Base64.decode(slot.imageData,0);android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size)?.asImageBitmap()}.getOrNull()}
    if(bitmap!=null)BoxWithConstraints(Modifier.fillMaxSize()){
        val w=maxWidth*slot.imageScale;val h=maxHeight*slot.imageScale
        Image(bitmap,null,Modifier.offset((maxWidth-w)*slot.imageX,(maxHeight-h)*slot.imageY).size(w,h),contentScale=ContentScale.Fit,alpha=slot.imageAlpha)
    }
}
@Composable internal fun MeterImageControls(slot:MeterSlot,onChange:(MeterSlot)->Unit){
 val gridOptions = rememberExperience()
    val context=LocalContext.current;val scope=rememberCoroutineScope();var notice by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri->if(uri!=null)scope.launch{busy=true;try{
        val encoded=withContext(Dispatchers.IO){
            val bytes=context.contentResolver.openInputStream(uri)!!.use{it.readBytesLimited(20*1024*1024)}
            val bounds=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true};android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
            require(bounds.outWidth>0 && bounds.outHeight>0)
            var sample=1;while(maxOf(bounds.outWidth,bounds.outHeight)/sample>1024)sample*=2
            val bitmap=android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size,android.graphics.BitmapFactory.Options().apply{inSampleSize=sample}) ?: error("Imagem inválida")
            val out=java.io.ByteArrayOutputStream();bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);bitmap.recycle();require(out.size()<=1024*1024){"Escolha uma imagem menor (até 1 MB após ajuste)."}
            android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP)
        };onChange(slot.copy(imageData=encoded));notice="Imagem adicionada ao layout."
    }catch(e:CancellationException){throw e}catch(e:Exception){notice=e.message ?: "Não foi possível abrir a imagem."}finally{busy=false}}}
    OutlinedButton({picker.launch("image/*")},enabled=!busy){Text("Escolher imagem do celular")}
    if(slot.imageData.isNotBlank()){
        Row{FilterChip(!slot.imageFront,{onChange(slot.copy(imageFront=false))},label={Text("Por trás")});FilterChip(slot.imageFront,{onChange(slot.copy(imageFront=true))},label={Text("Na frente")})}
        Text("Tamanho da imagem");ExpressiveSlider(slot.imageScale,{onChange(slot.copy(imageScale=it))},valueRange=.1f..2f)
        Text("Posição horizontal");ExpressiveSlider(slot.imageX,{onChange(slot.copy(imageX=gridOptions.meterGridPosition(it)))},valueRange=0f..1f)
        Text("Posição vertical");ExpressiveSlider(slot.imageY,{onChange(slot.copy(imageY=gridOptions.meterGridPosition(it)))},valueRange=0f..1f)
        Text("Opacidade");ExpressiveSlider(slot.imageAlpha,{onChange(slot.copy(imageAlpha=it))},valueRange=0f..1f)
        TextButton({onChange(slot.copy(imageData=""))}){Text("Remover imagem")}
    }
    Text(notice)
}
internal fun java.io.InputStream.readBytesLimited(limit:Int):ByteArray {val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192);while(true){val n=read(buffer);if(n<0)break;require(out.size()+n<=limit){"Arquivo muito grande."};out.write(buffer,0,n)};return out.toByteArray()}
@Composable internal fun MeterLayoutFiles(settings:MeterSettings,onImport:(MeterSettings)->Unit){
    val context=LocalContext.current;val scope=rememberCoroutineScope();var notice by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)};var pending by remember{mutableStateOf<MeterSettings?>(null)}
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->val snapshot=pending;pending=null;if(uri!=null && snapshot!=null)scope.launch{busy=true;try{withContext(Dispatchers.IO){val text=JSONObject().put("format","FrenchDiag-meters").put("version",2).put("meters",org.json.JSONTokener(MeterCodec.encode(snapshot)).nextValue()).toString();val bytes=text.toByteArray();require(bytes.size<=80*1024*1024);context.contentResolver.openOutputStream(uri,"wt")!!.use{it.write(bytes)}};notice="Layout dos manômetros exportado com as imagens."}catch(e:CancellationException){throw e}catch(_:Exception){notice="Não foi possível exportar o layout."}finally{busy=false}}}
    var imported by remember{mutableStateOf<MeterSettings?>(null)}
    val load=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null)scope.launch{busy=true;try{
        imported=withContext(Dispatchers.IO){val text=context.contentResolver.openInputStream(uri)!!.use{it.readBytesLimited(80*1024*1024)}.toString(Charsets.UTF_8);val json=JSONObject(text);require(json.getString("format")=="FrenchDiag-meters" && json.getInt("version") in 1..2);val raw=json.get("meters").toString();MeterCodec.decodeStrict(raw)};notice=""
    }catch(e:CancellationException){throw e}catch(_:Exception){notice="Layout inválido ou incompatível."}finally{busy=false}}}
    Row{OutlinedButton({pending=settings;export.launch("FrenchDiag-Manometros.fdmeters")},enabled=!busy && MeterCodec.valid(settings)){Text("Exportar manômetros")};OutlinedButton({load.launch(arrayOf("*/*"))},enabled=!busy){Text("Importar")}}
    if(notice.isNotEmpty())Text(notice)
    imported?.let{next->AlertDialog(onDismissRequest={imported=null},title={Text("Importar manômetros?")},text={Text("Substitui os instrumentos em edição por ${next.slots.size} manômetros, incluindo imagens, escalas e posições. Toque em Salvar para aplicar ao painel.")},confirmButton={TextButton({onImport(next);imported=null;notice="Layout carregado na edição."}){Text("Importar")}},dismissButton={TextButton({imported=null}){Text("Cancelar")}})}
}
