package com.example.calisthenicsprogress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform

// Build each curve once, independently of screen density, zoom and pan.
internal class MapLink(
    val from: String, val to: String, a: MapSlot, b: MapSlot, lane: Float?
) {
    val horizontal = a.row == b.row
    val direction = if (b.column > a.column) 1 else -1
    val start = a.anchor + if (horizontal) Offset(direction * 54f, 7f) else Offset(0f, 68f)
    val end = b.anchor + if (horizontal) Offset(-direction * 54f, 7f) else Offset(0f, -54f)
    val curve = Path().apply {
        moveTo(start.x, start.y)
        when {
            horizontal -> lineTo(end.x, end.y)
            lane == null -> {
                val mid = (start.y + end.y) * .5f
                cubicTo(start.x, mid, end.x, mid, end.x, end.y)
            }
            else -> {
                val top = start.y + 24f
                val bottom = end.y - 20f
                cubicTo(start.x, top, lane, top, lane, top + 14f)
                lineTo(lane, bottom - 14f)
                cubicTo(lane, bottom, end.x, bottom, end.x, end.y)
            }
        }
    }
    // Include the control points of long detours and the glow around each stroke.
    val bounds = curve.getBounds().inflate(10f)
}

private val halo = Stroke(7f)
private val wire = Stroke(2f)
private val glow = Stroke(16f)
private val dash = floatArrayOf(6f,34f)

@Composable
internal fun MapLinks(
    viewport: MapViewport,
    links: List<MapLink>,
    active: Set<String>,
    route: Set<String>,
    pulse: State<Float>
) {
    val dots = remember { List(65) { i -> Offset(i * 43.74f, i * i * 11.11f) } }
    val dotColors = remember(Lilac) { List(6) { Lilac.copy(alpha=.08f + .03f * it) } }
    val glowColor = Violet.copy(alpha=.08f)
    val animate = Style.motion
    Canvas(Modifier.fillMaxSize()) {
        val offset = viewport.offset
        val step = viewport.step
        dots.forEachIndexed { i, dot ->
            val x = ((dot.x * step + offset.x * .12f) % size.width + size.width) % size.width
            val y = ((dot.y * step + offset.y * .13f) % size.height + size.height) % size.height
            drawCircle(dotColors[i % 6], step * (.45f + i % 4 * .18f), Offset(x,y))
        }

        val origin = viewport.project(Offset.Zero)
        val visible = Rect(-origin.x / step, -origin.y / step,
            (size.width - origin.x) / step, (size.height - origin.y) / step)
        val highlight = if (animate) Stroke(2.4f, pathEffect =
            PathEffect.dashPathEffect(dash, -40f * pulse.value)) else null
        withTransform({
            translate(origin.x, origin.y)
            scale(step, step, Offset.Zero)
        }) {
            for (link in links) {
                if (!link.bounds.overlaps(visible)) continue
                val onRoute = link.to in route && link.from in route
                val lit = onRoute || link.from in active
                val tone = when {
                    onRoute -> Color(0xffffd181)
                    lit -> Color(0xfff1b3ff)
                    else -> Color(0xffc48afb)
                }
                if (lit) drawPath(link.curve, glowColor, style=glow)
                drawPath(link.curve, tone.copy(alpha=.23f), style=halo)
                drawPath(link.curve, tone, style=wire)
                if (highlight != null && lit)
                    drawPath(link.curve, Color.White.copy(alpha=.83f), style=highlight)
                if (link.horizontal) {
                    val m = (link.start + link.end) * .5f
                    val tip = m + Offset(link.direction * 2f, 0f)
                    drawLine(tone, m + Offset(-link.direction * 3f, 4f), tip, 2f)
                    drawLine(tone, m + Offset(-link.direction * 3f, -4f), tip, 2f)
                } else drawCircle(tone, 3f, link.end)
            }
        }
    }
}
