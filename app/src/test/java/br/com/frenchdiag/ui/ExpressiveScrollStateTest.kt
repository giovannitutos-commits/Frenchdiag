package br.com.frenchdiag.ui
import org.junit.Assert.*
import org.junit.Test
class ExpressiveScrollStateTest {
 @Test fun telemetryAndProgrammaticScrollNeverHideNavigation(){val s=ExpressiveDockState();repeat(100){s.consume(-100f,false,24f)};assertTrue(s.visible)}
 @Test fun smallJitterDoesNotHideAndOppositeMotionResetsAccumulation(){val s=ExpressiveDockState();s.consume(-10f,true,24f);s.consume(5f,true,24f);s.consume(-20f,true,24f);assertTrue(s.visible);s.consume(-5f,true,24f);assertFalse(s.visible);s.consume(12f,true,24f);assertTrue(s.visible)}
 @Test fun revealActionAlwaysRecoversNavigationWithoutResettingReadings(){val s=ExpressiveDockState();s.consume(-100f,true,24f);assertFalse(s.visible);s.reveal();assertTrue(s.visible);s.consume(-10f,true,24f);assertTrue(s.visible)}
}
