package br.com.frenchdiag.car

import android.os.SystemClock
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.CarToast
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.*
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import br.com.frenchdiag.R
import br.com.frenchdiag.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

internal fun carText(value:String)=AppText.text(value)
internal fun carIcon(context:CarContext,res:Int)=CarIcon.Builder(IconCompat.createWithResource(context,res)).build()
internal fun carAction(context:CarContext,res:Int,description:String,tint:CarColor?=null,click:()->Unit):Action {
    val b=Action.Builder().setIcon(if(tint==null)carIcon(context,res)else CarIcon.Builder(IconCompat.createWithResource(context,res)).setTint(tint).build()).setOnClickListener{click()}
    if(res==R.drawable.car_next)b.setTitle(carText(description))
    return b.build()
}

abstract class UpdatingCarScreen(context:CarContext,protected val runtime:CarRuntime,private val readState:()->DashboardState={runtime.model.state.value}):Screen(context) {
    protected val state get()=readState()
    private var ticker:Job?=null
    private val criticalEvents=CarCriticalEvents()
    private val refresh=CarRefreshGate()
    private val announced=mutableSetOf<String>()
    private var previousCodes:Set<String>?=null
    init {lifecycle.addObserver(object:DefaultLifecycleObserver {
        override fun onStart(owner:LifecycleOwner){ticker?.cancel();ticker=lifecycleScope.launch{while(isActive){
            val s=state;val now=SystemClock.elapsedRealtime()
            val alarms=CarAlarmStatus.criticalKeys(s,now)
            val immediate=criticalEvents.changed(s,alarms)
            if(refresh.shouldRefresh(now,immediate))invalidate()
            val newlyCritical=alarms-announced
            if(newlyCritical.isNotEmpty()){
                val row=CarTelemetry.readings(s).firstOrNull{it.key in newlyCritical}
                if(row!=null)CarToast.makeText(carContext,"${row.title}: ${row.value}",CarToast.LENGTH_SHORT).show()
            }
            announced.retainAll(alarms);announced.addAll(alarms)
            val newCodes=s.codes.toSet()-previousCodes.orEmpty()
            if(previousCodes!=null && newCodes.isNotEmpty() && s.connected)CarToast.makeText(carContext,carText("Falhas")+": "+newCodes.take(3).joinToString(),CarToast.LENGTH_SHORT).show()
            previousCodes=s.codes.toSet()
            delay(50)
        }}}
        override fun onStop(owner:LifecycleOwner){ticker?.cancel();runtime.setVisible(this@UpdatingCarScreen,emptySet())}
        override fun onDestroy(owner:LifecycleOwner){ticker?.cancel();runtime.setVisible(this@UpdatingCarScreen,emptySet())}
    })}
    protected fun visible(keys:Collection<String>){runtime.setVisible(this,if(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))keys.toSet()else emptySet())}
    protected fun limit(type:Int):Int=runCatching{carContext.getCarService(ConstraintManager::class.java).getContentLimit(type)}.getOrDefault(if(type==ConstraintManager.CONTENT_LIMIT_TYPE_GRID)6 else 6).takeIf{it>0} ?: 6
    protected fun message(title:String,body:String,back:Boolean=false):MessageTemplate=MessageTemplate.Builder(carText(body)).setTitle(carText(title)).setHeaderAction(if(back)Action.BACK else Action.APP_ICON).build()
}

