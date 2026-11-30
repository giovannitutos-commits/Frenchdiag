package br.com.frenchdiag.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import br.com.frenchdiag.data.*
import kotlinx.coroutines.*

/** The selected file is copied, bounded and normalized; gallery permission need not survive a restart. */
internal fun readPanelImage(context:android.content.Context,uri:android.net.Uri,transparency:Boolean):String {
 val bytes=context.contentResolver.openInputStream(uri)?.use{it.readBytesLimited(20*1024*1024)} ?: error("Imagem indisponível.")
 val bounds=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true};android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
 require(bounds.outWidth>0 && bounds.outHeight>0){"Escolha uma imagem válida."}
 var sample=1;while(maxOf(bounds.outWidth,bounds.outHeight)/sample>1600)sample*=2
 var bitmap=android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size,android.graphics.BitmapFactory.Options().apply{inSampleSize=sample}) ?: error("Imagem inválida.")
 try{
  val temp=java.io.File.createTempFile("panel-image-",".img",context.cacheDir)
  val orientation=try{temp.writeBytes(bytes);android.media.ExifInterface(temp.path).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION,1)}catch(_:Exception){1}finally{temp.delete()}
  val matrix=android.graphics.Matrix().apply{when(orientation){2->setScale(-1f,1f);3->setRotate(180f);4->setScale(1f,-1f);5->{setRotate(90f);postScale(-1f,1f)};6->setRotate(90f);7->{setRotate(270f);postScale(-1f,1f)};8->setRotate(270f)}}
  if(!matrix.isIdentity){val rotated=android.graphics.Bitmap.createBitmap(bitmap,0,0,bitmap.width,bitmap.height,matrix,true);if(rotated!==bitmap)bitmap.recycle();bitmap=rotated}
  val png=transparency && bitmap.hasAlpha()
  if(!png && bitmap.hasAlpha()){val opaque=android.graphics.Bitmap.createBitmap(bitmap.width,bitmap.height,android.graphics.Bitmap.Config.RGB_565);android.graphics.Canvas(opaque).apply{drawColor(android.graphics.Color.BLACK);drawBitmap(bitmap,0f,0f,null)};bitmap.recycle();bitmap=opaque}
  repeat(8){attempt->val out=java.io.ByteArrayOutputStream();bitmap.compress(if(png)android.graphics.Bitmap.CompressFormat.PNG else android.graphics.Bitmap.CompressFormat.JPEG,if(attempt==0)85 else 65,out)
   if(out.size()<=1024*1024)return android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP)
   val resized=android.graphics.Bitmap.createScaledBitmap(bitmap,(bitmap.width/2).coerceAtLeast(1),(bitmap.height/2).coerceAtLeast(1),true);if(resized!==bitmap)bitmap.recycle();bitmap=resized
  };error("Não foi possível reduzir a imagem.")
 }finally{bitmap.recycle()}
}

@Composable internal fun MeterBoardBackground(config:ExperienceConfig,modifier:Modifier=Modifier){
 if(config.meterBackground.isBlank())return
 val artwork=rememberMeterArtwork(config.meterBackground) ?: return
 Box(modifier.testTag("meter_board_background").background(Color.Black)){
  Image(artwork,null,Modifier.fillMaxSize(),contentScale=if(config.meterBackgroundFit=="FIT")ContentScale.Fit else ContentScale.Crop)
  Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha=config.meterBackgroundDim)))
 }
}

