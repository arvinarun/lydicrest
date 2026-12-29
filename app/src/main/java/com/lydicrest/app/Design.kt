package com.lydicrest.app

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.activity.compose.BackHandler
import com.lydicrest.app.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.*
import java.time.format.DateTimeFormatter

internal val Ink = Color(0xfff3f6f9)
internal val Muted = Color(0xffbfc8cf)
internal val Action = Color(0xffc4d6e4)
internal val Slate = Color(0xff506478)
internal val Blue = Color(0xff9cb3c7)
internal val Ground = Color(0xff141618)
internal val SurfaceTone = Color(0xff1e2124)
internal val Wash = Color(0xff2b2f33)
internal val Rule = Color(0xff3b4146)
internal val Track = Color(0xff3c3e41)
internal val Danger = Color(0xffff9a8f)
internal val Trail = Color(0xffe0edf5)
internal val WeeklyFill = Color(0xffa6c1d6)
internal val Sage = Color(0xffb6d5c4)
internal val Plum = Color(0xffd8bed5)
internal val palette = darkColorScheme(
    primary = Action, onPrimary = Ground, secondary = Blue, onSecondary = Ground,
    background = Ground, onBackground = Ink, surface = SurfaceTone, onSurface = Ink,
    surfaceVariant = Wash, onSurfaceVariant = Muted, outline = Color(0xff767475),
    outlineVariant = Rule, error = Danger, scrim = Color(0x99050506)
)
internal fun type(size: Int, line: Int, weight: FontWeight = FontWeight.Normal,
    tracking: Float = -size * .015f, mono: Boolean = false) = TextStyle(
    fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, letterSpacing = tracking.sp,
    fontFeatureSettings = "tnum", fontFamily = if (mono) FontFamily.Monospace else FontFamily.SansSerif
)
internal val typeScale = Typography(
    headlineLarge = type(36,39,FontWeight.Bold,-1.98f),
    headlineMedium = type(23,27,FontWeight.Bold,-1.035f),
    titleLarge = type(18,22,FontWeight.Bold,-.54f),
    bodyLarge = type(16,23), bodyMedium = type(16,23), bodySmall = type(13,20,FontWeight.Medium,0f),
    labelLarge = type(15,20,FontWeight.SemiBold), labelSmall = type(11,16,FontWeight.Bold,1.3f,true)
)
internal val forms = Shapes(small = RoundedCornerShape(13.dp), medium = RoundedCornerShape(17.dp),
    large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(26.dp))
internal val gutter: Dp @Composable get() = if (compact) 14.dp else 21.dp
internal val compact: Boolean @Composable get() = LocalConfiguration.current.screenWidthDp < 366
internal val largeType: Boolean @Composable get() = LocalDensity.current.fontScale >= 1.3f
internal val pagePadding: PaddingValues @Composable get() = PaddingValues(start = gutter, end = gutter, bottom = 24.dp)

