@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
/* Adapted from meticha/material-3-expressive-catalog, Apache-2.0.
 * FrenchDiag adaptations: actual navigation/actions, state and accessible labels.
 * See assets/Meticha-Catalog-NOTICE.txt for pinned revision and attribution. */
package br.com.frenchdiag.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import br.com.frenchdiag.data.AppText
import br.com.frenchdiag.data.AppAppearance
import br.com.frenchdiag.data.effectiveDockStyle
import br.com.frenchdiag.data.orderedDockDestinations
import androidx.compose.ui.text.AnnotatedString

// Expressive retains shape morphing; other styles use their own static controls.
@Composable fun Button(onClick:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true,content:@Composable RowScope.()->Unit) {
    if(LocalAppVisualStyle.current=="EXPRESSIVE")androidx.compose.material3.Button(onClick,ButtonDefaults.shapes(),modifier,enabled,content=content)
    else androidx.compose.material3.Button(onClick,modifier,enabled,shape=appButtonShape(),content=content)
}
@Composable fun FilledTonalButton(onClick:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true,content:@Composable RowScope.()->Unit) {
    if(LocalAppVisualStyle.current=="EXPRESSIVE")androidx.compose.material3.FilledTonalButton(onClick,ButtonDefaults.shapes(),modifier,enabled,content=content)
    else androidx.compose.material3.FilledTonalButton(onClick,modifier,enabled,shape=appButtonShape(),content=content)
}
@Composable fun OutlinedButton(onClick:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true,content:@Composable RowScope.()->Unit) {
    if(LocalAppVisualStyle.current=="EXPRESSIVE")androidx.compose.material3.OutlinedButton(onClick,ButtonDefaults.shapes(),modifier,enabled,content=content)
    else androidx.compose.material3.OutlinedButton(onClick,modifier,enabled,shape=appButtonShape(),content=content)
}
@Composable fun ElevatedButton(onClick:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true,content:@Composable RowScope.()->Unit) {
    if(LocalAppVisualStyle.current=="EXPRESSIVE")androidx.compose.material3.ElevatedButton(onClick,ButtonDefaults.shapes(),modifier,enabled,content=content)
    else androidx.compose.material3.ElevatedButton(onClick,modifier,enabled,shape=appButtonShape(),content=content)
}
@Composable fun TextButton(onClick:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true,content:@Composable RowScope.()->Unit) {
    if(LocalAppVisualStyle.current=="EXPRESSIVE")androidx.compose.material3.TextButton(onClick,ButtonDefaults.shapes(),modifier,enabled,content=content)
    else androidx.compose.material3.TextButton(onClick,modifier,enabled,shape=appButtonShape(),content=content)
}

internal val expressiveTabs=listOf("Painel","Cluster","Diagnóstico","Oficina","Registros","Configurações")
internal val tabIcons:List<ImageVector> = listOf(AppMaterialIcons.ViewQuilt,AppMaterialIcons.Speed,AppMaterialIcons.FactCheck,AppMaterialIcons.Build,AppMaterialIcons.ListAlt,AppMaterialIcons.Settings)
internal val dockOutlineIcons:List<ImageVector> = listOf(AppMaterialIcons.ViewQuilt,AppMaterialIcons.Speed,AppMaterialIcons.FactCheck,AppMaterialIcons.Build,AppMaterialIcons.ListAlt,AppMaterialIcons.Settings)
private val colorOsDockIcons = listOf(
    AppMaterialIcons.ViewQuilt,
    AppMaterialIcons.Speed,
    AppMaterialIcons.FactCheck,
    AppMaterialIcons.Build,
    AppMaterialIcons.ReceiptLong
)

