package br.com.frenchdiag.data
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock
import java.net.ServerSocket
import java.time.Duration
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class AuditRoutineIntegrationTest {
    private fun action(timed:Boolean=false)=PsaAction("Teste","",if(timed)"2FDA0003FF"else"305800",if(timed)"2FDA0000"else"305811",if(timed)"-"else"305801",if(timed)"6FDA"else"7058","01","11",listOf("OK"),0)
    private fun fixture(reply:(String)->String,block:suspend (PsaSession,CopyOnWriteArrayList<String>)->Unit)=runBlocking {
        val server=ServerSocket(0);val commands=CopyOnWriteArrayList<String>()
        val worker=thread(isDaemon=true){try{server.accept().use{socket->val input=socket.getInputStream();val line=StringBuilder()
            while(true){val c=input.read();if(c<0)break
                if(c==13){val cmd=line.toString();line.clear();commands+=cmd
                    val raw=if(cmd=="3E")"7E"else reply(cmd)
                    socket.getOutputStream().write((raw+"\r>").toByteArray());socket.getOutputStream().flush()
                }else line.append(c.toChar())
            }
        }}catch(_:Exception){}}
        val app=RuntimeEnvironment.getApplication();val elm=ElmClient(app){}
        try{elm.connectWifi("127.0.0.1",server.localPort);block(PsaSession(elm,PsaCatalog(app)),commands)}finally{elm.close();server.close();worker.join(500)}
    }
    @Test fun pollingContinuesBeyondThirtyRepliesAndAlwaysConfirmsStop() {
        var count=0
        fixture({cmd->when(cmd){"305800"->"705800";"305811"->"705811";else->if(++count<=30)"705801"else"70580000"}}){session,commands->
            val result=PsaOperations.run(action(),session,null,{false}){}
            assertEquals(31,count);assertTrue(result.contains("ECU informou término"));assertEquals("305811",commands.last())
        }
    }
    @Test fun timedRoutineKeepsSessionAliveAndVerifiesEchoedStop() {
        fixture({cmd->if(cmd=="2FDA0003FF")"6FDA0003"else"6FDA0000"}){session,commands->
            val result=PsaOperations.run(action(true),session,null,{false}){ShadowSystemClock.advanceBy(Duration.ofSeconds(2))}
            assertTrue(commands.count{it=="3E"}>=2)
            assertEquals("2FDA0000",commands.last());assertTrue(result.contains("parada confirmada"))
        }
    }
    @Test fun truncatedPositiveReplyCannotBecomeSuccessfulCompletion() {
        fixture({cmd->if(cmd=="305811")"705811"else if(cmd=="305800")"705800"else"7058"}){session,commands->
            try{PsaOperations.run(action(),session,null,{false}){};fail()}catch(e:IllegalStateException){assertTrue(e.message!!.contains("incompleta"))}
            assertEquals("305811",commands.last())
        }
    }
    @Test fun missingStopConfirmationIsAnErrorEvenAfterEcuCompletion() {
        fixture({cmd->when(cmd){"305800"->"705800";"305811"->"7058";else->"70580000"}}){session,commands->
            try{PsaOperations.run(action(),session,null,{false}){};fail()}catch(e:IllegalStateException){assertTrue(e.message!!.contains("parada não foi confirmad"))}
            assertEquals("305811",commands.last())
        }
    }
    @Test fun partialStartAcknowledgementStillAttemptsAndConfirmsStop() {
        fixture({cmd->if(cmd=="305811")"705811"else"7058"}){session,commands->
            try{PsaOperations.run(action(),session,null,{false}){};fail()}catch(_:IllegalStateException){}
            assertEquals(listOf("305800","305811"),commands.filter{it!="3E"})
        }
    }
}
