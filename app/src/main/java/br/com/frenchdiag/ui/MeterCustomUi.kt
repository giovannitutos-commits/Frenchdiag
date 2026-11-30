package br.com.frenchdiag.ui
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.*
import br.com.frenchdiag.data.*
import kotlinx.coroutines.*

@Composable internal fun rememberMeterArtwork(data:String):ImageBitmap?=remember(data){runCatching{val bytes=android.util.Base64.decode(data,0);android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size)?.asImageBitmap()}.getOrNull()}
@Composable internal fun CustomArtworkLayer(part:MeterArtwork){
 val image=rememberMeterArtwork(part.data)
 if(image!=null)BoxWithConstraints(Modifier.fillMaxSize()){
  val side=minOf(maxWidth,maxHeight)*part.scale;val ratio=image.width.toFloat()/image.height
  val w=if(ratio>=1)side else side*ratio;val h=if(ratio>=1)side/ratio else side
  Image(image,null,Modifier.offset((maxWidth-w)*part.x,(maxHeight-h)*part.y).size(w,h),alpha=part.alpha,contentScale=ContentScale.Fit)
 }
}
@Composable internal fun MeterReadoutLayer(r:InstrumentReading,index:Int,slot:MeterSlot,ink:Color){
 BoxWithConstraints(Modifier.fillMaxSize()){
  val side=minOf(maxWidth,maxHeight);val fs=LocalDensity.current.fontScale.coerceAtLeast(1f)
  val color=when(slot.style){"classic","rally"->Color(0xFF252A2E);"lcd"->Color(0xFF172A19);else->ink}
  val font=if(slot.valueSp>0)slot.valueSp else (side.value*(if(slot.style in listOf("torque_rs","sport","classic","rally")) .19f else .25f)/fs).toInt().coerceIn(12,116)
  val v=meterValuePosition(slot);val u=meterUnitPosition(slot)
  val w=if(slot.style in listOf("text","lcd"))maxWidth else minOf(maxWidth,side*.76f)
  if(slot.showValue)MeterPositionedText(v,w,Modifier.testTag("meter_value_position_$index")){CompositionLocalProvider(LocalContentColor provides color){PanelValue(r.text,font,Modifier.testTag("gauge_value_$index"))}}
  if(slot.showUnit)MeterPositionedText(u,w,Modifier.testTag("meter_unit_position_$index")){Text(r.unit,color=color.copy(alpha=.8f),fontSize=slot.unitSp.sp,maxLines=1)}
  if(slot.showAge)MeterPositionedText(u.copy(y=(u.y+.1f).coerceAtMost(1f)),w){Text(r.ageSeconds?.let{"${it}s"} ?: "Sem leitura",fontSize=9.sp,color=color.copy(alpha=.6f))}
 }
}
/** Position the actual text bounds, rather than a wide, left-aligned value container. */
@Composable private fun MeterPositionedText(position:MeterExtremaPosition,maxTextWidth:Dp,modifier:Modifier=Modifier,content:@Composable ()->Unit){
 val textWidth=with(LocalDensity.current){maxTextWidth.roundToPx()}
 Layout(content={Box(modifier){content()}},modifier=Modifier.fillMaxSize()){measurables,constraints->
  val child=measurables.single().measure(constraints.copy(minWidth=0,minHeight=0,maxWidth=minOf(textWidth,constraints.maxWidth)))
  layout(constraints.maxWidth,constraints.maxHeight){
   child.place(((constraints.maxWidth-child.width)*position.x).toInt(),((constraints.maxHeight-child.height)*position.y).toInt())
  }
 }
}
@Composable internal fun MeterTextPositionControls(slot:MeterSlot,onChange:(MeterSlot)->Unit){
 val gridOptions = rememberExperience()
 Text("Posição dos textos",style=MaterialTheme.typography.titleMedium)
 Text("Mova o valor e a unidade (rpm, °C, bar…) separadamente. 50% na horizontal centraliza o texto; 0% e 100% levam às bordas. Cada manômetro guarda seus ajustes.",style=MaterialTheme.typography.bodySmall)
 val v=meterValuePosition(slot);val u=meterUnitPosition(slot)
 Text("Valor da leitura",style=MaterialTheme.typography.titleSmall)
 Text("Horizontal · ${(v.x*100).toInt()}%")
 ExpressiveSlider(v.x,{onChange(slot.copy(valuePosition=v.copy(x=gridOptions.meterGridPosition(it))))},valueRange=0f..1f,modifier=Modifier.testTag("meter_value_x"))
 Text("Vertical · ${(v.y*100).toInt()}%")
 ExpressiveSlider(v.y,{onChange(slot.copy(valuePosition=v.copy(y=gridOptions.meterGridPosition(it))))},valueRange=0f..1f,modifier=Modifier.testTag("meter_value_y"))
 OutlinedButton({onChange(slot.copy(valuePosition=MeterExtremaPosition(.5f,.5f)))}){Text("Centralizar valor")}
 Text("Unidade · rpm, °C, bar…",style=MaterialTheme.typography.titleSmall)
 Text("Horizontal · ${(u.x*100).toInt()}%")
 ExpressiveSlider(u.x,{onChange(slot.copy(unitPosition=u.copy(x=gridOptions.meterGridPosition(it))))},valueRange=0f..1f,modifier=Modifier.testTag("meter_unit_x"))
 Text("Vertical · ${(u.y*100).toInt()}%")
 ExpressiveSlider(u.y,{onChange(slot.copy(unitPosition=u.copy(y=gridOptions.meterGridPosition(it))))},valueRange=0f..1f,modifier=Modifier.testTag("meter_unit_y"))
 OutlinedButton({onChange(slot.copy(unitPosition=MeterExtremaPosition(.5f,.7f)))}){Text("Centralizar unidade abaixo do valor")}
 TextButton({onChange(slot.copy(valuePosition=null,unitPosition=null))}){Text("Restaurar posições do modelo")}
}
internal fun readMeterImage(context:android.content.Context,uri:android.net.Uri):String {
 val bytes=context.contentResolver.openInputStream(uri)!!.use{it.readBytesLimited(20*1024*1024)}
 val bounds=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true};android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
 require(bounds.outWidth>0 && bounds.outHeight>0){"Escolha uma imagem válida."}
 var sample=1;while(maxOf(bounds.outWidth,bounds.outHeight)/sample>1024)sample*=2
 val image=android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size,android.graphics.BitmapFactory.Options().apply{inSampleSize=sample}) ?: error("Imagem inválida")
 try{val out=java.io.ByteArrayOutputStream();image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);require(out.size()<=1024*1024){"A imagem ficou muito grande. Escolha uma versão menor."};return android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP)}finally{image.recycle()}
}
@Composable internal fun MeterCustomControls(slot:MeterSlot,onChange:(MeterSlot)->Unit){
 val gridOptions = rememberExperience()
 val context=LocalContext.current;val scope=rememberCoroutineScope();val latest by rememberUpdatedState(slot)
 var selected by remember{mutableIntStateOf(0)};var pending by remember{mutableIntStateOf(0)};var busy by remember{mutableStateOf(false)};var notice by remember{mutableStateOf("")}
 fun part(c:MeterCustom,i:Int)=when(i){0->c.background;1->c.needle;else->c.overlay}
 fun update(i:Int,p:MeterArtwork){val s=latest;onChange(s.copy(custom=when(i){0->s.custom.copy(background=p);1->s.custom.copy(needle=p);else->s.custom.copy(overlay=p)}))}
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri->if(uri!=null)scope.launch{busy=true;try{val data=withContext(Dispatchers.IO){readMeterImage(context,uri)};update(pending,part(latest.custom,pending).copy(data=data));notice="Imagem adicionada. Confira a prévia."}catch(e:CancellationException){throw e}catch(e:Exception){notice=e.message ?: "Não foi possível abrir a imagem."}finally{busy=false}}}
 val c=slot.custom;val art=part(c,selected)
 Text("Monte seu manômetro",style=MaterialTheme.typography.titleMedium)
 Text("Envie imagens separadas para fundo, ponteiro e frente (aro, vidro ou logo). Use PNG com transparência para combinar as camadas.",style=MaterialTheme.typography.bodySmall)
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("Fundo","Ponteiro","Frente").forEachIndexed{i,label->FilterChip(selected==i,{selected=i},enabled=!busy,label={Text(label)},modifier=Modifier.weight(1f).testTag("custom_part_$i"))}}
 OutlinedButton({pending=selected;picker.launch("image/*")},enabled=!busy,modifier=Modifier.fillMaxWidth().testTag("custom_pick_image")){Text(if(art.data.isBlank())"Escolher imagem do celular"else"Trocar imagem desta camada")}
 if(art.data.isNotBlank()){
  Text(if(selected==1)"Posição do eixo no mostrador"else"Posição da imagem")
  Text("Horizontal · ${(art.x*100).toInt()}%")
  ExpressiveSlider(art.x,{update(selected,art.copy(x=gridOptions.meterGridPosition(it)))},valueRange=0f..1f,modifier=Modifier.testTag("custom_image_x"))
  Text("Vertical · ${(art.y*100).toInt()}%")
  ExpressiveSlider(art.y,{update(selected,art.copy(y=gridOptions.meterGridPosition(it)))},valueRange=0f..1f,modifier=Modifier.testTag("custom_image_y"))
  Text("Tamanho · ${(art.scale*100).toInt()}%")
  ExpressiveSlider(art.scale,{update(selected,art.copy(scale=it))},valueRange=.05f..2f,modifier=Modifier.testTag("custom_image_scale"))
  Text("Opacidade · ${(art.alpha*100).toInt()}%")
  ExpressiveSlider(art.alpha,{update(selected,art.copy(alpha=it))},valueRange=0f..1f)
  TextButton({update(selected,art.copy(data=""))}){Text("Remover imagem desta camada")}
 }
 if(selected==1){
  Text("Eixo de rotação na imagem",style=MaterialTheme.typography.titleSmall)
  Text("Indique onde o ponteiro se apoia na própria imagem. Por padrão, a ponta aponta para cima e o eixo fica no centro da borda inferior. Sem imagem, é usado um ponteiro simples.",style=MaterialTheme.typography.bodySmall)
  Text("Eixo horizontal · ${(c.pivotX*100).toInt()}%")
  ExpressiveSlider(c.pivotX,{onChange(slot.copy(custom=c.copy(pivotX=gridOptions.meterGridPosition(it))))},valueRange=0f..1f,modifier=Modifier.testTag("custom_pivot_x"))
  Text("Eixo vertical · ${(c.pivotY*100).toInt()}%")
  ExpressiveSlider(c.pivotY,{onChange(slot.copy(custom=c.copy(pivotY=gridOptions.meterGridPosition(it))))},valueRange=0f..1f,modifier=Modifier.testTag("custom_pivot_y"))
  Text("Correção da rotação · ${c.needleAngle.toInt()}°")
  ExpressiveSlider(c.needleAngle,{onChange(slot.copy(custom=c.copy(needleAngle=it)))},valueRange=-180f..180f,modifier=Modifier.testTag("custom_needle_angle"))
  Text("Início da escala · ${c.startAngle.toInt()}°")
  ExpressiveSlider(c.startAngle,{onChange(slot.copy(custom=c.copy(startAngle=it)))},valueRange=0f..360f)
  Text("Percurso do ponteiro · ${c.sweep.toInt()}°")
  ExpressiveSlider(c.sweep,{onChange(slot.copy(custom=c.copy(sweep=it)))},valueRange=10f..360f)
 }
 if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
 if(notice.isNotBlank())Text(notice)
 Text("Camadas: fundo → escala/barra → ponteiro → valor e unidade → frente.",style=MaterialTheme.typography.bodySmall)
}
