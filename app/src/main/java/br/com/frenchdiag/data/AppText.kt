package br.com.frenchdiag.data

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.util.Locale

/** Offline presentation catalogs. Protocol bytes, identifiers and stored preferences stay canonical. */
object AppText {
    val languages=listOf("pt-BR","en-US","es-ES","fr-FR","de-DE","it-IT")
    private var chosenTag by mutableStateOf<String?>(null)
    val choice:String get()=chosenTag ?: "system"
    fun choose(context:Context,language:String){require(language=="system" || language in languages);chosenTag=language.takeUnless{it=="system"};context.getSharedPreferences("language",0).edit().putString("choice",language).apply();synchronized(cache){cache.clear()}}
    private var systemTag by mutableStateOf("pt-BR")
    private var allUi:Map<String,Map<String,String>> = emptyMap()
    private var catalogs:Map<String,Map<String,String>> = emptyMap()
    private var allTemplates:Map<String,List<Template>> = emptyMap()
    private val pinned=ThreadLocal<String?>()
    private val cache=object:LinkedHashMap<String,String>(512,.75f,true){override fun removeEldestEntry(eldest:MutableMap.MutableEntry<String,String>?)=size>1500}
    private data class Template(val expression:Regex,val indices:List<String>,val target:String,val anchor:String)
    val tag:String get()=pinned.get() ?: chosenTag ?: systemTag
    val english:Boolean get()=tag=="en-US"
    val locale:Locale get()=Locale.forLanguageTag(tag)
    val datePattern:String get()=if(english)"MM/dd/yyyy HH:mm"else"dd/MM/yyyy HH:mm"
    @Synchronized fun install(context:Context) {
        chosenTag=context.getSharedPreferences("language",0).getString("choice","system")?.takeIf{it in languages}
        refresh(context.resources.configuration)
        fun read(name:String):Map<String,String> {
            val json=JSONObject(context.assets.open("i18n/$name.json").bufferedReader().use{it.readText()})
            return json.keys().asSequence().associateWith{json.getString(it)}
        }
        allUi=languages.filter{it!="pt-BR"}.associateWith{read("ui_$it")}
        catalogs=languages.associateWith{read("catalog_$it")}
        val variable=Regex("\\{(\\d+)\\}")
        allTemplates=allUi.mapValues{(_,dictionary)->dictionary.mapNotNull{(source,target)->
            val matches=variable.findAll(source).toList()
            if(matches.isEmpty())return@mapNotNull null
            val literals=source.split(variable)
            val anchor=literals.filter{it.count(Char::isLetter)>=3}.maxByOrNull{it.length} ?: return@mapNotNull null
            val expression=buildString{append('^');literals.forEachIndexed{i,s->append(Regex.escape(s));if(i<matches.size)append("(.*?)")};append('$')}
            Template(Regex(expression,RegexOption.DOT_MATCHES_ALL),matches.map{it.groupValues[1]},target,anchor)
        }.sortedByDescending{it.anchor.length}}
        cache.clear()
    }
    @Suppress("DEPRECATION") fun refresh(configuration:Configuration) {
        val current=if(android.os.Build.VERSION.SDK_INT>=24)configuration.locales[0]else configuration.locale
        systemTag=languages.firstOrNull{it.substringBefore('-')==current.language} ?: "en-US"
        synchronized(cache){cache.clear()}
    }
    fun context(base:Context):Context {
        refresh(base.resources.configuration)
        val configuration=Configuration(base.resources.configuration);configuration.setLocale(locale);configuration.setLayoutDirection(locale)
        return base.createConfigurationContext(configuration)
    }
    fun <T> withLanguage(language:String,block:()->T):T {val previous=pinned.get();pinned.set(language);return try{block()}finally{pinned.set(previous)}}
    fun text(value:String):String {
        val language=tag
        val key=language+'\u0000'+value
        synchronized(cache){cache[key]?.let{return it}}
        val result=translate(value,language,0)
        if(value.length<2000)synchronized(cache){cache[key]=result}
        return result
    }
    private fun translate(value:String,language:String,depth:Int):String {
        if(value.isEmpty() || depth>4 || value.length>20000)return value
        allUi[language]?.get(value)?.let{return it}
        catalogs[language]?.get(value)?.let{return it}
        if(value.none{it.isLetter()})return value
        for(template in allTemplates[language].orEmpty()) {
            if(!value.contains(template.anchor))continue
            val match=template.expression.matchEntire(value) ?: continue
            val arguments=template.indices.mapIndexed{i,index->index to translate(match.groupValues[i+1],language,depth+1)}.toMap()
            return Regex("\\{(\\d+)\\}").replace(template.target){arguments[it.groupValues[1]] ?: it.value}
        }
        for(separator in listOf("\n"," — "," · "," | "," • ")) {
            if(value.contains(separator))return value.split(separator).joinToString(separator){translate(it,language,depth+1)}
        }
        return value
    }
}
