package br.com.frenchdiag

import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.mutableStateOf
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.ViewModelProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.frenchdiag.data.DashboardModel
import br.com.frenchdiag.ui.*

class MainActivity : ComponentActivity() {
    companion object {
        internal const val OPEN_DTC = "br.com.frenchdiag.OPEN_DTC"
    }

    private var openDtc by mutableStateOf(false)
    private var widgetPage319 by mutableStateOf<Int?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        widgetPage319=intent.getIntExtra("widget_page319",-1).takeIf{it in setOf(0,2,3)}
        if (intent.action == OPEN_DTC) openDtc = true
    }

    var confirmExit by androidx.compose.runtime.mutableStateOf(false);private set
    fun requestExitChoice(){confirmExit=true}
    var miniPanel by androidx.compose.runtime.mutableStateOf(false);private set
    fun minimizeFrenchDiag(){moveTaskToBack(true)}
    fun exitFrenchDiag(){model.finishTrip("Saída do aplicativo");model.setRecording(false);model.stop();stopService(android.content.Intent(this,ObdConnectionService::class.java));finishAndRemoveTask();if(!isFinishing)finish()}
    fun enterMiniPanel(){
        if(android.os.Build.VERSION.SDK_INT<26 || !packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE)){android.widget.Toast.makeText(this,"Picture-in-Picture não está disponível neste aparelho.",android.widget.Toast.LENGTH_LONG).show();return}
        try{enterPictureInPictureMode(android.app.PictureInPictureParams.Builder().setAspectRatio(android.util.Rational(16,9)).build())}catch(e:Exception){android.widget.Toast.makeText(this,"Não foi possível abrir o Picture-in-Picture.",android.widget.Toast.LENGTH_LONG).show()}
    }
    override fun onPictureInPictureModeChanged(isInPictureInPictureMode:Boolean,newConfig:android.content.res.Configuration){super.onPictureInPictureModeChanged(isInPictureInPictureMode,newConfig);miniPanel=isInPictureInPictureMode}

    private var restoredBarsVisible=false
    val systemBarsVisibility by lazy{br.com.frenchdiag.ui.SystemBarsVisibility(restoredBarsVisible)}
    private val systemBarsTap by lazy{br.com.frenchdiag.ui.SystemBarsTap(window,state=systemBarsVisibility)}
    val systemBarsVisible:Boolean get()=systemBarsTap.visible
    fun setSystemBarsVisible(visible:Boolean){systemBarsTap.setVisible(visible)}
    override fun dispatchTouchEvent(event:android.view.MotionEvent):Boolean {val handled=super.dispatchTouchEvent(event);if(!isFinishing)systemBarsTap.observe(event);return handled}
    override fun onDestroy(){systemBarsTap.dispose();super.onDestroy()}
    private val runtime get()=(application as FrenchDiagApplication).carRuntime
    private val model get()=runtime.model
    override fun attachBaseContext(newBase:android.content.Context) {super.attachBaseContext(br.com.frenchdiag.data.AppText.context(newBase))}
    override fun onCreate(savedInstanceState: Bundle?) {
        val choice=getSharedPreferences("settings",0).getString("theme","Escuro")
        val dark=choice=="Escuro" || choice=="Sistema" && (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES
        setTheme(if(dark)R.style.AppTheme_Dark else R.style.AppTheme_Light)
        super.onCreate(savedInstanceState)
        widgetPage319=intent.getIntExtra("widget_page319",-1).takeIf{it in setOf(0,2,3)}
        openDtc = savedInstanceState?.getBoolean("openDtc") ?: (intent.action == OPEN_DTC)
        onBackPressedDispatcher.addCallback(this,object:androidx.activity.OnBackPressedCallback(true){override fun handleOnBackPressed(){if(miniPanel)minimizeFrenchDiag()else requestExitChoice()}})
        if(android.os.Build.VERSION.SDK_INT>=31)splashScreen.setOnExitAnimationListener{it.remove()}
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()
        if(android.os.Build.VERSION.SDK_INT>=28)window.attributes=window.attributes.apply{layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES}
        restoredBarsVisible=savedInstanceState?.getBoolean("systemBarsVisible",false) ?: false
        systemBarsTap.applyVisibility()
        setContent {
            val state by model.state.collectAsStateWithLifecycle()
            androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.toggleBarsOnlyOnBlankSpace()) {
                FrenchDiagTheme(state.theme,state.dynamic,appearance=state.appearance){LauncherIconSync(state);StartupExperience{if(miniPanel)MiniPanel320(model,state)else FrenchDiagApp(model,state,onRequestExit=::requestExitChoice,openDtc=openDtc,onDtcOpened={openDtc=false;confirmExit=false},widgetPage=widgetPage319,onWidgetPageOpened={widgetPage319=null})};if(!miniPanel)DtcEdgeAlert(state, androidx.compose.ui.Modifier.matchParentSize());if(confirmExit)ExitChoice320({confirmExit=false},{confirmExit=false;minimizeFrenchDiag()},{confirmExit=false;exitFrenchDiag()})}
            }
        }
    }
    override fun onSaveInstanceState(outState:Bundle){outState.putBoolean("openDtc",openDtc);outState.putBoolean("systemBarsVisible",systemBarsTap.visible);super.onSaveInstanceState(outState)}
    override fun onWindowFocusChanged(hasFocus:Boolean) {super.onWindowFocusChanged(hasFocus);if(hasFocus)systemBarsTap.applyVisibility()}
    override fun onStart() {
        super.onStart()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        runtime.phoneStarted(this)
    }
    override fun onStop() {
        model.setTpmsScreenVisible(false)
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        super.onStop()
        runtime.phoneStopped(this)
        if(!isChangingConfigurations)br.com.frenchdiag.data.LauncherIconController.applyPending(this)
    }
}
