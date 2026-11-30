package br.com.frenchdiag.ui

import androidx.compose.runtime.*
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.Window
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/** Observes taps without consuming them or turning drags/long presses into clicks. */
class TapGestureTracker(private val slop:Float=8f) {
 private var x=0f;private var y=0f;private var down=0L;private var active=false
 fun observe(action:Int,px:Float,py:Float,time:Long):Boolean {
  when(action){
   MotionEvent.ACTION_DOWN->{x=px;y=py;down=time;active=true}
   MotionEvent.ACTION_MOVE->{if((px-x)*(px-x)+(py-y)*(py-y)>slop*slop)active=false}
   MotionEvent.ACTION_CANCEL,MotionEvent.ACTION_POINTER_DOWN->active=false
   MotionEvent.ACTION_UP->{val tap=active && time-down in 0..500 && (px-x)*(px-x)+(py-y)*(py-y)<=slop*slop;active=false;return tap}
  }
  return false
 }
}
/** One choice shared by the Activity and every open dialog, including nested dialogs. */
class SystemBarsVisibility(initiallyVisible:Boolean=false) {
 var visible by mutableStateOf(initiallyVisible);private set
 private val listeners=linkedSetOf<()->Unit>()
 private var fullscreenOwners=0
 private var beforeFullscreen=false
 fun acquireFullscreen(){if(fullscreenOwners++==0){beforeFullscreen=visible;change(false)}}
 fun releaseFullscreen(){if(fullscreenOwners>0 && --fullscreenOwners==0)change(beforeFullscreen)}
 private var lastDown=Long.MIN_VALUE;private var lastUp=Long.MIN_VALUE
 private var protectedDown=Long.MIN_VALUE
 fun preserveForInteraction(downTime:Long){protectedDown=downTime}
 fun addListener(listener:()->Unit){listeners+=listener}
 fun removeListener(listener:()->Unit){listeners-=listener}
 fun change(value:Boolean){if(value && fullscreenOwners>0)return;if(visible==value)return;visible=value;listeners.toList().forEach{it()}}
 /** Copies of one physical gesture can pass through more than one Window callback. */
 fun toggleFromGesture(downTime:Long,upTime:Long){
  if(fullscreenOwners>0)return
  if(lastDown==downTime && lastUp==upTime)return
  lastDown=downTime;lastUp=upTime
  if(protectedDown==downTime)return
  change(!visible)
 }
}
class SystemBarsTap(private val window:Window,initiallyVisible:Boolean=false,private val state:SystemBarsVisibility=SystemBarsVisibility(initiallyVisible)) {
 private val tracker=TapGestureTracker(ViewConfiguration.get(window.context).scaledTouchSlop.toFloat())
 private val listener:()->Unit={applyVisibility()}
 val visible:Boolean get()=state.visible
 init{state.addListener(listener)}
 fun applyVisibility(){
  WindowCompat.getInsetsController(window,window.decorView).apply {
   systemBarsBehavior=if(visible)WindowInsetsControllerCompat.BEHAVIOR_DEFAULT else WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
   if(visible)show(WindowInsetsCompat.Type.systemBars())else hide(WindowInsetsCompat.Type.systemBars())
  }
 }
 fun setVisible(value:Boolean){state.change(value)}
 fun observe(event:MotionEvent){if(tracker.observe(event.actionMasked,event.x,event.y,event.eventTime))state.toggleFromGesture(event.downTime,event.eventTime)}
 fun dispose(){state.removeListener(listener)}
}
