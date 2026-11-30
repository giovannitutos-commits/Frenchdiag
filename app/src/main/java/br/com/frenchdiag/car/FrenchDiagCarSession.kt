package br.com.frenchdiag.car

import android.content.Intent
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

class FrenchDiagCarSession(private val runtime:CarRuntime,private val onAttach:(Any)->String?,private val onDetach:(Any)->Unit):Session() {
    private val owner=Any()
    private var attached=false
    private var hostError:String?=null
    init {lifecycle.addObserver(object:DefaultLifecycleObserver {
        override fun onCreate(owner:LifecycleOwner){hostError=onAttach(this@FrenchDiagCarSession.owner);attached=hostError==null}
        override fun onDestroy(owner:LifecycleOwner){if(attached){attached=false;onDetach(this@FrenchDiagCarSession.owner)}}
    })}
    override fun onCreateScreen(intent:Intent):Screen=CarDashboardScreen(carContext,runtime,hostError={hostError})
}