@Stable internal class ExpressiveDockState(initiallyVisible:Boolean=true) {
    var visible by mutableStateOf(initiallyVisible);private set
    private var travel=0f
    fun reveal(){visible=true;travel=0f}
    fun hide(){visible=false;travel=0f}
    fun consume(dy:Float,userInput:Boolean,threshold:Float,revealOnReverse:Boolean=true) {
        if(!userInput || !dy.isFinite() || dy==0f)return
        if(travel*dy<0)travel=0f
        travel+=dy
        if(travel<=-threshold){visible=false;travel=0f}
        else if(travel>=threshold*.5f){if(revealOnReverse)reveal()else travel=0f}
    }
}
@Composable internal fun rememberDockScroll(state:ExpressiveDockState,autoHide:Boolean=true,revealOnReverse:Boolean=true):NestedScrollConnection {
    val density=androidx.compose.ui.platform.LocalDensity.current
    return remember(state,density,autoHide,revealOnReverse){object:NestedScrollConnection {
        override fun onPostScroll(consumed:Offset,available:Offset,source:NestedScrollSource):Offset {
            state.consume(consumed.y,autoHide && source==NestedScrollSource.UserInput,with(density){24.dp.toPx()},revealOnReverse);return Offset.Zero
        }
    }}
}

/** Animate the full glass layer without AnimatedVisibility's clipping/size container. */
@Composable internal fun FloatingDockVisibility(visible:Boolean,modifier:Modifier=Modifier,content:@Composable ()->Unit){
    val transition=updateTransition(visible,label="floating dock visibility")
    val travel by transition.animateDp(transitionSpec={spring(dampingRatio=.9f,stiffness=400f)},label="dock reveal travel"){shown->if(shown)0.dp else 88.dp}
    val opacity by transition.animateFloat(transitionSpec={tween(180)},label="dock reveal alpha"){shown->if(shown)1f else 0f}
    if(visible || transition.currentState || transition.isRunning){
        Box(modifier.offset(y=travel).graphicsLayer{alpha=opacity.coerceIn(0f,1f);clip=false;compositingStrategy=androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha}.testTag("dock_visibility_layer")){content()}
    }
}

@Composable
internal fun ExpressiveDock(
    page: Int,
    onPage: (Int) -> Unit,
    modifier: Modifier = Modifier,
    appearance: AppAppearance = AppAppearance(),
    onSettings: () -> Unit = {}
) {
    if(appearance.effectiveDockStyle=="PHOTOS"){PhotosDock322(page,onPage,modifier,appearance,onSettings);return}
    val tap = rememberTap320()
    val colors = MaterialTheme.colorScheme
    val colorOs = appearance.effectiveDockStyle == "COLOROS"
    val height = if(appearance.dockLabels)64.dp else 56.dp
    val pill = if (colorOs) RoundedCornerShape(24.dp) else RoundedCornerShape(32.dp)
    val backdrop = Modifier.dockBackdrop(appearance, pill)
    val tabInteractions = remember { List(5) { androidx.compose.foundation.interaction.MutableInteractionSource() } }
    val destinations=appearance.orderedDockDestinations.filter{!colorOs || it!=0}
    BoxWithConstraints(modifier.fillMaxWidth().testTag("expressive_dock")) {
        val gap = if (colorOs || maxWidth < 320.dp) 4.dp else 8.dp
        val inset = if(colorOs) 3.dp else if(maxWidth>=320.dp)4.dp else 2.dp
        val sideWidth = if(colorOs){if(maxWidth>=360.dp)56.dp else 48.dp}else height
        val settingsWidth = if (colorOs) sideWidth else when {
            appearance.dockLabels && maxWidth >= 344.dp -> 72.dp
            maxWidth < 320.dp -> 48.dp
            else -> 56.dp
        }
        val reserved = settingsWidth + inset*2 + gap + (if(colorOs) sideWidth+gap else 0.dp)
        val cellWidth=dockCellWidth326(maxWidth.value,reserved.value,if(colorOs)4 else 5).dp
        val centerWidth=cellWidth*destinations.size+inset*2
        Row(
            Modifier.align(Alignment.Center).horizontalScroll(rememberScrollState()).width((if(destinations.isEmpty()) 0.dp else centerWidth+gap)+settingsWidth+(if(colorOs)sideWidth+gap else 0.dp)).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (colorOs) Box(Modifier.size(sideWidth, height).shadow(3.dp, pill).clip(pill).then(backdrop)) {
                ExpressiveDockTab(0, page, appearance, tabInteractions[0], Modifier.fillMaxSize()) {
                    tap()
                    onPage(0)
                }
            }

            if(destinations.isNotEmpty()) BoxWithConstraints(
                Modifier.width(centerWidth).height(height).shadow(6.dp, pill).clip(pill).then(backdrop)
                    .testTag(if (appearance.dockTranslucent) "expressive_translucent_surface" else "expressive_solid_surface")
                    .padding(inset)
            ) {
                Row(Modifier.fillMaxSize()) {
                    for (index in destinations) {
                        ExpressiveDockTab(index, page, appearance, tabInteractions[index], Modifier.width(cellWidth).fillMaxHeight()) {
                            tap()
                            onPage(index)
                        }
                    }
                }
            }

            DockSettingsButton323(appearance, settingsWidth, height, onSettings)
        }
    }
}

