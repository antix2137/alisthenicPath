package com.example.calisthenicsprogress

import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import kotlin.math.abs

// Positions and paths live in the same fixed coordinate space, measured in dp.
internal val MapSlot.anchor: Offset
    get() = Offset(column * 124f, row * 156f + 62f)

@Stable
internal class MapViewport(
    val width: Float,
    val height: Float,
    val density: Float,
    slots: Collection<MapSlot>
) {
    val span = slots.maxOfOrNull { abs(it.column) } ?: 0f
    val last = slots.maxOfOrNull { it.row } ?: 0
    private val initial = (width / (density * 386f)).coerceIn(.77f, 1.08f)
    private val origin = Offset(width * .5f, 0f)
    var zoom by mutableFloatStateOf(initial)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set

    val step get() = density * zoom
    fun project(anchor: Offset) = origin + offset + anchor * step

    private fun bounded(next: Offset): Offset {
        val xLimit = ((span * 124 + 86) * step - width / 2).coerceAtLeast(0f)
        val yLimit = ((last * 156 + 150) * step + 8 * density - height).coerceAtLeast(0f)
        return Offset(next.x.coerceIn(-xLimit, xLimit), next.y.coerceIn(-yLimit, 0f))
    }

    fun move(center: Offset, pan: Offset, factor: Float) {
        if (!factor.isFinite() || factor <= 0f || !center.x.isFinite() || !center.y.isFinite() ||
            !pan.x.isFinite() || !pan.y.isFinite()) return
        val oldZoom = zoom
        val point = center - origin
        zoom = (zoom * factor).coerceIn(.45f, 1.65f)
        offset = bounded(point + pan - (point - offset) * (zoom / oldZoom))
    }

    fun focusOn(slot: MapSlot?) {
        zoom = initial
        offset = if (slot == null) Offset.Zero
            else bounded(Offset(0f, height * .5f) - slot.anchor * step)
    }

    // Prepare neighbors slightly before they enter the viewport.
    fun nearby(anchor: Offset): Boolean {
        val p = project(anchor)
        val dx = 104 * step
        val dy = 130 * step
        return p.x >= -dx && p.x <= width + dx && p.y >= -dy && p.y <= height + dy
    }
}
