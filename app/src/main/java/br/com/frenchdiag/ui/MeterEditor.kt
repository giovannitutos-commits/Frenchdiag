@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package br.com.frenchdiag.ui

import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import br.com.frenchdiag.data.*

@Composable internal fun MeterSettingsEditor(state:DashboardState,onDismiss:()->Unit,onMeters:(MeterSettings)->Unit,onOpen:(()->Unit)?=null) {
    var all by rememberSaveable{mutableStateOf(state.meters)}
    val physical=landscapeWindow()
    var landscape by rememberSaveable{mutableStateOf(physical)}
    val holder=androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    holder.SaveableStateProvider(if(landscape)"settings-landscape"else"settings-portrait"){
      CompositionLocalProvider(LocalMeterOrientation324 provides landscape){MeterSettingsEditorContent324(state.copy(meters=all.forOrientation324(landscape)),onDismiss,{onMeters(all.withOrientation324(it,landscape))},onOpen,landscape,{draft,next->all=all.withOrientation324(draft,landscape);landscape=next},onCopy={local->val other=!landscape;val copied=local.copy(slots=local.slots.mapIndexed{i,slot->slot.withPlacement(slot.placement(i,local.slots.size,landscape),other)});all=all.withOrientation324(copied,other);holder.removeState(if(other)"settings-landscape"else"settings-portrait")})}
    }
}
@Composable internal fun MeterSettingsEditorContent324(state:DashboardState,onDismiss:()->Unit,onMeters:(MeterSettings)->Unit,onOpen:(()->Unit)?=null,editLandscape:Boolean=LocalMeterOrientation324.current ?: false,onOrientation:((MeterSettings,Boolean)->Unit)?=null,onCopy:((MeterSettings)->Unit)?=null) {
    var draft by rememberSaveable{mutableStateOf(state.meters)}
    var editing by rememberSaveable{mutableStateOf<Int?>(null)}
    var adding by rememberSaveable{mutableStateOf(false)}
    var addType by rememberSaveable{mutableStateOf<String?>(null)}
    ScreenDialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        ImmersiveWindow()
        AppSurface(Modifier.fillMaxSize().stableDrawingPadding()) {
            Column(Modifier.padding(12.dp)) {
                SettingsBackHeader("Personalizar medidores",onDismiss)
                if(onOrientation!=null)Row{FilterChip(!editLandscape,{onOrientation(draft,false)},label={Text("Retrato")},modifier=Modifier.testTag("meter_orientation_portrait"));Spacer(Modifier.width(8.dp));FilterChip(editLandscape,{onOrientation(draft,true)},label={Text("Paisagem")},modifier=Modifier.testTag("meter_orientation_landscape"))}
                Text(if(editLandscape)"Ajustando: Paisagem"else"Ajustando: Retrato",style=MaterialTheme.typography.labelMedium)
                if(onCopy!=null)TextButton({onCopy(draft)}){Text("Copiar este layout para a outra orientação")}
                Column(Modifier.weight(1f).expressiveVerticalScroll(),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    MeterLayoutFiles(draft){draft=it.forOrientation324(editLandscape)}
                    Text("Adicione até $MAX_METER_WIDGETS instrumentos. Na tela de medidores, use editar para arrastar e redimensionar. Retrato e paisagem guardam instrumentos, visuais e posições independentes.")
                    OutlinedButton(enabled=draft.slots.size<MAX_METER_WIDGETS,onClick={adding=true},modifier=Modifier.fillMaxWidth().testTag("add_meter_overview")){Text("Adicionar informação · ${draft.slots.size}/$MAX_METER_WIDGETS")}
                    OutlinedButton(onClick={draft=draft.copy(slots=draft.slots.map{if(it.style in listOf("text","lcd"))it else it.copy(style="sport")})},modifier=Modifier.fillMaxWidth().testTag("meter_sport_preset")){Text("Aplicar estilo esportivo da referência")}
                    Text("Esportivo: aro metálico, mostrador escuro, escala numerada e ponteiro. Ajuste cada leitura abaixo; a posição central fica maior em paisagem.")
                    draft.slots.forEachIndexed{i,slot->
                        AppOutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                Text("Instrumento ${i+1}",fontWeight=FontWeight.Bold)
                                Text(meterParameter(slot,state)?.let{parameterTitle(it,state)} ?: when(slot.parameter){"Revs"->"Rotação";"Coolant"->"Arrefecimento";"TurboPress"->"Turbo";else->slot.parameter})
                                Row {
                                    if(i>0)TextButton(onClick={draft=draft.freezePlacements().let{frozen->frozen.copy(slots=frozen.slots.toMutableList().apply{val previous=this[i-1];this[i-1]=this[i];this[i]=previous})}}){Text("Mover para trás")}
                                    if(i<draft.slots.lastIndex)TextButton(onClick={draft=draft.freezePlacements().let{frozen->frozen.copy(slots=frozen.slots.toMutableList().apply{val next=this[i+1];this[i+1]=this[i];this[i]=next})}}){Text("Trazer à frente")}
                                }
                                TextButton(onClick={draft=draft.freezePlacements().copy(slots=draft.freezePlacements().slots.filterIndexed{j,_->j!=i})}){Text("Remover instrumento")}
                                OutlinedButton(onClick={editing=i},modifier=Modifier.testTag("edit_meter_$i")){Text("Editar visual, escala e elementos")}
                            }
                        }
                    }
                    if(onOpen!=null)Button(onClick={onMeters(draft);onOpen()},enabled=MeterCodec.valid(draft),modifier=Modifier.fillMaxWidth().testTag("open_meters_fullscreen")){Text("Salvar e abrir manômetros em tela cheia")}
                    TextButton(onClick={draft=MeterSettings()}){Text("Restaurar medidores padrão")}
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End) {
                    TextButton(onClick=onDismiss){Text("Cancelar")}
                    Button(onClick={onMeters(draft)},enabled=MeterCodec.valid(draft),modifier=Modifier.testTag("save_meters")){Text("Salvar")}
                }
            }
        }
    }
    if(adding)AddMeterTypeDialog({adding=false}){type->adding=false;addType=type}
    addType?.let{type->MeterParameterPicker(state,{addType=null},allowText=type=="text"){parameter->
        if(draft.slots.size<MAX_METER_WIDGETS)draft=draft.freezePlacements().let{it.copy(slots=it.slots+newMeterSlot(parameter,type))}
        addType=null
    }}
    editing?.let{i->MeterSlotEditor(state,draft.slots[i],i,{editing=null}){next->draft=draft.copy(slots=draft.slots.toMutableList().apply{set(i,next)});editing=null}}
}