@Composable
private fun ExpressiveDockTab(
    index: Int,
    page: Int,
    appearance: AppAppearance,
    interaction: androidx.compose.foundation.interaction.MutableInteractionSource,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val selected = page == index
    val colorOs = appearance.effectiveDockStyle == "COLOROS"
    val label = expressiveTabs[index]
    val shape = expressiveControlShape(interaction, selected)
    val scale by animateFloatAsState(if (selected) 1.08f else 1f, if(LocalReducedVisuals319.current)androidx.compose.animation.core.snap()else FrenchExpressiveMotion.fastSpatialSpec(), label = "dock icon scale")
    val ink by animateColorAsState(
        colors.onSurface,
        animationSpec = tween(160),
        label = "dock icon color"
    )
    Column(
        modifier.dockTabInput321(index, selected, onClick, interaction).testTag("dock_tab_$index")
            .semantics { contentDescription = AppText.text(label) }.padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides ink) {
            AppIconHint(label, enabled = !appearance.dockLabels) {
                DockIconSelection(selected,circular=colorOs) { RecordingNavMarker(index) {
                    if (colorOs) {
                        Icon(colorOsDockIcons[index], null, Modifier.size(24.dp), tint = LocalContentColor.current)
                    } else Crossfade(selected, animationSpec = if(LocalReducedVisuals319.current)androidx.compose.animation.core.snap()else FrenchExpressiveMotion.fastEffectsSpec(), label = "dock icon state") { active ->
                        Icon(if (active) tabIcons[index] else dockOutlineIcons[index], null, Modifier.size(24.dp).graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }, tint = LocalContentColor.current)
                    }
                } }
            }
            if (appearance.dockLabels) {
                Spacer(Modifier.height(if(colorOs)3.dp else 4.dp))
                DockLabel(label, selected)
            }
        }
    }
}

