package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class DtcGuide318Test {
 @Test fun suffixAndCaseDoNotLoseEngineGuidance(){
  assertEquals("P0087",DtcGuide.normalize("p0087(00)"))
  assertEquals(DtcGuide.lookup("P0087",true),DtcGuide.lookup("p0087(00)",true))
  assertNotNull(DtcGuide.lookup("P0302-00",true))
 }
 @Test fun unknownCodesAndOtherModulesAreNeverGivenGuessedCauses(){
  assertNull(DtcGuide.lookup("P0087",false));assertNull(DtcGuide.lookup("U0001",true))
  assertNull(DtcGuide.lookup("000000",true));assertNull(DtcGuide.lookup("P0000",true))
  assertNull(DtcGuide.normalize("XP0087"));assertNull(DtcGuide.normalize("P00870"))
 }
 @Test fun manufacturerCodesRequireTheSpecificProfile(){
  assertNull(DtcGuide.lookup("P1337",true));assertNull(DtcGuide.lookup("P1337",false,true))
  assertTrue(DtcGuide.lookup("P1337",true,true)!!.meaning.contains("1"))
 }
 @Test fun cylinderAndPressureGuidanceKeepDistinctMeanings(){
  assertTrue(DtcGuide.lookup("P0304",true)!!.meaning.contains("4"))
  assertTrue(DtcGuide.lookup("P0087",true)!!.meaning.contains("abaixo"))
  assertTrue(DtcGuide.lookup("P0088",true)!!.meaning.contains("acima"))
  assertNotEquals(DtcGuide.lookup("P0299",true),DtcGuide.lookup("P0234",true))
 }
}
