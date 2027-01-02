package com.lydicrest.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*

internal data class Tread(val at: Offset, val width: Float)
private fun tread(x: Float, y: Float, width: Float) = Tread(Offset(x, y), width)

// Mountain Pass v2 uses a 400 x 270 scene. The approach is scenery, outside the credited distance.
private val approach = listOf(
    tread(-12f, 243f, 12f),
    tread(0f, 235f, 11f),
    tread(12f, 228.5f, 10f),
    tread(21f, 224f, 9.4f),
)
internal val switchbackRoute = buildList<Tread> {
    add(tread(28f, 221f, 9f))
    fun bend(a: Float, b: Float, c: Float, d: Float, x: Float, y: Float, width: Float) {
        val start = last()
        for (j in 1..32) {
            val t = j / 32.0
            val s = 1 - t
            fun cubic(p: Float, q: Float, h: Float, k: Float) =
                (p*s*s*s + 3*q*s*s*t + 3*h*s*t*t + k*t*t*t).toFloat()
            add(tread(cubic(start.at.x, a, c, x), cubic(start.at.y, b, d, y),
                start.width + (width - start.width) * t.toFloat()))
        }
    }
    bend(49f, 212f, 73f, 215f, 92f, 211f, 6.6f)
    bend(104f, 208.5f, 104f, 202.5f, 92f, 201.5f, 5.9f)
    bend(86f, 201f, 84f, 201f, 80f, 200.5f, 5.6f)
    bend(69f, 199.125f, 69f, 193.8f, 80f, 193f, 5.1f)
    bend(102f, 191.4f, 139f, 195f, 163f, 184f, 4.7f)
    bend(179f, 176f, 149f, 181f, 160f, 175f, 4.1f)
    bend(178f, 166f, 208f, 177f, 232f, 164f, 3.6f)
    bend(242f, 158f, 219f, 161f, 230f, 156f, 3f)
    bend(244f, 150f, 267f, 154f, 280f, 143f, 2.65f)
    bend(285f, 139f, 270f, 143f, 277f, 138f, 2.3f)
    bend(287f, 131f, 301f, 132f, 307f, 124f, 2.1f)
    bend(311f, 120f, 295f, 124f, 300f, 120f, 1.75f)
    bend(305f, 116f, 316f, 114f, 318f, 108f, 1.6f)
    bend(320f, 105f, 310f, 109f, 314f, 104f, 1.42f)
    bend(319f, 98f, 321f, 92f, 322f, 79f, 1.05f)
}

private val distances = DoubleArray(switchbackRoute.size).apply {
    for (i in 1..lastIndex) {
        this[i] = this[i-1] + (switchbackRoute[i].at - switchbackRoute[i-1].at).getDistance()
    }
}

internal fun climbed(fraction: Float): List<Tread> {
    val length = distances.last() * fraction.coerceIn(0f, 1f)
    val index = distances.binarySearch(length)
    if (index >= 0) return switchbackRoute.subList(0, index + 1)
    val i = -index - 1
    val t = ((length - distances[i-1]) / (distances[i] - distances[i-1])).toFloat()
    val a = switchbackRoute[i-1]
    val b = switchbackRoute[i]
    return switchbackRoute.take(i) + Tread(a.at + (b.at-a.at)*t, a.width + (b.width-a.width)*t)
}

// Use the same smooth taper for the shadow, tread, edge lighting and progress reveal.
private fun strip(points: List<Tread>, low: Float, high: Float) = Path().apply {
    fun edge(i: Int, factor: Float) {
        val (p, width) = points[i]
        val delta = points[minOf(i+1, points.lastIndex)].at - points[maxOf(i-1, 0)].at
        val normal = Offset(-delta.y, delta.x) / delta.getDistance().coerceAtLeast(.0001f)
        // Highline fades the irregular rock edge in above the first switchback.
        // Use the same sample index for the full route and its lit prefix.
        val terrain = ((p.x - 112f) / 47f).coerceIn(0f, 1f)
        val texture = .034 * kotlin.math.sin(i * 1.41 + factor) + .025 * kotlin.math.cos(i * .8)
        val q = p + normal * (width * (factor + terrain * texture.toFloat()))
        if (i == 0 && factor == low) moveTo(q.x, q.y) else lineTo(q.x, q.y)
    }
    for (i in points.indices) edge(i, low)
    for (i in points.indices.reversed()) edge(i, high)
    close()
}

private val gravel = Brush.linearGradient(listOf(Color(0xff465566), Color(0xff697e8c),
    Color(0xff7691a5), Color(0xffb0c8d5)), Offset(40f,215f), Offset(321f,86f))
private val frost = Brush.linearGradient(listOf(Color(0xff7291a7), Color(0xffa8c6da),
    Color(0xffd4ebf6), Color(0xfff3fcff)), Offset(40f,215f), Offset(321f,86f))

