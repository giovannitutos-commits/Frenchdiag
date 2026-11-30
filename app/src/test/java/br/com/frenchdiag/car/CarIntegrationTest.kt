package br.com.frenchdiag.car

import android.content.Intent
import android.content.ComponentName
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.car.app.CarContext
import androidx.car.app.ICarHost
import androidx.car.app.constraints.IConstraintHost
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.*
import androidx.car.app.testing.TestCarContext
import br.com.frenchdiag.FrenchDiagApplication
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
class CarIntegrationTest {
    private val app get()=(RuntimeEnvironment.getApplication() as FrenchDiagApplication)
    private fun context(grid:Int=6,list:Int=12):TestCarContext {
        val c=TestCarContext.createCarContext(app)
        val constraints=object:IConstraintHost.Stub(){
            override fun getContentLimit(type:Int)=if(type==ConstraintManager.CONTENT_LIMIT_TYPE_GRID)grid else list
            override fun isAppDrivenRefreshEnabled()=true
        }
        c.setCarHost(object:ICarHost.Stub(){
            override fun getHost(type:String):IBinder?=if(type==CarContext.CONSTRAINT_SERVICE)constraints.asBinder()else null
            override fun startCarApp(intent:Intent){}
            override fun finish(){}
        });return c
    }
    private fun <T> withRuntime(block:(CarRuntime)->T):T {
        app.getSharedPreferences("settings",0).edit().clear().commit()
        val r=CarRuntime(app)
        return try{block(r)}finally{r.close()}
    }
    private fun sample():DashboardState {
        val params=(1..26).map{PsaParam("Param$it","","21C18001","rpm",0,0,"integer","text",1.0,6000,0,0,emptyMap(),0,0,1)}
        val profile=PsaProfile("Fixture",0,params)
        return DashboardState(connected=true,activeProfile=profile,selectedProfile="Fixture",readings=params.associate{it.label to Reading(1000.0,"1000",SystemClock.elapsedRealtime())})
    }
    @Test fun version329FavoritesPaginateWithoutExceedingHostActions()=withRuntime{r->
        val screen=CarDashboardScreen(context(6),r,stateProvider={sample()})
        val first=screen.onGetTemplate() as GridTemplate
        assertEquals(6,first.singleList!!.items.size)
        assertEquals(2,first.actionStrip!!.actions.size)
        screen.pageIndex=1
        val second=screen.onGetTemplate() as GridTemplate
        assertEquals(2,second.singleList!!.items.size)
        assertTrue(second.title.toString().endsWith("2/2"))
    }
    @Test fun version329AllSensorsStayReachableWithMenuSlot()=withRuntime{r->
        val screen=CarDashboardScreen(context(6),r,stateProvider={sample()});screen.favoritesOnly=false
        val names=(0..5).flatMap{page->screen.pageIndex=page;(screen.onGetTemplate() as GridTemplate).singleList!!.items.map{(it as GridItem).title.toString()}.filter{it!="Mais opções"}}
        assertEquals(26,names.distinct().size)
    }
    @Test fun version329CarFavoritesPersistPerProfileWithoutChangingPhonePins(){
        val s=sample().copy(pinned=listOf("Param1"))
        CarFavorites.save(app,s,listOf("Param3","Param2"))
        assertEquals(listOf("Param3","Param2"),CarFavorites.load(app,s))
        assertEquals(listOf("Param1"),s.pinned)
        assertNull(CarFavorites.load(app,s.copy(activeProfile=null,selectedProfile="Other")))
    }
    @Test fun gridUsesAllTwelveSlotsWhenTheHostReportsTwelve()=withRuntime{r->
        val screen=CarDashboardScreen(context(12),r,stateProvider={sample()})
        val first=screen.onGetTemplate() as GridTemplate;assertEquals(12,first.singleList!!.items.size)
        screen.pageIndex=2;val last=screen.onGetTemplate() as GridTemplate;assertEquals(2,last.singleList!!.items.size)
    }
    @Test fun sixSlotHostKeepsAllParametersReachableAcrossFivePages()=withRuntime{r->
        val screen=CarDashboardScreen(context(6),r,stateProvider={sample()})
        val labels=(0..4).flatMap{screen.pageIndex=it;(screen.onGetTemplate() as GridTemplate).singleList!!.items.map{(it as GridItem).title.toString()}}
        assertEquals(26,labels.size);assertEquals(26,labels.toSet().size)
    }
    @Test fun listHasIndependentHostLimitAndGridHasSix()=withRuntime{r->
        val screen=CarDashboardScreen(context(6,12),r,stateProvider={sample()});screen.listMode=true
        val template=screen.onGetTemplate() as ListTemplate;assertEquals(12,template.singleList!!.items.size)
        assertTrue(r.hostInfo.contains("Grade 6 · Lista 12"))
    }
    @Test fun emptyFavoritesOfferARouteBackToAllParameters()=withRuntime{r->
        val screen=CarDashboardScreen(context(),r,stateProvider={sample()});screen.favoritesOnly=true
        val template=screen.onGetTemplate() as MessageTemplate
        assertEquals("Todos os parâmetros",template.actions.single().title.toString())
    }
    @Test fun disconnectedRootShowsSetupAndNoLiveReadings()=withRuntime{r->
        val screen=CarDashboardScreen(context(),r,stateProvider={DashboardState()})
        val template=screen.onGetTemplate() as MessageTemplate
        assertTrue(template.message.toString().contains("configure o adaptador"));assertTrue(template.actions.isEmpty())
    }
    @Test fun unavailableBackgroundPermissionIsAnInformativeTemplate()=withRuntime{r->
        val screen=CarDashboardScreen(context(),r,hostError={"Abra o aplicativo no celular."})
        assertTrue((screen.onGetTemplate() as MessageTemplate).message.toString().contains("celular"))
    }
    @Test fun staleAndDisconnectedValuesAreNeverPresentedAsLive(){
        val s=sample();assertEquals("1000 rpm",CarTelemetry.readings(s).first().value)
        val stale=s.copy(readings=s.readings.mapValues{it.value.copy(time=SystemClock.elapsedRealtime()-16000)})
        assertTrue(CarTelemetry.readings(stale).all{it.value.startsWith("—")})
        assertTrue(CarTelemetry.readings(s.copy(connected=false)).all{it.value.startsWith("—")})
    }
    @Test fun parameterDetailConvertsMinMaxUsingPhoneUnits()=withRuntime{r->
        val s=DashboardState(connected=true,celsius=false,readings=mapOf("05" to Reading(100.0,"100",SystemClock.elapsedRealtime())),extrema=mapOf("05" to (90.0 to 100.0)))
        val screen=CarParameterScreen(context(),r,"05",stateProvider={s})
        val template=screen.onGetTemplate() as PaneTemplate
        assertTrue(template.pane.rows.first().texts.first().toString().contains("212"))
        assertTrue(template.pane.rows[1].texts.first().toString().contains("°F"))
    }
    @Test fun faultListIsReadOnlyAndDoesNotExposeEraseOrActuators()=withRuntime{r->
        val s=DashboardState(connected=true,dtcRead=true,codes=listOf("P0133","U0305"))
        val template=CarFaultsScreen(context(),r,stateProvider={s}).onGetTemplate() as ListTemplate
        assertEquals(listOf("P0133","U0305"),template.singleList!!.items.map{(it as Row).title.toString()})
        assertEquals(Action.BACK,template.headerAction)
        assertNull(template.actionStrip)
    }
    @Test fun manifestAdvertisesTemplateServiceAndConnectedDeviceForegroundType(){
        val info=app.packageManager.getServiceInfo(ComponentName(app,FrenchDiagCarService::class.java),0)
        assertTrue(info.exported);assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE,info.foregroundServiceType)
        val result=app.packageManager.queryIntentServices(Intent("androidx.car.app.CarAppService").setPackage(app.packageName),0)
        assertEquals(1,result.size)
    }
    @Test fun serviceProducesARealProjectedSession(){
        val c=Robolectric.buildService(FrenchDiagCarService::class.java).create();val service=c.get()
        assertTrue(service.onCreateSession() is FrenchDiagCarSession);assertNotNull(service.createHostValidator());c.destroy()
    }
    @Test fun phoneAndCarKeepOneSocketAndOnlyLastOwnerDisconnects()=withRuntime{r->
        val server=ServerSocket(0);val connections=AtomicInteger();val commands=CopyOnWriteArrayList<String>()
        val worker=thread(isDaemon=true){try{server.accept().use{socket->connections.incrementAndGet();val line=StringBuilder();val input=socket.getInputStream()
            while(true){val c=input.read();if(c<0)break;if(c==13){val cmd=line.toString();line.clear();commands+=cmd
                val reply=when(cmd){"ATZ"->"ELM fixture";"ATDPN"->"A6";"0100"->"410008180000";"010C"->"410C0C80";"010D"->"410D00";"0105"->"41055A";"03"->"430000";else->if(cmd.startsWith("AT"))"OK"else"NO DATA"}
                socket.getOutputStream().write((reply+"\r>").toByteArray());socket.getOutputStream().flush()
            }else line.append(c.toChar())}}}catch(_:Exception){}}
        fun waitFor(check:()->Boolean){val end=System.currentTimeMillis()+15000;while(System.currentTimeMillis()<end){Shadows.shadowOf(Looper.getMainLooper()).idleFor(20,java.util.concurrent.TimeUnit.MILLISECONDS);if(check())return;Thread.sleep(10)};assertTrue("expected lifecycle/connection state",check())}
        val phone=Any();val car=Any()
        try {
            r.phoneStarted(phone);r.model.saveSettings("Escuro",false,"127.0.0.1",server.localPort.toString(),500,false);r.model.connect(wifi=true)
            waitFor{r.model.state.value.connected && r.model.state.value.values["0C"]!=null}
            r.autoStarted(car);r.phoneStopped(phone);Shadows.shadowOf(Looper.getMainLooper()).idleFor(900,java.util.concurrent.TimeUnit.MILLISECONDS)
            assertTrue(r.carActive);assertFalse(r.phoneVisible);assertTrue(r.model.state.value.connected);assertEquals(1,connections.get());assertEquals(800.0,r.model.state.value.values["0C"]!!,.1)
            r.phoneStarted(phone);r.autoStopped(car);Shadows.shadowOf(Looper.getMainLooper()).idleFor(900,java.util.concurrent.TimeUnit.MILLISECONDS);assertTrue(r.model.state.value.connected)
            r.phoneStopped(phone);waitFor{!r.model.state.value.connected};assertEquals(1,connections.get())
        }finally{server.close();worker.join(1000)}
    }
}
