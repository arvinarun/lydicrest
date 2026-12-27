package com.lydicrest.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val rim = Brush.linearGradient(listOf(
    Color(0x49FFE1BE), Color(0x18FFFFFF), Color(0x0AFFFFFF), Color(0x40FDC499)
))
private val reflection = Brush.verticalGradient(listOf(Color(0x16FFFFFF), Color.Transparent))
private val smoked = Brush.linearGradient(listOf(Color(0xDC333337), Color(0xE41F1E20), Color(0xDC292729)))
private val lens = Brush.linearGradient(listOf(Color(0x88755C48), Color(0x553B2B22), Color(0x78694630)))

internal fun Modifier.glass(shape: Shape) = clip(shape).background(smoked)
    .background(reflection).border(1.dp, rim, shape)

@Composable
internal fun Crest(modifier: Modifier = Modifier, tint: Color = Color.Unspecified) {
    Icon(painterResource(R.drawable.crest), contentDescription = null, modifier = modifier, tint = tint)
}

@Composable
internal fun TabRail(
    labels: List<String>, selected: Int, select: (Int) -> Unit, modifier: Modifier,
    sharedPosition: (() -> Float)? = null,
    icon: (@Composable (Int, Color) -> Unit)? = null
) {
    val position = animateFloatAsState(if (sharedPosition == null) selected.toFloat() else 0f, spring(dampingRatio = 1f, stiffness = 620f), label = "Lens position")
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val shape = RoundedCornerShape(30.dp)
    Box(modifier.glass(shape).padding(5.dp)) {
        // The lens follows the measured tab width and scales with font size.
        Box(Modifier.matchParentSize()) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(1f / labels.size)
                .graphicsLayer {
                    val x = sharedPosition?.invoke() ?: position.value
                    val travel = kotlin.math.abs(selected - x).coerceAtMost(1f)
                    translationX = size.width * x * direction
                    scaleX = 1f + travel * .075f
                    scaleY = 1f - travel * .045f
                }
                .clip(RoundedCornerShape(25.dp)).background(lens).background(reflection)
                .border(1.dp, rim, RoundedCornerShape(25.dp)))
        }
        Row(Modifier.fillMaxWidth().selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
            labels.forEachIndexed { index, label ->
                val source = remember { MutableInteractionSource() }
                val held by source.collectIsPressedAsState()
                val hover by source.collectIsHoveredAsState()
                val scale = animateFloatAsState(if (held) .967f else 1f, tween(if (held) 60 else 150, easing = glide), label = "Press")
                val wash by animateColorAsState(when {
                    held -> Color(0x20FFE1BE)
                    hover -> Color(0x12FFFFFF)
                    else -> Color.Transparent
                }, tween(95), label = "Glass reflection")
                val active = selected == index
                val tint by animateColorAsState(if (active) Cream else Mist, tween(115), label = "Tab ink")
                Column(Modifier.weight(1f).graphicsLayer { scaleX = scale.value; scaleY = scale.value }
                    .clip(RoundedCornerShape(25.dp))
                    .background(wash)
                    .selectable(active, interactionSource = source, indication = LocalIndication.current,
                        role = Role.Tab, onClick = { if (!active) select(index) })
                    .heightIn(min = 48.dp).padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)) {
                    icon?.invoke(index, if (active) Amber else tint)
                    Text(label, color = tint, style = if (icon == null) MaterialTheme.typography.labelLarge
                        else MaterialTheme.typography.labelMedium,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        }
    }
}

@Composable
internal fun SessionTabs(previous: Boolean, position: (() -> Float)?, switch: () -> Unit) {
    TabRail(listOf("Current", "Previous"), if (previous) 1 else 0, { switch() },
        Modifier.widthIn(max = 420.dp).fillMaxWidth(), sharedPosition = position)
}

@Composable
internal fun Dock(current: Page, go: (Page) -> Unit) {
    TabRail(Page.tabs.map { it.title }, Page.tabs.indexOf(current), { go(Page.tabs[it]) },
        Modifier.navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)
            .widthIn(max = 600.dp).fillMaxWidth()) { index, tint ->
        val page = Page.tabs[index]
        if (page == Page.Home) Crest(Modifier.size(22.dp), tint)
        else Canvas(Modifier.size(22.dp)) {
            val u = size.width / 24
            fun line(a: Int, b: Int, c: Int, d: Int) =
                drawLine(tint, Offset(a*u,b*u), Offset(c*u,d*u), 1.8f*u, StrokeCap.Round)
            when (page) {
                Page.Progress -> { line(4,20,4,15); line(9,20,9,8); line(14,20,14,12); line(19,20,19,4) }
                Page.History -> {
                    drawCircle(tint, 9*u, style = Stroke(1.8f*u))
                    line(12,7,12,12); line(12,12,16,14)
                }
                else -> { line(4,4,4,20); line(9,4,9,20); line(14,6,19,20) }
            }
        }
    }
}