private class PassGeometry {
    val points = approach + switchbackRoute
    val shadow = strip(points, -.64f, .64f)
    val surface = strip(points, -.5f, .5f)
    val light = strip(points, -.5f, -.32f)
    val shade = strip(points, .27f, .5f)
    val rocks = points.mapIndexedNotNull { i, (p, w) ->
        if (p.x <= 120 || i % 4 != 2 || w <= 2) return@mapIndexedNotNull null
        val rock = Path().apply {
            moveTo(p.x, p.y + w*.51f)
            relativeLineTo(w*.36f, -w*.19f)
            relativeLineTo(w*.26f, w*.24f)
            close()
        }
        rock to if (i % 3 != 0) Color(0xff182634) else Color(0xff617688)
    }
}

@Composable internal fun BoxScope.MountainPass(steps: List<Tread>) {
    val geometry = remember { PassGeometry() }
    Canvas(Modifier.matchParentSize().graphicsLayer()) {
        scale(size.width/400, size.height/270, Offset.Zero) {
            drawPath(path("M0 215L41 193 76 182 106 188 135 184 160 164 183 165 157 184 114 204 85 223 0 245Z"), Color(0xff303c47), alpha = 1f)
            drawPath(path("M0 206L46 190 78 184 56 196 85 192 67 206 11 227Z M96 193L161 162 137 184 150 180 124 196Z"), Color(0xff485869), alpha = 0.6f)
            drawPath(path("M150 185L188 168 220 159 241 148 234 157 257 153 223 173 191 181Z M258 158L285 134 310 119 290 142Z"), Color(0xff53697b), alpha = 0.56f)
            drawPath(path("M319 96L323 86 321 115 313 124 317 115 307 116Z M271 139L300 122 293 131Z M212 166L228 154 224 161Z"), Color(0xff9cb8c9), alpha = 0.4f)
            drawPath(path("M0 221L63 202 89 205 127 194 108 224 0 245Z M117 208L160 183 198 175 162 207Z M234 175L280 143 274 156Z"), Color(0xff1d2934), alpha = 1f)
            drawPath(path("M23 231L42 220 68 218 81 222 32 239Z"), Color(0xff263541), alpha = 1f)
            tree(39f, 177f, 0.82f, Color(0xff17232d))
            tree(47f, 185f, 0.54f, Color(0xff17232d))
            tree(58f, 182f, 0.44f, Color(0xff17232d))
            tree(19f, 176f, 1.15f, Color(0xff17232d))
            tree(7f, 165f, 1.6f, Color(0xff17232d))
            tree(118f, 175f, 0.53f, Color(0xff17232d))
            tree(124f, 178f, 0.36f, Color(0xff17232d))
            tree(132f, 170f, 0.51f, Color(0xff17232d))
            tree(139f, 173f, 0.28f, Color(0xff17232d))
            tree(194f, 157f, 0.28f, Color(0xff17232d))
            tree(201f, 161f, 0.2f, Color(0xff17232d))
            translate(0f, 1.4f) { drawPath(geometry.shadow, Color(0xff0f1822), alpha = .64f) }
            drawPath(geometry.surface, gravel)
        }
    }
    if (steps.size > 1) Sunlit(steps)
    Canvas(Modifier.matchParentSize().graphicsLayer()) {
        scale(size.width/400, size.height/270, Offset.Zero) {
            drawPath(geometry.light, Color(0xffd9efff), alpha = .32f)
            drawPath(geometry.shade, Color(0xff1c3346), alpha = .32f)
            geometry.rocks.forEach { (rock, color) -> drawPath(rock, color, alpha = .84f) }
            drawPath(path("M50 207L68 200 91 203 77 203 71 206Z M102 200L127 193 142 194 117 201Z M145 184L155 179 167 180 153 181Z M174 177L189 173 213 174 186 180Z M240 160L248 155 261 154 249 159Z M280 137L287 133 294 132Z"), Color(0xff22313d), alpha = 1f)
            drawPath(path("M50 207L68 200 76 201 66 202Z M126 194L137 191 142 194Z M175 177L187 172 193 173Z M239 160L248 155 254 155Z"), Color(0xff617a8c), alpha = 0.67f)
            val flag = path("M322 80V58l15 4-15 5")
            drawPath(flag, Color(0xffbde3fa))
            drawPath(flag, Color(0xffeef8ff), style = Stroke(1.2f))
        }
    }
}

// Only the reveal is invalidated during the climb. The terrain and trees stay recorded.
@Composable private fun BoxScope.Sunlit(steps: List<Tread>) {
    val motion = MotionOn.current
    val reveal = remember(steps, motion) { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(reveal) { if (motion) reveal.animateTo(1f, tween(800, easing = glide)) }
    val points = remember(steps) { approach + steps }
    val lit = remember(points) { strip(points, -.5f, .5f) }
    val measure = remember(points) {
        val line = Path().apply {
            moveTo(points.first().at.x, points.first().at.y)
            for (i in 1..points.lastIndex) lineTo(points[i].at.x, points[i].at.y)
        }
        PathMeasure().apply { setPath(line, false) }
    }
    val segment = remember { Path() }
    val mask = remember { Stroke(14f, cap = StrokeCap.Round) }
    Canvas(Modifier.matchParentSize().graphicsLayer()) {
        scale(size.width/400, size.height/270, Offset.Zero) {
            segment.reset()
            if (measure.getSegment(0f, measure.length * reveal.value, segment, true)) {
                clipPath(lit) { drawPath(segment, frost, style = mask) }
            }
        }
    }
}
