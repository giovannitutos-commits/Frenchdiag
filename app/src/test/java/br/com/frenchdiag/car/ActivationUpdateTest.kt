package br.com.frenchdiag.car
import br.com.frenchdiag.FrenchDiagApplication
import br.com.frenchdiag.BuildConfig
import br.com.frenchdiag.trial.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import android.util.Base64
import java.security.MessageDigest
@RunWith(RobolectricTestRunner::class)
@Config(application=CarTestApplication::class,sdk=[34])
class ActivationUpdateTest {
    private val app get()=(RuntimeEnvironment.getApplication() as FrenchDiagApplication)
    private val issued=br.com.frenchdiag.trial.LegacyAccessFixture.ISSUED
    private val deadline=br.com.frenchdiag.trial.LegacyAccessFixture.EXPIRES
    private fun reset(){app.getSharedPreferences("device_activation",0).edit().clear().commit()}
    private fun gate(device:String="device-A",buildIssued:Long=issued)=DeviceActivation(app,publicKey=TestLicenseAuthority.publicKey,issuedAt=buildIssued,expiresAt=buildIssued+86400000,deviceId={device})
    @Test fun challengeAndSavedGrantSurviveVersionMetadataChangesWithoutRenewingDeadline() {
        reset();val a=gate();val request=a.requestCode
        assertTrue(request.startsWith("FDREQ2."));assertTrue(a.activate(TestLicenseAuthority.issue(request,issued,deadline)))
        val updated=gate(buildIssued=issued+86400000*10)
        assertTrue(updated.authorized);assertEquals(request,updated.requestCode)
        assertEquals(deadline,updated.state.value.expiresAt);assertEquals(issued,updated.state.value.issuedAt)
    }
    @Test fun activationFromOriginalProtectedAppIsMigratedWithoutAnotherCode() {
        reset();val a=gate()
        fun enc(b:ByteArray)=Base64.encodeToString(b,Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val nonce=Base64.decode(app.getSharedPreferences("device_activation",0).getString("nonce",null),Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        fun sha(b:ByteArray)=MessageDigest.getInstance("SHA-256").digest(b)
        val legacy=byteArrayOf(1)+sha("$issued:$deadline".toByteArray()).copyOf(8)+sha("FrenchDiag|${app.packageName}|device-A".toByteArray()).copyOf(16)+nonce
        val grant=TestLicenseAuthority.issue("FDREQ1."+enc(legacy+sha(legacy).copyOf(4)),issued,deadline)
        app.getSharedPreferences("device_activation",0).edit().putString("grant",grant).commit()
        val migrated=gate();assertTrue(migrated.authorized);assertEquals(deadline,migrated.state.value.expiresAt)
        assertEquals(a.requestCode,migrated.requestCode)
    }
    @Test fun copyingGrantToAnotherDeviceOrClearedInstallationDoesNotUnlockIt() {
        reset();val a=gate();val grant=TestLicenseAuthority.issue(a.requestCode,issued,deadline)
        assertTrue(a.activate(grant));assertFalse(gate("other-device").authorized)
        assertFalse(gate("other-device").activate(grant));reset();assertFalse(gate().activate(grant))
    }
    @Test fun tamperedWrongKeyMalformedAndOverlongLicensesAreRejected() {
        reset();val a=gate();val good=TestLicenseAuthority.issue(a.requestCode,issued,deadline)
        assertFalse(a.activate(good.dropLast(3)+"AAA"))
        assertFalse(a.activate(TestLicenseAuthority.issue(a.requestCode,issued,deadline+1)))
        for(s in listOf("","FDLIC2.!.!","x".repeat(3000)))assertFalse(a.activate(s))
        val pair=java.security.KeyPairGenerator.getInstance("EC").apply{initialize(256)}.generateKeyPair()
        val other=DeviceActivation(app,publicKey=Base64.encodeToString(pair.public.encoded,Base64.NO_WRAP),deviceId={"device-A"})
        assertFalse(other.activate(good))
    }
    @Test fun missingDeviceIdentityNeverUnlocks() {reset();val a=gate("");assertTrue(a.requestCode.isEmpty());assertFalse(a.activate("FDLIC2.x.y"))}
    @Test fun expiredSavedGrantDoesNotTurnIntoANewTrialAfterUpdating() {
        reset();val a=gate();assertTrue(a.activate(TestLicenseAuthority.issue(a.requestCode,issued,deadline)))
        val updated=gate(buildIssued=issued+86400000*10)
        val clock=TrialAccess(app,TrustedClock{deadline+1},updated.state.value.issuedAt,updated.state.value.expiresAt,{1000},{1})
        app.getSharedPreferences("trial_clock",0).edit().clear().commit()
        try{clock.start();assertFalse(clock.authorized);assertEquals(TrialPhase.EXPIRED,clock.state.value.phase);clock.configure(issued,deadline);assertFalse(clock.authorized)}finally{clock.close()}
    }
    @Test fun grantForAnotherApplicationIdCannotAuthorizeThisPackage() {
        reset();app.getSharedPreferences("device_activation",0).edit().putString("nonce","MTIzNDU2Nzg5MDEyMzQ1Ng").commit()
        val a=DeviceActivation(app,deviceId={"python-fixture"})
        val j=org.json.JSONObject(javaClass.getResourceAsStream("/license-v2-python.json")!!.bufferedReader().use{it.readText()})
        assertNotEquals(j.getString("request"),a.requestCode)
        assertFalse(a.activate(j.getString("grant")));assertFalse(a.authorized)
    }
}
