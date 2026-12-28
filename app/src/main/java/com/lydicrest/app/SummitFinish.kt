package com.lydicrest.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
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
    val dialog = Color(0xFF302B2A)
    val settings = Brush.verticalGradient(listOf(Color(0xF239383A), Color(0xED222225)))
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
    return background(brush, shape).border(summitRim(rimAlpha), shape)
}

private fun summitRim(rimAlpha: Float) = BorderStroke(1.dp, Brush.verticalGradient(listOf(
        Cream.copy(alpha = rimAlpha),
        Cream.copy(alpha = rimAlpha * .42f),
        Cream.copy(alpha = rimAlpha * .22f)
    )))

// Place inside the clipped photograph after its mask. Reuse Atmosphere.drift.
// The physical x axis follows the photo even in RTL. No pointer or semantics node.
@Composable
internal fun SummitLight(modifier: Modifier, phase: () -> Float) {
    val light = remember {
        Brush.radialGradient(listOf(Color(0x30FFBF84), Color(0x00FFBF84)))
    }
    Spacer(
        modifier.offset(y = 4.dp).width(340.dp).height(208.dp)
            .graphicsLayer {
                translationX = (-106f + 72f * phase().coerceIn(0f, 1f)) * density
                scaleX = 340f / 208f
            }
            .background(light)
    )
}

@Composable
internal fun SummitReveal(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(95)) + expandVertically(tween(SummitFinish.Open, easing = glide), Alignment.Top),
        exit = fadeOut(tween(65)) + shrinkVertically(tween(SummitFinish.Close, easing = glide), Alignment.Top)
    ) { content() }
}

@Composable
internal fun SummitMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    DropdownMenu(
        expanded = expanded, onDismissRequest = onDismissRequest,
        containerColor = SummitFinish.menu, shape = RoundedCornerShape(20.dp),
        border = summitRim(.18f), tonalElevation = 0.dp, content = content
    )
}

@Composable
internal fun SummitMenuItem(label: String, active: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(13.dp)
    DropdownMenuItem(
        text = { Text(label, color = if (active) Latte else Oat) },
        trailingIcon = if (active) { { Text("✓", color = Amber) } } else null,
        modifier = Modifier.padding(horizontal = 8.dp).clip(shape)
            .background(if (active) SummitFinish.selectedRow else Color.Transparent)
            .semantics { selected = active },
        onClick = onClick
    )
}

@Composable
internal fun SummitDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(28.dp)
    AlertDialog(
        onDismissRequest = onDismissRequest, confirmButton = confirmButton,
        title = title, text = text, dismissButton = dismissButton,
        shape = shape, containerColor = SummitFinish.dialog, tonalElevation = 0.dp,
        titleContentColor = Cream, textContentColor = Oat,
        modifier = Modifier.border(summitRim(.17f), shape)
    )
}
