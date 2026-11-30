package br.com.frenchdiag
import android.app.Application
import java.io.File
open class FrenchDiagApplication:Application() {
    private val runtimeLazy=lazy {br.com.frenchdiag.car.CarRuntime(this)}
    val carRuntime get()=runtimeLazy.value
    override fun onTerminate(){if(runtimeLazy.isInitialized())runtimeLazy.value.close();super.onTerminate()}
    override fun onConfigurationChanged(newConfig:android.content.res.Configuration){
        super.onConfigurationChanged(newConfig)
        br.com.frenchdiag.data.AppText.refresh(newConfig)
        val dark=newConfig.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK==android.content.res.Configuration.UI_MODE_NIGHT_YES
        br.com.frenchdiag.data.LauncherIconController.synchronizeChoice(this,dark)
    }
    override fun onCreate() {
        super.onCreate()
        br.com.frenchdiag.data.AppText.install(this)
        val previous=Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler{thread,error->
            try{File(filesDir,"last-crash.txt").writeText("${java.util.Date()}\nThread: ${thread.name}\n${error.stackTraceToString()}")}catch(_:Throwable){}
            previous?.uncaughtException(thread,error)
        }
    }
}
