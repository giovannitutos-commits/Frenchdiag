package br.com.frenchdiag.ui
import android.content.Context
import android.hardware.*
import android.os.SystemClock
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.com.frenchdiag.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.*

/** A shared sensor subscription for visible G meters; no ECU or log subscription. */
internal object GForceSensors:SensorEventListener {
 val sample=MutableStateFlow(GForceSample());private var users=0;private var manager:SensorManager?=null
 private var linear:GVector?=null;private var gravity:GVector?=null;private var fallback=false;private var last=0L
 @Synchronized fun acquire(context:Context){
  if(users++>0)return
  manager=context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
  val m=manager ?: return;linear=null;gravity=null;last=0
  val l=m.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION);val g=m.getDefaultSensor(Sensor.TYPE_GRAVITY)
  fallback=l==null || g==null
  val ok=runCatching{if(!fallback){m.registerListener(this,l,50000) && m.registerListener(this,g,50000)}else m.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let{m.registerListener(this,it,50000)} ?: false}.getOrDefault(false)
  if(!ok)m.unregisterListener(this)
  sample.value=GForceSample(available=ok,estimated=fallback)
 }
 @Synchronized fun release(){users=(users-1).coerceAtLeast(0);if(users==0){manager?.unregisterListener(this);sample.value=sample.value.copy(at=0)}}
 override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int){}
 override fun onSensorChanged(event:SensorEvent){
  if(event.values.size<3)return
  val v=GVector(event.values[0].toDouble(),event.values[1].toDouble(),event.values[2].toDouble());if(!v.finite())return
  val at=event.timestamp/1000000L
  when(event.sensor.type){
   Sensor.TYPE_LINEAR_ACCELERATION->linear=v
   Sensor.TYPE_GRAVITY->gravity=v
   Sensor.TYPE_ACCELEROMETER->{val alpha=exp(-((at-last).coerceIn(1,1000)/1000.0)/.8);gravity=gravity?.let{it*alpha+v*(1-alpha)} ?: v;linear=v-gravity!!}
  }
  last=at
  val a=linear ?: return;val g=gravity ?: return
  sample.value=GForceSample(a,g,at,true,fallback)
 }
}
@Composable internal fun GForceLiveMeter(index:Int,ink:Color,active:Color,diameter:Dp,slot:MeterSlot,demo:Boolean){
 val context=LocalContext.current;val owner=LocalLifecycleOwner.current;val config=LocalConfiguration.current
 val rotation=remember(config){(context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay?.rotation ?: 0}
 var resumed by remember{mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))}
 DisposableEffect(owner,demo){var acquired=false
  fun update(){resumed=owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED);if(resumed && !demo && !acquired){GForceSensors.acquire(context);acquired=true}else if((!resumed || demo) && acquired){GForceSensors.release();acquired=false}}
  val observer=LifecycleEventObserver{_,_->update()};owner.lifecycle.addObserver(observer);update()
  onDispose{owner.lifecycle.removeObserver(observer);if(acquired)GForceSensors.release()}
 }
 val sensor=if(demo)GForceSample(at=1,available=true)else GForceSensors.sample.collectAsState().value;var now by remember{mutableLongStateOf(SystemClock.elapsedRealtime())}
 LaunchedEffect(resumed,demo){while(resumed && !demo){now=SystemClock.elapsedRealtime();delay(250)}}
 val vector=if(demo).25 to .35 else if(resumed && now-sensor.at in -250..1000)horizontalG(sensor,rotation)else null
 var zero by remember(rotation){mutableStateOf(0.0 to 0.0)};var peak by remember(rotation){mutableDoubleStateOf(0.0)}
 var trail by remember(rotation){mutableStateOf(emptyList<Pair<Double,Double>>())}
 val corrected=vector?.let{it.first-zero.first to it.second-zero.second};val force=corrected?.let{hypot(it.first,it.second)}
 LaunchedEffect(sensor.at,rotation,demo,zero){corrected?.let{trail=(trail+it).takeLast(24);peak=max(peak,hypot(it.first,it.second))}}
 if(slot.style!="g_force"){
  PlainMeterDial(InstrumentReading(G_FORCE_KEY,slot.label.ifBlank{"Força G"},force,force?.let{String.format(AppText.locale,"%.2f",it)} ?: "—","g",slot.min ?: 0.0,slot.max ?: 2.0,force,G_FORCE_PARAMETER),index,ink,active,diameter,slot.style,slot);return
 }
 val range=(slot.max ?: 1.0).takeIf{it.isFinite() && it>0}?.toFloat()?.coerceIn(.25f,5f) ?: 1f
 Box(Modifier.size(diameter).testTag("g_force_meter_$index"),contentAlignment=Alignment.Center){
  Canvas(Modifier.fillMaxSize()){
   val c=Offset(center.x,size.height*.40f);val r=size.minDimension*.30f
   if(slot.showTicks){repeat(4){i->drawCircle(ink.copy(alpha=.16f),r*(i+1)/4,c,style=Stroke(1.dp.toPx()))};drawLine(ink.copy(alpha=.35f),c-Offset(r,0f),c+Offset(r,0f));drawLine(ink.copy(alpha=.35f),c-Offset(0f,r),c+Offset(0f,r))}
   fun point(p:Pair<Double,Double>):Offset{val x=p.first/range;val y=p.second/range;val scale=max(1.0,hypot(x,y));return c+Offset((x/scale*r).toFloat(),(-y/scale*r).toFloat())}
   trail.forEachIndexed{i,p->drawCircle(active.copy(alpha=.12f+.4f*i/max(1,trail.size)),2.dp.toPx(),point(p))}
   corrected?.let{drawCircle(active,6.dp.toPx()*slot.thickness,point(it));drawCircle(ink,8.dp.toPx()*slot.thickness,point(it),style=Stroke(1.dp.toPx()))}
  }
  if(vector==null)Text(if(!sensor.available)"Sensor indisponível"else"Aguardando sensor…",style=MaterialTheme.typography.labelSmall)
  val text=force?.let{String.format(AppText.locale,"%.2f",it)} ?: "—"
  MeterReadoutLayer(InstrumentReading(G_FORCE_KEY,"Força G",force,text,"g",0.0,range.toDouble(),force,G_FORCE_PARAMETER),index,slot.copy(showAge=false,valueSp=if(slot.valueSp>0)slot.valueSp else 20,valuePosition=slot.valuePosition ?: MeterExtremaPosition(.5f,.80f),unitPosition=slot.unitPosition ?: MeterExtremaPosition(.5f,.90f)),ink)
  if(slot.showNumbers)Text((if(diameter.value>=240)"Lateral / longitudinal · "else "")+"±${String.format(AppText.locale,"%.1f",range)} g"+(if(sensor.estimated && !demo)" · estimado"else ""),Modifier.align(Alignment.TopCenter),color=ink,style=MaterialTheme.typography.labelSmall)
  if(slot.showExtrema && diameter.value>=150)Text("Pico ${String.format(AppText.locale,"%.2f",peak)} g",Modifier.align(Alignment.BottomStart).padding(bottom=5.dp),style=MaterialTheme.typography.labelSmall,color=ink)
  if(diameter.value>=132)TextButton({zero=vector ?: (0.0 to 0.0);peak=0.0;trail=emptyList()},enabled=vector!=null,contentPadding=PaddingValues(2.dp),modifier=Modifier.align(Alignment.BottomEnd).height(28.dp).testTag("g_force_zero_$index")){Text("Zerar",style=MaterialTheme.typography.labelSmall)}
 }
}
