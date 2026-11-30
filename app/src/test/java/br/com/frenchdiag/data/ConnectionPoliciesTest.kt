package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class ConnectionPoliciesTest {
 @Test fun fastModeWaitsForTwoCompleteIdenticalLengths(){
  val p=FastReadPlanner();val cmd="21C18001";val body="61C1"+"00".repeat(17)
  assertEquals(cmd,p.wire(cmd,40));p.observe(cmd,body);assertEquals(cmd,p.wire(cmd,40));p.observe(cmd,body)
  assertEquals("$cmd 3",p.wire(cmd,40));assertTrue(p.matches(cmd,body));assertFalse(p.matches(cmd,body.dropLast(2)))
 }
 @Test fun multiFrameCountsUseOneHexDigitAndOversizedRepliesStayNormal(){
  val p=FastReadPlanner();val cmd="21C28001";val body="61C2"+"00".repeat(66)
  repeat(2){p.observe(cmd,body)};assertEquals("$cmd A",p.wire(cmd,138))
  val big="61C2"+"00".repeat(105);repeat(2){p.observe(cmd,big)};assertEquals(cmd,p.wire(cmd,138))
 }
 @Test fun variableAndShortResponsesDoNotQualify(){
  val p=FastReadPlanner();p.observe("22D400","62D40000");p.observe("22D400","62D4000000");assertEquals("22D400",p.wire("22D400",12))
  p.observe("22D400","62D4000000");assertEquals("22D400 1",p.wire("22D400",12));assertEquals("22D400",p.wire("22D400",16))
 }
 @Test fun pendingRepliesAndAnyFastFailureDisableTheOptimization(){
  val p=FastReadPlanner();repeat(2){p.observe("22D400","62D4000000")};p.observe("22D400","62D4000000",pending=true);assertEquals("22D400",p.wire("22D400",12))
  repeat(2){p.observe("21C1","61C10000")};p.disable();assertEquals("21C1",p.wire("21C1",10))
 }
 @Test fun writeCommandsAndFaultQueriesAreNeverAccelerated(){
  val p=FastReadPlanner();listOf("14FFFFFF","2FD40003","31010001","17FF00","190226","3E00","010C").forEach{cmd->repeat(2){p.observe(cmd,"61000000")};assertEquals(cmd,p.wire(cmd,8))}
 }
 @Test fun lossBeepHappensOnceUntilFreshDataReturns(){
  val w=CommunicationLossWatch();assertFalse(w.poll(false,0,10000));assertFalse(w.disconnected(0));assertFalse(w.poll(true,1000,8000))
  assertTrue(w.poll(true,1000,8500));assertFalse(w.poll(true,1000,20000));assertFalse(w.disconnected(1000))
  assertFalse(w.poll(true,21000,21001));assertTrue(w.disconnected(21000));assertFalse(w.disconnected(21000))
  w.reset();assertFalse(w.disconnected(0))
 }
 @Test fun retryDelaysAreBoundedAndNeverBusyLoop(){assertEquals(listOf(1000L,2000L,4000L,8000L,15000L,15000L),(1..6).map(ReconnectBackoff::delayMillis));assertEquals(15000L,ReconnectBackoff.delayMillis(Int.MAX_VALUE))}
}
