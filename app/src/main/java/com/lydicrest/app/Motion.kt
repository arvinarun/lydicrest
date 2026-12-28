package com.lydicrest.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

internal val glide = CubicBezierEasing(.2f, .72f, .26f, 1f)

// Keep the hit area and Material ripple. Only the drawn surface moves.
@Composable
private fun Modifier.pressDepth(source: MutableInteractionSource): Modifier {
    val down by source.collectIsPressedAsState()
    val over by source.collectIsHoveredAsState()
    val focused by source.collectIsFocusedAsState()
    val depth = animateFloatAsState(
        when { down -> 1f; over -> -.24f; else -> 0f },
        tween(if (down) SummitFinish.Down else SummitFinish.Up, easing = glide), label = "Button depth"
    )
    return graphicsLayer {
        val amount = depth.value
        scaleX = 1f - .018f * amount
        scaleY = 1f - .025f * amount
        translationY = .8.dp.toPx() * amount
    }.then(if (focused) Modifier.border(2.dp, Cream, RoundedCornerShape(50)) else Modifier)
}

@Composable
internal fun FluidButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val finish = if (enabled) Modifier.summitSurface(SummitFinish.primary, 999, .21f) else Modifier
    Button(onClick, modifier.pressDepth(source).then(finish), enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Cream),
        interactionSource = source, content = content)
}

@Composable
internal fun FluidOutlinedButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    OutlinedButton(onClick, modifier.pressDepth(source), enabled = enabled,
        contentPadding = contentPadding,
        interactionSource = source, content = content)
}

@Composable
internal fun FluidTextButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    TextButton(onClick, modifier.pressDepth(source), enabled = enabled,
        interactionSource = source, content = content)
}

@Composable
internal fun StartupPlaceholder() {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(140)
        visible = true
    }
    if (!visible) return
    val fill = Mist.copy(alpha = .09f)
    Column(Modifier.statusBarsPadding().widthIn(max = 720.dp).fillMaxSize().padding(18.dp)
        .semantics {
            contentDescription = "Loading training data"
            progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        }, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Spacer(Modifier.width(138.dp).height(40.dp).background(fill, RoundedCornerShape(16.dp)))
        Spacer(Modifier.fillMaxWidth().height(214.dp).background(fill, RoundedCornerShape(26.dp)))
        repeat(3) {
            Spacer(Modifier.fillMaxWidth().height(76.dp).background(fill, RoundedCornerShape(20.dp)))
        }
    }
}
