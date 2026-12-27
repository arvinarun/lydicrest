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

import kotlin.math.*

internal val Amber = Color(0xFFE4B88C)
internal val Latte = Color(0xFFE8CDB1)
internal val Mist = Color(0xFFC9BEB6)
internal val Ink = Color(0xFF131416)
internal val Oat = Color(0xFFE1D2C2)
internal val Mocha = Color(0xFF68594F)
internal val Cream = Color(0xFFFFF5E9)
internal val palette = darkColorScheme(
    primary = Amber, onPrimary = Color(0xFF271608), primaryContainer = Color(0xFF58351F),
    onPrimaryContainer = Cream, secondary = Latte, onSecondary = Ink,
    secondaryContainer = Color(0xFF4D3A30), onSecondaryContainer = Cream,
    tertiary = Color(0xFFE49E73), onTertiary = Ink,
    tertiaryContainer = Color(0xFF482C23), onTertiaryContainer = Cream,
    background = Ink, onBackground = Oat,
    surface = Color(0xFF1B1C1F), surfaceVariant = Color(0xFF39393B),
    onSurface = Oat, onSurfaceVariant = Mist,
    surfaceContainerLowest = Ink, surfaceContainerLow = Color(0xFF211F20),
    surfaceContainer = Color(0xFF262629), surfaceContainerHigh = Color(0xFF302B2A),
    surfaceContainerHighest = Color(0xFF393332), surfaceTint = Amber,
    outline = Color(0xFF9C8F84), outlineVariant = Color(0xFF39383A),
    inverseSurface = Cream, inverseOnSurface = Ink, inversePrimary = Color(0xFF79431C)
)
private val base = Typography()
private val editorial = base.headlineLarge.copy(
    fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
    fontSize = 34.sp, lineHeight = 41.sp, letterSpacing = (-1).sp
)
internal val typeScale = Typography(
    headlineLarge = editorial,
    headlineMedium = editorial.copy(fontSize = 29.sp, lineHeight = 36.sp, letterSpacing = (-0.6).sp),
    headlineSmall = editorial.copy(fontSize = 24.sp, lineHeight = 31.sp, letterSpacing = (-0.4).sp),
    titleLarge = base.titleLarge.copy(fontSize = 21.sp, fontWeight = FontWeight.Medium, letterSpacing = (-0.4).sp),
    titleMedium = base.titleMedium.copy(fontSize = 17.sp, lineHeight = 23.sp, letterSpacing = (-0.2).sp),
    bodyLarge = base.bodyLarge.copy(letterSpacing = 0.sp, lineHeight = 24.sp),
    bodyMedium = base.bodyMedium.copy(letterSpacing = 0.1.sp, lineHeight = 21.sp),
    bodySmall = base.bodySmall.copy(fontSize = 13.sp, lineHeight = 19.sp, letterSpacing = 0.12.sp),
    labelMedium = base.labelMedium.copy(letterSpacing = 0.2.sp),
    labelLarge = base.labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp)
)
internal val forms = Shapes(
    extraSmall = RoundedCornerShape(12.dp), small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
internal fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().background(
        Brush.verticalGradient(listOf(Color(0x902B2B2F), Color(0x52232326))),
        RoundedCornerShape(24.dp)
    ), content = content)
}

@Composable
internal fun LedgerRow(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth()) {
        HorizontalDivider(color = Cream.copy(alpha = .095f))
        content()
    }
}

@Composable
internal fun Caption(label: String) {
    Text(label.uppercase(), color = Latte, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium,
        letterSpacing = 1.sp, style = MaterialTheme.typography.labelMedium)
}

@Composable
internal fun Heading(title: String, section: String, back: (() -> Unit)? = null) {
    Column(Modifier.padding(top = 12.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        if (back != null) FluidTextButton(onClick = back) { Text("←  Back") }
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
internal fun WeekDial(done: Int, goal: Int) {
    val fraction by animateFloatAsState(if (goal > 0) done.toFloat() / goal else 0f, tween(285, easing = glide), label = "Sets")
    Box(Modifier.size(106.dp).clip(RoundedCornerShape(50))
        .background(Brush.radialGradient(listOf(Color(0x30201D1D), Color(0x00211815)))),
        contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            repeat(60) { i ->
                val angle = (i * 6 - 90) * PI / 180
                val dir = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                drawCircle(if (i < fraction * 60) Amber else Color(0xFF957961),
                    r * .033f, center + dir * (r * .94f))
                if (i < (fraction - 1) * 60) drawCircle(Latte, r * .022f, center + dir * (r * .83f))
            }
        }
        Text(if (goal > 0) "${done.toLong()*100/goal}%" else "—", color = Amber,
            fontWeight = FontWeight.Medium, fontSize = 18.sp)
    }
}