@Composable internal fun MeterSlotEditor(state:DashboardState,initial:MeterSlot,index:Int,onDismiss:()->Unit,onSave:(MeterSlot)->Unit) {
    if(initial.parameter==FREE_IMAGE_KEY){FreePanelImageEditor(initial,onDismiss,onSave);return}
    var config by remember(initial){mutableStateOf(initial)}
    val gridOptions = rememberExperience()
    val initialLandscape=LocalMeterOrientation324.current ?: (landscapeWindow())
    var editorTab by rememberSaveable{mutableIntStateOf(0)}
    val controlsScroll=rememberScrollState()
    LaunchedEffect(editorTab){controlsScroll.scrollTo(0)}
    val originalRange=meterRange(meterParameter(initial,state),initial,state)
    var low by rememberSaveable{mutableStateOf(meterEditNumber(originalRange.first))}
    var high by rememberSaveable{mutableStateOf(meterEditNumber(originalRange.second))}
    var customPoints by rememberSaveable{mutableStateOf(initial.scalePoints.isNotEmpty())}
    var pointTexts by rememberSaveable{mutableStateOf(meterScaleValues(initial,originalRange.first,originalRange.second).map{meterEditNumber(it)})}
    fun seeded(slot:MeterSlot):List<MeterColor> = if(slot.colors.isNotEmpty())slot.colors else if(slot.parameter in listOf("Revs","0C"))state.fullShift.zones.map{MeterColor(it.rpm.toDouble(),it.color)}else listOf(MeterColor(meterRange(meterParameter(slot,state),slot,state).first,"#00695C"))
    var bands by rememberSaveable{mutableStateOf(seeded(initial))}
    var starts by rememberSaveable{mutableStateOf(seeded(initial).map{meterEditNumber(it.start)})}
    var maximumColor by rememberSaveable{mutableStateOf(initial.maxColor ?: if(initial.parameter in listOf("Revs","0C"))state.fullShift.maxColor else "#C62828")}
    var vacuumReference by rememberSaveable{mutableStateOf(meterEditNumber(initial.vacuumReferenceMbar))}
    var pick by rememberSaveable{mutableStateOf(false)}
    var previewDemo by rememberSaveable{mutableStateOf(!state.connected)}
    var previewNow by remember{mutableLongStateOf(android.os.SystemClock.elapsedRealtime())}
    LaunchedEffect(Unit){while(true){previewNow=android.os.SystemClock.elapsedRealtime();kotlinx.coroutines.delay(200)}}
    val p=meterParameter(config,state)
    fun number(s:String)=s.replace(',','.').toDoubleOrNull()?.takeIf{it.isFinite()}
    val candidate=config.copy(scalePoints=if(customPoints)pointTexts.map{number(it) ?: Double.NaN}else emptyList(),vacuumReferenceMbar=number(vacuumReference) ?: Double.NaN,min=number(low) ?: Double.NaN,max=number(high) ?: Double.NaN,colors=bands.mapIndexed{i,b->b.copy(start=number(if(i==0)low else starts[i]) ?: Double.NaN)},maxColor=maximumColor)
    val valid=MeterCodec.valid(MeterSettings(List(3){candidate}))
                val previewSlot=if(valid)candidate else config.copy(scalePoints=emptyList(),min=originalRange.first,max=originalRange.second)
                    val previewRange=meterRange(meterParameter(previewSlot,state),previewSlot,state)
                    val previewTarget=(previewRange.first+previewRange.second)/2
                    val previewRaw=previewTarget+if(meterUsesRelativePressure(previewSlot))MeasurementUnits.pressure(meterAtmosphereMbar(state.copy(connected=true),previewNow,previewSlot.vacuumReferenceMbar).first,"mbar",meterParameter(previewSlot,state)?.unit ?: "mbar").first else 0.0
                    val previewParameter=meterParameter(previewSlot,state)?.label ?: previewSlot.parameter
                    val previewChannels=if(previewSlot.parameter==UNIFIED_ADVANCE_KEY)advanceCorrectionParameters(state).associate{it.label to Reading(previewRaw,previewRaw.toString(),previewNow)}else mapOf(previewParameter to Reading(previewRaw,previewRaw.toString(),previewNow))
                    val previewState=if(previewDemo)state.copy(connected=true,values=state.values+("0C" to previewRaw),rpmAt=previewNow,readings=state.readings+previewChannels)else state
                    val previewReading=meterPreviewReading(previewState,previewSlot,previewNow,android.os.SystemClock.elapsedRealtime()).let{reading->if(previewDemo)reading.copy(observedMin=reading.min,observedMax=reading.value,note=if(previewSlot.parameter==G_FORCE_KEY)"g_demo"else reading.note)else reading}
                    val previewColor=meterBandColor(previewSlot,previewReading.raw,meterRange(previewReading.parameter,previewSlot,state).second)?.let{hex->try{androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(hex))}catch(_:Exception){null}} ?: androidx.compose.ui.graphics.Color(0xFFC4EB84)

    @Composable fun PreviewPane(compact: Boolean){
                    Row(verticalAlignment=Alignment.CenterVertically){Text("Simular valores",Modifier.weight(1f));Switch(previewDemo,{previewDemo=it})}
                    Text(if(previewDemo)"Prévia · valores simulados"else"Prévia ao vivo",style=MaterialTheme.typography.titleMedium)
                    AppSurface(color=androidx.compose.ui.graphics.Color.Black,shape=androidx.compose.foundation.shape.RoundedCornerShape(20.dp),modifier=Modifier.fillMaxWidth().testTag("meter_live_preview")) {
                        Column(Modifier.padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally){
                            if(config.showTitle)Text(previewReading.title,color=androidx.compose.ui.graphics.Color.White,fontSize=config.titleSp.sp,lineHeight=(config.titleSp+4).sp)
                            MeterDial(previewReading,index,androidx.compose.ui.graphics.Color.White,previewColor,(if(compact)110*config.size else 164*config.size).dp,config.style,config)
                            if(config.showScale)Text("${formatMeterScale(previewReading.min,previewReading)} – ${formatMeterScale(previewReading.max,previewReading)} ${previewReading.unit}",color=androidx.compose.ui.graphics.Color.White)
                        }
                    }
    }
    @Composable fun ControlsPane(){
                    if(config.style in CONFIGURABLE_RADIAL_STYLES || config.style=="bar"){
                        Text("Como mostrar o valor",style=MaterialTheme.typography.titleMedium)
                        Text("Escolha o indicador do manômetro. A prévia acima mostra o resultado.",style=MaterialTheme.typography.bodySmall)
                        val selected=if(config.indicator!="auto")config.indicator else if(meterNeedleVisible(config) && meterFillVisible(config))"both"else if(meterNeedleVisible(config))"needle"else if(meterFillVisible(config))"fill"else"none"
                        listOf("needle" to "Ponteiro","fill" to "Barra","both" to "Ambos","none" to "Nenhum").chunked(2).forEach{row->
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){row.forEach{(key,title)->
                                FilterChip(selected==key,{config=config.copy(indicator=key)},label={Text(title)},modifier=Modifier.weight(1f).testTag("meter_indicator_$key"))
                            }}
                        }
                    }
                    if(config.style in listOf("race_hud","race_led","vertical"))MeterElementSwitch("Preencher a barra conforme o valor",meterFillVisible(config)){config=config.copy(indicator=if(it)"fill"else"none")}
                    if(meterFillVisible(config)){
                        Text("Espessura da barra · ${(config.thickness*100).toInt()}%",style=MaterialTheme.typography.titleSmall)
                        ExpressiveSlider(config.thickness,{config=config.copy(thickness=it)},valueRange=.5f..3f,modifier=Modifier.testTag("meter_bar_thickness"))
                        Text("Preenchimento sólido, sem caminho vazio. A prévia mostra a espessura escolhida.",style=MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider()
                    listOf(0 to "Visual",9 to "Textos",2 to "Escala",8 to "Elementos",1 to "Tamanhos",3 to "Cores",7 to "Imagem",4 to "Posição",5 to "Ícone",6 to "Mín/Máx").chunked(3).forEach{row->
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){row.forEach{(i,label)->
                            FilterChip(editorTab==i,{editorTab=i},label={Text(label,maxLines=1)},modifier=Modifier.weight(1f).testTag("meter_tab_$i"))
                        }}
                    }
                    if(editorTab==0){
                    Text(if(previewDemo)"A demonstração altera apenas esta prévia."else"Sem leitura atual, a prévia mostra —.",style=MaterialTheme.typography.bodySmall)
                    OutlinedTextField(config.label,{config=config.copy(label=it.take(80))},label={Text("Título personalizado")},singleLine=true,modifier=Modifier.fillMaxWidth())
                    OutlinedButton(onClick={pick=true},modifier=Modifier.fillMaxWidth().testTag("choose_meter_parameter")){Text("Leitura: "+(p?.let{parameterTitle(it,state)} ?: config.parameter))}
                    if(config.style=="custom"){
                        Text("Monte o fundo, o ponteiro e a frente com imagens do celular.",style=MaterialTheme.typography.bodySmall)
                        Button(onClick={editorTab=7},modifier=Modifier.fillMaxWidth().testTag("open_custom_layers")){Text("Montar camadas com minhas imagens")}
                    }
                    Text("Estilo do manômetro · exemplos",style=MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("meter_style_row"),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        METER_STYLES.forEach{(key,name)->
                            AppOutlinedCard(onClick={if(key=="g_force"){config=config.copy(parameter=G_FORCE_KEY,label="",style=key,min=0.0,max=1.0,colors=emptyList(),maxColor=null,scalePoints=emptyList(),showVacuum=false,valueSp=0,showUnit=true,showValue=true,showIcon=false);low="0";high="1";customPoints=false;bands=seeded(config);starts=bands.map{meterEditNumber(it.start)};maximumColor="#C62828"}else config=if(key=="custom")config.copy(style=key,indicator="needle",showFace=true,showRim=true,showTicks=false,showNumbers=false,showTrack=false,showIcon=false,showStatus=false)else config.copy(style=key)},modifier=Modifier.width(132.dp).testTag("meter_style_$key")) {
                                Column(Modifier.padding(8.dp),horizontalAlignment=Alignment.CenterHorizontally){MeterStyleThumbnail(previewReading,index+10,key);Text((if(config.style==key)"✓ "else"")+name,style=MaterialTheme.typography.labelMedium)}
                            }
                        }
                    }
                    }
                    if(editorTab==1){
                    Text("Tamanho do valor · ${if(config.valueSp==0)"Automático"else "${config.valueSp} sp"}")
                    ExpressiveSlider((if(config.valueSp==0)40 else config.valueSp).toFloat(),{config=config.copy(valueSp=it.toInt())},valueRange=12f..160f,modifier=Modifier.testTag("meter_value_size"))
                    TextButton(onClick={config=config.copy(valueSp=0)}){Text("Valor com tamanho automático")}
                    Text("Título · ${config.titleSp} sp")
                    ExpressiveSlider(config.titleSp.toFloat(),{config=config.copy(titleSp=it.toInt())},valueRange=8f..32f)
                    Text("Unidade · ${config.unitSp} sp")
                    ExpressiveSlider(config.unitSp.toFloat(),{config=config.copy(unitSp=it.toInt())},valueRange=8f..32f)
                    if(!meterFillVisible(config)){
                        Text("Espessura do ponteiro · ${(config.thickness*100).toInt()}%")
                        ExpressiveSlider(config.thickness,{config=config.copy(thickness=it)},valueRange=.5f..3f)
                    }


                    Text("Use a aba Posição ou arraste o canto do instrumento para alterar suas dimensões.",style=MaterialTheme.typography.bodySmall)
                    }
                    if(editorTab==2){

                    if(config.parameter==G_FORCE_KEY)Text("Força G usa os sensores do celular, sem consultar a ECU. Zere com o veículo parado e mantenha o telefone fixo. A escala máxima define o alcance do gráfico. Sem sensor de aceleração linear, a leitura filtrada é estimada e pode variar em acelerações prolongadas.",style=MaterialTheme.typography.bodySmall)
                    if(config.parameter==UNIFIED_ADVANCE_KEY)Text("Mostra o maior positivo quando houver. Sem positivos, mostra o mais negativo; todos zerados resultam em 0. Todos os canais precisam estar atualizados; se faltar uma leitura, mostra —.",style=MaterialTheme.typography.bodySmall)
                    Text(if(meterUsesRelativePressure(config))"A pressão atmosférica é descontada automaticamente. Escala e cores usam o valor já descontado, em ${p?.unit.orEmpty().ifBlank{"unidades da ECU"}}."else "Escala e limites em ${p?.unit.orEmpty().ifBlank{"unidades da ECU"}}. A unidade de exibição acompanha as preferências do app.",style=MaterialTheme.typography.bodySmall)
                    if(meterSupportsVacuum(config.parameter)){
                        Row(verticalAlignment=Alignment.CenterVertically){
                            Text("Mostrar vácuo",Modifier.weight(1f))
                            Switch(config.showVacuum,{enabled->
                                customPoints=false;config=config.copy(showVacuum=enabled,min=null,max=null,colors=emptyList(),scalePoints=emptyList())
                                val range=meterRange(p,config,state);low=meterEditNumber(range.first);high=meterEditNumber(range.second)
                                bands=seeded(config);starts=bands.map{meterEditNumber(it.start)}
                            },modifier=Modifier.testTag("meter_show_vacuum"))
                        }
                        Text("Ao alternar, a escala é redefinida. O valor relativo desconta a pressão atmosférica. Vácuo aparece somente se o sensor medir pressão abaixo da atmosfera.",style=MaterialTheme.typography.bodySmall)
                        if(config.showVacuum && meterIsBoostPressure(config.parameter))Text("Usa a pressão real do coletor quando disponível, para mostrar turbo e vácuo no mesmo instrumento.",style=MaterialTheme.typography.bodySmall)
                        if(config.showVacuum)OutlinedTextField(vacuumReference,{vacuumReference=it},label={Text("Referência sem leitura atmosférica (mbar)")},supportingText={Text("Usa a pressão atmosférica atual da ECU quando disponível; caso contrário, esta referência.")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),modifier=Modifier.fillMaxWidth().testTag("meter_vacuum_reference"))
                    }
                    Text("Tamanho dos números da escala · ${(config.scaleSize*100).toInt()}%")
                    ExpressiveSlider(config.scaleSize,{config=config.copy(scaleSize=it)},valueRange=.5f..2f)
                    OutlinedTextField(low,{low=it},label={Text("Mínimo da escala")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),modifier=Modifier.fillMaxWidth().testTag("meter_min"))
                    OutlinedTextField(high,{high=it},label={Text("Máximo da escala")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),modifier=Modifier.fillMaxWidth().testTag("meter_max"))
                    Text("Marcações principais · ${config.pointCount}",style=MaterialTheme.typography.titleMedium)
                    Text("Inclui os valores inicial e final. Exemplo: 6 pontos entre 0 e 100 geram 0, 20, 40, 60, 80 e 100.",style=MaterialTheme.typography.bodySmall)
                    Slider(config.pointCount.toFloat(),{v->val count=v.toInt();config=config.copy(pointCount=count);if(customPoints){val l=number(low) ?: originalRange.first;val h=number(high) ?: originalRange.second;pointTexts=List(count){meterEditNumber(l+(h-l)*it/(count-1))}}},valueRange=2f..25f,steps=22,modifier=Modifier.testTag("meter_point_count"))
                    MeterElementSwitch("Definir o valor de cada ponto",customPoints){enabled->customPoints=enabled;if(enabled){val l=number(low) ?: originalRange.first;val h=number(high) ?: originalRange.second;pointTexts=List(config.pointCount){meterEditNumber(l+(h-l)*it/(config.pointCount-1))}}}
                    if(customPoints){
                        Text("Digite valores em ordem crescente, dentro do mínimo e máximo. As posições acompanham os valores reais.",style=MaterialTheme.typography.bodySmall)
                        pointTexts.forEachIndexed{i,text->OutlinedTextField(text,{value->pointTexts=pointTexts.toMutableList().apply{set(i,value)}},label={Text("Ponto ${i+1}")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),modifier=Modifier.fillMaxWidth().testTag("meter_scale_point_$i"))}
                    }
                    Text("Traços menores entre os pontos · ${config.minorTicks}")
                    Slider(config.minorTicks.toFloat(),{config=config.copy(minorTicks=it.toInt())},valueRange=0f..10f,steps=9,modifier=Modifier.testTag("meter_minor_ticks"))
                    if(config.style in listOf("segments","race_tacho","race_hud","race_led","vertical")){
                        Text("Quantidade de segmentos da barra · ${config.segmentCount}")
                        Slider(config.segmentCount.toFloat(),{config=config.copy(segmentCount=it.toInt())},valueRange=2f..100f,steps=97,modifier=Modifier.testTag("meter_segment_count"))
                    }

                    }
                    if(editorTab==8){
                        Text("O que aparece no manômetro",style=MaterialTheme.typography.titleMedium)
                        Text("Desative qualquer elemento para montar um mostrador mais limpo.",style=MaterialTheme.typography.bodySmall)
                        MeterElementSwitch("Valor da leitura",config.showValue){config=config.copy(showValue=it)}
                        MeterElementSwitch("Título",config.showTitle){config=config.copy(showTitle=it)}
                        MeterElementSwitch("Unidade",config.showUnit){config=config.copy(showUnit=it)}
                        MeterElementSwitch("Ícone do parâmetro",config.showIcon){config=config.copy(showIcon=it)}
                        MeterElementSwitch("Mínimo e máximo registrados",config.showExtrema){config=config.copy(showExtrema=it)}
                        if(config.style in CONFIGURABLE_RADIAL_STYLES){
                        MeterElementSwitch("Números da escala",config.showNumbers){config=config.copy(showNumbers=it)}
                        MeterElementSwitch("Traços da escala",config.showTicks){config=config.copy(showTicks=it)}

                        MeterElementSwitch(if(config.style=="custom")"Imagem de fundo"else"Fundo do mostrador",config.showFace){config=config.copy(showFace=it)}
                        MeterElementSwitch(if(config.style=="custom")"Imagem da frente"else"Aro externo",config.showRim){config=config.copy(showRim=it)}
                        if(config.style=="torque_rs")MeterElementSwitch("Logo RS",config.showThemeLogo){config=config.copy(showThemeLogo=it)}
                        MeterElementSwitch("Aviso sem leitura",config.showStatus){config=config.copy(showStatus=it)}
                        }
                        MeterElementSwitch("Limites abaixo do manômetro",config.showScale){config=config.copy(showScale=it)}
                        MeterElementSwitch("Idade da leitura",config.showAge){config=config.copy(showAge=it)}
                    }
                    if(editorTab==3){
                    Text("Cada cor começa no valor indicado e segue até a próxima faixa. Use valores crescentes dentro da escala.",style=MaterialTheme.typography.bodySmall)
                    bands.forEachIndexed{i,b->
                        AppOutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment=Alignment.CenterVertically){Text("Faixa ${i+1}",Modifier.weight(1f),fontWeight=FontWeight.Bold);if(i>0)TextButton(onClick={bands=bands.filterIndexed{j,_->j!=i};starts=starts.filterIndexed{j,_->j!=i}}){Text("Excluir")}}
                                OutlinedTextField(if(i==0)low else starts[i],{value->starts=starts.toMutableList().apply{set(i,value)}},enabled=i!=0,label={Text("A partir de")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true,modifier=Modifier.fillMaxWidth().testTag("meter_start_$i"))
                                ColorChoice("Cor · #RRGGBB",b.color){hex->bands=bands.toMutableList().apply{set(i,b.copy(color=hex))}}
                            }
                        }
                    }
                    OutlinedButton(onClick={bands=bands+MeterColor(0.0,"#1565C0");starts=starts+""},enabled=bands.size<8){Text("Adicionar faixa")}
                    ColorChoice("Cor no máximo da escala",maximumColor){maximumColor=it}
                    }
                    if(editorTab==4){
                        var landscapePosition by rememberSaveable{mutableStateOf(initialLandscape)}
                        if(LocalMeterOrientation324.current==null)Row{ExpressiveFilterChip(!landscapePosition,{landscapePosition=false},label={Text("Retrato")});Spacer(Modifier.width(8.dp));ExpressiveFilterChip(landscapePosition,{landscapePosition=true},label={Text("Paisagem")})}else Text(if(initialLandscape)"Posição no layout Paisagem"else"Posição no layout Retrato")
                        val place=config.placement(index,state.meters.slots.size,landscapePosition)
                        fun boardPosition(candidate: MeterPlacement): MeterPlacement =
                            if (gridOptions.grid) snapMeter(candidate, emptyList(), gridOptions.gridPercent / 100f, .018f) else candidate
                        Text("Horizontal · ${(place.x*100).toInt()}%")
                        ExpressiveSlider(place.x,{config=config.withPlacement(place.copy(x=boardPosition(place.copy(x=it)).x),landscapePosition)},startIcon=AppMaterialIcons.OpenWith,valueRange=0f..1f)
                        Text("Vertical · ${(place.y*100).toInt()}%")
                        ExpressiveSlider(place.y,{config=config.withPlacement(place.copy(y=boardPosition(place.copy(y=it)).y),landscapePosition)},startIcon=AppMaterialIcons.OpenWith,valueRange=0f..1f)
                        Text("Largura · ${(place.width*100).toInt()}%")
                        ExpressiveSlider(place.width,{config=config.withPlacement(place.copy(width=it),landscapePosition)},valueRange=.1f..1f)
                        Text("Altura · ${(place.height*100).toInt()}%")
                        ExpressiveSlider(place.height,{config=config.withPlacement(place.copy(height=it),landscapePosition)},valueRange=.07f..1f)
                        if(LocalMeterOrientation324.current==null)OutlinedButton(onClick={config=config.withPlacement(place,!landscapePosition)}){Text("Copiar para a outra orientação")}
                    }
                    if(editorTab==5){
                        Row(verticalAlignment=Alignment.CenterVertically){Text("Mostrar ícone do parâmetro",Modifier.weight(1f));Switch(config.showIcon,{config=config.copy(showIcon=it)},modifier=Modifier.testTag("meter_icon_toggle"))}
                        Text("O símbolo acompanha o parâmetro. A posição é relativa ao mostrador.",style=MaterialTheme.typography.bodySmall)
                        if(config.showIcon){
                            Text("Ícone horizontal · ${(config.iconX*100).toInt()}%")
                            ExpressiveSlider(config.iconX,{config=config.copy(iconX=gridOptions.meterGridPosition(it))},startIcon=AppMaterialIcons.OpenWith,valueRange=0f..1f,modifier=Modifier.testTag("meter_icon_x"))
                            Text("Ícone vertical · ${(config.iconY*100).toInt()}%")
                            ExpressiveSlider(config.iconY,{config=config.copy(iconY=gridOptions.meterGridPosition(it))},startIcon=AppMaterialIcons.OpenWith,valueRange=0f..1f,modifier=Modifier.testTag("meter_icon_y"))
                            Text("Tamanho do ícone · ${(config.iconScale*100).toInt()}%")
                            ExpressiveSlider(config.iconScale,{config=config.copy(iconScale=it)},valueRange=.6f..2f,modifier=Modifier.testTag("meter_icon_size"))
                            OutlinedButton(onClick={config=config.copy(iconX=.5f,iconY=.18f,iconScale=1f)}){Text("Centralizar ícone no topo")}
                        }
                    }
                    if(editorTab==7){if(config.style=="custom")MeterCustomControls(config){config=it}else MeterImageControls(config){config=it}}
                    if(editorTab==9)MeterTextPositionControls(config){config=it}
                    if(editorTab==6){
                        Row(verticalAlignment=Alignment.CenterVertically){Text("Mostrar mínimo e máximo",Modifier.weight(1f));Switch(config.showExtrema,{config=config.copy(showExtrema=it)},modifier=Modifier.testTag("meter_extrema_toggle"))}
                        Text("Aplique e volte à edição do painel. Arraste diretamente Mín e Máx para qualquer lugar, inclusive fora do mostrador, e salve o layout. Retrato e paisagem guardam posições separadas.",style=MaterialTheme.typography.bodySmall)
                        if(config.showExtrema){
                            Text("Tamanho do texto · ${config.extremaSp} sp")
                            ExpressiveSlider(config.extremaSp.toFloat(),{config=config.copy(extremaSp=it.toInt())},valueRange=8f..24f,modifier=Modifier.testTag("meter_extrema_size"))
                            OutlinedButton(onClick={config=config.copy(minPortrait=null,maxPortrait=null,minLandscape=null,maxLandscape=null,minX=0f,maxX=1f,minY=.94f,maxY=.94f)}){Text("Voltar os extremos ao manômetro")}
                        }
                    }

                    TextButton(onClick={customPoints=false;config=MeterSlot(config.parameter,style=if(config.parameter==G_FORCE_KEY)"g_force"else "arc");val range=meterRange(p,config,state);low=meterEditNumber(range.first);high=meterEditNumber(range.second);bands=seeded(config);starts=bands.map{meterEditNumber(it.start)};maximumColor=if(config.parameter in listOf("Revs","0C"))state.fullShift.maxColor else "#C62828"}){Text("Redefinir somente este manômetro")}
                    if(!valid)Text("Confira os limites da escala, os pontos em ordem crescente e as faixas de cores.",color=MaterialTheme.colorScheme.error)
    }
    ScreenDialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        val initialFocus=remember{androidx.compose.ui.focus.FocusRequester()}
        LaunchedEffect(Unit){withFrameNanos{ };initialFocus.requestFocus();controlsScroll.scrollTo(0)}
        ImmersiveWindow()
        AppSurface(Modifier.fillMaxSize().stableDrawingPadding()) {
            Column(Modifier.fillMaxSize().padding(12.dp).focusRequester(initialFocus).focusable()) {
                SettingsBackHeader("Medidor ${index+1}",onDismiss)
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                    val compactPreview = maxWidth > maxHeight || maxHeight < 360.dp
                    Column(
                        Modifier.fillMaxSize()
                            .expressiveScrollbar(controlsScroll)
                            .verticalScroll(controlsScroll)
                            .testTag("meter_controls_scroll"),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(Modifier.fillMaxWidth().testTag("meter_preview_scroll")) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PreviewPane(compactPreview)
                            }
                        }
                        ControlsPane()
                    }
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End){TextButton(onClick=onDismiss){Text("Cancelar")};Button(onClick={onSave(candidate)},enabled=valid,modifier=Modifier.testTag("save_meter_slot")){Text("Aplicar")}}
            }
        }
    }
    if(pick)MeterParameterPicker(state,{pick=false},allowText=config.style in listOf("text","lcd")){chosen->
        customPoints=false;config=config.copy(parameter=chosen.label,style=if(chosen.label==G_FORCE_KEY)"g_force"else if(config.style=="g_force")"arc"else config.style,min=null,max=null,colors=emptyList(),maxColor=null,showVacuum=false,scalePoints=emptyList())
        val range=meterRange(chosen,config,state);low=meterEditNumber(range.first);high=meterEditNumber(range.second)
        bands=seeded(config);starts=bands.map{meterEditNumber(it.start)};maximumColor=if(chosen.label in listOf("Revs","0C"))state.fullShift.maxColor else "#C62828";pick=false
    }
}

