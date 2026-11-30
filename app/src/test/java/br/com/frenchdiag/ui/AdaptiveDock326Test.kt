package br.com.frenchdiag.ui

import org.junit.Assert.*
import org.junit.Test

class AdaptiveDock326Test {
    @Test fun largerWindowsGetLargerTouchTargets() {
        assertEquals(48f, dockCellWidth326(296f, 72f, 5), 0f)
        assertEquals(88f, dockCellWidth326(800f, 72f, 5), 0f)
        assertEquals(88f, dockCellWidth326(1280f, 72f, 5), 0f)
    }
    @Test fun bottomSpaceRespectsWindowAndVisibility() {
        val multimedia = AdaptiveDock326(1024f, 400f)
        assertTrue(multimedia.shortLandscape)
        assertEquals(88, multimedia.bottomSpace(true, true))
        assertEquals(64, multimedia.bottomSpace(true, false))
        assertEquals(16, multimedia.bottomSpace(false, true))
        assertEquals(104, AdaptiveDock326(800f, 1000f).bottomSpace(true, true))
    }
}
