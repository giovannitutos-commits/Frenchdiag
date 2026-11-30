package br.com.frenchdiag.car
import br.com.frenchdiag.FrenchDiagApplication
import br.com.frenchdiag.trial.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import android.os.Looper

@RunWith(RobolectricTestRunner::class)
@Config(application=CarTestApplication::class,sdk=[34])
class TrialAccessTest {
    private val app get()=(RuntimeEnvironment.getApplication() as FrenchDiagApplication)
    private val issued=1000000L
    private val deadline=issued+86400000
    private fun reset(){app.getSharedPreferences("trial_clock",0).edit().clear().commit()}
    @Test fun validNetworkTimeUnlocksFixedDeadline(){reset();val a=TrialAccess(app,TrustedClock{issued+1000},issued,deadline,{1000},{1});try{a.start();assertTrue(a.authorized);assertEquals(TrialPhase.ACTIVE,a.state.value.phase);assertEquals(deadline,a.expiresAt)}finally{a.close()}}
    @Test fun offlineFirstLaunchRemainsLocked(){reset();val a=TrialAccess(app,TrustedClock{throw java.io.IOException()},issued,deadline,{1000},{1});try{a.start();assertFalse(a.authorized);assertEquals(TrialPhase.NEEDS_NETWORK,a.state.value.phase)}finally{a.close()}}
    @Test fun expiryLocksDuringAnActiveSessionWithoutADeviceWallClock(){reset();var elapsed=1000L;val a=TrialAccess(app,TrustedClock{issued+1000},issued,deadline,{elapsed},{1});try{a.start();elapsed+=86400000;Shadows.shadowOf(Looper.getMainLooper()).idleFor(600,java.util.concurrent.TimeUnit.MILLISECONDS);assertFalse(a.authorized);assertEquals(TrialPhase.EXPIRED,a.state.value.phase)}finally{a.close()}}
    @Test fun sameBootCacheAllowsOfflineReopenWithoutRenewingTime(){reset();var elapsed=1000L;val a=TrialAccess(app,TrustedClock{issued+1000},issued,deadline,{elapsed},{1});a.start();a.close();elapsed+=3600000;val b=TrialAccess(app,TrustedClock{throw java.io.IOException()},issued,deadline,{elapsed},{1});try{b.start();assertTrue(b.authorized);assertEquals(deadline,b.expiresAt)}finally{b.close()}}
    @Test fun rebootRequiresNetworkAgain(){reset();val a=TrialAccess(app,TrustedClock{issued+1000},issued,deadline,{1000},{1});a.start();a.close();val b=TrialAccess(app,TrustedClock{throw java.io.IOException()},issued,deadline,{1000},{2});try{b.start();assertFalse(b.authorized);assertEquals(TrialPhase.NEEDS_NETWORK,b.state.value.phase)}finally{b.close()}}
    @Test fun earlierThanBuildTimeIsRejected(){reset();val a=TrialAccess(app,TrustedClock{issued-600000},issued,deadline,{1000},{1});try{a.start();assertFalse(a.authorized);assertEquals(TrialPhase.INVALID_TIME,a.state.value.phase)}finally{a.close()}}
    @Test fun deletingDataCannotExtendTheEmbeddedDeadline(){reset();val a=TrialAccess(app,TrustedClock{deadline+1000},issued,deadline,{1000},{1});try{a.start();assertEquals(TrialPhase.EXPIRED,a.state.value.phase)}finally{a.close()}}
    @Test fun elapsedRollbackDoesNotReuseAnAnchor(){reset();var elapsed=1000L;val a=TrialAccess(app,TrustedClock{issued+1000},issued,deadline,{elapsed},{1});try{a.start();elapsed=500;assertFalse(a.authorized);Shadows.shadowOf(Looper.getMainLooper()).idleFor(600,java.util.concurrent.TimeUnit.MILLISECONDS);assertEquals(TrialPhase.NEEDS_NETWORK,a.state.value.phase)}finally{a.close()}}
    @Test fun expiredBuildCannotBeReactivatedByRetry(){reset();val a=TrialAccess(app,TrustedClock{deadline+1000},issued,deadline,{1000},{1});try{a.start();a.verify();assertFalse(a.authorized);assertEquals(TrialPhase.EXPIRED,a.state.value.phase)}finally{a.close()}}
}