class CarDashboardScreen(context:CarContext,runtime:CarRuntime,private val hostError:()->String?={null},stateProvider:()->DashboardState={runtime.model.state.value}):UpdatingCarScreen(context,runtime,stateProvider) {
    var pageIndex=0
    var listMode=false
    var favoritesOnly=true
    fun nextPage(){
        val s=state
        val rows=CarTelemetry.readings(s,favoritesOnly,CarFavorites.load(carContext,s))
        val capacity=if(listMode)limit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)else limit(ConstraintManager.CONTENT_LIMIT_TYPE_GRID).coerceAtMost(6)
        val pages=CarTelemetry.page(rows,0,if(capacity>=2)capacity-1 else capacity).pages
        pageIndex=(pageIndex+1)%pages
    }
    override fun onGetTemplate():Template {
        hostError()?.let{visible(emptySet());return message("Android Auto",it)}
        val s=state
        if(!s.connected) {
            visible(emptySet())
            val body=when {s.connecting->"Conectando ao adaptador salvo…";s.autoTarget==null->"Abra o FrenchDiag no celular, escolha a ECU e configure o adaptador OBD. Depois volte ao Android Auto.";else->s.autoNotice ?: s.error ?: "Adaptador configurado. Toque em Conectar para tentar novamente."}
            val builder=MessageTemplate.Builder(carText(body)).setTitle("FrenchDiag").setHeaderAction(Action.APP_ICON)
            if(!s.connecting && s.autoTarget?.valid()==true)builder.addAction(Action.Builder().setTitle(carText("Conectar")).setOnClickListener{runtime.model.retrySavedConnection();invalidate()}.build())
            builder.setActionStrip(ActionStrip.Builder().addAction(carAction(carContext,R.drawable.car_menu,"Menu"){screenManager.push(CarMenuScreen(carContext,runtime,this))}).build())
            return builder.build()
        }
        val rows=CarTelemetry.readings(s,favoritesOnly,CarFavorites.load(carContext,s))
        if(rows.isEmpty()){
            visible(emptySet())
            val b=MessageTemplate.Builder(carText(if(favoritesOnly)"Escolha os parâmetros favoritos no painel do celular."else"Carregando o catálogo da ECU…")).setTitle(carText("Parâmetros")).setHeaderAction(Action.APP_ICON)
            if(favoritesOnly)b.addAction(Action.Builder().setTitle(carText("Todos os parâmetros")).setOnClickListener{favoritesOnly=false;pageIndex=0;invalidate()}.build())
            return b.build()
        }
        val gridLimit=limit(ConstraintManager.CONTENT_LIMIT_TYPE_GRID).coerceAtMost(6);val listLimit=limit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)
        runtime.hostInfo="API ${runCatching{carContext.carAppApiLevel}.getOrDefault(2)} · Grade $gridLimit · Lista $listLimit"
        val capacity=if(listMode)listLimit else gridLimit
        val needsMenu=capacity>=2
        val page=CarTelemetry.page(rows,pageIndex,if(needsMenu)capacity-1 else capacity);pageIndex=page.index
        visible(page.items.map{it.key})
        val strip=ActionStrip.Builder()
            .addAction(carAction(carContext,R.drawable.car_connect,"Conexão"){screenManager.push(CarConnectionScreen(carContext,runtime))})
            .addAction(carAction(carContext,R.drawable.car_fault,"Falhas",tint=if(s.codes.isNotEmpty())CarColor.RED else CarColor.PRIMARY){screenManager.push(CarFaultsScreen(carContext,runtime))})
        // Keep legacy two-action strips legal. Page/menu navigation stays in the item list.
        val shown=page
        pageIndex=shown.index
        visible(shown.items.map{it.key})
        val title="FrenchDiag · ${(s.activeProfile?.name ?: s.selectedProfile).replace('_','.')} · ${pageIndex+1}/${shown.pages}"
        val items=ItemList.Builder()
        for(row in shown.items) {
            val display=if(row.key in runtime.activeAlarms)carText("Alarme")+" · "+row.value else row.value
            if(listMode)items.addItem(Row.Builder().setTitle(row.title).addText(display).setImage(carStatusIcon(carContext,row.icon,CarAlarmStatus.level(row.key,s,SystemClock.elapsedRealtime()))).setOnClickListener{screenManager.push(CarParameterScreen(carContext,runtime,row.key))}.build())
            else items.addItem(GridItem.Builder().setTitle(row.title).setText(display).setImage(carStatusIcon(carContext,row.icon,CarAlarmStatus.level(row.key,s,SystemClock.elapsedRealtime())),GridItem.IMAGE_TYPE_ICON).setOnClickListener{screenManager.push(CarParameterScreen(carContext,runtime,row.key))}.build())
        }
        if(needsMenu){
            val openMenu={screenManager.push(CarMenuScreen(carContext,runtime,this));Unit}
            if(listMode)items.addItem(Row.Builder().setTitle(carText("Mais opções e páginas")).setImage(carIcon(carContext,R.drawable.car_menu)).setOnClickListener{openMenu()}.build())
            else items.addItem(GridItem.Builder().setTitle(carText("Mais opções")).setText("${shown.index+1}/${shown.pages}").setImage(carIcon(carContext,R.drawable.car_menu),GridItem.IMAGE_TYPE_ICON).setOnClickListener{openMenu()}.build())
        }
        return if(listMode)ListTemplate.Builder().setTitle(title).setHeaderAction(Action.APP_ICON).setSingleList(items.build()).setActionStrip(strip.build()).build()
            else GridTemplate.Builder().setTitle(title).setHeaderAction(Action.APP_ICON).setSingleList(items.build()).setActionStrip(strip.build()).build()
    }
}

