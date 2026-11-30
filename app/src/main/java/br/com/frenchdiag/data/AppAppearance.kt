package br.com.frenchdiag.data

import org.json.JSONObject

data class AppAppearance(
    val amoled:Boolean=false,
    val accent:String="ORIGINAL",
    val customHex:String="#6750A4",
    val dockLabels:Boolean=true,
    val dockCompact:Boolean=true,
    val dockAutoHide:Boolean=true,
    val iconDark:Boolean=false,
    val dockStyle:String="",
    val circularHeader:Boolean=false,
    val headerGradient:Boolean=false,
    val dockOpacity:Float=.42f,
    val dockTranslucent:Boolean=true,
    val dockDestinations:List<Int> = listOf(0,1,2,3,4),
):java.io.Serializable
val AppAppearance.effectiveDockStyle:String get()=(if(dockStyle in listOf("GLASS","HYPEROS","EXPRESSIVE"))"PHOTOS"else dockStyle).takeIf{it in AppearanceCodec.dockStyles} ?: if(dockCompact)"PHOTOS"else"CLASSIC"
val AppAppearance.floatingDock:Boolean get()=effectiveDockStyle!="CLASSIC"
object AppearanceCodec {
    val dockStyles=listOf("CLASSIC","PHOTOS","COLOROS")
    fun normalizeDockDestinations(values:List<Int>)=values.filter{it in 0..4}.distinct().take(5).takeIf{it.size>=2} ?: listOf(0,1,2,3,4)
    val accents=listOf("ORIGINAL","PURPLE","GREEN","BLUE","PINK","ORANGE","GRAY","CUSTOM")
    fun normalizeHex(text:String):String? = text.trim().removePrefix("#").takeIf{it.length==6 && it.all{c->c in "0123456789abcdefABCDEF"}}?.uppercase()?.let{"#$it"}
    fun sanitize(value:AppAppearance)=value.copy(dockDestinations=normalizeDockDestinations(value.dockDestinations),circularHeader=false,dockOpacity=value.dockOpacity.takeIf{it.isFinite()}?.coerceIn(.1f,.9f) ?: .42f,dockStyle=(if(value.dockStyle in listOf("GLASS","HYPEROS","EXPRESSIVE"))"PHOTOS"else value.dockStyle).takeIf{it in dockStyles}.orEmpty(),accent=value.accent.takeIf{it in accents} ?: "ORIGINAL",customHex=normalizeHex(value.customHex) ?: "#6750A4")
    fun encode(value:AppAppearance):String {
        val a=sanitize(value)
        return JSONObject().apply{put("dockDestinations",org.json.JSONArray(a.dockDestinations));put("dockTranslucent",a.dockTranslucent);put("dockOpacity",a.dockOpacity.toDouble());put("dockStyle",a.dockStyle);put("circularHeader",a.circularHeader);put("headerGradient",a.headerGradient);put("iconDark",a.iconDark);put("amoled",a.amoled);put("accent",a.accent);put("customHex",a.customHex);put("dockLabels",a.dockLabels);put("dockCompact",a.dockCompact);put("dockAutoHide",a.dockAutoHide)}.toString()
    }
    fun decode(raw:String?):AppAppearance=try{val j=JSONObject(raw ?: "{}");sanitize(AppAppearance(j.optBoolean("amoled"),j.optString("accent","ORIGINAL"),j.optString("customHex","#6750A4"),j.optBoolean("dockLabels",true),j.optBoolean("dockCompact",true),j.optBoolean("dockAutoHide",true),j.optBoolean("iconDark",false),j.optString("dockStyle",""),j.optBoolean("circularHeader",false),j.optBoolean("headerGradient",false),j.optDouble("dockOpacity",.42).toFloat(),j.optBoolean("dockTranslucent",true),j.optJSONArray("dockDestinations")?.let{a->(0 until a.length()).map{a.optInt(it,-1)}} ?: listOf(0,1,2,3,4)))}catch(_:Exception){AppAppearance()}
}

/** ColorOS keeps Painel fixed outside its customizable center. */
val AppAppearance.orderedDockDestinations:List<Int> get(){val selected=AppearanceCodec.normalizeDockDestinations(dockDestinations);return if(effectiveDockStyle=="COLOROS")listOf(0)+selected.filter{it!=0}else selected}
