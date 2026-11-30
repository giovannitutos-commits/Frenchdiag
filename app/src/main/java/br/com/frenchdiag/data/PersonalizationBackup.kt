package br.com.frenchdiag.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

data class PersonalizationBackup(val createdAt:Long,val layouts:List<SavedLayout>)
object PersonalizationBackupCodec {
    const val MAX_BYTES=64*1024*1024
    const val MAX_PROFILES=64
    fun encode(backup:PersonalizationBackup):String {
        require(backup.createdAt>0 && backup.layouts.size in 1..MAX_PROFILES)
        require(backup.layouts.map{it.profile}.distinct().size==backup.layouts.size)
        return JSONObject().put("format","FrenchDiag.personalization-backup").put("version",1)
            .put("createdAt",backup.createdAt).put("layouts",JSONArray().apply{backup.layouts.forEach{put(JSONObject(LayoutFileCodec.encode(it)))}})
            .toString().also{require(it.toByteArray(Charsets.UTF_8).size<=MAX_BYTES)}
    }
    fun read(input:InputStream):PersonalizationBackup {
        val out=ByteArrayOutputStream();val buffer=ByteArray(8192)
        while(true){val n=input.read(buffer);if(n<0)break;require(out.size()+n<=MAX_BYTES){"Backup muito grande."};out.write(buffer,0,n)}
        return decode(Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(out.toByteArray())).toString())
    }
    fun decode(text:String):PersonalizationBackup {
        require(text.toByteArray(Charsets.UTF_8).size<=MAX_BYTES)
        var depth=0;var quoted=false;var escaped=false
        text.forEach{c->if(quoted){if(escaped)escaped=false else if(c=='\\')escaped=true else if(c=='"')quoted=false}else when(c){'"'->quoted=true;'[','{'->{depth++;require(depth<=24)};']','}'->{depth--;require(depth>=0)}}}
        require(!quoted && depth==0)
        val j=JSONObject(text.removePrefix("\uFEFF"))
        require(j.getString("format")=="FrenchDiag.personalization-backup" && j.getDouble("version")==1.0){"Formato de backup incompatível."}
        val createdAt=j.getLong("createdAt");require(createdAt>0)
        val a=j.getJSONArray("layouts");require(a.length() in 1..MAX_PROFILES)
        val layouts=(0 until a.length()).map{LayoutFileCodec.decode(a.getJSONObject(it).toString())}
        require(layouts.map{it.profile}.distinct().size==layouts.size){"ECUs duplicadas no backup."}
        return PersonalizationBackup(createdAt,layouts)
    }
}
