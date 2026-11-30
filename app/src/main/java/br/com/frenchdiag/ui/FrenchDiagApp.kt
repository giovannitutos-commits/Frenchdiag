@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class,androidx.compose.foundation.layout.ExperimentalLayoutApi::class,androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
package br.com.frenchdiag.ui

import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import io.github.itshedimisawi.vitro.glassBackdrop
import io.github.itshedimisawi.vitro.rememberGlassBackdrop
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import br.com.frenchdiag.data.*
import androidx.compose.foundation.gestures.scrollBy
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale

private fun number(value: Double?, decimals: Int=0): String = value?.let { String.format(br.com.frenchdiag.data.AppText.locale, "%.${decimals}f", it) } ?: "—"

@Composable fun FrenchDiagApp(model: DashboardModel, state: DashboardState,onRequestExit:(()->Unit)?=null,openDtc:Boolean=false,onDtcOpened:()->Unit={},widgetPage:Int?=null,onWidgetPageOpened:()->Unit={}) {
    val reducedVisuals=LocalReducedVisuals319.current
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val foreground=lifecycleState.isAtLeast(Lifecycle.State.STARTED)
    ContextualFeedback(model,state,foreground)
    val tapFeedback=rememberTap320()
    var panelWidthDp by rememberSaveable{mutableFloatStateOf(0f)}
    val panelDensity=androidx.compose.ui.platform.LocalDensity.current
    var detailRoute by rememberSaveable{mutableStateOf<String?>(null)}
    var graphEditorKey by rememberSaveable{mutableStateOf<String?>(null)}
    ResponsiveFeedback320(state)
    var page by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(widgetPage){widgetPage?.takeIf{it in setOf(0,2,3)}?.let{page=it;detailRoute=null;onWidgetPageOpened()}}
    var showExitChoice by rememberSaveable { mutableStateOf(false) }
    if(page !in 0..5)page=0
    var shiftOrigin by androidx.compose.runtime.saveable.rememberSaveable{mutableIntStateOf(0)}
    LaunchedEffect(page){if(page!=4)shiftOrigin=page}
    val pageScrollStates=List(6){rememberScrollState()}
    val recordsListState=androidx.compose.foundation.lazy.rememberLazyListState()
    val dockState=remember{ExpressiveDockState(page!=0)}
    val dockBackdrop=remember{HazeState()}
    val vitroDockBackdrop = rememberGlassBackdrop()
    var panelBackgroundFrame325 by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    val panelFrost325=rememberPanelFrost325(state.experience.panelBackground,!reducedVisuals && state.experience.panelGlass && state.experience.panelOpacity<.99f)
    val panelGlassImage325=remember(panelFrost325,panelBackgroundFrame325,state.experience.panelBackgroundFit,state.experience.panelBackgroundDim) { PanelGlassImage325(panelFrost325,panelBackgroundFrame325,state.experience.panelBackgroundFit=="FIT",state.experience.panelBackgroundDim) }
    val dockScroll=rememberDockScroll(dockState,state.appearance.dockAutoHide,revealOnReverse=page!=0)
    var organizing by rememberSaveable{mutableStateOf(false)}
    var panelActions by rememberSaveable{mutableStateOf(false)}
    LaunchedEffect(page){if(page==0)dockState.hide()else dockState.reveal();panelActions=false;if(page!=0)organizing=false}
    var showWorkshop by rememberSaveable{mutableStateOf(false)}
    var showTrips by rememberSaveable{mutableStateOf(false)}
    var initialConnection by rememberSaveable { mutableStateOf(model.needsInitialConnection() && !state.connected && !state.connecting) }
    var showConnect by rememberSaveable { mutableStateOf(initialConnection) }
    var showUnits by rememberSaveable{mutableStateOf(false)}
    var showHelp by rememberSaveable{mutableStateOf(false)}
    var showIntro by rememberSaveable{mutableStateOf(false)}
    var featureTopic by rememberSaveable{mutableStateOf<String?>(null)}
    var showTerminal by rememberSaveable{mutableStateOf(false)}
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showPersonalize by rememberSaveable{mutableStateOf(false)}
    var showPersonalizationHub by rememberSaveable{mutableStateOf(false)}
    var returnToPersonalization by rememberSaveable{mutableStateOf(false)}
    LaunchedEffect(state.appearance.dockAutoHide,page){if(!state.appearance.dockAutoHide && page!=0)dockState.reveal()}
    var showShift by rememberSaveable { mutableStateOf(false) }
    var showTpms by rememberSaveable{mutableStateOf(false)}
    var showModules by rememberSaveable{mutableStateOf(false)}
    var moduleCategory by rememberSaveable{mutableStateOf<Int?>(null)}
    var showProfiles by rememberSaveable { mutableStateOf(false) }
    var showLayoutFiles by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(false)}
    var showPanel by rememberSaveable { mutableStateOf(false) }
    val windowLandscape = landscapeWindow()
    var panelWindowLandscape by remember(windowLandscape) { mutableStateOf(windowLandscape) }
    var panelInitialTab by rememberSaveable{mutableIntStateOf(0)}
    var panelEditKey by rememberSaveable { mutableStateOf<String?>(null) }
    var showOperations by rememberSaveable { mutableStateOf(false) }
    var showAdvancedShift by rememberSaveable{mutableStateOf(false)}
    var showMeters by rememberSaveable{mutableStateOf(false)}
    var settingsPath by rememberSaveable{mutableStateOf(emptyList<String>())}
    var showDtcSettings by rememberSaveable{mutableStateOf(false)}
    var maintenance by remember { mutableStateOf(false) }
    var clearDtcTarget by rememberSaveable{mutableStateOf<Int?>(null)}
    var selectedAction by remember { mutableStateOf<PsaAction?>(null) }
    var deleteSession by rememberSaveable { mutableStateOf<String?>(null) }
    val context=LocalContext.current
    val barsActivity=remember(context){generateSequence(context){(it as? android.content.ContextWrapper)?.baseContext?.takeUnless{base->base===it}}.filterIsInstance<br.com.frenchdiag.MainActivity>().firstOrNull()}
    val barsVisible=barsActivity?.systemBarsVisibility?.visible ?: true
    var headerExpanded by rememberSaveable{mutableStateOf(false)}
    val headerVisible=barsVisible || headerExpanded
    var headerHandleVisible by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(headerVisible) {
        headerHandleVisible = !headerVisible
        if (!headerVisible) {
            delay(3000)
            headerHandleVisible = false
        }
    }
    LaunchedEffect(barsVisible){if(!barsVisible)headerExpanded=false}
    val scope=rememberCoroutineScope()
    val importer=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri->
        if(uri!=null)scope.launch {
            try {
                val input=context.contentResolver.openInputStream(uri) ?: error("Arquivo indisponível.")
                model.importSession(input)
            }catch(e:Exception){model.error(e.message ?: "Não foi possível importar o registro.")}
        }
    }
    var paired by remember { mutableStateOf(emptyList<PairedDevice>()) }
    var deviceNotice by rememberSaveable{mutableStateOf<String?>(null)}
    fun loadDevices() { try { paired=model.pairedDevices();deviceNotice=null } catch(e: Exception) { paired=emptyList();deviceNotice=e.message ?: "Bluetooth indisponível." } }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        val granted=grants[Manifest.permission.BLUETOOTH_CONNECT]==true
        if(granted) loadDevices() else model.error("Permita o acesso aos dispositivos próximos para usar Bluetooth. Você também pode usar um adaptador Wi‑Fi.")
    }
    fun applySettingsRoute(route:String){
        showSettings=route=="settings";showConnect=route=="connection";showModules=route=="modules";showProfiles=route=="profiles";showTpms=route=="tpms"
        showPanel=route in listOf("panel","parameterAlarms");panelInitialTab=if(route=="parameterAlarms")2 else 0;showMeters=route=="meters";showShift=route=="shift";showAdvancedShift=route=="shiftAlert"
        showPersonalize=route=="appearance";showUnits=route=="units";showTrips=route=="trips";showLayoutFiles=route=="layouts";showHelp=route=="help";showIntro=route=="intro";showDtcSettings=route=="dtc"
    }
    fun navigateSettings(route:String){
        settingsPath=(if(settingsPath.isEmpty())listOf("settings")else settingsPath)+route
        applySettingsRoute(route)
        if(route=="connection" && (Build.VERSION.SDK_INT<31 || ContextCompat.checkSelfPermission(context,Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED))loadDevices()
    }
    fun backToPreviousSettings():Boolean {
        if(settingsPath.size<2)return false
        settingsPath=settingsPath.dropLast(1);applySettingsRoute(settingsPath.last());return true
    }
    fun openConnection() {
        showConnect=true
        if(Build.VERSION.SDK_INT<31 || ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED) loadDevices()
    }
    val notificationPermission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){}
    LaunchedEffect(state.connecting,state.connected){
        if((state.connecting || state.connected) && Build.VERSION.SDK_INT>=33){
            val preferences=context.getSharedPreferences("notification_permission",0)
            if(!preferences.getBoolean("asked",false) && ContextCompat.checkSelfPermission(context,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){preferences.edit().putBoolean("asked",true).apply();notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)}
        }
    }
    LaunchedEffect(Unit){if(initialConnection){model.markInitialConnectionShown();openConnection()}}
    fun share(file: File, type: String) {
        val uri=FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { this.type=type; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }, AppText.text("Compartilhar registro")))
    }
    val titles=listOf("Painel", "Motor e centrais", "Diagnóstico e falhas", "Viagens e registros", "Medidores", "Oficina e testes")
    val navigationPage=when(page){4->1;1,2->2;5->3;3->4;else->0}
    fun navigateMain(index:Int){when(index){0->page=0;1->{shiftOrigin=page;page=4};2->page=2;3->page=5;4->page=3;5->showSettings=true};dockState.reveal()}
    LaunchedEffect(openDtc) {
        if (openDtc) {
            settingsPath = emptyList()
            applySettingsRoute("")
            navigateMain(2)
            pageScrollStates[2].scrollTo(0)
            onDtcOpened()
        }
    }
    if(foreground)DtcFeedback(model,state)
    if(page==4) {
        DisposableEffect(foreground){model.setFullShiftVisible(foreground);onDispose{model.setFullShiftVisible(false)}}
        FullShiftScreen(if(foreground)state else state.copy(connected=false),{page=shiftOrigin},{model.configureFullShift(it)},model::configureMeters, onOrientation=model::setMeterLandscape,onOpenFaults={page=2;dockState.reveal();scope.launch{pageScrollStates[2].scrollTo(0)}},onDismissDtc=model::dismissDtcNotice)
        return
    }
    var showLinkDetails by rememberSaveable{mutableStateOf(false)}
    val overlayOpen=graphEditorKey!=null || featureTopic!=null || showTerminal || showDtcSettings || showAdvancedShift || showMeters || showLayoutFiles || showTpms || showModules || showLinkDetails || showPersonalizationHub || showPersonalize || showSettings || showConnect || showProfiles || showPanel || showShift || showHelp || showIntro || showUnits || showWorkshop || showTrips || showOperations || maintenance
    BackHandler(enabled=!overlayOpen && state.statsName.isBlank() && !showExitChoice && detailRoute==null) {
        if(page==0){if(onRequestExit!=null)onRequestExit()else showExitChoice=true}else page=if(page==1)2 else 0
    }
    if(showExitChoice)ExitChoice320(
        onCancel={showExitChoice=false},
        onMinimize={showExitChoice=false;androidActivity320(context)?.minimizeFrenchDiag()},
        onExit={showExitChoice=false;androidActivity320(context)?.exitFrenchDiag()}
    )
    DisposableEffect(page,foreground,overlayOpen){model.setMotorScreenVisible(page==1 && foreground && !overlayOpen);onDispose{model.setMotorScreenVisible(false)}}
    LaunchedEffect(page,dockState.visible,overlayOpen){if(page==0 && dockState.visible && !overlayOpen){delay(5000);dockState.hide()}}
    CompositionLocalProvider(LocalRecordingActive provides (state.recording || state.traceEnabled),LocalDockDtcCount321 provides dockDtcCount321(state),LocalDockRecordToggle321 provides {tapFeedback();val enabled=!model.state.value.recording;model.setRecording(enabled);android.widget.Toast.makeText(context,if(enabled)"Gravação CSV ativada"else"Gravação CSV pausada",android.widget.Toast.LENGTH_SHORT).show()}){
    androidx.compose.animation.SharedTransitionLayout {
      androidx.compose.animation.AnimatedContent(targetState=detailRoute,label="shared sensor and fault",transitionSpec={if(reducedVisuals)androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None else androidx.compose.animation.fadeIn() togetherWith androidx.compose.animation.fadeOut()}) {route->
       CompositionLocalProvider(LocalShared320 provides this@SharedTransitionLayout,LocalSharedVisibility320 provides this@AnimatedContent,LocalDetailLauncher320 provides {detailRoute=it}){
        if(route!=null)SharedDetail320(route,model,state,{detailRoute=null},{showWorkshop=true})else {

    BoxWithConstraints(Modifier.fillMaxSize()) {
    val measuredLandscape = maxWidth > maxHeight
    SideEffect { panelWindowLandscape = measuredLandscape }
    val adaptiveDock = AdaptiveDock326(maxWidth.value,maxHeight.value)
    val bottomSpace = (if(!state.appearance.floatingDock && !dockState.visible)64 else adaptiveDock.bottomSpace(state.appearance.floatingDock,dockState.visible)).dp
    val dockStyle = state.appearance.effectiveDockStyle
    val captureDockBackdrop = !reducedVisuals && state.appearance.floatingDock && state.appearance.dockTranslucent && !overlayOpen
    val captureHazeBackdrop = false
    val captureVitroBackdrop = captureDockBackdrop && dockStyle in listOf("EXPRESSIVE", "COLOROS", "PHOTOS")
    Row(Modifier.fillMaxSize()) {
    Box(Modifier.weight(1f).fillMaxHeight().clearClosedInputOnScroll().nestedScroll(dockScroll)) {
    val headerScrolled322=if(page==3)recordsListState.firstVisibleItemIndex>0 || recordsListState.firstVisibleItemScrollOffset>0 else pageScrollStates[page].value>0
    Box(Modifier.fillMaxSize().then(
        if (captureVitroBackdrop) Modifier.glassBackdrop(vitroDockBackdrop) else Modifier
    )) {
    if(page==0)Box(Modifier.matchParentSize()
        .then(if(captureHazeBackdrop) Modifier.hazeSource(dockBackdrop, zIndex = -1f) else Modifier)
        .onGloballyPositioned{panelBackgroundFrame325=it.boundsInRoot()}.background(MaterialTheme.colorScheme.background).testTag("main_panel_background")){PanelBackground324(state.experience,Modifier.fillMaxSize())}
    val scrollBehindHeader=headerScrollsBehind(state,headerVisible,android.os.SystemClock.elapsedRealtime())
    Scaffold(modifier=Modifier.background(if(page==0)androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent,Color.Transparent))else appScreenBrush()),containerColor=if(page==0)Color.Transparent else MaterialTheme.colorScheme.background,contentWindowInsets=if(headerVisible)WindowInsets.systemBars.union(WindowInsets.displayCutout)
            else WindowInsets.systemBars.only(WindowInsetsSides.Horizontal+WindowInsetsSides.Bottom).union(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
        topBar={if(headerVisible){
          Box(Modifier.background(if(scrollBehindHeader)hyperOsHeaderBrush()else androidx.compose.ui.graphics.Brush.verticalGradient(listOf(liveHeaderBackground322(headerScrolled322).copy(alpha=if(page==0 && state.experience.panelBackground.isNotBlank()).55f else 1f),liveHeaderBackground322(headerScrolled322).copy(alpha=if(page==0 && state.experience.panelBackground.isNotBlank()).55f else 1f)))).testTag(if(scrollBehindHeader)"header_gradient_enabled"else"header_gradient_disabled").windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top+WindowInsetsSides.Horizontal))){LiveHeader320(when(page){0->"Painel";1,2->"Diagnóstico";5->"Oficina";3->"Registros";else->"Painel"},state,organizing,
            onStatus={val status=headerLink(state,android.os.SystemClock.elapsedRealtime());if(state.connected || state.connecting || state.reconnecting || state.operationBusy)showLinkDetails=true else if(state.autoTarget?.valid()==true){if(state.connected)model.stop();model.retrySavedConnection()}else openConnection()},
            onRecord={model.setRecording(!state.recording)},onEdit={if(page==0){organizing=!organizing;panelActions=false}},scrolled=headerScrolled322,canEdit=page==0,canRecord=page in listOf(0,3),gradient=scrollBehindHeader,
            onDtc={
                navigateMain(2)
                scope.launch { pageScrollStates[2].scrollTo(0) }
            })}
        }},
        bottomBar={if(!state.appearance.floatingDock)Box(Modifier.stableNavigationPadding().height(if(dockState.visible)80.dp else 0.dp)){if(!overlayOpen)androidx.compose.animation.AnimatedVisibility(visible=dockState.visible,enter=fadeIn()+slideInVertically{it},exit=fadeOut()+slideOutVertically{it}) {
            TraditionalDock(navigationPage,{navigateMain(it)},{showSettings=true},state.appearance)
        }}}
    ) { padding ->
        val scrollTop=if(scrollBehindHeader)padding.calculateTopPadding()else 0.dp
        val layoutDirection=androidx.compose.ui.platform.LocalLayoutDirection.current
        val bodyPadding=if(scrollBehindHeader)PaddingValues(start=padding.calculateStartPadding(layoutDirection),end=padding.calculateEndPadding(layoutDirection),bottom=padding.calculateBottomPadding())else padding
        Column(Modifier.padding(bodyPadding).fillMaxSize().then(if(captureHazeBackdrop)Modifier.hazeSource(dockBackdrop)else Modifier).testTag("app_content").onSizeChanged{panelWidthDp=(with(panelDensity){it.width.toDp().value}-16f).coerceAtLeast(1f)}) {
            if(foreground)AlarmMonitor(state)
            if(state.operationBusy)AppSurface(color=MaterialTheme.colorScheme.tertiaryContainer) {
                Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
                    AppLoadingIndicator(Modifier.size(28.dp));Spacer(Modifier.width(12.dp))
                    Text(state.operationStatus.ifBlank{"Consultando a ECU…"},Modifier.weight(1f),style=MaterialTheme.typography.bodySmall)
                    OperationProgress320(state,Modifier.width(80.dp))
                    if(state.actionRunning)TextButton(onClick={model.stopAction()}){Text("PARAR TESTE")}
                }
            }
            AnimatedContent(targetState=page, label="navegação", modifier=Modifier.weight(1f).clipToBounds(),transitionSpec={
                if(!reducedVisuals && state.appearance.floatingDock)expressiveScreenTransition(targetState>=initialState)
                else androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
            }) { selected ->
                CompositionLocalProvider(LocalDetailOrigin320 provides selected){
                Box(Modifier.fillMaxSize().background(if(selected==0)Color.Transparent else MaterialTheme.colorScheme.background)){
                if(selected==3)RecordsPage(model,state,recordsListState,{showTrips=true},{importer.launch(arrayOf("*/*"))},::share,{deleteSession=it},topInset=scrollTop,bottomInset=bottomSpace)
                else Column(Modifier.fillMaxSize().testTag("page_scroll_$selected").verticalScroll(pageScrollStates[selected]).padding(top=scrollTop).padding(if(selected==0)8.dp else adaptiveDock.pageMargin.dp), verticalArrangement=Arrangement.spacedBy(if(selected==0)6.dp else 16.dp)) {
                    if(selected!=0)Text(titles[selected], modifier=Modifier.testTag("page_title_$selected"), style=MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings="tnum"), fontWeight=FontWeight.ExtraBold)
                    when(selected) {
                        0 -> {
                            if(organizing){
                              Text("Arraste os cards para reordenar. Use × para remover; Adicionar permite escolher novas leituras.",style=MaterialTheme.typography.bodySmall)
                              Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                               FilledTonalButton({panelInitialTab=0;showPanel=true}){Text("Adicionar")}
                               TextButton(model::resetPanelExtrema){Text("Resetar mín/máx")}
                               TextButton({organizing=false}){Text("Concluir")}
                              }
                            }
                            state.tpmsNotice?.let{Text(it,style=MaterialTheme.typography.bodySmall,modifier=Modifier.testTag("tpms_notice"))}
                            CompositionLocalProvider(LocalPanelGlass324 provides state.experience,LocalPanelGlassImage325 provides panelGlassImage325){DensePanel(state,landscape=measuredLandscape,showResetExtrema=false,onRemove=if(organizing)({key->val selected=if(state.selectionSaved)state.pinned else ReferencePanelDefaults.create(panelParameters(state)).selected;model.setPinned(selected-key)})else null,onResetExtrema=model::resetPanelExtrema,onCustomize={key->returnToPersonalization=false;if(key==PANEL_SHIFTLIGHT)showShift=true else {panelEditKey=key;showPanel=true}},onVisible=model::setParameterVisible,onReorder=model::reorderPanel,onDragScroll={delta->scope.launch{pageScrollStates[0].scrollBy(delta)}})}

                        }
                        1 -> MotorTelemetryPage(state,
                            onModule={category->if(category==Tpms.CATEGORY)showTpms=true else {moduleCategory=category;showProfiles=true}},
                            onConnect={openConnection()},onVisible=model::setMotorParameterVisible,onGraphsVisible=model::setMotorGraphsVisible,onGraphSelection=model::setGraphKeys,onPin={key->tapFeedback();val keys=if(state.selectionSaved)state.pinned else ReferencePanelDefaults.create(panelParameters(state)).selected;model.setPinned(if(key in keys)keys-key else keys+key)})
                        2 -> {DiagnosticShortcuts320(state,{page=1},{showTpms=true},{showModules=true})
                            FaultsPage(state,onRead=model::requestCodes,onModules={showModules=true},onWorkshop={showWorkshop=true},onClear={selectedAction=null;clearDtcTarget=null;maintenance=true},onOperations={showOperations=true},onDtcSettings=model::configureDtc,onReadModule={category->model.requestCodes(category)},onClearModule={category->selectedAction=null;clearDtcTarget=category;maintenance=true})}
                        5 -> WorkshopHub320(state,{showWorkshop=true},{showOperations=true},{showTerminal=true})

                    }
                    Spacer(Modifier.height(bottomSpace))
                }
                }
            
                }
}
        }
    }
    }
        if(!headerVisible && !overlayOpen && headerHandleVisible)FilledTonalIconButton(colors=revealControlColors320(),onClick={barsActivity?.setSystemBarsVisible(true) ?: run{headerExpanded=true}},modifier=Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.displayCutout).padding(top=2.dp,end=8.dp).size(36.dp).testTag("reveal_app_header")){Icon(AppMaterialIcons.ExpandMore,"Mostrar barra do app")}
        if(!overlayOpen)CompositionLocalProvider(LocalDockBackdrop provides dockBackdrop, LocalVitroDockBackdrop provides vitroDockBackdrop){Box(Modifier.align(Alignment.BottomCenter).floatingNavigationPadding().padding(horizontal=12.dp).padding(top=10.dp,bottom=16.dp),contentAlignment=Alignment.BottomCenter) {
            if(state.appearance.floatingDock)FloatingDockVisibility(visible=dockState.visible) {
                ExpressiveDock(navigationPage,{navigateMain(it)},appearance=state.appearance,onSettings={showSettings=true})
            }
            if(!dockState.visible && barsVisible)DockRevealButton{dockState.reveal()}
        }}
        PeripheralAlarm320(state,Modifier.fillMaxSize())
        if(!overlayOpen)state.dtcNotice?.let{event->DtcNotice(event,{page=2;dockState.reveal();model.dismissDtcNotice(event.id)},{model.dismissDtcNotice(event.id)},Modifier.align(Alignment.BottomCenter).floatingNavigationPadding().padding(horizontal=12.dp).padding(bottom=if(dockState.visible)112.dp else 64.dp))}
        if(page==0 && panelActions && !overlayOpen)ExpressivePanelMenu(true,{panelActions=it},{showPanel=true},{showShift=true},{showWorkshop=true},Modifier.align(Alignment.BottomEnd).floatingNavigationPadding().padding(bottom=if(dockState.visible)104.dp else 12.dp))
    }
    }
    }
    
        }
       }
      }
    }
}
    featureTopic?.let{if(it=="panelLook")PanelAppearanceDialog324(state.experience,{featureTopic=null}){next->model.configureExperience(next);featureTopic=null}else ExperienceOptions320(model,state,it){featureTopic=null}}
    if(showTerminal)TechnicalTerminal320(model,state,{showTerminal=false},::share)
    if(showLinkDetails)QuickConnectionSheet320(state,{showLinkDetails=false},{showLinkDetails=false;openConnection()},{showLinkDetails=false;model.stop()})
    if(showPersonalizationHub)PersonalizationHub({showPersonalizationHub=false},{showPersonalizationHub=false;showSettings=true},
        {showPersonalizationHub=false;showPersonalize=true},
        {showPersonalizationHub=false;returnToPersonalization=true;showPanel=true},
        {showPersonalizationHub=false;returnToPersonalization=true;showShift=true})
    if(showPersonalize)PersonalizationSheet(state,{if(!backToPreviousSettings()){showPersonalize=false;showSettings=true}}){theme,dynamic,appearance->model.savePersonalization(theme,dynamic,appearance);if(!backToPreviousSettings()){showPersonalize=false;showSettings=true}}
    if(showWorkshop)WorkshopDialog(model,state,{showWorkshop=false},::share)
    if(showAdvancedShift)FullShiftEditor(state.fullShift,{if(!backToPreviousSettings())showAdvancedShift=false},{model.configureFullShift(it);if(!backToPreviousSettings())showAdvancedShift=false})
    if(showMeters)MeterSettingsEditor(state,{if(!backToPreviousSettings())showMeters=false},{model.configureMeters(it);if(!backToPreviousSettings())showMeters=false},onOpen={showMeters=false;showSettings=false;settingsPath=emptyList();page=4})
    if(showTrips)TripsDialog(model,state,{if(!backToPreviousSettings())showTrips=false},::share)
    if(showConnect) {
        val owner=LocalLifecycleOwner.current
        DisposableEffect(owner){
            val observer=androidx.lifecycle.LifecycleEventObserver{_,event->if(event==Lifecycle.Event.ON_RESUME && (Build.VERSION.SDK_INT<31 || ContextCompat.checkSelfPermission(context,Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED))loadDevices()}
            owner.lifecycle.addObserver(observer);onDispose{owner.lifecycle.removeObserver(observer)}
        }
    }
    if(showConnect) ConnectionWizard(state,paired,deviceNotice,{if(!backToPreviousSettings()){showConnect=false;if(initialConnection)initialConnection=false else showSettings=true}},
        onPermission={if(Build.VERSION.SDK_INT>=31)permission.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.BLUETOOTH_SCAN))},onRefresh={loadDevices()},
        onBluetoothSettings={context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))},
        onWifiSettings={context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))},
        onProfile={if(settingsPath.isNotEmpty())navigateSettings("profiles")else{showConnect=false;showProfiles=true}},onStop={model.stop()},
        onConnect={device,wifi,host,port->
            if(wifi)model.saveSettings(state.theme,state.dynamic,host,port,state.interval,state.recording)
            model.connect(device,wifi)
        },onAuto=model::setAutoConnect,onForget=model::forgetAutoTarget,firstRun=initialConnection,onReconnect=model::setReconnectOnLoss,onLossBeep=model::setLossBeep,onFast=model::setFastCommunication)
    if(showModules)VehicleModulesSheet(state,{if(!backToPreviousSettings())showModules=false}){category->
        if(settingsPath.isNotEmpty()){if(category==Tpms.CATEGORY)navigateSettings("tpms")else{moduleCategory=category;navigateSettings("profiles")}}
        else{showModules=false;if(category==Tpms.CATEGORY)showTpms=true else{moduleCategory=category;showProfiles=true}}
    }
    val tpmsLifecycle=LocalLifecycleOwner.current.lifecycle
    DisposableEffect(model,showTpms,tpmsLifecycle){
        val observer=androidx.lifecycle.LifecycleEventObserver{_,event->
            when(event){
                Lifecycle.Event.ON_START->model.setTpmsScreenVisible(showTpms)
                Lifecycle.Event.ON_STOP,Lifecycle.Event.ON_DESTROY->model.setTpmsScreenVisible(false)
                else->Unit
            }
        }
        tpmsLifecycle.addObserver(observer)
        model.setTpmsScreenVisible(showTpms && tpmsLifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
        onDispose{tpmsLifecycle.removeObserver(observer);model.setTpmsScreenVisible(false)}
    }
    if(showTpms)TpmsSettingsSheet(state,{if(!backToPreviousSettings())showTpms=false},onChooseMotor={moduleCategory=0;if(settingsPath.isNotEmpty())navigateSettings("profiles")else{showTpms=false;showProfiles=true}}){enabled->model.configureTpms(enabled);if(!backToPreviousSettings())showTpms=false}
    if(showProfiles)ProfileSheet(state,{moduleCategory=null;if(!backToPreviousSettings())showProfiles=false},onSave={name,category,protocol->
        moduleCategory=null
        if(settingsPath.isNotEmpty()){
            if(category==Tpms.CATEGORY)navigateSettings("tpms")else{if(state.connected)model.stop();model.configureProfile(name,category,protocol);navigateSettings("connection")}
        }else{showProfiles=false;if(category==Tpms.CATEGORY)showTpms=true else{if(state.connected)model.stop();model.configureProfile(name,category,protocol);openConnection()}}
    },initialCategory=moduleCategory)
    if(showShift)ShiftSettingsSheet(state,{if(!backToPreviousSettings()){showShift=false;returnToPersonalization=false}},onFullShift=model::configureFullShift,onSave={model.configureShift(it);if(!backToPreviousSettings()){showShift=false;if(returnToPersonalization){returnToPersonalization=false;showPersonalizationHub=true}}})
    if(showLayoutFiles)LayoutFilesDialog(model,state,{if(!backToPreviousSettings()){showLayoutFiles=false;showPanel=true}})
    if(showPanel)CompositionLocalProvider(LocalParameterGraph321 provides {graphEditorKey=it},LocalLayoutFiles provides {labels,formats,config->
        model.setPinned(labels);model.setFormats(formats);model.setPanel(config);panelEditKey=null;returnToPersonalization=false;if(settingsPath.isNotEmpty())navigateSettings("layouts")else{showPanel=false;showLayoutFiles=true}
    }){PanelEditor(state,{panelEditKey=null;returnToPersonalization=false;if(!backToPreviousSettings())showPanel=false},initialVisualKey=panelEditKey,initialTab=panelInitialTab,physicalLandscape=panelWindowLandscape,panelWidthDp=panelWidthDp.takeIf{it>0}){labels,formats,config->if(panelEditKey==null){model.setPinned(labels);model.setFormats(formats)};model.setPanel(config);panelEditKey=null;if(!backToPreviousSettings()){showPanel=false;if(returnToPersonalization){returnToPersonalization=false;showPersonalizationHub=true}}}}
    graphEditorKey?.let{key->ScreenDialog(onDismissRequest={graphEditorKey=null},properties=androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)){SharedDetail320("sensor|$key|0",model,state,{graphEditorKey=null},{graphEditorKey=null;showWorkshop=true})}}
    if(showOperations)OperationsSheet(state,{showOperations=false},model::confirmLearningIgnitionOff,model::readLearningAfter,onReconnect={showOperations=false;openConnection()},onStop=model::stopAction){action->selectedAction=action;showOperations=false;maintenance=true}
    if(maintenance)MaintenanceConfirmationForTarget(selectedAction,{maintenance=false;clearDtcTarget=null},if(selectedAction==null)clearDtcTarget?.let{dtcTargetName(state,it)}else null){oil->maintenance=false;selectedAction?.let{model.runAction(it,true,oil);showOperations=true} ?: clearDtcTarget?.let{model.clearCodes(true,it)} ?: model.clearCodes(true);clearDtcTarget=null}
    if(state.statsName.isNotBlank())StatisticsSheet(state,{model.closeStats()},model::loadHistory,model,::share)
    deleteSession?.let{name->AlertDialog(onDismissRequest={deleteSession=null},title={Text("Excluir sessão?")},text={RawText(state.sessions.firstOrNull{it.name==name}?.title?.ifBlank{name} ?: name)},confirmButton={TextButton(onClick={model.deleteSession(name);deleteSession=null}){Text("Excluir")}},dismissButton={TextButton(onClick={deleteSession=null}){Text("Cancelar")}})}
    state.message?.let{message->AlertDialog(onDismissRequest={model.clearMessage()},title={Text("Resultado da operação")},text={Text(message)},confirmButton={TextButton(onClick={model.clearMessage()}){Text("Entendi")}})}
    if(showUnits)UnitsDialog(state,{if(!backToPreviousSettings())showUnits=false}){c,k,p->model.setUnits(c,k);model.setPressureUnit(p);if(!backToPreviousSettings())showUnits=false}
    if(showIntro)IntroDialog{if(!backToPreviousSettings())showIntro=false}
    if(showHelp)HelpSupportDialog(model,state,{if(!backToPreviousSettings())showHelp=false})
    if(showDtcSettings)DtcPreferencesDialog(state,{if(!backToPreviousSettings())showDtcSettings=false},model::configureDtc)
    if(showSettings || settingsPath.isNotEmpty()) SettingsSheet(state,visible=showSettings,onParameterAlarms={navigateSettings("parameterAlarms")},onExperience={featureTopic=it},onTerminal={showTerminal=true},onPanel={navigateSettings("panel")},onMeters={navigateSettings("meters")},onShift={navigateSettings("shift")},onAdvancedShift={navigateSettings("shiftAlert")},onTrips={navigateSettings("trips")},onLayouts={navigateSettings("layouts")},onDtc={navigateSettings("dtc")},onEconomy=model::setEconomy,onIntro={navigateSettings("intro")},onDismiss={settingsPath=emptyList();showSettings=false},onConnection={navigateSettings("connection")},onUnitsMenu={navigateSettings("units")},onHelp={navigateSettings("help")},onCustomize={navigateSettings("appearance")},onModules={navigateSettings("modules")},onModuleRecording=model::setRecordOtherModules,onRecordingScope=model::setRecordAllParameters,onSave={host,port,interval,recording,traceEnabled ->
        model.saveSettings(state.theme,state.dynamic,host,port,interval,recording);model.setTraceEnabled(traceEnabled);settingsPath=emptyList();showSettings=false
    })
    state.error?.let { message -> AlertDialog(onDismissRequest={model.clearError()}, title={Text("Não foi possível concluir")}, text={Text(message)}, confirmButton={TextButton(onClick={model.clearError()}){Text("Entendi")}},dismissButton={TextButton(onClick={model.clearError();showHelp=true}){Text("Enviar diagnóstico")}}) }
}