class CarMenuScreen(context:CarContext,runtime:CarRuntime,private val home:CarDashboardScreen):UpdatingCarScreen(context,runtime) {
    private fun select(block:()->Unit){block();home.pageIndex=0;screenManager.pop();home.invalidate()}
    override fun onGetTemplate():Template {
        visible(emptySet())
        val items=ItemList.Builder()
            .addItem(Row.Builder().setTitle(carText("Próxima página")).setOnClickListener{home.nextPage();screenManager.pop();home.invalidate()}.build())
            .addItem(Row.Builder().setTitle(carText(if(home.listMode)"Ver em grade"else"Ver em lista")).setOnClickListener{select{home.listMode=!home.listMode}}.build())
            .addItem(Row.Builder().setTitle(carText(if(home.favoritesOnly)"Todos os parâmetros"else"Somente favoritos")).setOnClickListener{select{home.favoritesOnly=!home.favoritesOnly}}.build())
            .addItem(Row.Builder().setTitle(carText("Falhas")+" · ${if(runtime.model.state.value.dtcRead)runtime.model.state.value.codes.size.toString()else"—"} DTC").setOnClickListener{screenManager.push(CarFaultsScreen(carContext,runtime))}.build())
            .addItem(Row.Builder().setTitle(carText("Conexão e detalhes")).setOnClickListener{screenManager.push(CarConnectionScreen(carContext,runtime))}.build())
        return ListTemplate.Builder().setTitle("FrenchDiag").setHeaderAction(Action.BACK).setSingleList(items.build()).build()
    }
}

class CarParameterScreen(context:CarContext,runtime:CarRuntime,private val key:String,stateProvider:()->DashboardState={runtime.model.state.value}):UpdatingCarScreen(context,runtime,stateProvider) {
    override fun onGetTemplate():Template {
        val row=CarTelemetry.readings(state).firstOrNull{it.key==key} ?: return message("Parâmetro","Parâmetro indisponível para a ECU selecionada.",true)
        visible(listOf(key))
        val pane=Pane.Builder().addRow(Row.Builder().setTitle(row.title).addText(row.value).build())
        if(row.extrema.isNotBlank())pane.addRow(Row.Builder().setTitle(carText("Mínimo e máximo")).addText(row.extrema).build())
        if(!state.connected)pane.addRow(Row.Builder().setTitle(carText("Desconectado")).build())
        return PaneTemplate.Builder(pane.build()).setTitle(row.title).setHeaderAction(Action.BACK).build()
    }
}

