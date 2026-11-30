package br.com.frenchdiag.data
import org.junit.Assert.*
import org.junit.Test
class PanelSizingLockTest {
 @Test fun globalSizeChangesOnlyUnlockedParameters(){
  val c=PanelConfig(fontSize=16).withIndividualValueSize("A",28).withIndividualSpan("A",2).withGlobalValueSize(36)
  assertEquals(28,c.valueSize("A"));assertEquals(36,c.valueSize("B"));assertTrue("A" in c.sizeLocks);assertEquals(2,c.spans["A"])
 }
 @Test fun optimizationAndPresetsRespectLocks(){
  val c=PanelConfig(columns=4).withIndividualValueSize("A",32).withIndividualSpan("A",3)
  listOf(c.moreReadings(),c.overview(),c.optimizeForOrientation(true),PanelConfig(columns=6,fontSize=12).preservingLockedSizes(c)).forEach{
   assertEquals(32,it.valueSize("A"));assertEquals(3,it.spans["A"]);assertTrue("A" in it.sizeLocks)
  }
 }
 @Test fun unlockingReturnsParameterToTheGlobalValue(){
  val c=PanelConfig().withIndividualValueSize("A",28).withIndividualSpan("A",2).withGlobalValueSize(36).withSizeLocked("A",false)
  assertEquals(36,c.valueSize("A"));assertFalse("A" in c.sizeLocks);assertNull(c.spans["A"])
 }
 @Test fun oldIndividualAdjustmentsAreMigratedAndNewLayoutsRoundTrip(){
  val old=PanelCodec.decode("""{"columns":4,"fontSize":16,"textSizes":{"A":28},"spans":{"A":2,"B":3}}""")
  assertEquals(setOf("A"),old.sizeLocks);assertEquals(16,old.valueSize("B"))
  val next=old.withGlobalValueSize(36);assertEquals(28,next.valueSize("A"));assertEquals(36,next.valueSize("B"));assertEquals(36,next.valueSize("C"))
  assertEquals(next,PanelCodec.decode(PanelCodec.encode(next)))
 }
 @Test fun unlockedOverridesCannotAccidentallyIgnoreTheGlobalSize(){
  val c=PanelConfig(textSizes=mapOf("A" to 24),sizes=mapOf("B" to 3)).withGlobalValueSize(30)
  assertEquals(30,c.valueSize("A"));assertEquals(30,c.valueSize("B"));assertTrue(c.textSizes.isEmpty())
 }
 @Test fun lockedWidthsDoNotExpandWhenTheColumnCountChanges(){
  val c=PanelConfig(columns=4,landscape=PanelConfig(columns=14)).withIndividualSpan("A",4)
  assertEquals(4,c.forOrientation(true).spans["A"])
  assertEquals(14,PanelConfig(columns=4,spans=mapOf("A" to 4),landscape=PanelConfig(columns=14)).forOrientation(true).spans["A"])
 }
 @Test fun portraitWidePanelSupportsFourteenAndLeavingWideModeRestoresAnUsableGrid(){
  val c=PanelConfig(columns=14).withWidePanel(true,false);assertEquals(14,c.columns)
  assertEquals(6,c.withWidePanel(false,false).columns)
 }
 @Test fun presetWidthsAloneDoNotLockEveryParameterOnUpgrade(){
  val c=PanelCodec.decode("""{"fontSize":16,"spans":{"A":1,"B":4}}""")
  assertTrue(c.sizeLocks.isEmpty());assertEquals(30,c.withGlobalValueSize(30).valueSize("A"))
 }

}
