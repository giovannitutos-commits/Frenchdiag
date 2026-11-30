package br.com.frenchdiag.car
import android.util.Base64
import java.nio.ByteBuffer
import java.security.*
object TestLicenseAuthority {
    private val pair=KeyPairGenerator.getInstance("EC").apply{initialize(256)}.generateKeyPair()
    val publicKey:String=Base64.encodeToString(pair.public.encoded,Base64.NO_WRAP)
    fun issue(request:String,issued:Long,deadline:Long):String {
        val bytes=Base64.decode(request.substringAfter('.'),Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING).dropLast(4).toByteArray()
        val legacy=request.startsWith("FDREQ1.")
        val body=byteArrayOf(if(legacy)1 else 2)+MessageDigest.getInstance("SHA-256").digest(bytes)+(if(legacy)byteArrayOf()else ByteBuffer.allocate(8).putLong(issued).array())+ByteBuffer.allocate(8).putLong(deadline).array()
        val version=if(legacy)1 else 2
        val sig=Signature.getInstance("SHA256withECDSA").run{initSign(pair.private);update("FrenchDiagAutoLicenseV$version\u0000".toByteArray());update(body);sign()}
        fun encode(b:ByteArray)=Base64.encodeToString(b,Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        return "FDLIC$version.${encode(body)}.${encode(sig)}"
    }
}
