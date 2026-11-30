package br.com.frenchdiag.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import java.io.File
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.data.*
import kotlinx.coroutines.*

internal typealias LayoutFileAction=(List<String>,Map<String,String>,PanelConfig)->Unit
internal val LocalLayoutFiles=staticCompositionLocalOf<LayoutFileAction?>{null}
@Composable internal fun LayoutFilesDialog(model:DashboardModel,state:DashboardState,onDismiss:()->Unit) {
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    var exportPath by rememberSaveable{mutableStateOf<String?>(null)}
    var backupPreview by remember{mutableStateOf<PersonalizationBackup?>(null)}
    var preview by remember{mutableStateOf<SavedLayout?>(null)}
    var notice by remember{mutableStateOf<String?>(null)}
    var busy by remember{mutableStateOf(false)}
    val save=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->
        val path=exportPath;exportPath=null
        if(uri==null){path?.let{File(it).delete()}}
        else if(path!=null)scope.launch{busy=true;try{
            withContext(Dispatchers.IO){val bytes=File(path).readBytes();require(bytes.size<=PersonalizationBackupCodec.MAX_BYTES);val out=context.contentResolver.openOutputStream(uri,"wt") ?: error("Arquivo indisponível.");out.use{it.write(bytes)}}
            notice="Arquivo salvo no local escolhido. Se escolheu o Drive, a sincronização é gerenciada pelo Google Drive."
        }catch(e:CancellationException){throw e}catch(_:Exception){notice="Não foi possível salvar o arquivo."}finally{File(path).delete();busy=false}}
    }
    val load=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)scope.launch{busy=true;try{
            preview=withContext(Dispatchers.IO){val input=context.contentResolver.openInputStream(uri) ?: error("Arquivo indisponível.");input.use(LayoutFileCodec::read)}
            notice=null
        }catch(e:CancellationException){throw e}catch(_:Exception){notice="Arquivo de layout inválido ou incompatível. Use um arquivo .fdlayout salvo pelo FrenchDiag."}finally{busy=false}}
    }
    val restoreBackup=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)scope.launch{busy=true;try{
            backupPreview=withContext(Dispatchers.IO){val input=context.contentResolver.openInputStream(uri) ?: error("Arquivo indisponível.");input.use(PersonalizationBackupCodec::read)}
            notice=null
        }catch(e:CancellationException){throw e}catch(_:Exception){notice="Backup inválido ou incompatível. Selecione um arquivo .fdbackup do FrenchDiag."}finally{busy=false}}
    }
    StableModal(onDismiss=onDismiss,title="Salvar/carregar layout"){
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp).testTag("layout_files"),verticalArrangement=Arrangement.spacedBy(14.dp)){
            Text("ECU: ${state.activeProfile?.name ?: state.selectedProfile}")
            Text("Guarda parâmetros, ordem, formatos, tamanhos, colunas de retrato e paisagem, unidades, alarmes, manômetros e aparência. Não inclui conexão, dados pessoais ou registros.")
            Button(enabled=!busy && exportPath==null,onClick={val snapshot=model.savedLayout();val text=LayoutFileCodec.encode(snapshot);scope.launch{busy=true;try{
                val file=withContext(Dispatchers.IO){val bytes=text.toByteArray(Charsets.UTF_8);require(bytes.size<=LayoutFileCodec.MAX_BYTES);File.createTempFile("fd-layout-",".json",context.cacheDir).apply{writeBytes(bytes)}}
                exportPath=file.absolutePath;save.launch("FrenchDiag-${snapshot.profile}.fdlayout")
            }catch(e:CancellationException){throw e}catch(_:Exception){exportPath?.let{File(it).delete()};exportPath=null;notice="Não foi possível preparar o arquivo de layout."}finally{busy=false}}},modifier=Modifier.fillMaxWidth().testTag("export_layout")){Text("Salvar layout em arquivo")}
            OutlinedButton(enabled=!busy && exportPath==null,onClick={load.launch(arrayOf("application/json","application/octet-stream","*/*"))},modifier=Modifier.fillMaxWidth().testTag("import_layout")){Text("Carregar layout de arquivo")}
            HorizontalDivider()
            Text("Backup no Google Drive",style=MaterialTheme.typography.titleLarge)
            Text("Salva a personalização de todas as ECUs configuradas: painéis, manômetros, escalas, cores, alarmes, shiftlight, aparência e unidades. Não inclui viagens, sessões, relatórios, conexão ou códigos de liberação. Sons externos precisam ser selecionados novamente.")
            Text("No seletor que abrir, toque no menu lateral e escolha Google Drive e a conta desejada. É necessário ter o Drive instalado e conectado. O backup é manual; aguarde a sincronização no Drive.",style=MaterialTheme.typography.bodySmall)
            Button(enabled=!busy && exportPath==null,onClick={scope.launch{busy=true;try{
                val snapshot=model.personalizationBackup()
                val file=withContext(Dispatchers.IO){val bytes=PersonalizationBackupCodec.encode(snapshot).toByteArray(Charsets.UTF_8);File.createTempFile("fd-backup-",".json",context.cacheDir).apply{writeBytes(bytes)}}
                exportPath=file.absolutePath
                save.launch("FrenchDiag-${java.text.SimpleDateFormat("yyyyMMdd-HHmmss",java.util.Locale.ROOT).format(java.util.Date(snapshot.createdAt))}.fdbackup")
            }catch(e:CancellationException){throw e}catch(_:Exception){exportPath?.let{File(it).delete()};exportPath=null;notice="Não foi possível preparar o backup."}finally{busy=false}}},modifier=Modifier.fillMaxWidth().testTag("export_drive_backup")){Text("Fazer backup no Google Drive")}
            OutlinedButton(enabled=!busy && exportPath==null,onClick={try{restoreBackup.launch(arrayOf("application/json","application/octet-stream","*/*"))}catch(_:android.content.ActivityNotFoundException){notice="Seletor de arquivos indisponível neste aparelho."}},modifier=Modifier.fillMaxWidth().testTag("restore_drive_backup")){Text("Restaurar backup do Google Drive")}
            Text("Formato próprio .fdlayout. Use arquivos exportados pelo FrenchDiag para carregar layouts. Sons personalizados devem ser selecionados novamente no layout carregado.",style=MaterialTheme.typography.bodySmall)
            if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
            notice?.let{Text(it,modifier=Modifier.testTag("layout_file_notice"))}
        }
    }
    backupPreview?.let{backup->
        AlertDialog(onDismissRequest={backupPreview=null},title={Text("Restaurar personalização?")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text("${backup.layouts.size} ECU(s) · ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(backup.createdAt))}")
            Text(backup.layouts.joinToString(", "){it.profile})
            Text("Substitui a personalização das ECUs incluídas e a aparência geral. Os demais layouts e registros são preservados.")
        }},confirmButton={TextButton(enabled=!busy,onClick={try{model.restorePersonalizationBackup(backup);backupPreview=null;notice="Personalização restaurada."}catch(e:Exception){notice=e.message ?: "Não foi possível restaurar o backup.";backupPreview=null}}){Text("Restaurar")}},dismissButton={TextButton(onClick={backupPreview=null}){Text("Cancelar")}})
    }
    preview?.let{layout->
        val matches=layout.profile==(state.activeProfile?.name ?: state.selectedProfile)
        AlertDialog(onDismissRequest={preview=null},title={Text("Carregar este layout?")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text("${layout.profile} · ${layout.pinned.size} parâmetros\nRetrato: ${layout.panel.columns} colunas · Paisagem: ${layout.panel.landscape?.columns ?: layout.panel.columns} colunas")
            Text(if(matches)"Substitui a personalização atual, incluindo os limites dos alarmes. A conexão com o veículo permanece inalterada."else"Selecione a ECU ${layout.profile} antes de carregar este arquivo.")
        }},confirmButton={TextButton(enabled=matches,onClick={try{model.applySavedLayout(layout);preview=null;notice="Layout carregado."}catch(e:Exception){preview=null;notice=e.message ?: "Não foi possível carregar o layout."}}){Text("Carregar")}},dismissButton={TextButton(onClick={preview=null}){Text("Cancelar")}})
    }
}
