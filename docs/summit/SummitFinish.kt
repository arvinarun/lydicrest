package com.lydicrest.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

// Keep the existing palette, interaction sources, Material semantics and glide.
internal object SummitFinish {
    val panel = Brush.verticalGradient(listOf(Color(0xA6343437), Color(0x7A242426)))
    val dock = Brush.verticalGradient(listOf(Color(0xF6413D3B), Color(0xFA2C2929)))
    val primary = Brush.verticalGradient(listOf(Color(0xFF746458), Mocha))
    val dialog = Brush.verticalGradient(listOf(Color(0xFF343031), Color(0xFF242326)))
    val menu = Color(0xFF29282B)
    val selectedRow = Color(0xFF40352E)
    const val Open = 180
    const val Close = 140
    const val Tab = 155
    const val Down = 45
    const val Up = 120
}

internal fun Modifier.summitSurface(
    brush: Brush,
    radius: Int = 24,
    rimAlpha: Float = .105f,
): Modifier {
    val shape = RoundedCornerShape(radius.dp)
    val edge = Brush.verticalGradient(listOf(
        Cream.copy(alpha = rimAlpha),
        Cream.copy(alpha = rimAlpha * .42f),
        Cream.copy(alpha = rimAlpha * .22f)
    ))
    return background(brush, shape).border(1.dp, edge, shape)
}

// Place inside the clipped photograph after its mask. Reuse Atmosphere.drift.
// The physical x axis follows the photo even in RTL. No pointer or semantics node.
@Composable
internal fun SummitLight(phase: () -> Float) {
    val light = remember {
        Brush.radialGradient(listOf(Color(0x30FFBF84), Color(0x00FFBF84)))
    }
    Spacer(
        Modifier.offset(y = 4.dp).width(340.dp).height(208.dp)
            .graphicsLayer {
                translationX = (-106f + 72f * phase().coerceIn(0f, 1f)) * density
                scaleX = 340f / 208f
            }
            .background(light)
    )
}