@Composable internal fun MeterParameterPicker(state:DashboardState,onDismiss:()->Unit,allowText:Boolean=false,onPick:(PsaParam)->Unit) {
    var query by rememberSaveable{mutableStateOf("")}
    val options=((if(allowText)METER_INFO_PARAMETERS else emptyList())+syntheticMeterParameters(state)+panelParameters(state)).filter{allowText || meterSelectable(it)}.filter{query.isBlank() || parameterTitle(it,state).contains(query,true) || it.label.contains(query,true)}
    ScreenDialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        ImmersiveWindow()
        AppSurface(Modifier.fillMaxSize().stableDrawingPadding()) {
            Column(Modifier.padding(12.dp)) {
                SettingsBackHeader("Escolher parâmetro",onDismiss)
                OutlinedTextField(query,{query=it},label={Text("Buscar parâmetro")},singleLine=true,modifier=Modifier.fillMaxWidth().testTag("meter_search"))
                LazyColumn(Modifier.weight(1f)) {
                    if(options.isEmpty())item{Text("Nenhum parâmetro numérico disponível.",Modifier.padding(12.dp))}
                    items(options,key={it.label}){p->Column(Modifier.fillMaxWidth().clickable{onPick(p)}.padding(16.dp).testTag("meter_pick_${p.label}")){Text(parameterTitle(p,state));Text(p.unit,style=MaterialTheme.typography.bodySmall)}}
                }
                TextButton(onClick=onDismiss,modifier=Modifier.align(Alignment.End)){Text("Cancelar")}
            }
        }
    }
}
private fun meterEditNumber(value:Double)=java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString().replace('.',',')

@Composable private fun MeterStyleThumbnail(live:InstrumentReading,index:Int,style:String){
    val example=remember(live.key,live.title,live.min,live.max,live.unit){val value=(live.min+live.max)/2;live.copy(value=value,raw=value,text=formatMeterScale(value,live),ageSeconds=0,delayed=false,observedMin=live.min,observedMax=value)}
    val shown=if(style=="g_force")InstrumentReading(G_FORCE_KEY,"Força G",.43,"0,43","g",0.0,1.0,.43,G_FORCE_PARAMETER,note="g_demo")else if(live.key==G_FORCE_KEY)example.copy(note="g_demo")else example
    val slot=remember(shown.key,style){MeterSlot(shown.key,style=style,valueSp=16)}
    MeterDial(shown,index,MaterialTheme.colorScheme.onSurface,MaterialTheme.colorScheme.primary,76.dp,style,slot)
}

@Composable internal fun MeterElementSwitch(title:String,checked:Boolean,onChange:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(title,Modifier.weight(1f));Switch(checked,onChange,modifier=Modifier.testTag("meter_toggle_$title"))}
}
