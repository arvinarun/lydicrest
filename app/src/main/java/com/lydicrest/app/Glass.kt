package com.lydicrest.app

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

private val rail = Color(0xFF0C0D0F)
private val dockSelection = Color(0xFF1D1A19)
private val dockAccent = Color(0xFFC69C78)
private val inactive = Mist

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
    val position = animateFloatAsState(if (sharedPosition == null) selected.toFloat() else 0f,
        tween(SummitFinish.Tab, easing = glide), label = "Selected tab")
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val isDock = icon != null
    val accent = if (isDock) dockAccent else Amber
    val surface = if (isDock) Modifier.summitSurface(SummitFinish.dock, 20, .19f)
        else Modifier.background(rail)
    Box(modifier.clip(RoundedCornerShape(20.dp)).then(surface).padding(4.dp)) {
        // Move the selected surface and accent together without shifting the hit areas.
        Box(Modifier.matchParentSize()) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(1f / labels.size)
                .graphicsLayer {
                    translationX = size.width * (sharedPosition?.invoke() ?: position.value) * direction
                }
                .background(if (isDock) dockSelection else Color.Transparent, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.TopCenter) {
                Spacer(Modifier.width(28.dp).height(2.dp).background(accent, RoundedCornerShape(1.dp)))
            }
        }
        Row(Modifier.fillMaxWidth().selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
            labels.forEachIndexed { index, label ->
                val source = remember { MutableInteractionSource() }
                val held by source.collectIsPressedAsState()
                val hover by source.collectIsHoveredAsState()
                val focused by source.collectIsFocusedAsState()
                val scale = animateFloatAsState(if (held) .975f else 1f, tween(if (held) SummitFinish.Down else 105, easing = glide), label = "Press")
                val active = selected == index
                val tint by androidx.compose.animation.animateColorAsState(
                    if (active && isDock) Amber else if (active) Latte else inactive,
                    tween(120, easing = glide), label = "Tab tint"
                )
                Column(Modifier.weight(1f).graphicsLayer { scaleX = scale.value; scaleY = scale.value }
                    .clip(RoundedCornerShape(15.dp))
                    .then(if (focused) Modifier.border(2.dp, Amber, RoundedCornerShape(15.dp)) else Modifier)
                    .background(if (hover) Color(0x0EFFFFFF) else Color.Transparent)
                    .selectable(active, interactionSource = source, indication = LocalIndication.current,
                        role = Role.Tab, onClick = { if (!active) select(index) })
                    .heightIn(min = 48.dp).padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)) {
                    icon?.invoke(index, tint)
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