class CarFaultsScreen(context:CarContext,runtime:CarRuntime,stateProvider:()->DashboardState={runtime.model.state.value}):UpdatingCarScreen(context,runtime,stateProvider) {
    var pageIndex=0
    override fun onGetTemplate():Template {
        val s=state
        visible(panelParameters(s).filter{it.label in listOf("0C","0D","Revs","Speed","AvgFrontWheels")}.map{it.label})
        if(!s.dtcRead || s.codes.isEmpty()) {
            val text=if(!s.connected)"Conecte ao carro no aplicativo do celular."else if(!s.dtcRead)"Aguardando a primeira consulta de falhas."else"Nenhum código retornado"
            val b=MessageTemplate.Builder(carText(text)).setTitle(carText("Falhas")).setHeaderAction(Action.BACK)
            if(s.connected && !s.operationBusy)b.addAction(Action.Builder().setTitle(carText("Ler falhas armazenadas")).setOnClickListener{runtime.model.requestCodes();invalidate()}.build())
            return b.build()
        }
        val page=CarTelemetry.page(s.codes,pageIndex,limit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST));pageIndex=page.index
        val items=ItemList.Builder()
        for(code in page.items) {
            val fault=s.faults.firstOrNull{it.fullCode==code}
            val desc=carText(fault?.description ?: "Consulte a definição aplicável à ECU do veículo")+(fault?.status?.let{" · Status ECU: $it"} ?: "")
            items.addItem(Row.Builder().setTitle(code).addText(desc).setOnClickListener{screenManager.push(object:UpdatingCarScreen(carContext,runtime){override fun onGetTemplate():Template=MessageTemplate.Builder(desc.take(600)).setTitle(code).setHeaderAction(Action.BACK).build()})}.build())
        }
        val builder=ListTemplate.Builder().setTitle(carText("Falhas")+" · ${pageIndex+1}/${page.pages}").setHeaderAction(Action.BACK).setSingleList(items.build())
        val strip=ActionStrip.Builder().addAction(Action.Builder().setTitle(carText("Apagar erros")).setEnabled(carCanClear(s,SystemClock.elapsedRealtime())).setOnClickListener{
            if(carCanClear(state,SystemClock.elapsedRealtime()))screenManager.push(object:UpdatingCarScreen(carContext,runtime){
                override fun onGetTemplate():Template=MessageTemplate.Builder(carText("Apagar códigos e dados de diagnóstico? Mantenha o carro parado, motor desligado e ignição ligada."))
                    .setTitle(carText("Confirmar apagamento")).setHeaderAction(Action.BACK)
                    .addAction(Action.Builder().setTitle(carText("Apagar erros")).setEnabled(carCanClear(state,SystemClock.elapsedRealtime())).setOnClickListener{
                        if(carCanClear(state,SystemClock.elapsedRealtime())){runtime.model.clearCodes(true);screenManager.pop();invalidate()}
                    }.build()).build()
            })
        }.build())
        if(page.pages>1)strip.addAction(Action.Builder().setIcon(carIcon(carContext,R.drawable.car_next)).setOnClickListener{pageIndex=(pageIndex+1)%page.pages;invalidate()}.build())
        builder.setActionStrip(strip.build())
        return builder.build()
    }
}

class CarConnectionScreen(context:CarContext,runtime:CarRuntime):UpdatingCarScreen(context,runtime) {
    override fun onGetTemplate():Template {
        visible(emptySet());val s=state
        val host="API ${runCatching{carContext.carAppApiLevel}.getOrDefault(2)} · Grade ${limit(ConstraintManager.CONTENT_LIMIT_TYPE_GRID)} · Lista ${limit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)}"
        runtime.hostInfo=host
        val pane=Pane.Builder()
            .addRow(Row.Builder().setTitle(carText(if(s.connected)"Conectado"else"Desconectado")).addText(s.adapter).build())
            .addRow(Row.Builder().setTitle("ECU · ${(s.activeProfile?.name ?: s.selectedProfile).replace('_','.')} ").addText(carText(s.autoNotice ?: s.status)).build())
            .addRow(Row.Builder().setTitle(carText("Limites informados pela central")).addText(host).build())
        if(s.connected)pane.addAction(Action.Builder().setTitle(carText("Reconectar")).setEnabled(!s.operationBusy).setOnClickListener{runtime.model.stop();runtime.model.retrySavedConnection();invalidate()}.build())
        if(s.autoTarget?.valid()==true && !s.connected && !s.connecting)pane.addAction(Action.Builder().setTitle(carText("Conectar")).setOnClickListener{runtime.model.retrySavedConnection();invalidate()}.build())
        return PaneTemplate.Builder(pane.build()).setTitle(carText("Conexão e detalhes")).setHeaderAction(Action.BACK).build()
    }
}
