package com.lydicrest.app

import androidx.compose.animation.core.*
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

@Composable
internal fun Chevron(open: Boolean) {
    val angle = animateFloatAsState(if (open) 180f else 0f, tween(165, easing = glide), label = "Disclosure")
    Canvas(Modifier.size(22.dp).graphicsLayer { rotationZ = angle.value }) {
        val u = size.width / 22
        drawLine(Latte, Offset(6*u, 9*u), Offset(11*u, 14*u), 1.7f*u, StrokeCap.Round)
        drawLine(Latte, Offset(11*u, 14*u), Offset(16*u, 9*u), 1.7f*u, StrokeCap.Round)
    }
}

// Each path describes one side of a figure on a 64 × 100 grid.
private val highlights = mapOf(
    "chest" to "M33 24 Q39 21 46 25 L44 31 Q39 34 33 31 Z",
    "back" to "M33 18 L45 23 Q43 34 39 39 L33 46 Z",
    "shoulders" to "M33 16 Q40 20 47 21 Q52 23 51 30 L45 27 L43 23 L33 21 Z",
    "biceps" to "M46 28 Q51 27 52 37 L48 39 Q44 34 46 28 Z",
    "triceps" to "M48 27 Q52 27 53 36 L50 40 L47 34 Z",
    "forearms" to "M49 40 L54 38 Q57 43 58 50 L55 51 Z",
    "abs" to "M33 34 L39 34 L38 38 L33 38 Z M33 40 L38 40 L38 43 L33 43 Z M33 45 L38 45 L35 50 L33 50 Z",
    "legs" to "M34 54 L42 50 Q46 59 41 70 L37 70 Z M38 74 L43 73 Q46 78 41 90 L39 89 Z",
    "neck" to "M33 14 L36 13 L37 17 L41 19 L33 21 Z"
)

@Composable
private fun MuscleFigure(id: String) {
    Spacer(Modifier.size(52.dp, 80.dp).drawWithCache {
        fun path(data: String) = PathParser().parsePathString(data).toPath()
        val outline = path("M32 3 Q39 3 37 11 L36 14 L37 17 L47 20 Q53 21 53 31 L55 38 Q58 41 59 50 L61 55 L59 58 L55 54 L53 49 L47 40 L44 32 L41 43 Q47 56 44 65 L43 71 Q46 78 42 90 L44 96 L37 96 L36 90 L35 73 L32 57")
        val rear = id == "back" || id == "triceps"
        val detail = path(if (rear) "M32 18 L32 44 M33 23 L44 26 L37 32 M33 51 Q39 55 43 51"
            else "M32 23 L42 21 M32 31 Q40 35 44 30 M32 55 L42 47 M37 71 L42 71")
        val focus = highlights[id]?.let { path(it) }
        val ink = Stroke(1.3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val unit = minOf(size.width / 64f, size.height / 100f)
        onDrawBehind {
            scale(unit, unit, Offset.Zero) {
                repeat(2) { side ->
                    scale(if (side == 0) 1f else -1f, 1f, Offset(32f, 0f)) {
                        drawPath(outline, Mist.copy(alpha = .78f), style = ink)
                        drawPath(detail, Mist.copy(alpha = .43f), style = ink)
                        focus?.let {
                            drawPath(it, Amber.copy(alpha = .58f))
                            drawPath(it, Amber, style = ink)
                        }
                    }
                }
            }
        }
    })
}

@Composable
internal fun MuscleSection(
    id: String, name: String, expanded: Boolean, toggle: () -> Unit,
    summary: @Composable ColumnScope.() -> Unit, content: @Composable ColumnScope.() -> Unit
) {
    Panel {
        Row(Modifier.fillMaxWidth().semantics {
            stateDescription = if (expanded) "Expanded" else "Collapsed"
        }.clickable(onClick = toggle).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MuscleFigure(id)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(name, style = MaterialTheme.typography.titleLarge)
                summary()
            }
            Chevron(expanded)
        }
        AnimatedVisibility(expanded,
            enter = fadeIn(tween(95)) + expandVertically(tween(180, easing = glide)),
            exit = fadeOut(tween(65)) + shrinkVertically(tween(140, easing = glide))) {
            Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
        }
    }
}

@Composable
internal fun ExerciseRow(name: String, action: String = "", onClick: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().background(Ink.copy(alpha = .62f), RoundedCornerShape(13.dp))
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .heightIn(min = if (onClick == null) 42.dp else 52.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        if (action.isNotEmpty()) Text(action, color = Latte, style = MaterialTheme.typography.labelMedium)
    }
}
