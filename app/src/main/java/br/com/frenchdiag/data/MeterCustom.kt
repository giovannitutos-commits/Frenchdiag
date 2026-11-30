package br.com.frenchdiag.data
import org.json.JSONObject

data class MeterArtwork(val data:String="",val x:Float=.5f,val y:Float=.5f,val scale:Float=1f,val alpha:Float=1f):java.io.Serializable {
 fun valid()=data.length<=1400000 && listOf(x,y,scale,alpha).all{it.isFinite()} && x in 0f..1f && y in 0f..1f && scale in .05f..2f && alpha in 0f..1f
 fun json()=JSONObject().put("data",data).put("x",x).put("y",y).put("scale",scale).put("alpha",alpha)
 companion object {fun decode(j:JSONObject?)=j?.let{MeterArtwork(it.optString("data",""),it.optDouble("x",.5).toFloat(),it.optDouble("y",.5).toFloat(),it.optDouble("scale",1.0).toFloat(),it.optDouble("alpha",1.0).toFloat()).also{p->require(p.valid())}} ?: MeterArtwork()}
}
data class MeterCustom(val background:MeterArtwork=MeterArtwork(),val needle:MeterArtwork=MeterArtwork(scale=.45f),val overlay:MeterArtwork=MeterArtwork(),val pivotX:Float=.5f,val pivotY:Float=1f,val needleAngle:Float=0f,val startAngle:Float=135f,val sweep:Float=270f):java.io.Serializable {
 fun valid()=background.valid() && needle.valid() && overlay.valid() && listOf(pivotX,pivotY,needleAngle,startAngle,sweep).all{it.isFinite()} && pivotX in 0f..1f && pivotY in 0f..1f && needleAngle in -180f..180f && startAngle in 0f..360f && sweep in 10f..360f
 fun json()=JSONObject().put("background",background.json()).put("needle",needle.json()).put("overlay",overlay.json()).put("pivotX",pivotX).put("pivotY",pivotY).put("needleAngle",needleAngle).put("startAngle",startAngle).put("sweep",sweep)
 companion object {fun decode(j:JSONObject?)=j?.let{MeterCustom(MeterArtwork.decode(it.optJSONObject("background")),MeterArtwork.decode(it.optJSONObject("needle")),MeterArtwork.decode(it.optJSONObject("overlay")),it.optDouble("pivotX",.5).toFloat(),it.optDouble("pivotY",1.0).toFloat(),it.optDouble("needleAngle",0.0).toFloat(),it.optDouble("startAngle",135.0).toFloat(),it.optDouble("sweep",270.0).toFloat()).also{p->require(p.valid())}} ?: MeterCustom()}
}
fun meterValuePosition(s:MeterSlot)=s.valuePosition ?: MeterExtremaPosition(if(s.style=="vertical").7f else .5f,if(s.style in listOf("torque_rs","sport","classic","rally")).61f else .5f)
fun meterUnitPosition(s:MeterSlot)=s.unitPosition ?: MeterExtremaPosition(if(s.style=="vertical").7f else .5f,if(s.style in listOf("torque_rs","sport","classic","rally")).78f else .7f)
data class MeterNeedleTransform(val width:Float,val height:Float,val left:Float,val top:Float,val pivotX:Float,val pivotY:Float,val rotation:Float)
fun meterNeedleTransform(w:Float,h:Float,imageWidth:Int,imageHeight:Int,c:MeterCustom,fraction:Float):MeterNeedleTransform {
 val p=c.needle;val side=minOf(w,h)*p.scale;val ratio=imageWidth.toFloat()/imageHeight
 val iw=if(ratio>=1)side else side*ratio;val ih=if(ratio>=1)side/ratio else side
 val x=w*p.x;val y=h*p.y
 return MeterNeedleTransform(iw,ih,x-iw*c.pivotX,y-ih*c.pivotY,x,y,c.startAngle+c.sweep*fraction.coerceIn(0f,1f)+90+c.needleAngle)
}
