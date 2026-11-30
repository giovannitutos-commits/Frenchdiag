package br.com.frenchdiag.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import br.com.frenchdiag.data.*

@Composable fun TechnicalHelpDialog(profile:String,onDismiss:()->Unit) {
    val context=LocalContext.current
    val entries=remember(profile){TechnicalHelp.all(context).filter{it.profile==profile}}
    var query by remember{mutableStateOf("")}
    val results=remember(query,entries){entries.filter{(it.key+" "+AppText.text(it.text)).contains(query,true)}}
    ScreenDialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        AppSurface(Modifier.fillMaxSize().stableDrawingPadding()) {
            Column(Modifier.fillMaxSize().padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                SettingsBackHeader("Ajuda técnica · $profile",onDismiss)
                OutlinedTextField(query,{query=it},label={Text("Buscar parâmetro, função ou explicação")},modifier=Modifier.fillMaxWidth())
                Text("${results.size} entradas",style=MaterialTheme.typography.bodySmall)
                LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    itemsIndexed(results){_,entry->AppOutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            RawText(entry.key,style=MaterialTheme.typography.titleMedium)
                            Text(entry.text,style=MaterialTheme.typography.bodyMedium)
                        }
                    }}
                }
            }
        }
    }
}
