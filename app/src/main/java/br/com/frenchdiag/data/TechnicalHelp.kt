package br.com.frenchdiag.data
import android.content.Context
import org.json.JSONArray
import java.util.zip.GZIPInputStream

data class HelpEntry(val profile:String,val key:String,val text:String)
/** Exact profile associations recovered from the supplied original APK. */
object TechnicalHelp {
    @Volatile private var entries:List<HelpEntry>?=null
    fun all(context:Context):List<HelpEntry> {
        entries?.let{return it}
        return synchronized(this){entries ?: run {
            val array=JSONArray(GZIPInputStream(context.assets.open("psa/help.json.bin")).bufferedReader().use{it.readText()})
            (0 until array.length()).map{val row=array.getJSONObject(it);HelpEntry(row.getString("profile"),row.getString("key"),row.getString("text"))}.also{entries=it}
        }}
    }
    fun forParameter(context:Context,profile:String,key:String)=all(context).filter{it.profile==profile && it.key==key}
}
