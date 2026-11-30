package br.com.frenchdiag.ui

/** Window dimensions in dp, not physical pixels; preserves cell sizes when shortcuts are removed. */
internal data class AdaptiveDock326(val width: Float, val height: Float) {
    val large = width >= 600f
    val shortLandscape = width > height && height < 480f
    val pageMargin = if (large) 24 else 20
    val floatingBottomSpace = if (shortLandscape) 88 else 104
    fun bottomSpace(floating: Boolean, visible: Boolean): Int =
        if (!floating) 16 else if (visible) floatingBottomSpace else 64
}

internal fun dockCellWidth326(available: Float, reserved: Float, capacity: Int): Float {
    val target = if (available >= 600f) 88f else 64f
    return ((available - reserved) / capacity.coerceAtLeast(1)).coerceIn(48f, target)
}
