package br.com.frenchdiag.data
import java.io.File
import java.util.zip.GZIPInputStream
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
class CatalogIntegrityTest {
    private fun json(name:String)=JSONArray(GZIPInputStream(File(System.getProperty("catalogDir"),"$name.json.bin").inputStream()).reader().use{it.readText()})
    @Test fun allOriginalProfilesAndDescriptorsArePresent() {
        val profiles=json("profiles");assertEquals(80,profiles.length())
        var count=0
        val transformations=setOf(0,1,2,3,4,5,6,7,8,11,12,14,16,17,18,19,20,21,22,23)
        for(i in 0 until profiles.length()) {
            val items=profiles.getJSONObject(i).getJSONArray("parameters")
            for(j in 0 until items.length()) {
                val p=items.getJSONObject(j);count++
                assertTrue(p.getString("command").all{it in "0123456789ABCDEF"})
                assertTrue(p.getInt("end")>p.getInt("start"))
                assertTrue(p.getDouble("scale").isFinite())
                assertTrue(p.getInt("transform") in transformations)
                if(p.getInt("transform")==6)assertTrue(p.getInt("mask")>0)
            }
        }
        assertEquals(2819,count)
    }
    @Test fun actuatorCatalogAndIdentificationWereRecovered() {
        val actions=json("actions");var count=0
        for(i in 0 until actions.length()) {
            val a=actions.getJSONObject(i).getJSONArray("actions")
            count+=a.length()
            for(j in 0 until a.length())assertTrue(a.getJSONObject(j).getString("start").all{it in "0123456789ABCDEF"})
        }
        assertEquals(356,count)
        assertEquals(10862,json("identification").length())
    }
}