@Composable internal fun SectionTitle(title: String, label: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically) {
        Text(title, style=MaterialTheme.typography.titleLarge, fontWeight=FontWeight.Bold)
        Text(label, style=MaterialTheme.typography.labelMedium, color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable private fun StatusLine(state: DashboardState) {
    Text(if(state.connected) "${if(state.demo) "Simulação" else "Atualizado"} · ${state.lastUpdate}" else "Sem conexão · nenhuma leitura atual", style=MaterialTheme.typography.bodyMedium, color=MaterialTheme.colorScheme.onSurfaceVariant)
}
@Composable internal fun MetricGrid(items: List<Metric>, state: DashboardState,onVisible:(String,Boolean)->Unit) {
    BoxWithConstraints {
        val columns=if(maxWidth<320.dp) 1 else if(maxWidth>700.dp) 3 else 2
        Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
            items.chunked(columns).forEach { chunk -> Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                chunk.forEach { metric ->
                    var value=state.values[metric.id]
                    var displayMetric=metric
                    if(metric.id=="0B")value=value?.let{meterRelativePressure(it,metric.unit,meterAtmosphereMbar(state,android.os.SystemClock.elapsedRealtime(),1013.25).first)}
                    if(value!=null && !state.celsius && metric.id in listOf("05","0F")){value=value*1.8+32;displayMetric=metric.copy(unit="°F",max=metric.max*1.8f+32)}
                    if(value!=null && !state.km && metric.id=="0D"){value=value*.621371192;displayMetric=metric.copy(unit="mph",max=metric.max*.621371192f)}
                    val pressure=MeasurementUnits.pressure(value ?: 0.0,displayMetric.unit,state.pressureUnit)
                    if(value!=null)value=pressure.first
                    displayMetric=displayMetric.copy(unit=pressure.second,max=MeasurementUnits.pressure(displayMetric.max.toDouble(),displayMetric.unit,state.pressureUnit).first.toFloat())
                    MetricCard(displayMetric,value,Modifier.weight(1f).telemetryVisible(metric.id,onVisible))
                }
                repeat(columns-chunk.size) {Spacer(Modifier.weight(1f))}
            } }
        }
    }
}
@Composable private fun MetricCard(metric: Metric, value: Double?, modifier: Modifier=Modifier) {
    val progress=((value ?: 0.0)/metric.max).toFloat().coerceIn(0f,1f)
    AppSurface(modifier=modifier, shape=RoundedCornerShape(28.dp), color=MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(18.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){Icon(automotiveIcon(metric.id,metric.unit),null,Modifier.size(18.dp),tint=MaterialTheme.colorScheme.primary);Text(metric.title,Modifier.weight(1f),style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.onSurfaceVariant)}
            Text(number(value, if(metric.id in listOf("42","10","0B")) 1 else 0), style=MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings="tnum"), fontWeight=FontWeight.ExtraBold)
            Text(metric.unit, style=MaterialTheme.typography.labelMedium.copy(fontWeight=FontWeight.Normal), color=MaterialTheme.colorScheme.primary)
            LinearProgressIndicator(progress={progress}, modifier=Modifier.fillMaxWidth().height(5.dp), gapSize=0.dp, drawStopIndicator={})
        }
    }
}
@Composable internal fun Note(title: String, text: String) {
    AppSurface(color=MaterialTheme.colorScheme.surfaceContainerLow, shape=RoundedCornerShape(24.dp)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(title, style=MaterialTheme.typography.titleSmall, fontWeight=FontWeight.Bold)
            Text(text, style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
@Composable private fun FaultCard(code: String, demo: Boolean) {
    AppOutlinedCard(shape=RoundedCornerShape(24.dp), modifier=Modifier.fillMaxWidth()) {
        ListItem(headlineContent={Text(code, style=MaterialTheme.typography.titleLarge, fontWeight=FontWeight.Bold)},
            supportingContent={Text(when(code) { "P0401"->"Fluxo de recirculação de gases insuficiente"; "P2452"->"Circuito do sensor de pressão do filtro de partículas"; else->"Consulte a definição aplicável à ECU do veículo" } + if(demo) " · simulado" else "")},
            leadingContent={Icon(AppMaterialIcons.ErrorOutline, null, tint=MaterialTheme.colorScheme.error)})
    }
}
@Composable private fun RpmChart(state: DashboardState) {
    val color=MaterialTheme.colorScheme.primary
    val grid=MaterialTheme.colorScheme.outlineVariant
    AppSurface(shape=RoundedCornerShape(32.dp), color=MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
            SectionTitle("Pulso do motor", "rpm")
            Text(number(state.values["0C"]), style=MaterialTheme.typography.displaySmall.copy(fontFeatureSettings="tnum"), fontWeight=FontWeight.Black)
            if(state.rpmHistory.size<2) Text("O gráfico aparece após duas leituras.", style=MaterialTheme.typography.bodySmall)
            Canvas(Modifier.fillMaxWidth().height(100.dp).semantics { contentDescription=AppText.text("Histórico de rotação, ${state.rpmHistory.size} amostras. Rotação atual: ${number(state.values["0C"])} rpm.") }) {
                repeat(3){i->val y=size.height*i/2;drawLine(grid,Offset(0f,y),Offset(size.width,y),1.dp.toPx())}
                val samples=state.rpmHistory
                if(samples.size>1) {
                    val max=(samples.maxOrNull() ?: 1000f).coerceAtLeast(1000f)*1.1f
                    val path=Path()
                    samples.forEachIndexed { index,value->
                        val x=index*size.width/(samples.size-1)
                        val y=size.height-value/max*size.height
                        if(index==0)path.moveTo(x,y)else path.lineTo(x,y)
                    }
                    drawPath(path,color,style=Stroke(width=3.dp.toPx(),cap=StrokeCap.Round))
                }
            }
            Text("Até 60 amostras · escala vertical automática", style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

