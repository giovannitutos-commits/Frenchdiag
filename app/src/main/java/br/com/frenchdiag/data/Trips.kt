package br.com.frenchdiag.data

import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.math.*

data class RoutePoint(val lat:Double,val lon:Double,val at:Long)
data class Trip(val id:String=UUID.randomUUID().toString(),val started:Long=System.currentTimeMillis(),val ended:Long?=null,val profile:String,val km:Double=0.0,val liters:Double=0.0,val distanceMs:Long=0,val fuelMs:Long=0,val observedMs:Long=0,val factor:Double=1.0,val route:List<RoutePoint> = emptyList(),val reason:String="") {
    // Coverage is explicit; a partial fuel sample must never become a whole-trip average.
    val consumption:Double? get()=if(km>=.1 && observedMs>0 && distanceMs>=observedMs*.9 && fuelMs>=observedMs*.9)liters*100/km else null
}
class TripAccumulator(val trip:Trip) {
    private var current=trip
    private var previous:Long?=null
    private var oldSpeed:Double?=null
    private var oldFuel:Double?=null
    fun sample(at:Long,speed:Double?,fuel:Double?):Trip {
        val s=speed?.takeIf{it.isFinite() && it in 0.0..400.0};val f=fuel?.takeIf{it.isFinite() && it in 0.0..500.0}
        val dt=previous?.let{at-it} ?: 0
        if(dt in 1..5000) {
            val distance=s!=null && oldSpeed!=null;val consumed=f!=null && oldFuel!=null
            current=current.copy(observedMs=current.observedMs+dt,km=current.km+if(distance)(s!!+oldSpeed!!)/2*dt/3600000.0 else 0.0,
                liters=current.liters+if(consumed)(f!!+oldFuel!!)/2*dt/3600000.0*trip.factor else 0.0,
                distanceMs=current.distanceMs+if(distance)dt else 0,fuelMs=current.fuelMs+if(consumed)dt else 0)
        }else if(dt>5000)current=current.copy(observedMs=current.observedMs+dt)
        previous=at;oldSpeed=s;oldFuel=f;return current
    }
    fun location(lat:Double,lon:Double,accuracy:Float,at:Long):Trip {
        if(!lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0 || !accuracy.isFinite() || accuracy>50 || accuracy<0)return current
        val last=current.route.lastOrNull()
        if(last==null || at-last.at>=5000)current=current.copy(route=(current.route+RoutePoint(lat,lon,at)).takeLast(20000))
        return current
    }
    fun finish(at:Long,reason:String)=current.copy(ended=at,reason=reason)
}
class TripStore(private val file:File) {
    @Synchronized fun load():List<Trip> {
        val atomic=AtomicFile(file)
        if(!file.exists() && !File(file.path+".bak").exists())return emptyList()
        val a=JSONArray(atomic.openRead().bufferedReader().use{it.readText()})
        return (0 until a.length()).map{val o=a.getJSONObject(it);Trip(o.getString("id"),o.getLong("started"),o.optLong("ended").takeIf{it>0},o.getString("profile"),o.getDouble("km"),o.getDouble("liters"),o.getLong("distanceMs"),o.getLong("fuelMs"),o.getLong("observedMs"),o.getDouble("factor"),o.getJSONArray("route").let{r->(0 until r.length()).map{val p=r.getJSONArray(it);RoutePoint(p.getDouble(0),p.getDouble(1),p.getLong(2))}},o.optString("reason"))}
    }
    @Synchronized fun save(items:List<Trip>) {
        val a=JSONArray();items.take(100).forEach{t->a.put(JSONObject().put("id",t.id).put("started",t.started).put("ended",t.ended).put("profile",t.profile).put("km",t.km).put("liters",t.liters).put("distanceMs",t.distanceMs).put("fuelMs",t.fuelMs).put("observedMs",t.observedMs).put("factor",t.factor).put("reason",t.reason).put("route",JSONArray().also{r->t.route.forEach{r.put(JSONArray(listOf(it.lat,it.lon,it.at)))}}))}
        file.parentFile?.mkdirs();val atomic=AtomicFile(file);val stream=atomic.startWrite();try{stream.write(a.toString().toByteArray());atomic.finishWrite(stream)}catch(e:Exception){atomic.failWrite(stream);throw e}
    }
}
