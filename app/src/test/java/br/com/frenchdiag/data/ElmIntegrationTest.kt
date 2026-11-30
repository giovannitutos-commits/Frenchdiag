package br.com.frenchdiag.data
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR")
class ElmIntegrationTest {
    @Test fun wifiSessionUsesCorrectAddressingAndReadsManufacturerData()=runBlocking {
        val commands=CopyOnWriteArrayList<String>()
        val server=ServerSocket(0)
        val worker=thread(isDaemon=true) {
            try {server.accept().use{socket->
                val input=socket.getInputStream();val buffer=StringBuilder()
                while(true) {
                    val c=input.read();if(c<0)break
                    if(c==13) {
                        val command=buffer.toString();buffer.clear();commands+=command
                        val reply=when(command) {
                            "ATZ"->"ELM327 test fixture"
                            "81"->"C1"
                            "1003"->"5003003201F4"
                            "10C0"->"7F1012"
                            "22D520"->"62D52000FA"
                            "21C18001"->"017\r0:61FF032A9251\r1:76774D64646465\r2:FFFF60606060FF\r3:FF765F"
                            "190226"->"5902FF107A0028"
                            "3E00"->"7E00"
                            else->if(command.startsWith("AT"))"OK"else"NO DATA"
                        }
                        socket.getOutputStream().write((reply+"\r>").toByteArray());socket.getOutputStream().flush()
                    }else buffer.append(c.toChar())
                }
            }}catch(_:Exception){}
        }
        val context=ApplicationProvider.getApplicationContext<Context>()
        val catalog=PsaCatalog(context)
        assertEquals(81,catalog.profiles.size)
        assertTrue(catalog.actions.isNotEmpty())
        val base=catalog.profiles.first{it.name=="EDC17C10_BR2"}
        assertEquals(base.parameters.size+13,catalog.withLearning(base).parameters.size)
        val exchanges=CopyOnWriteArrayList<ExchangeResult>()
        val elm=ElmClient(context,onExchange={exchanges+=it}){ }
        try {
            elm.connectWifi("127.0.0.1",server.localPort)
            val session=PsaSession(elm,PsaCatalog(context));session.setup(0,"CAN")
            val pressure=session.request("22D520")
            assertEquals("0562D52000FA",PsaDecoder.canonical(pressure,"22D520"))
            assertEquals("P107A",PsaDecoder.faultCodes(session.request("190226"),"190226",emptyMap())!!.single().code)
            assertTrue(commands.containsAll(listOf("ATSH6A8","ATCRA688","ATFCSH6A8","ATFCSD300000","ATFCSM1")))
            assertEquals("3E00",session.keepAlive)
            val med17=catalog.profiles.first{it.name=="MED17_4_2"}
            val rpm=med17.usable.first{it.label=="Revs"}
            val battery=med17.usable.first{it.label=="Battery"}
            val canonical=PsaDecoder.canonical(session.request(rpm.command),rpm.command,allowPsaLocalIdFF=true)!!
            assertEquals(810.0,PsaDecoder.decode(rpm,canonical,1000)!!.value!!,.001)
            assertEquals(14.6,PsaDecoder.decode(battery,canonical,1000)!!.value!!,.001)
            elm.command("2199")
            assertTrue(exchanges.any{it.usable});assertTrue(exchanges.any{!it.usable});assertTrue(exchanges.all{it.duration>=0})
        }finally {elm.close();server.close();worker.join(1000)}
    }
}
