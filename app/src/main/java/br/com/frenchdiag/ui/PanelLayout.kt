package br.com.frenchdiag.ui

import br.com.frenchdiag.data.*

internal data class PanelLayout(val cardColumns:Int,val stripColumns:Int)
internal data class PanelGridCell(val parameter:PsaParam,val span:Int)

/** The same user-selected grid applies to every style and orientation. */
@Suppress("UNUSED_PARAMETER")
internal fun panelLayout(widthDp:Float,fontScale:Float,landscape:Boolean,portraitColumns:Int):PanelLayout {
    val columns=portraitColumns.coerceIn(2,16)
    return PanelLayout(columns,columns)
}
internal fun panelCellWidth(widthDp:Float,columns:Int,span:Int=1,dense:Boolean):Float {
    val gap=if(dense)2f else 5f
    val count=columns.coerceIn(2,16)
    val slots=span.coerceIn(1,count)
    val cell=((widthDp-gap*(count-1))/count).coerceAtLeast(1f)
    return cell*slots+gap*(slots-1)
}
/** Pack mixed styles in selection order; every item retains its chosen width. */
internal fun panelGridRows(state:DashboardState):List<List<PanelGridCell>> {
    val columns=state.panel.columns.coerceIn(2,16)
    val all=panelParameters(state)
    val selected=(if(state.selectionSaved)state.pinned.mapNotNull{key->all.firstOrNull{it.label==key}}else all.take(12)).toMutableList()
    if(state.panel.shiftPosition>=0)selected.add(state.panel.shiftPosition.coerceAtMost(selected.size),PsaParam(PANEL_SHIFTLIGHT,"","","",0,0,"integer","text",1.0,0,0,0,emptyMap(),0,0,1))
    val rows=mutableListOf<List<PanelGridCell>>();var pending=mutableListOf<PanelGridCell>();var used=0
    fun flush(){
        if(pending.isEmpty())return
        rows+=pending.toList();pending=mutableListOf();used=0
    }
    selected.forEach{p->
        if(p.label==PANEL_SHIFTLIGHT){flush();rows+=listOf(PanelGridCell(p,columns));return@forEach}
        val span=(state.panel.spans[p.label] ?: if(panelStyle(p,state.panel,state.formats)=="card" && state.panel.sizes[p.label]==3)2 else 1).coerceIn(1,columns)
        if(used+span>columns)flush()
        pending+=PanelGridCell(p,span);used+=span
    }
    flush();return rows
}

internal fun panelContentWidth(viewport:Float,config:PanelConfig):Float =
    if(config.widePanel)maxOf(viewport,config.columns.coerceIn(2,16)*104f)else viewport
