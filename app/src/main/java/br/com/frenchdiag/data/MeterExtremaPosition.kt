package br.com.frenchdiag.data

import org.json.JSONObject

/** Independent viewport coordinates; each orientation is stored separately. */
data class MeterExtremaPosition(val x:Float,val y:Float):java.io.Serializable {
    fun valid()=x.isFinite() && y.isFinite() && x in 0f..1f && y in 0f..1f
    fun json()=JSONObject().put("x",x).put("y",y)
    fun moved(dx:Float,dy:Float,width:Float,height:Float,labelWidth:Float,labelHeight:Float)=copy(
        x=(x+dx/(width-labelWidth).coerceAtLeast(1f)).coerceIn(0f,1f),
        y=(y+dy/(height-labelHeight).coerceAtLeast(1f)).coerceIn(0f,1f))
    companion object {
        fun decode(j:JSONObject?):MeterExtremaPosition?=j?.let{MeterExtremaPosition(it.getDouble("x").toFloat(),it.getDouble("y").toFloat()).also{p->require(p.valid())}}
    }
}
/** Snap the visible label's origin in board coordinates, including its measured bounds. */
fun MeterExtremaPosition.snapToBoard(
    width: Float, height: Float, labelWidth: Float, labelHeight: Float, step: Float, tolerance: Float
): MeterExtremaPosition {
    fun axis(position: Float, span: Float, label: Float): Float {
        if (span <= 0f || label >= span) return position
        val travel = 1f - label / span
        val origin = position * travel
        val line = nearestMeterGridLine(origin, step)
        return if (line <= travel && kotlin.math.abs(line - origin) <= tolerance) (line / travel).coerceIn(0f, 1f) else position
    }
    return copy(x = axis(x, width, labelWidth), y = axis(y, height, labelHeight))
}

fun MeterSlot.extremaPosition(minimum:Boolean,landscape:Boolean)=when {
    landscape && minimum->minLandscape
    landscape->maxLandscape
    minimum->minPortrait
    else->maxPortrait
}
fun MeterSlot.withExtremaPosition(minimum:Boolean,landscape:Boolean,position:MeterExtremaPosition)=when {
    landscape && minimum->copy(minLandscape=position)
    landscape->copy(maxLandscape=position)
    minimum->copy(minPortrait=position)
    else->copy(maxPortrait=position)
}
/** Seed older layouts beside the owning instrument; detached coordinates never follow its movement. */
fun freeExtremaPosition(slot:MeterSlot,index:Int,count:Int,landscape:Boolean,minimum:Boolean,width:Float,height:Float,labelWidth:Float,labelHeight:Float):MeterExtremaPosition {
    slot.extremaPosition(minimum,landscape)?.let{return it}
    val meter=slot.placement(index,count,landscape)
    val localX=if(minimum)slot.minX else slot.maxX
    val localY=if(minimum)slot.minY else slot.maxY
    val left=width*(1-meter.width)*meter.x
    val top=height*(1-meter.height)*meter.y
    return MeterExtremaPosition(
        ((left+(width*meter.width-labelWidth).coerceAtLeast(0f)*localX)/(width-labelWidth).coerceAtLeast(1f)).coerceIn(0f,1f),
        ((top+(height*meter.height-labelHeight).coerceAtLeast(0f)*localY)/(height-labelHeight).coerceAtLeast(1f)).coerceIn(0f,1f))
}
