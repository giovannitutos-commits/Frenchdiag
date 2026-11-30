package br.com.frenchdiag.data

import android.content.Context
import org.json.JSONArray

/** Independent from the phone's pinned sensors, scoped to the actual ECU profile. */
object CarFavorites {
    private fun key(s:DashboardState)="sensors_"+(s.activeProfile?.name ?: s.selectedProfile)
    fun load(context:Context,s:DashboardState):List<String>? {
        val raw=context.getSharedPreferences("android_auto",0).getString(key(s),null) ?: return null
        return runCatching{val a=JSONArray(raw);(0 until a.length()).map{a.getString(it)}.distinct().take(6)}.getOrNull()
    }
    fun saveProfile(context:Context,profile:String,keys:List<String>){require(keys.size<=6 && keys.distinct()==keys);context.getSharedPreferences("android_auto",0).edit().putString("sensors_"+profile,JSONArray(keys).toString()).apply()}
    fun save(context:Context,s:DashboardState,keys:List<String>){
        val valid=panelParameters(s).map{it.label}.toSet()
        context.getSharedPreferences("android_auto",0).edit().putString(key(s),JSONArray(keys.filter{it in valid}.distinct().take(6)).toString()).apply()
    }
}
