package br.com.frenchdiag.trial

import android.app.Application
import android.provider.Settings
import android.util.Base64
import br.com.frenchdiag.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

private fun encode(bytes:ByteArray)=Base64.encodeToString(bytes,Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
private fun decode(value:String)=Base64.decode(value,Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
private fun digest(bytes:ByteArray)=MessageDigest.getInstance("SHA-256").digest(bytes)
data class ActivationState(val authorized:Boolean,val requestCode:String,val error:String?=null,val issuedAt:Long=0,val expiresAt:Long=0)
private data class LicenseWindow(val issued:Long,val expires:Long)

/** Device identity and grants survive APK updates; only the public verification key ships. */
class DeviceActivation(
    private val app:Application,
    private val publicKey:String=br.com.frenchdiag.trial.LegacyAccessFixture.PUBLIC_KEY,
    private val issuedAt:Long=br.com.frenchdiag.trial.LegacyAccessFixture.ISSUED,
    private val expiresAt:Long=br.com.frenchdiag.trial.LegacyAccessFixture.EXPIRES,
    private val deviceId:()->String={Settings.Secure.getString(app.contentResolver,Settings.Secure.ANDROID_ID).orEmpty()}
) {
    private val prefs=app.getSharedPreferences("device_activation",0)
    private val identity:ByteArray?=makeIdentity()
    private val requestPayload=identity?.let{byteArrayOf(2)+it}
    val requestCode=requestPayload?.let{"FDREQ2."+encode(it+digest(it).copyOf(4))}.orEmpty()
    private val mutable=MutableStateFlow(ActivationState(false,requestCode,if(identity==null)"Não foi possível identificar este aparelho."else null))
    val state=mutable.asStateFlow()
    val authorized:Boolean get()=mutable.value.authorized
    init {prefs.getString("grant",null)?.let{token->verify(token)?.let{mutable.value=active(it)}}}
    private fun active(window:LicenseWindow)=ActivationState(true,requestCode,issuedAt=window.issued,expiresAt=window.expires)
    private fun makeIdentity():ByteArray?=try {
        val id=deviceId().trim()
        if(id.isEmpty())null else {
            val nonce=runCatching{decode(prefs.getString("nonce","").orEmpty())}.getOrNull()?.takeIf{it.size==16}
                ?: ByteArray(16).also{SecureRandom().nextBytes(it);check(prefs.edit().putString("nonce",encode(it)).commit())}
            digest("FrenchDiag|${app.packageName}|$id".toByteArray(Charsets.UTF_8)).copyOf(16)+nonce
        }
    }catch(_:Exception){null}
    private fun verify(input:String):LicenseWindow?=try {
        val token=input.filterNot(Char::isWhitespace)
        if(token.length>2048)null else {
            val parts=token.split('.')
            if(parts.size!=3 || parts.drop(1).any{!Regex("[A-Za-z0-9_-]+").matches(it)})null else {
                val body=decode(parts[1]);val signature=decode(parts[2])
                val window:LicenseWindow?
                val domain:String
                when(parts[0]) {
                    "FDLIC2" -> {
                        domain="FrenchDiagAutoLicenseV2\u0000"
                        val request=requestPayload
                        window=if(request!=null && body.size==49 && body[0].toInt()==2 && MessageDigest.isEqual(body.copyOfRange(1,33),digest(request))) {
                            LicenseWindow(ByteBuffer.wrap(body,33,8).long,ByteBuffer.wrap(body,41,8).long)
                                .takeIf{it.issued>0 && it.expires>it.issued && it.expires-it.issued<=86400000L}
                        }else null
                    }
                    "FDLIC1" -> {
                        domain="FrenchDiagAutoLicenseV1\u0000"
                        val legacy=identity?.let{byteArrayOf(1)+digest("$issuedAt:$expiresAt".toByteArray(Charsets.UTF_8)).copyOf(8)+it}
                        window=if(legacy!=null && body.size==41 && body[0].toInt()==1 && MessageDigest.isEqual(body.copyOfRange(1,33),digest(legacy)) && ByteBuffer.wrap(body,33,8).long==expiresAt)LicenseWindow(issuedAt,expiresAt)else null
                    }
                    else -> {domain="";window=null}
                }
                if(window==null)null else {
                    val key=KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(Base64.decode(publicKey,Base64.DEFAULT)))
                    if(Signature.getInstance("SHA256withECDSA").run{initVerify(key);update(domain.toByteArray(Charsets.UTF_8));update(body);verify(signature)})window else null
                }
            }
        }
    }catch(_:Exception){null}
    fun activate(input:String):Boolean {
        val window=verify(input)
        if(window==null){mutable.value=mutable.value.copy(error="Código inválido ou pertencente a outro aparelho.");return false}
        if(!prefs.edit().putString("grant",input.filterNot(Char::isWhitespace)).commit()) {
            mutable.value=mutable.value.copy(error="Não foi possível salvar a ativação. Tente novamente.");return false
        }
        mutable.value=active(window)
        return true
    }
}
