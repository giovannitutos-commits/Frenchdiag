package br.com.frenchdiag.car
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import kotlinx.coroutines.runBlocking
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread
@RunWith(RobolectricTestRunner::class)
@Config(application=CarTestApplication::class,sdk=[34])
class OriginalModulesProtocolTest {
    @Test fun originalGearboxAndSteerUseTheirOwnCanAddressAndCatalog(){runBlocking {
        val app=RuntimeEnvironment.getApplication();val catalog=PsaCatalog(app)
        assertEquals(12,catalog.profiles.count{it.category==8});assertEquals(10,catalog.profiles.count{it.category==4})
        for((category,address) in listOf(8 to ("6A9" to "689"),4 to ("6B5" to "695"))){
            val server=ServerSocket(0);val commands=CopyOnWriteArrayList<String>()
            val worker=thread(isDaemon=true){try{server.accept().use{socket->val b=StringBuilder();while(true){val c=socket.getInputStream().read();if(c<0)break;if(c==13){val cmd=b.toString();b.clear();commands+=cmd;val reply=if(cmd.startsWith("AT"))"OK"else if(cmd=="81")"C1"else"NO DATA";socket.getOutputStream().write((reply+"\r>").toByteArray());socket.getOutputStream().flush()}else b.append(c.toChar())}}}catch(_:Exception){}}
            val elm=ElmClient(app,trace={})
            try{elm.connectWifi("127.0.0.1",server.localPort);val session=PsaSession(elm,catalog);session.setup(category,"CAN");session.request("21C08001");assertTrue(commands.contains("ATSH${address.first}"));assertTrue(commands.contains("ATCRA${address.second}"));assertTrue(commands.contains("ATFCSH${address.first}"));assertTrue(commands.contains("21C08001"))}finally{elm.close();server.close();worker.join(1000)}
        }
    }}
}
