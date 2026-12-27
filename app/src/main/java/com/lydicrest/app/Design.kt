package com.lydicrest.app

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import kotlin.math.*

internal val Sage = Color(0xFFB7D4AE)
internal val Latte = Color(0xFFE3B995)
internal val Mist = Color(0xFFBDC5B9)
internal val Ink = Color(0xFF101410)
internal val palette = darkColorScheme(
    primary = Sage, onPrimary = Ink, primaryContainer = Color(0xFF374C37),
    onPrimaryContainer = Color(0xFFE4F5DB), secondary = Latte, onSecondary = Ink,
    secondaryContainer = Color(0xFF48563D), onSecondaryContainer = Color(0xFFF1F7E5),
    tertiary = Latte, background = Ink, onBackground = Color(0xFFF6F4EB),
    surface = Color(0xFF191F1A), surfaceVariant = Color(0xFF394238),
    onSurface = Color(0xFFF6F4EB), onSurfaceVariant = Mist,
    surfaceContainerLowest = Ink, surfaceContainerLow = Color(0xFF1F2620),
    surfaceContainer = Color(0xFF232922), surfaceContainerHigh = Color(0xFF2A3129),
    surfaceContainerHighest = Color(0xFF343C32), surfaceTint = Sage,
    outline = Color(0xFF818B7E), outlineVariant = Color(0xFF41493E)
)
private val base = Typography()
internal val typeScale = Typography(
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Medium, letterSpacing = (-1).sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Medium, letterSpacing = (-0.7).sp),
    titleLarge = base.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Medium),
    bodySmall = base.bodySmall.copy(fontSize = 13.sp, lineHeight = 19.sp),
    labelLarge = base.labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
)
internal val forms = Shapes(
    extraSmall = RoundedCornerShape(12.dp), small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
internal fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(modifier.fillMaxWidth().clip(shape)
        .background(Brush.linearGradient(listOf(Color(0xE62B332B), Color(0xF21A201B))))
        .border(1.dp, Brush.linearGradient(listOf(Color(0x32F6FFDF), Color(0x0AFFFFFF))), shape)
        .animateContentSize(tween(190)), content = content)
}

@Composable
internal fun Caption(label: String) {
    Text(label.uppercase(), color = Latte, fontFamily = FontFamily.Monospace,
        letterSpacing = 1.4.sp, style = MaterialTheme.typography.labelMedium)
}

@Composable
internal fun Heading(title: String, section: String, back: (() -> Unit)? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (back != null) TextButton(onClick = back) { Text("←  Back") }
        Caption(section)
        Text(title, style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
internal fun EmptyNote(title: String, hint: String) {
    Panel {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(hint, color = Mist, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

internal enum class Page(val title: String) {
    Home("Home"), Progress("Progress"), History("History"), Library("Library"),
    Weight("Bodyweight"), Settings("Settings"), Backup("Data & backup"), Select("New workout"), Detail("Summary");

    companion object {
        val tabs = listOf(Home, Progress, History, Library)
    }
}

@Composable
internal fun Dock(current: Page, go: (Page) -> Unit) {
    Row(Modifier.navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)
        .widthIn(max = 600.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp))
        .background(Color(0xED232A22)).border(1.dp, Color(0x33DBEED4), RoundedCornerShape(28.dp))
        .padding(5.dp)) {
        Page.tabs.forEach { page ->
            val active = page == current
            val touch = remember { MutableInteractionSource() }
            val held by touch.collectIsPressedAsState()
            val hovered by touch.collectIsHoveredAsState()
            val scale by animateFloatAsState(if (held) .95f else 1f, tween(95), label = "Press")
            val tint by animateColorAsState(if (active) Sage else Mist, label = "Tab tint")
            val light by animateColorAsState(when {
                active -> Color(0xFF374735)
                hovered -> Color(0x264D6749)
                else -> Color.Transparent
            }, label = "Tab light")
            Column(Modifier.weight(1f).graphicsLayer { scaleX = scale; scaleY = scale }
                .clip(RoundedCornerShape(22.dp)).background(light)
                .selectable(active, interactionSource = touch, indication = LocalIndication.current,
                    role = Role.Tab, onClick = { go(page) }).padding(vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Canvas(Modifier.size(22.dp)) {
                    val u = size.width / 24
                    fun line(a:Int,b:Int,c:Int,d:Int) = drawLine(tint,Offset(a*u,b*u),Offset(c*u,d*u),1.8f*u,StrokeCap.Round)
                    when (page) {
                        Page.Home -> { line(2,11,12,3); line(12,3,22,11); line(5,9,5,21); line(5,21,19,21); line(19,21,19,9); line(12,21,12,15) }
                        Page.Progress -> { line(4,20,4,15); line(9,20,9,8); line(14,20,14,12); line(19,20,19,4) }
                        Page.History -> { drawCircle(tint,9*u,style=Stroke(1.8f*u)); line(12,7,12,12); line(12,12,16,14) }
                        else -> { line(4,4,4,20); line(9,4,9,20); line(14,6,19,20) }
                    }
                }
                Text(page.title, color = tint, style = MaterialTheme.typography.labelMedium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

@Composable
internal fun WeekDial(done: Int, goal: Int) {
    val fraction by animateFloatAsState(if (goal > 0) done.toFloat() / goal else 0f, tween(380), label = "Sets")
    Box(Modifier.size(106.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            repeat(60) { i ->
                val angle = (i * 6 - 90) * PI / 180
                val dir = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                drawCircle(if (i < fraction * 60) Sage else Color(0xFF505C4E),
                    r * .031f, center + dir * (r * .94f))
                if (i < (fraction - 1) * 60) drawCircle(Latte, r * .022f, center + dir * (r * .83f))
            }
        }
        Text(if (goal > 0) "${done.toLong()*100/goal}%" else "—", color = Sage,
            fontFamily = FontFamily.Monospace, fontSize = 17.sp)
    }
}