@Composable internal fun MeterBackgroundDialog(landscape: Boolean,onDismiss:()->Unit){
 val context=LocalContext.current;val c=rememberExperience()
 MeterBackgroundEditor(c.forMeterBackground(landscape),onDismiss){next->
  val prefs=context.getSharedPreferences("settings",0);val latest=ExperienceCodec.decode(prefs.getString("experience320",null))
  prefs.edit().putString("experience320",ExperienceCodec.encode(latest.withMeterBackground(next, landscape))).apply();onDismiss()
 }
}
@Composable internal fun MeterBackgroundEditor(initial:ExperienceConfig,onDismiss:()->Unit,onSave:(ExperienceConfig)->Unit){BackgroundEditor324(initial,"Fundo dos manômetros",{},onDismiss,onSave)}
@Composable internal fun BackgroundEditor324(initial:ExperienceConfig,title:String,extra:@Composable ()->Unit,onDismiss:()->Unit,onSave:(ExperienceConfig)->Unit){
 var data by remember{mutableStateOf(initial.meterBackground)};var fit by rememberSaveable{mutableStateOf(initial.meterBackgroundFit)};var dim by rememberSaveable{mutableFloatStateOf(initial.meterBackgroundDim)}
 val context=LocalContext.current;val scope=rememberCoroutineScope();var busy by remember{mutableStateOf(false)};var error by remember{mutableStateOf<String?>(null)}
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri->if(uri!=null)scope.launch{busy=true;try{data=withContext(Dispatchers.IO){readPanelImage(context,uri,false)};error=null}catch(e:CancellationException){throw e}catch(e:Exception){error=e.message}finally{busy=false}}}
 val candidate=initial.copy(meterBackground=data,meterBackgroundFit=fit,meterBackgroundDim=dim)
 ScreenDialog(onDismiss,DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)){ImmersiveWindow();AppSurface(Modifier.fillMaxSize().stableDrawingPadding()){
  Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   SettingsBackHeader(title,onDismiss)
   Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
    Text(if(title=="Fundo do Painel")"Escolha uma imagem atrás dos parâmetros. Os textos continuam opacos para facilitar a leitura."else"Imagem fixa atrás de todos os instrumentos. Para uma imagem que possa ser arrastada, use Editar → + → Imagem livre.")
    Box(Modifier.fillMaxWidth().height(200.dp).background(Color.Black)){MeterBoardBackground(candidate,Modifier.fillMaxSize());Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("PRÉVIA DE CONTRASTE",color=Color.White,style=MaterialTheme.typography.labelMedium);Text("Rotação",color=Color.White);Text("2.500 rpm",color=Color.White,style=MaterialTheme.typography.headlineLarge);Text("Mín 800 · Máx 4.500 · valores ilustrativos",color=Color.White.copy(alpha=.8f),style=MaterialTheme.typography.bodySmall)}}
    OutlinedButton({picker.launch("image/*")},enabled=!busy,modifier=Modifier.fillMaxWidth().testTag("pick_board_background")){Text(if(busy)"Abrindo imagem…"else if(data.isBlank())"Escolher imagem da galeria"else"Trocar imagem")}
    if(data.isNotBlank()){
     Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){FilterChip(fit=="CROP",{fit="CROP"},label={Text("Preencher")});FilterChip(fit=="FIT",{fit="FIT"},label={Text("Imagem inteira")})}
     Text("Escurecer atrás do conteúdo · ${(dim*100).toInt()}%")
     ExpressiveSlider(dim,{dim=it},valueRange=0f..1f,modifier=Modifier.testTag("board_background_dim"))
     TextButton({data=""},modifier=Modifier.testTag("remove_board_background")){Text("Remover fundo")}
    }
    extra()
    error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
    Text("O fundo é mantido ao fechar o aplicativo, em retrato e paisagem. O escurecimento ajuda a ler os valores.",style=MaterialTheme.typography.bodySmall)
   }
   Button({onSave(candidate)},enabled=!busy,modifier=Modifier.fillMaxWidth().testTag("apply_board_background")){Text("Aplicar fundo")}
  }
 }}
}

@Composable internal fun FreePanelImageEditor(initial:MeterSlot,onDismiss:()->Unit,onSave:(MeterSlot)->Unit){
 var slot by remember{mutableStateOf(initial)};val context=LocalContext.current;val scope=rememberCoroutineScope();var busy by remember{mutableStateOf(false)};var error by remember{mutableStateOf<String?>(null)}
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri->if(uri!=null)scope.launch{busy=true;try{val data=withContext(Dispatchers.IO){readPanelImage(context,uri,true)};slot=slot.copy(imageData=data);error=null}catch(e:CancellationException){throw e}catch(e:Exception){error=e.message}finally{busy=false}}}
 ScreenDialog(onDismiss,DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)){ImmersiveWindow();AppSurface(Modifier.fillMaxSize().stableDrawingPadding()){
  Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   SettingsBackHeader("Imagem livre",onDismiss)
   Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
    Text("Arraste e redimensione a imagem no editor do painel. PNG mantém a transparência.")
    Box(Modifier.fillMaxWidth().height(200.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh)){MeterImageLayer(slot.copy(imageScale=1f,imageX=.5f,imageY=.5f))}
    OutlinedButton({picker.launch("image/*")},enabled=!busy,modifier=Modifier.fillMaxWidth().testTag("pick_free_image")){Text(if(busy)"Abrindo imagem…"else"Escolher imagem da galeria")}
    Text("Opacidade · ${(slot.imageAlpha*100).toInt()}%")
    ExpressiveSlider(slot.imageAlpha,{slot=slot.copy(imageAlpha=it)},valueRange=0f..1f,modifier=Modifier.testTag("free_image_opacity"))
    error?.let{Text(it,color=MaterialTheme.colorScheme.error)}
    Text("Depois de aplicar, use Salvar layout para manter a imagem, o tamanho e as posições. O menu ⋮ permite enviar para trás ou trazer para frente.",style=MaterialTheme.typography.bodySmall)
   }
   Button({onSave(slot)},enabled=!busy && slot.imageData.isNotBlank(),modifier=Modifier.fillMaxWidth().testTag("apply_free_image")){Text("Aplicar imagem")}
  }
 }}
}
