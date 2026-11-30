package br.com.frenchdiag.data

import android.os.Looper
import br.com.frenchdiag.FrenchDiagApplication
import br.com.frenchdiag.ui.meterReading
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
class GaugeLatencyVacuum328Test {
 @Test fun focusedGaugesReadManifoldVacuumOnTheSameConnectionAndReleaseItWhenDisabled(){
  val app=RuntimeEnvironment.getApplication() as FrenchDiagApplication
  app.getSharedPreferences("settings",0).edit().clear().commit();val model=app.carRuntime.model
  val server=ServerSocket(0);val commands=CopyOnWriteArrayList<String>()
  fun block(command:String):String {
   val canonical=StringBuilder("42"+"61FF"+"00".repeat(64))
   when(command){
    "21C18001"->canonical.replace(6,10,"0320")
    "21C58001"->{canonical.replace(16,18,"64");canonical.replace(56,60,"0064")}
    "21C28001"->canonical.replace(30,32,"26")
   }
   return canonical.substring(2)
  }
  val worker=thread(isDaemon=true){try{server.accept().use{socket->
   val line=StringBuilder()
   while(true){val c=socket.getInputStream().read();if(c<0)break
    if(c!=13){line.append(c.toChar());continue}
    val cmd=line.toString().substringBefore(' ');line.clear();commands+=cmd
    val reply=when {
     cmd=="ATZ"->"ELM327 fixture";cmd=="ATDPN"->"A6";cmd.startsWith("AT")->"OK"
     cmd=="81"->"C1";cmd=="1003"->"5003003201F4";cmd=="10C0"->"7F1012"
     cmd in listOf("3E","3E00")->"7E00"
     cmd in setOf("21C18001","21C58001","21C28001")->block(cmd)
     else->"NO DATA"
    }
    socket.getOutputStream().write((reply+"\r>").toByteArray());socket.getOutputStream().flush()
   }
  }}catch(_:Exception){}}
  fun waitFor(check:()->Boolean){val deadline=System.currentTimeMillis()+15000
   while(System.currentTimeMillis()<deadline){Shadows.shadowOf(Looper.getMainLooper()).idleFor(20,TimeUnit.MILLISECONDS);if(check())return;Thread.sleep(10)}
   assertTrue(model.state.value.error ?: "Missing vacuum packets: $commands",check())
  }
  try{
   waitFor{model.state.value.profiles.any{it.name=="MED17_4_2"}}
   model.markInitialConnectionShown();model.setAutoConnect(false);model.configureProfile("MED17_4_2",0,"CAN")
   val on=MeterSettings(listOf(MeterSlot("Revs"),MeterSlot("TurboPress",showVacuum=true)))
   model.configureMeters(on);model.configureDtc(DtcAlertSettings(monitor=false));model.setFullShiftVisible(true)
   model.saveSettings("Escuro",false,"127.0.0.1",server.localPort.toString(),1000,false);model.setPressureUnit("bar")
   model.connect(wifi=true)
   waitFor{model.state.value.connected && model.state.value.readings["IntakeAirPress"]?.value==380.0 && model.state.value.readings["TurboPress"]?.value==1000.0}
   val start=commands.size
   waitFor{commands.drop(start).count{it=="21C28001"}>=8}
   val data=commands.drop(start).filter{it.startsWith("21") && it.endsWith("8001")}
   assertTrue(data.toString(),data.all{it in setOf("21C18001","21C58001","21C28001")})
   val shown=meterReading(model.state.value,on.slots[1],android.os.SystemClock.elapsedRealtime())
   assertEquals(-.62,shown.value!!,.000001);assertEquals("-0,6",shown.text)
   model.configureMeters(on.copy(slots=on.slots.map{it.copy(showVacuum=false)}))
   val offStart=commands.size;waitFor{commands.size-offStart>=24}
   assertFalse(commands.drop(offStart).drop(2).contains("21C28001"))
   model.configureMeters(on);val again=commands.size
   waitFor{commands.drop(again).count{it=="21C28001"}>=6}
   assertTrue(model.state.value.connected);assertEquals(1,commands.count{it=="ATZ"})
  }finally{model.stop();server.close();worker.join(1000)}
 }
}
