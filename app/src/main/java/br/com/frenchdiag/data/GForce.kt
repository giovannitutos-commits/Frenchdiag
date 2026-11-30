package br.com.frenchdiag.data
import kotlin.math.*
const val G_FORCE_KEY="__g_force__"
val G_FORCE_PARAMETER=PsaParam(G_FORCE_KEY,"Força G do celular","","g",0,0,"double","text",1.0,2,0,0,emptyMap(),0,0,1)
data class GVector(val x:Double,val y:Double,val z:Double){
 operator fun minus(v:GVector)=GVector(x-v.x,y-v.y,z-v.z)
 operator fun times(n:Double)=GVector(x*n,y*n,z*n)
 operator fun plus(v:GVector)=GVector(x+v.x,y+v.y,z+v.z)
 fun dot(v:GVector)=x*v.x+y*v.y+z*v.z
 fun length()=sqrt(dot(this))
 fun unit()=length().takeIf{it>.00001}?.let{this*(1/it)} ?: GVector(0.0,0.0,1.0)
 fun finite()=x.isFinite() && y.isFinite() && z.isFinite()
 fun rotated(rotation:Int)=when(rotation){1->GVector(-y,x,z);2->GVector(-x,-y,z);3->GVector(y,-x,z);else->this}
}
data class GForceSample(val linear:GVector=GVector(0.0,0.0,0.0),val gravity:GVector=GVector(0.0,0.0,9.80665),val at:Long=0,val available:Boolean=false,val estimated:Boolean=false)
fun horizontalG(sample:GForceSample,rotation:Int):Pair<Double,Double>? {
 if(!sample.available || sample.at<=0 || !sample.linear.finite() || !sample.gravity.finite() || sample.gravity.length()<1.0)return null
 val a=sample.linear.rotated(rotation);val g=sample.gravity.rotated(rotation).unit()
 var lateral=GVector(1.0,0.0,0.0)-g*g.x
 if(lateral.length()<.1)lateral=GVector(0.0,0.0,1.0)-g*g.z
 lateral=lateral.unit()
 val forward=GVector(g.y*lateral.z-g.z*lateral.y,g.z*lateral.x-g.x*lateral.z,g.x*lateral.y-g.y*lateral.x).unit()
 return a.dot(lateral)/9.80665 to a.dot(forward)/9.80665
}