@Composable internal fun Heading(title: String, section: String) {
    Text(section.uppercase(), Modifier.padding(top = 23.dp, bottom = 5.dp), color = Muted, style = typeScale.labelSmall)
    Text(title, Modifier.padding(bottom = 22.dp), style = typeScale.headlineLarge)
}
@Composable internal fun Section(title: String, trailing: String? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 21.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = typeScale.headlineMedium)
        if (trailing != null) Small(trailing)
    }
}
@Composable internal fun Small(value: String, modifier: Modifier = Modifier, color: Color = Muted) {
    Text(value, modifier, color = color, style = typeScale.bodySmall)
}
@Composable internal fun Copy(value: String, error: Boolean = false) {
    Text(value, Modifier.padding(top = 10.dp, bottom = 16.dp), color = if (error) Danger else Muted)
}
@Composable internal fun Panel(modifier: Modifier = Modifier, banner: Boolean = false,
    content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(17.dp)
    Column(modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp)
        .then(if (banner) Modifier.clip(shape).highGradient(120,0f to SurfaceTone, .72f to Rule, 1f to Rule)
            else Modifier.background(Wash, shape))
        .padding(if (banner) 22.dp else 16.dp), content = content)
}
@Composable internal fun Line() = HorizontalDivider(color = Rule)
@Composable internal fun EmptyNote(title: String, hint: String) {
    Section(title)
    Copy(hint)
}
@Composable internal fun Actions(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp).height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
        content = content)
    Line()
}
@Composable internal fun Footer(label: String, enabled: Boolean = true, action: () -> Unit) {
    Column(Modifier.background(SurfaceTone).arrival(260)) {
        Line()
        Primary(label, enabled, Modifier.padding(horizontal = 19.dp, vertical = 9.dp), action)
    }
}
@Composable internal fun Primary(label: String, enabled: Boolean = true, modifier: Modifier = Modifier, action: () -> Unit) {
    Row(modifier.fillMaxWidth().heightIn(min = 57.dp).tap(action, enabled, 16, Slate, Blue, 4)
        .padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = type(17,21,FontWeight.SemiBold))
        Glyph(5, Ink)
    }
}
@Composable internal fun Link(label: String, modifier: Modifier = Modifier, color: Color = Action,
    icon: Int? = null, soft: Boolean = false, enabled: Boolean = true, endIcon: Int? = null, action: () -> Unit) {
    Row(modifier.heightIn(min = 48.dp).tap(action, enabled, if (soft) 12 else 0,
        if (soft) Wash else Color.Transparent).padding(horizontal = if (soft) 17.dp else 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) Glyph(icon, color)
        Text(label, color = color, style = typeScale.labelLarge, modifier = Modifier.weight(1f,false))
        if (endIcon != null) Glyph(endIcon, color)
    }
}
@Composable internal fun GlyphButton(index: Int, label: String, enabled: Boolean = true, action: () -> Unit) {
    Box(Modifier.size(48.dp).semantics { contentDescription = label }
        .tap(action, enabled, 24, if (index == 4) Color(0x09ffffff) else Color.Transparent),
        contentAlignment = Alignment.Center) { Glyph(index) }
}
@Composable internal fun ActionRow(label: String, enabled: Boolean = true, action: () -> Unit) {
    val interaction=remember { MutableInteractionSource() }
    Row(Modifier.fillMaxWidth().heightIn(min = 55.dp).tap(action, enabled,source=interaction), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = typeScale.labelLarge, color = Action)
        Glyph(5,modifier=rowShift(interaction))
    }
    Line()
}

internal enum class Page(val title: String) {
    Home("Home"), Progress("Progress"), History("History"), Library("Library"),
    Weight("Bodyweight"), Settings("Settings"), Backup("Data & backup"), Select("New workout"), Detail("Summary");

    companion object {
        val tabs = listOf(Home, Progress, History, Library)
    }
}


@Composable internal fun ActionText(label: String, note: String? = null, action: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min=55.dp).tap(action).padding(vertical=12.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        Text(label,Modifier.weight(1f),style=typeScale.labelLarge,color=Action)
        if (note!=null) Small(note)
    }
    Line()
}

// Project the rectangle onto the CSS gradient axis so stops hold at any aspect ratio.
internal fun Modifier.highGradient(angle: Int, vararg stops: Pair<Float, Color>): Modifier = drawWithCache {
    val radians = Math.toRadians(angle.toDouble())
    val direction = Offset(kotlin.math.sin(radians).toFloat(), -kotlin.math.cos(radians).toFloat())
    val half = size.width * kotlin.math.abs(direction.x) / 2 + size.height * kotlin.math.abs(direction.y) / 2
    val delta = direction * half.coerceAtLeast(0.5f)
    val brush = Brush.linearGradient(*stops, start = size.center - delta, end = size.center + delta)
    onDrawBehind { drawRect(brush) }
}
