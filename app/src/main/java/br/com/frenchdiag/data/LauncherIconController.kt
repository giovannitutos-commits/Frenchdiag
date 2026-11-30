package br.com.frenchdiag.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/** Icons must be packaged resources; custom/dynamic colors use the nearest bundled seed. */
object LauncherIconController {
    private const val prefix="br.com.frenchdiag.launcher.Icon"
    val aliases:List<String> get()=LauncherPalette.seeds.indices.flatMap{listOf("${prefix}${it}L","${prefix}${it}D")}
    fun candidate(rgb:Int,dark:Boolean):String="${prefix}0${if(dark)"D"else"L"}"
    fun synchronizeChoice(context:Context,systemDark:Boolean):Boolean {
        val theme=context.getSharedPreferences("settings",0).getString("theme","Escuro")
        val dark=when(theme){"Claro"->false;"Sistema"->systemDark;else->true}
        stage(context,0,dark)
        return applyPending(context)
    }
    fun stage(context:Context,rgb:Int,dark:Boolean) {
        val prefs=context.getSharedPreferences("launcher_icon",0);val next=candidate(rgb,dark)
        if(prefs.getString("pending",null)!=next)prefs.edit().putString("pending",next).apply()
    }
    fun applyPending(context:Context):Boolean = try {
        val prefs=context.getSharedPreferences("launcher_icon",0);val next=prefs.getString("pending",null)
        if(next==null || next !in aliases)true else {
            val pm=context.packageManager
            val active=aliases.filter{val v=pm.getComponentEnabledSetting(ComponentName(context.packageName,it));v==PackageManager.COMPONENT_ENABLED_STATE_ENABLED || v==PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && pm.getActivityInfo(ComponentName(context.packageName,it),PackageManager.GET_DISABLED_COMPONENTS).enabled}
            if(active!=listOf(next)) {
                val changes=listOf(next to PackageManager.COMPONENT_ENABLED_STATE_ENABLED)+active.filter{it!=next}.map{it to PackageManager.COMPONENT_ENABLED_STATE_DISABLED}
                if(Build.VERSION.SDK_INT>=33)pm.setComponentEnabledSettings(changes.map{(name,state)->PackageManager.ComponentEnabledSetting(ComponentName(context.packageName,name),state,PackageManager.DONT_KILL_APP)})
                else changes.forEach{(name,state)->pm.setComponentEnabledSetting(ComponentName(context.packageName,name),state,PackageManager.DONT_KILL_APP)}
            }
            true
        }
    }catch(_:RuntimeException){false}
}
