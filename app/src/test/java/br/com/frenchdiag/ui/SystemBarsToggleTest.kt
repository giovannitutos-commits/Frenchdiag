package br.com.frenchdiag.ui
import android.app.Activity
import android.view.MotionEvent
import android.view.View
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28])
class SystemBarsToggleTest {
 private fun tap(controller:SystemBarsTap,start:Long){
  listOf(MotionEvent.ACTION_DOWN to start,MotionEvent.ACTION_UP to start+50).forEach{(action,t)->val e=MotionEvent.obtain(start,t,action,20f,20f,0);controller.observe(e);e.recycle()}
 }
 @Test fun firstTapShowsUntilSecondTapWithoutTimer(){
  val activity=Robolectric.buildActivity(Activity::class.java).setup();val window=activity.get().window
  val c=SystemBarsTap(window);c.applyVisibility();assertFalse(c.visible);assertTrue(window.decorView.systemUiVisibility and View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY!=0)
  assertEquals(View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION,window.decorView.systemUiVisibility and (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION))
  tap(c,1000);assertTrue(c.visible);assertEquals(0,window.decorView.systemUiVisibility and (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION))
  shadowOf(android.os.Looper.getMainLooper()).idleFor(20,TimeUnit.SECONDS);assertTrue(c.visible);assertEquals(0,window.decorView.systemUiVisibility and (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY))
  c.applyVisibility();assertTrue(c.visible)
  tap(c,22000);assertFalse(c.visible);assertEquals(View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION,window.decorView.systemUiVisibility and (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION))
  activity.pause().stop().destroy()
 }
 @Test fun dragAndLongPressDoNotChangeVisibility(){
  val a=Robolectric.buildActivity(Activity::class.java).setup();val c=SystemBarsTap(a.get().window,true)
  listOf(Triple(MotionEvent.ACTION_DOWN,0f,1000L),Triple(MotionEvent.ACTION_MOVE,100f,1050L),Triple(MotionEvent.ACTION_UP,100f,1100L),Triple(MotionEvent.ACTION_DOWN,0f,2000L),Triple(MotionEvent.ACTION_UP,0f,3000L)).forEach{(action,x,t)->val e=MotionEvent.obtain(0,t,action,x,0f,0);c.observe(e);e.recycle()};assertTrue(c.visible);a.pause().stop().destroy()
 }
 @Test fun restoringVisibilityDoesNotForceHiddenOnFocus(){val a=Robolectric.buildActivity(Activity::class.java).setup();val c=SystemBarsTap(a.get().window,true);c.applyVisibility();c.applyVisibility();assertTrue(c.visible);a.pause().stop().destroy()}
 @Test fun dialogChoiceUpdatesTheActivityChoice(){
  val a=Robolectric.buildActivity(Activity::class.java).setup();val b=Robolectric.buildActivity(Activity::class.java).setup()
  val state=SystemBarsVisibility();val owner=SystemBarsTap(a.get().window,state=state);val dialog=SystemBarsTap(b.get().window,state=state)
  tap(dialog,1000);assertTrue(dialog.visible);assertTrue(owner.visible);assertEquals(0,a.get().window.decorView.systemUiVisibility and View.SYSTEM_UI_FLAG_FULLSCREEN)
  tap(dialog,2000);assertFalse(dialog.visible);assertFalse(owner.visible);assertTrue(a.get().window.decorView.systemUiVisibility and View.SYSTEM_UI_FLAG_FULLSCREEN!=0);dialog.dispose();owner.setVisible(true);assertTrue(owner.visible);owner.dispose()
  b.pause().stop().destroy();a.pause().stop().destroy()
 }
 @Test fun forwardedTapHidesOnceAndDoesNotReopenBars(){
  val activity=Robolectric.buildActivity(Activity::class.java).setup();val w=activity.get().window
  val state=SystemBarsVisibility(true);val first=SystemBarsTap(w,state=state);val second=SystemBarsTap(w,state=state)
  fun forwarded(start:Long){listOf(MotionEvent.ACTION_DOWN to start,MotionEvent.ACTION_UP to start+50).forEach{(action,t)->val e=MotionEvent.obtain(start,t,action,20f,20f,0);first.observe(e);second.observe(e);e.recycle()}}
  forwarded(1000);assertFalse(state.visible)
  val hidden=View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
  assertEquals(hidden,w.decorView.systemUiVisibility and hidden)
  assertTrue(w.decorView.systemUiVisibility and View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY!=0)
  forwarded(2000);assertTrue(state.visible);assertEquals(0,w.decorView.systemUiVisibility and hidden)
  first.dispose();second.dispose();activity.pause().stop().destroy()
 }
 @Test fun protectedDockGesturePreservesBarsWithoutBlockingNextTap(){
  val state=SystemBarsVisibility(true)
  state.preserveForInteraction(1000);state.toggleFromGesture(1000,1050);assertTrue(state.visible)
  state.toggleFromGesture(1000,1050);assertTrue(state.visible)
  state.toggleFromGesture(1100,1150);assertFalse(state.visible)
  state.preserveForInteraction(1200);state.toggleFromGesture(1200,1250);assertFalse(state.visible)
  state.toggleFromGesture(1300,1350);assertTrue(state.visible)
 }

 @Test fun fullscreenBlocksTapAndDialogChangesThenRestoresPreviousChoice(){
  val state=SystemBarsVisibility(true)
  state.acquireFullscreen();assertFalse(state.visible)
  state.toggleFromGesture(1000,1050);state.change(true);assertFalse(state.visible)
  state.acquireFullscreen();state.releaseFullscreen();assertFalse(state.visible)
  state.releaseFullscreen();assertTrue(state.visible)
 }
 @Test fun leavingFullscreenPreservesPreviouslyHiddenBars(){
  val state=SystemBarsVisibility(false)
  state.acquireFullscreen();state.releaseFullscreen();assertFalse(state.visible)
  state.toggleFromGesture(1000,1050);assertTrue(state.visible)
 }

}
