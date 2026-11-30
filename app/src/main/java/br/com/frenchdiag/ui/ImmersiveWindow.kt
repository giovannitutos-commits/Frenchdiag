package br.com.frenchdiag.ui

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import android.view.MotionEvent
import android.view.Window
import androidx.compose.ui.graphics.luminance

/** Dialogs receive their own tap observer, including events handled by child controls. */
@Composable internal fun ImmersiveWindow() {
 val view=LocalView.current
 val dark=androidx.compose.material3.MaterialTheme.colorScheme.background.luminance()<.5f
 SideEffect {
  (view.parent as? DialogWindowProvider)?.window?.let{window->
   @Suppress("DEPRECATION")
   window.statusBarColor=android.graphics.Color.TRANSPARENT
   @Suppress("DEPRECATION")
   window.navigationBarColor=android.graphics.Color.TRANSPARENT
   if(android.os.Build.VERSION.SDK_INT>=29){window.isStatusBarContrastEnforced=false;window.isNavigationBarContrastEnforced=false}
   androidx.core.view.WindowCompat.getInsetsController(window,view).apply{isAppearanceLightStatusBars=!dark;isAppearanceLightNavigationBars=!dark}
  }
 }
 DisposableEffect(view) {
  // MainActivity already observes its own window. Never wrap its callback a second time.
  val window=(view.parent as? DialogWindowProvider)?.window
  val activity=generateSequence(view.context){(it as? android.content.ContextWrapper)?.baseContext?.takeUnless{base->base===it}}.filterIsInstance<br.com.frenchdiag.MainActivity>().firstOrNull()
  val previous=window?.callback
  val tap=window?.let{SystemBarsTap(it,state=activity?.systemBarsVisibility ?: SystemBarsVisibility())}
  val callback=previous?.let { original->object:Window.Callback by original {
   override fun dispatchTouchEvent(event:MotionEvent):Boolean {val handled=original.dispatchTouchEvent(event);tap?.observe(event);return handled}
  }}
  if(window!=null && callback!=null)window.callback=callback
  val apply=Runnable{tap?.applyVisibility()};view.post(apply)
  onDispose{view.removeCallbacks(apply);if(window?.callback===callback && previous!=null)window?.callback=previous;tap?.dispose()}
 }
}
