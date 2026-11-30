@file:OptIn(ExperimentalMaterial3Api::class)
package br.com.frenchdiag.ui

import androidx.compose.ui.platform.testTag

import android.Manifest
import android.content.pm.PackageManager
import android.webkit.WebView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.DialogProperties
import br.com.frenchdiag.data.*
import kotlinx.coroutines.launch
import java.io.File

@Composable fun TripsDialog(model:DashboardModel,s:DashboardState,onDismiss:()->Unit,share:(File,String)->Unit) {
    var gps by remember{mutableStateOf(false)}
    val calibrationBaseFactor=remember{s.fuelFactor}
    var calibrationSaved by remember{mutableStateOf(false)}
    var actualLiters by remember{mutableStateOf("")}
    var estimatedLiters by remember{mutableStateOf("")}
    var viewed by remember{mutableStateOf<Trip?>(null)}
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){grants->gps=grants[Manifest.permission.ACCESS_FINE_LOCATION]==true || grants[Manifest.permission.ACCESS_COARSE_LOCATION]==true}
    ScreenDialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        AppSurface(Modifier.fillMaxSize().stableDrawingPadding()) {
            Column(Modifier.fillMaxSize().testTag("trips_scroll").verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                SettingsBackHeader("Viagens e consumo",onDismiss)
                Text("A viagem termina ao desconectar ou sair do app. Até 100 viagens ficam salvas neste aparelho. Distância usa a velocidade da ECU; GPS é opcional para desenhar o percurso.",style=MaterialTheme.typography.bodySmall)
                Row {Text("Registrar percurso com GPS",Modifier.weight(1f));Switch(gps,{on->if(on && ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED && ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED)permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION))else gps=on},enabled=s.currentTrip==null)}
                if(gps)Text("GPS só é usado durante a viagem. O mapa precisa de internet e consulta os servidores do OpenStreetMap.",style=MaterialTheme.typography.bodySmall)
                if(s.currentTrip==null)Button(onClick={model.startTrip(gps)},enabled=s.connected,modifier=Modifier.fillMaxWidth()){Text("Iniciar viagem")}
                else {TripSummary(s.currentTrip,s.km);Button(onClick={model.finishTrip()},modifier=Modifier.fillMaxWidth()){Text("Encerrar viagem")}}
                Text("Calibração do consumo",style=MaterialTheme.typography.titleMedium)
                Text("Informe os litros abastecidos e a soma dos litros estimados pelo app no mesmo intervalo, entre dois abastecimentos completos. O fator será calculado automaticamente e valerá nas próximas viagens.",style=MaterialTheme.typography.bodySmall)
                OutlinedTextField(actualLiters,{actualLiters=it},label={Text("Litros abastecidos na bomba")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true,modifier=Modifier.fillMaxWidth())
                OutlinedTextField(estimatedLiters,{estimatedLiters=it},label={Text("Litros estimados pelo app no mesmo período")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true,modifier=Modifier.fillMaxWidth())
                val actual=actualLiters.replace(',','.').toDoubleOrNull()
                val estimated=estimatedLiters.replace(',','.').toDoubleOrNull()
                val calibrated=if(actual!=null && actual.isFinite() && actual>0 && estimated!=null && estimated.isFinite() && estimated>0)calibrationBaseFactor*actual/estimated else null
                OutlinedButton(onClick={model.setFuelFactor(calibrated!!);actualLiters="";estimatedLiters="";calibrationSaved=true},enabled=calibrated?.let{it.isFinite() && it in .5..2.0}==true){Text("Calcular e salvar calibração")}
                if(calibrationSaved)Text("Calibração salva para as próximas viagens.")
                Text("Fator atual: ${"%.3f".format(s.fuelFactor)}. Sem leitura de vazão l/h da ECU, o consumo permanece indisponível.",style=MaterialTheme.typography.bodySmall)
                Text("Viagens salvas",style=MaterialTheme.typography.titleMedium)
                s.trips.forEach{trip->AppOutlinedCard(Modifier.fillMaxWidth()) {Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text(java.util.Date(trip.started).toString());Text(trip.profile,style=MaterialTheme.typography.bodySmall);TripSummary(trip,s.km)
                    Text("Litros estimados: ${"%.2f".format(trip.liters)} l",style=MaterialTheme.typography.bodySmall)
                    Text(trip.reason,style=MaterialTheme.typography.labelSmall)
                    TextButton(onClick={viewed=trip},enabled=trip.route.isNotEmpty()){Text("Ver percurso no mapa")}
                    TextButton(onClick={scope.launch{try{share(model.exportTrip(trip),"application/gpx+xml")}catch(e:Exception){model.error(e.message ?: "Falha ao exportar percurso.")}}},enabled=trip.route.isNotEmpty()){Text("Exportar percurso GPX")}
                }}}
                if(s.trips.isEmpty())Text("Nenhuma viagem salva.")
            }
        }
    }
    viewed?.let{trip->RouteDialog(trip){viewed=null}}
}
@Composable private fun TripSummary(t:Trip,km:Boolean) {
    Text("${"%.2f".format(t.km*if(km)1.0 else .621371192)} ${if(km)"km"else"mi"} medidos • ${t.observedMs/60000} min")
    Text("Consumo estimado: ${t.consumption?.let{if(km)"%.1f l/100 km".format(it)else if(it>0)"%.1f mpg (US)".format(235.214583/it)else"—"} ?: "indisponível"}")
    Text("Cobertura: velocidade ${if(t.observedMs>0)t.distanceMs*100/t.observedMs else 0}% • combustível ${if(t.observedMs>0)t.fuelMs*100/t.observedMs else 0}% • fator ${"%.2f".format(t.factor)}",style=MaterialTheme.typography.bodySmall)
}
@Composable private fun RouteDialog(t:Trip,onDismiss:()->Unit) {
    val context=LocalContext.current
    val html=remember(t.id){
        val js=context.assets.open("map/leaflet.js").bufferedReader().use{it.readText()};val css=context.assets.open("map/leaflet.css").bufferedReader().use{it.readText()}
        val points=t.route.filter{it.lat.isFinite() && it.lon.isFinite() && it.lat in -90.0..90.0 && it.lon in -180.0..180.0}.joinToString(","){"[${it.lat},${it.lon}]"}
        """<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1"><style>$css html,body,#map{height:100%;margin:0;background:#1c201b}</style></head><body><div id="map"></div><script>$js</script><script>var map=L.map('map');L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,attribution:'© OpenStreetMap contributors'}).addTo(map);var points=[$points];if(points.length){var path=L.polyline(points,{color:'#097d49',weight:5}).addTo(map);map.fitBounds(path.getBounds(),{padding:[25,25],maxZoom:16});L.circleMarker(points[0],{radius:6,color:'#097d49'}).addTo(map);L.circleMarker(points[points.length-1],{radius:6,color:'#e65100'}).addTo(map);}</script></body></html>"""
    }
    ScreenDialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        AppSurface(Modifier.fillMaxSize().stableDrawingPadding()) {Column {
            SettingsBackHeader("Trajeto",onDismiss)
            Text("Traçado GPS • até 20 mil pontos • tiles online",Modifier.padding(horizontal=16.dp),style=MaterialTheme.typography.bodySmall)
            AndroidView(factory={WebView(it).apply{settings.javaScriptEnabled=true;settings.allowFileAccess=false;settings.allowContentAccess=false;settings.userAgentString="FrenchDiag/2.5 Android";loadDataWithBaseURL("https://frenchdiag.local/",html,"text/html","UTF-8",null)}},modifier=Modifier.weight(1f).fillMaxWidth(),onRelease={it.stopLoading();it.destroy()})
        }}
    }
}
