package br.com.frenchdiag.ui
import br.com.frenchdiag.data.*
import org.junit.Assert.*
import org.junit.Test
class IndividualSpanTest {
    private fun state(style:String):DashboardState {val params=(1..6).map{PsaParam("p$it","","21C1","bar",0,1,"double",style,1.0,100,0,0,emptyMap(),0,0,1)};return DashboardState(activeProfile=PsaProfile("TEST",0,params),selectionSaved=true,pinned=params.map{it.label},panel=PanelConfig(columns=4,styles=params.associate{it.label to style}))}
    @Test fun mixedWidthsAreHonoredForCardsBarsAndTextWithoutStretchingNeighbors(){
        for(style in listOf("card","bar","text")){
            val s=state(style);val old=panelGridRows(s).flatten().associate{it.parameter.label to it.span}
            val next=panelGridRows(s.copy(panel=s.panel.copy(spans=mapOf("p1" to 2,"p5" to 3)))).flatten().associate{it.parameter.label to it.span}
            assertEquals(2,next["p1"]);assertEquals(3,next["p5"])
            for(k in listOf("p2","p3","p4","p6"))assertEquals(old[k],next[k])
        }
    }
    @Test fun spaceOptimizersAndOrientationSerializationKeepIndividualWidths(){
        val c=PanelConfig(columns=4,spans=mapOf("a" to 2,"b" to 1),landscape=PanelConfig(columns=12,spans=mapOf("a" to 4,"b" to 2)))
        assertEquals(c.spans,c.moreReadings().spans);assertEquals(c.spans,c.overview().spans)
        assertEquals(c,PanelCodec.decode(PanelCodec.encode(c)));assertEquals(4,c.forOrientation(true).spans["a"])
    }
    @Test fun landscapeFitsFourTwoColumnReadingsAfterShiftlightWithSixColumnsInPortrait() {
        val base = state("card")
        val portrait = base.panel.copy(columns = 6, shiftPosition = 0)
        val landscape = base.pinned.take(4).fold(portrait.forOrientation(true).copy(columns = 8)) { grid, key ->
            grid.withIndividualSpan(key, 2)
        }
        val saved = portrait.withEditedGrid(landscape, true)
        val reloaded = PanelCodec.decode(PanelCodec.encode(saved))
        val portraitOnlyEdit = reloaded.forOrientation(false).copy(columns = 14, widePanel = true)
        val edited = reloaded.withEditedGrid(portraitOnlyEdit, false)
        val landscapeState = base.copy(panel = edited).forPanelOrientation(true)
        val rows = panelGridRows(landscapeState)

        assertEquals(6, reloaded.forOrientation(false).columns)
        assertEquals(14, edited.forOrientation(false).columns)
        assertTrue(edited.forOrientation(false).widePanel)
        assertEquals(8, landscapeState.panel.columns)
        assertFalse(landscapeState.panel.widePanel)
        assertEquals(PANEL_SHIFTLIGHT, rows.first().single().parameter.label)
        assertEquals(base.pinned.take(4), rows[1].map { it.parameter.label })
        assertEquals(listOf(2, 2, 2, 2), rows[1].map { it.span })
        assertTrue(edited.forOrientation(false).spans.isEmpty())
    }

    @Test fun expandedParametersUseFullNamesInEveryFormatAndOrientation(){
        val p=Tpms.profile.usable.last()
        for(style in listOf("card","bar","text"))for(columns in listOf(3,4,6,12)) {
            val state=DashboardState(panel=PanelConfig(columns=columns,shortLabels=true,styles=mapOf(p.label to style)))
            assertEquals(Tpms.shortTitle(p.label),panelTitle(p,state))
            for(span in 2..columns)assertEquals(parameterTitle(p,state),panelTitle(p,state.copy(panel=state.panel.copy(spans=mapOf(p.label to span)))))
        }
    }
}
