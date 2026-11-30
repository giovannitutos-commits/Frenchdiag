package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class Recovery318Test {
 @Test fun stalePrimaryDataTriggersRecoveryAndNewSamplesRearmIt(){
  assertFalse(EcuRecovery.expired(8999,1000,1000));assertTrue(EcuRecovery.expired(9000,1000,1000))
  assertFalse(EcuRecovery.expired(9100,9050,1000));assertTrue(EcuRecovery.expired(17050,9050,1000))
  assertFalse(EcuRecovery.expired(20000,1000,1000,true));assertFalse(EcuRecovery.expired(20000,1000,19999))
 }
 @Test fun extendedCustomizationRoundTripsAndLegacyLayoutsMigrate(){
  for(style in listOf("semicircle","bar","numbered")){
   val slot=MeterSlot("0C",style=style,valueSp=96,titleSp=20,unitSp=18,thickness=2.5f)
   val s=MeterSettings(List(3){slot});assertTrue(MeterCodec.valid(s))
   val encoded=LayoutFileCodec.encode(LayoutFileCodec.snapshot(DashboardState(meters=s)))
   assertEquals(s,LayoutFileCodec.decode(encoded).meters)
   val legacy=org.json.JSONObject(encoded);val a=legacy.getJSONArray("meters")
   for(i in 0 until a.length())listOf("valueSp","titleSp","unitSp","thickness").forEach{a.getJSONObject(i).remove(it)}
   assertEquals(0,LayoutFileCodec.decode(legacy.toString()).meters.slots[0].valueSp)
  }
  assertFalse(MeterCodec.valid(MeterSettings(List(3){MeterSlot("0C",valueSp=300)})))
 }
}
