package br.com.frenchdiag.car

import android.os.SystemClock
import br.com.frenchdiag.R
import br.com.frenchdiag.data.*
import br.com.frenchdiag.ui.displayReading

data class CarReading(val key:String,val title:String,val value:String,val extrema:String,val icon:Int)
data class CarPage<T>(val items:List<T>,val index:Int,val pages:Int,val limit:Int)
object CarTelemetry {
    fun <T> page(items:List<T>,requested:Int,hostLimit:Int):CarPage<T> {
        val limit=hostLimit.takeIf{it>0} ?: 6
        val pages=((items.size.toLong()+limit-1)/limit).toInt().coerceAtLeast(1)
        val index=requested.coerceIn(0,pages-1)
        return CarPage(items.drop(index*limit).take(limit),index,pages,limit)
    }
    fun readings(s:DashboardState,favoritesOnly:Boolean=false,favorites:List<String>?=null):List<CarReading> {
        val params=panelParameters(s).distinctBy{it.label};val byKey=params.associateBy{it.label}
        val ordered=((favorites ?: s.pinned.ifEmpty{params.take(6).map{it.label}}).mapNotNull{byKey[it]}+if(favoritesOnly)emptyList()else params).distinctBy{it.label}
        return ordered.map {p->
            val fresh=if(s.connected)s.readings[p.label]?.takeIf{ReadingFreshness.fresh(p.label,it.time,SystemClock.elapsedRealtime())}else null
            fun value(reading:Reading?):String {
                var (v,u)=displayReading(p,reading,s)
                if(p.label in listOf("0C","Revs","05","0D","0F") && reading?.value!=null && p.enums.isEmpty())v=v.replace(',','.').toDoubleOrNull()?.let{String.format(AppText.locale,"%.0f",it)} ?: v
                return (v+if(u.isBlank())""else" $u").trim()
            }
            val extrema=if(s.connected && p.enums.isEmpty() && p.style !in listOf("indicator","learning"))s.extrema[p.label]?.let{(a,b)->
                "↓ ${value(Reading(a,"",SystemClock.elapsedRealtime()))} · ↑ ${value(Reading(b,"",SystemClock.elapsedRealtime()))}"
            }.orEmpty()else""
            val key=p.label.lowercase()
            val icon=when {
                p.unit=="rpm" || p.unit in listOf("km/h","mph") -> R.drawable.car_gauge
                p.unit in listOf("℃","°C","°F") -> R.drawable.car_temp
                p.unit=="V" || key.contains("alternator")->R.drawable.car_battery
                key.contains("oil") -> R.drawable.car_oil
                key.contains("gear") || key.contains("selector")->R.drawable.car_gear
                else -> R.drawable.car_pressure
            }
            CarReading(p.label,AppText.text(parameterTitle(p,s)),value(fresh),extrema,icon)
        }
    }
}