@Composable internal fun DockLabel(label:String,selected:Boolean) {
    val text=AppText.text(label)
    val measurer=androidx.compose.ui.text.rememberTextMeasurer()
    val density=androidx.compose.ui.platform.LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center) {
        val width=with(density){maxWidth.toPx().toInt().coerceAtLeast(1)}
        val height=if(constraints.hasBoundedHeight)constraints.maxHeight else androidx.compose.ui.unit.Constraints.Infinity
        val base=LocalTextStyle.current.copy(fontWeight=if(selected)FontWeight.Bold else FontWeight.Medium,letterSpacing=0.sp)
        val size=remember(text,width,height,density,base){
            val safeWidth=(width-with(density){3.dp.toPx()}).coerceAtLeast(1f)
            fun fits(candidate:Float):Boolean {
                // Measure natural text width. A constrained single-line paragraph can report
                // no layout overflow even when the last glyph is clipped by its parent.
                val measured=measurer.measure(text,base.copy(fontSize=candidate.sp,lineHeight=(candidate*1.25f).sp),maxLines=1,softWrap=false)
                return measured.multiParagraph.maxIntrinsicWidth<=safeWidth && measured.size.height<=height
            }
            var low=.5f;var high=12f
            repeat(16){val mid=(low+high)/2;if(fits(mid))low=mid else high=mid}
            low
        }
        androidx.compose.material3.Text(text,modifier=Modifier.fillMaxWidth().testTag("dock_label_$label"),style=base.copy(fontSize=size.sp,lineHeight=(size*1.25f).sp),maxLines=1,softWrap=false,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable internal fun TraditionalDock(page:Int,onPage:(Int)->Unit,onSettings:()->Unit,appearance:AppAppearance=AppAppearance(dockStyle="CLASSIC")) {
    ClassicDock(page,onPage,onSettings,appearance)
}

@Composable internal fun ExpressiveRail(page:Int,onPage:(Int)->Unit,wide:Boolean) {
    if(wide)WideNavigationRail(state=rememberWideNavigationRailState(WideNavigationRailValue.Expanded),modifier=Modifier.testTag("expressive_wide_rail")) {
        expressiveTabs.take(5).forEachIndexed {i,label->DockRailItem321(i,page,label,onPage,true)}
        Spacer(Modifier.height(24.dp));WideNavigationRailItem(page==5,{onPage(5)},icon={Icon(AppMaterialIcons.Settings,null)},label={Text("Configurações")},railExpanded=true)
    }else NavigationRail(modifier=Modifier.testTag("expressive_rail")) {
        expressiveTabs.take(5).forEachIndexed{i,label->DockRailItem321(i,page,label,onPage,false)}
        Spacer(Modifier.weight(1f));NavigationRailItem(page==5,{onPage(5)},icon={Icon(AppMaterialIcons.Settings,null)},label={Text("Configurações")})
    }
}
@Composable internal fun ExpressiveChoices(options:List<String>,selected:Int,onSelect:(Int)->Unit,modifier:Modifier=Modifier) {
    if(LocalAppVisualStyle.current!="EXPRESSIVE"){
        Row(modifier.selectableGroup(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            options.forEachIndexed{i,label->
                val item=Modifier.weight(1f).semantics{role=Role.RadioButton;this.selected=selected==i}
                if(i==selected)FilledTonalButton({onSelect(i)},item){Text(label,maxLines=1,overflow=TextOverflow.Ellipsis)}else OutlinedButton({onSelect(i)},item){Text(label,maxLines=1,overflow=TextOverflow.Ellipsis)}
            }
        };return
    }
    Row(modifier.selectableGroup(),horizontalArrangement=Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        options.forEachIndexed { index,label ->
            val width by animateFloatAsState(if(selected==index)1.18f else 1f,if(LocalReducedVisuals319.current)androidx.compose.animation.core.snap()else FrenchExpressiveMotion.fastSpatialSpec(),label="connected width")
            val tap=rememberTap320()
            ToggleButton(checked=selected==index,onCheckedChange={tap();onSelect(index)},modifier=Modifier.weight(width).semantics{role=Role.RadioButton},shapes=if(selected==index)ToggleButtonDefaults.shapes(checkedShape=CircleShape)else when(index){0->ButtonGroupDefaults.connectedLeadingButtonShapes();options.lastIndex->ButtonGroupDefaults.connectedTrailingButtonShapes();else->ButtonGroupDefaults.connectedMiddleButtonShapes()}) {Text(label,maxLines=1,overflow=TextOverflow.Ellipsis)}
        }
    }
}
@Composable internal fun ExpressivePalette() {
    val c=MaterialTheme.colorScheme
    Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Text("Prévia das cores do tema",style=MaterialTheme.typography.labelLarge)
        Row(Modifier.fillMaxWidth().testTag("expressive_palette"),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            listOf("Destaque" to c.primary,"Apoio" to c.secondary,"Ações" to c.tertiary,"Botões" to c.primaryContainer,"Seleção" to c.secondaryContainer).forEach { (label,color)->
                Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                    AppSurface(Modifier.fillMaxWidth().height(18.dp),shape=RoundedCornerShape(9.dp),color=color){}
                    Text(label,fontSize=8.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                }
            }
        }
        Text("Estas cores mostram a paleta atual. Para escolher outra, abra Personalizar aplicativo.",style=MaterialTheme.typography.bodySmall)
    }
}
@Composable internal fun ExpressivePanelMenu(expanded:Boolean,onExpand:(Boolean)->Unit,onPanel:()->Unit,onShift:()->Unit,onReports:()->Unit,modifier:Modifier=Modifier) {
    BackHandler(expanded){onExpand(false)}
    if(LocalAppVisualStyle.current!="EXPRESSIVE"){
        if(expanded)AppSurface(modifier.testTag("expressive_fab_menu"),shape=RoundedCornerShape(24.dp),color=MaterialTheme.colorScheme.surfaceContainerHigh){
            Column(Modifier.padding(8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                TextButton({onExpand(false);onPanel()}){Icon(AppMaterialIcons.DashboardCustomize,null);Spacer(Modifier.width(8.dp));Text("Personalizar painel e alarmes")}
                TextButton({onExpand(false);onShift()}){Icon(AppMaterialIcons.Traffic,null);Spacer(Modifier.width(8.dp));Text("Configurar shiftlight")}
                TextButton({onExpand(false);onReports()}){Icon(AppMaterialIcons.Description,null);Spacer(Modifier.width(8.dp));Text("Freeze frame e relatório para oficina")}
            }
        };return
    }
    FloatingActionButtonMenu(expanded=expanded,modifier=modifier.testTag("expressive_fab_menu"),button={ToggleFloatingActionButton(checked=expanded,onCheckedChange=onExpand,modifier=Modifier.semantics{contentDescription=AppText.text("Ações do painel")}){Icon(if(checkedProgress>.5f)AppMaterialIcons.Close else AppMaterialIcons.Add,null)}}) {
        FloatingActionButtonMenuItem(onClick={onExpand(false);onPanel()},icon={Icon(AppMaterialIcons.DashboardCustomize,null)},text={Text("Personalizar painel e alarmes")})
        FloatingActionButtonMenuItem(onClick={onExpand(false);onShift()},icon={Icon(AppMaterialIcons.Traffic,null)},text={Text("Configurar shiftlight")})
        FloatingActionButtonMenuItem(onClick={onExpand(false);onReports()},icon={Icon(AppMaterialIcons.Description,null)},text={Text("Freeze frame e relatório para oficina")})
    }
}
@Composable internal fun ExpressiveEditorBar(onCancel:()->Unit,onSave:()->Unit,enabled:Boolean) {
    if(LocalAppVisualStyle.current!="EXPRESSIVE"){
        AppSurface(Modifier.fillMaxWidth().testTag("expressive_editor_bar"),color=MaterialTheme.colorScheme.surfaceContainer){Row(Modifier.padding(12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){TextButton(onCancel,Modifier.weight(1f)){Text("Cancelar")};Button(onSave,Modifier.weight(1f),enabled){Icon(AppMaterialIcons.Check,null);Spacer(Modifier.width(8.dp));Text("Salvar")}}};return
    }
    BottomAppBar(modifier=Modifier.testTag("expressive_editor_bar"),actions={TextButton(onCancel){Text("Cancelar")}},floatingActionButton={ExtendedFloatingActionButton(onClick={if(enabled)onSave()},modifier=Modifier.semantics{if(!enabled)disabled()}){Icon(AppMaterialIcons.Check,null);Spacer(Modifier.width(8.dp));Text("Salvar")}})
}
@Composable internal fun ExpressiveConnectButton(enabled:Boolean,onClick:()->Unit) {
    if(LocalAppVisualStyle.current!="EXPRESSIVE"){Button(onClick,Modifier.fillMaxWidth().heightIn(min=56.dp).testTag("expressive_large_fab"),enabled){Icon(AppMaterialIcons.DirectionsCar,null);Spacer(Modifier.width(12.dp));Text("Conectar ao carro")};return}
    if(enabled)LargeExtendedFloatingActionButton(onClick,Modifier.fillMaxWidth().testTag("expressive_large_fab")){Icon(AppMaterialIcons.DirectionsCar,null);Spacer(Modifier.width(12.dp));Text("Conectar ao carro",style=MaterialTheme.typography.titleLarge)}
    else Button(onClick,enabled=false,modifier=Modifier.fillMaxWidth().heightIn(min=64.dp)){Text("Conectar ao carro")}
}
@Composable internal fun ExpressiveGraphActions(frozen:Boolean,onChoose:()->Unit,onFreeze:()->Unit) {
    if(LocalAppVisualStyle.current!="EXPRESSIVE"){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton(onChoose,Modifier.weight(1f)){Text("Escolher até 4")};FilledTonalButton(onFreeze,Modifier.weight(1f)){Text(if(frozen)"Retomar"else"Congelar")}};return
    }
    var expanded by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(true)}
    BoxWithConstraints {
    val vertical=maxWidth>=600.dp
    AppSurface(shape=RoundedCornerShape(28.dp),color=MaterialTheme.colorScheme.surfaceContainerHigh,modifier=Modifier.testTag(if(vertical)"expressive_vertical_toolbar"else"graph_tools")){
        val controls:@Composable ()->Unit={
            AppIconHint(if(expanded)"Recolher ferramentas"else"Expandir ferramentas"){
                AppHeaderButton({expanded=!expanded},false,Modifier.size(48.dp).testTag("graph_tools_toggle")){
                    Icon(if(expanded)AppMaterialIcons.ExpandLess else AppMaterialIcons.Tune,if(expanded)"Recolher ferramentas"else"Expandir ferramentas")
                }
            }
            AnimatedVisibility(expanded,
                enter=(if(vertical)expandVertically(FrenchExpressiveMotion.defaultSpatialSpec())else expandHorizontally(FrenchExpressiveMotion.defaultSpatialSpec()))+fadeIn(),
                exit=(if(vertical)shrinkVertically(FrenchExpressiveMotion.defaultSpatialSpec())else shrinkHorizontally(FrenchExpressiveMotion.defaultSpatialSpec()))+fadeOut()){
                if(vertical)AppIconHint("Escolher até 4 parâmetros"){
                    AppHeaderButton(onChoose,false,Modifier.size(48.dp).testTag("graph_tools_choose")){Icon(AppMaterialIcons.AddChart,"Escolher até 4")}
                }else TextButton(onChoose,Modifier.widthIn(max=160.dp).testTag("graph_tools_choose")){Text("Escolher até 4")}
            }
            // Pause/resume remains accessible even while the toolbar is collapsed.
            AppIconHint(if(frozen)"Retomar gráfico"else"Congelar gráfico"){
                AppHeaderButton(onFreeze,false,Modifier.size(48.dp).testTag("graph_tools_freeze")){Icon(if(frozen)AppMaterialIcons.PlayArrow else AppMaterialIcons.Pause,if(frozen)"Retomar"else"Congelar")}
            }
        }
        if(vertical)Column(Modifier.padding(6.dp),horizontalAlignment=Alignment.CenterHorizontally){controls()}
        else Row(Modifier.padding(6.dp),verticalAlignment=Alignment.CenterVertically){controls()}
    }
    }
}

@Composable internal fun ExpressiveReportAction(label:String,enabled:Boolean,onExport:()->Unit,onCompare:()->Unit,compareEnabled:Boolean=enabled) {
    var expanded by remember{mutableStateOf(false)}
    if(LocalAppVisualStyle.current!="EXPRESSIVE"){
        Row(Modifier.fillMaxWidth().testTag("expressive_split_button"),horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(onExport,Modifier.weight(1f),enabled){Icon(AppMaterialIcons.PictureAsPdf,null);Spacer(Modifier.width(8.dp));Text(label)};OutlinedButton(onCompare,enabled=compareEnabled){Text("Usar como antes")}};return
    }
    Box {
        SplitButtonLayout(modifier=Modifier.testTag("expressive_split_button"),leadingButton={SplitButtonDefaults.LeadingButton(onExport,enabled=enabled){Icon(AppMaterialIcons.PictureAsPdf,null);Spacer(Modifier.width(8.dp));Text(label)}},trailingButton={SplitButtonDefaults.TrailingButton({expanded=true},enabled=compareEnabled){Icon(AppMaterialIcons.ExpandMore,"Opções do relatório")}})
        DropdownMenu(expanded,{expanded=false}){DropdownMenuItem(text={Text("Usar como antes")},onClick={expanded=false;onCompare()})}
    }
}
@Composable internal fun ExpressiveExportProgress() {if(LocalAppVisualStyle.current=="EXPRESSIVE")CircularWavyProgressIndicator(modifier=Modifier.size(48.dp))else CircularProgressIndicator(Modifier.size(48.dp))}
