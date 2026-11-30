package br.com.frenchdiag.data
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
class DtcTargets349Test {
 private val engine=PsaProfile("ENGINE",0,emptyList())
 private val steering=PsaProfile("STEERING",4,emptyList())
 private val gearbox=PsaProfile("GEARBOX",8,emptyList())
 private val f=PsaFault("P0001","stored","Teste","")
 private fun state()=DashboardState(connected=true,activeProfile=engine,category=0,protocol="CAN",codes=listOf("P0001"),faults=listOf(f),dtcRead=true,modules=mapOf(4 to ModuleReadings(4,steering,faults=listOf(f),checkedAt=10),8 to ModuleReadings(8,gearbox,faults=emptyList(),checkedAt=20)))
 @Test fun selectingSteeringNeverIncludesMotorOrGearboxResults(){val v=selectedDtcState(state(),4);assertEquals(4,v.category);assertEquals(steering,v.activeProfile);assertEquals(listOf(f),v.faults);assertTrue(v.modules.isEmpty());assertTrue(v.dtcRead)}
 @Test fun missingModuleIsNotReportedAsHavingNoFaults(){val v=selectedDtcState(state(),1);assertFalse(v.dtcRead);assertTrue(v.codes.isEmpty());assertEquals(1,v.category)}
 @Test fun onlyTheChosenCacheIsInvalidatedAfterClear(){val s=state();val v=invalidateDtcTarget(s,4,steering,100);assertEquals(s.codes,v.codes);assertEquals(s.faults,v.faults);assertEquals(s.modules[8],v.modules[8]);assertNull(v.modules[4]!!.faults);assertTrue(v.dtcRead);assertEquals(100L,v.modules[4]!!.checkedAt)}
 @Test fun clearingMainEcuRetainsOtherEcus(){val s=state();val v=invalidateDtcTarget(s,0);assertFalse(v.dtcRead);assertTrue(v.codes.isEmpty());assertEquals(s.modules,v.modules)}
 @Test fun unavailableRoutesAreRejectedBeforeCommands(){val s=state();assertTrue(dtcTargetSupported(s,4));assertFalse(dtcTargetSupported(s.copy(protocol="KWP"),4));assertFalse(dtcTargetSupported(s.copy(activeProfile=null),4));assertFalse(dtcTargetSupported(s,Tpms.CATEGORY));assertFalse(dtcTargetSupported(s,99));assertTrue(dtcTargetSupported(s.copy(activeProfile=steering,category=4,protocol="KWP"),4))}
 @Test fun secondaryClearSendsOnlyOneTargetedServiceAndRequiresAcknowledgement()=runBlocking {
  for((uds,command) in listOf(true to "14FFFFFF",false to "14FF00")){
   val sent=mutableListOf<String>();clearRoutedDtc(uds){cmd,_->sent+=cmd;"54"};assertEquals(listOf(command),sent)
   sent.clear();try{clearRoutedDtc(uds){cmd,_->sent+=cmd;"7F1422"};fail("Negative response must reject clearing")}catch(_:IllegalStateException){};assertEquals(listOf(command),sent)
  }
 }
}
