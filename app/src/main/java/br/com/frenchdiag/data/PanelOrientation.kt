package br.com.frenchdiag.data

fun PanelConfig.overview()=withGlobalValueSize(12).copy(columns=12,dense=true,shortLabels=true,showExtrema=false,widePanel=false)
fun PanelConfig.forOrientation(landscapeMode: Boolean): PanelConfig {
    if (!landscapeMode) return copy(widePanel = widePanel || columns > 6)
    val saved = landscape
    if (saved != null && saved.separateGrid) return withGridFrom(saved)

    val columnsInLandscape = (saved?.columns ?: columns).coerceIn(2, 16)
    return copy(
        columns = columnsInLandscape,
        spans = spans.mapValues { (key, span) ->
            if (key in sizeLocks) span else if (span >= columns) columnsInLandscape else span.coerceAtMost(columnsInLandscape)
        } + saved?.spans.orEmpty()
    )
}

fun PanelConfig.withEditedGrid(edited: PanelConfig, landscapeMode: Boolean): PanelConfig {
    val landscapeGrid = if (landscapeMode) edited else forOrientation(true)
    // The root stores the portrait grid and the shared reading preferences.
    val portrait = if (landscapeMode) edited.withGridFrom(this) else edited
    return portrait.copy(
        landscape = PanelConfig(separateGrid = true).withGridFrom(landscapeGrid),
        landscapePinned = null,
        landscapeFormats = null
    )
}

private fun PanelConfig.withGridFrom(grid: PanelConfig): PanelConfig = copy(
    columns = grid.columns,
    widePanel = grid.widePanel,
    sizes = grid.sizes,
    textSizes = grid.textSizes,
    sizeLocks = grid.sizeLocks,
    spans = grid.spans
)

fun DashboardState.forPanelOrientation(landscapeMode:Boolean):DashboardState {
    if(panelOrientationApplied)return this
    return copy(panelOrientationApplied=true,panel=panel.forOrientation(landscapeMode))
}

fun PanelConfig.optimizeForOrientation(landscapeMode:Boolean):PanelConfig=moreReadings().let{if(landscapeMode)it.withGlobalValueSize(12)else it}
