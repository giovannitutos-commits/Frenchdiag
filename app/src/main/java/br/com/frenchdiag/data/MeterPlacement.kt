package br.com.frenchdiag.data

import org.json.JSONObject
import kotlin.math.ceil

const val MAX_METER_WIDGETS=24
val METER_STYLES=listOf("g_force" to "Força G · sensores do celular","custom" to "Personalizado · montar com imagens","torque_rs" to "RS","arc" to "Arco","needle" to "Ponteiro","segments" to "Segmentos","digital" to "Digital","semicircle" to "Semicircular","bar" to "Barra","numbered" to "Escala numerada","sport" to "Esportivo metálico","minimal" to "Minimalista","neon" to "Neon","classic" to "Clássico claro","lcd" to "Display LCD","text" to "Somente texto","race_hud" to "Jogo · HUD de corrida","race_tacho" to "Jogo · Conta-giros","race_led" to "Jogo · LEDs retrô","rally" to "Rally","vertical" to "Coluna vertical","dual_arc" to "Arco duplo")
/** x/y describe travel across remaining space, keeping resized widgets inside the viewport. */
data class MeterPlacement(val x:Float=.5f,val y:Float=.5f,val width:Float=.4f,val height:Float=.4f):java.io.Serializable {
    fun valid()=listOf(x,y,width,height).all{it.isFinite()} && x in 0f..1f && y in 0f..1f && width in .1f..1f && height in .07f..1f
    fun json()=JSONObject().put("x",x).put("y",y).put("width",width).put("height",height)
    fun moved(dx:Float,dy:Float,screenWidth:Float,screenHeight:Float)=copy(
        x=(x+dx/(screenWidth*(1-width)).coerceAtLeast(1f)).coerceIn(0f,1f),
        y=(y+dy/(screenHeight*(1-height)).coerceAtLeast(1f)).coerceIn(0f,1f))
    fun resized(dx:Float,dy:Float,screenWidth:Float,screenHeight:Float):MeterPlacement {
        val left=x*(1-width);val top=y*(1-height)
        val w=(width+dx/screenWidth.coerceAtLeast(1f)).coerceIn(.1f,(1-left).coerceAtLeast(.1f))
        val h=(height+dy/screenHeight.coerceAtLeast(1f)).coerceIn(.07f,(1-top).coerceAtLeast(.07f))
        return copy(x=if(w>=1f)0f else (left/(1-w)).coerceIn(0f,1f),y=if(h>=1f)0f else (top/(1-h)).coerceIn(0f,1f),width=w,height=h)
    }
    fun snapResizeToBoard(step: Float, tolerance: Float): MeterPlacement {
        fun extent(origin: Float, size: Float, minimum: Float): Float {
            val edge = origin + size
            val line = nearestMeterGridLine(edge, step)
            return if (kotlin.math.abs(line - edge) <= tolerance && line - origin >= minimum) line - origin else size
        }
        val left = x * (1f - width)
        val top = y * (1f - height)
        val w = extent(left, width, .1f)
        val h = extent(top, height, .07f)
        return copy(
            x = if (w >= 1f) 0f else (left / (1f - w)).coerceIn(0f, 1f),
            y = if (h >= 1f) 0f else (top / (1f - h)).coerceIn(0f, 1f),
            width = w, height = h
        )
    }
    companion object {
        fun decode(j:JSONObject?):MeterPlacement?=j?.let{MeterPlacement(it.getDouble("x").toFloat(),it.getDouble("y").toFloat(),it.getDouble("width").toFloat(),it.getDouble("height").toFloat()).also{p->require(p.valid())}}
    }
}
fun defaultMeterPlacement(index:Int,count:Int,landscape:Boolean):MeterPlacement {
    if(count==3)return if(landscape)when(index){0->MeterPlacement(0f,.5f,.23f,.65f);1->MeterPlacement(.5f,.5f,.48f,.98f);else->MeterPlacement(1f,.5f,.23f,.65f)}
    else when(index){0->MeterPlacement(.5f,0f,.98f,.56f);1->MeterPlacement(0f,1f,.48f,.4f);else->MeterPlacement(1f,1f,.48f,.4f)}
    val columns=minOf(count.coerceAtLeast(1),if(landscape)4 else 2);val rows=ceil(count.toDouble()/columns).toInt().coerceAtLeast(1)
    return MeterPlacement(if(columns==1).5f else (index%columns).toFloat()/(columns-1),if(rows==1).5f else (index/columns).toFloat()/(rows-1),.94f/columns,(.94f/rows).coerceAtLeast(.07f))
}
fun MeterSlot.placement(index:Int,count:Int,landscape:Boolean)=(if(landscape)landscapePlacement else portraitPlacement) ?: defaultMeterPlacement(index,count,landscape).let{it.copy(width=(it.width*size).coerceIn(.1f,1f),height=(it.height*size).coerceIn(.07f,1f))}
fun MeterSlot.withPlacement(placement:MeterPlacement,landscape:Boolean)=if(landscape)copy(landscapePlacement=placement)else copy(portraitPlacement=placement)
fun MeterSettings.freezePlacements()=copy(slots=slots.mapIndexed{i,s->s.copy(portraitPlacement=s.placement(i,slots.size,false),landscapePlacement=s.placement(i,slots.size,true))})

val METER_INFO_PARAMETERS=listOf("__connection__" to "Estado da conexão","__clock__" to "Relógio","__ecu__" to "Central selecionada").map{(key,title)->PsaParam(key,title,"","",0,0,"text","text",1.0,0,0,0,emptyMap(),0,0,1)}
fun newMeterSlot(parameter:PsaParam,type:String)=MeterSlot(parameter.label,style=if(parameter.label==G_FORCE_KEY)"g_force"else if(type=="text")"text"else"minimal",showScale=type!="text",showUnit=parameter.unit.isNotBlank(),portraitPlacement=MeterPlacement(.5f,.5f,.45f,if(type=="text").18f else .35f),landscapePlacement=MeterPlacement(.5f,.5f,.3f,if(type=="text").25f else .65f))

const val FREE_IMAGE_KEY="__image__"
val FREE_IMAGE_PARAMETER=PsaParam(FREE_IMAGE_KEY,"Imagem livre","","",0,0,"text","text",1.0,0,0,0,emptyMap(),0,0,1)
fun newFreeImageSlot()=newMeterSlot(FREE_IMAGE_PARAMETER,"text").copy(showTitle=false,showValue=false,showUnit=false,showIcon=false,showExtrema=false,showScale=false,imageFront=true)
