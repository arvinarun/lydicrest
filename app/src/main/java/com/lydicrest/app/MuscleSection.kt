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
internal fun MuscleFigure(id: String, small: Boolean = false, active:Boolean=false) {
    val light=animateFloatAsState(if(active) 1.2f else 1f,tween(if(MotionOn.current) 420 else 0,easing=CubicBezierEasing(.42f,0f,.58f,1f)),label="Anatomy")
    Spacer(Modifier.size(if (small) 34.dp else if (compact) 34.dp else 44.dp, if (small) 54.dp else 66.dp).graphicsLayer { colorFilter=if(light.value>1f) brightness(light.value) else null }.drawWithCache {
        fun path(data: String) = PathParser().parsePathString(data).toPath()
        val outline = path("M32 3 Q39 3 37 11 L36 14 L37 17 L47 20 Q53 21 53 31 L55 38 Q58 41 59 50 L61 55 L59 58 L55 54 L53 49 L47 40 L44 32 L41 43 Q47 56 44 65 L43 71 Q46 78 42 90 L44 96 L37 96 L36 90 L35 73 L32 57")
        val rear = id == "back" || id == "triceps"
        val detail = path(if (rear) "M32 18 L32 44 M33 23 L44 26 L37 32 M33 51 Q39 55 43 51"
            else "M32 23 L42 21 M32 31 Q40 35 44 30 M32 55 L42 47 M37 71 L42 71")
        val focus = highlights[id]?.let { path(it) }
        val ink = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val unit = minOf(size.width / 64f, size.height / 100f)
        onDrawBehind {
            translate((size.width-64*unit)/2, (size.height-100*unit)/2) {
            scale(unit, unit, Offset.Zero) {
                repeat(2) { side ->
                    scale(if (side == 0) 1f else -1f, 1f, Offset(32f, 0f)) {
                        drawPath(outline, Muted.copy(alpha = .78f), style = ink)
                        drawPath(detail, Muted.copy(alpha = .43f), style = ink)
                        focus?.let {
                            drawPath(it, Blue.copy(alpha = .58f))
                            drawPath(it, Blue, style = ink)
                        }
                    }
                }
            }
        }
        }
    })
}

@Composable internal fun GroupHeader(group: MuscleGroup, count: Int, goal: Int, expanded: Boolean = false,
    order: Int? = null, library: String? = null, toggle: () -> Unit) {
    val chosen = order != null && order > 0
    val source=remember { MutableInteractionSource() }
    val hover by source.collectIsHoveredAsState()
    val active=chosen || expanded
    val motion=MotionOn.current
    val offset=animateFloatAsState(if(active || hover) 3f else 0f,tween(if(motion) 320 else 0,easing=glide),label="Group")
    val title by animateColorAsState(if(active) Color(0xffd6edff) else Ink,
        tween(if(motion) 240 else 0,easing=CubicBezierEasing(.25f,.1f,.25f,1f)),label="Group title")
    val settle=remember(chosen,motion) { Animatable(if(chosen && motion) .84f else 1f) }
    LaunchedEffect(settle) {
        if(chosen && motion) settle.animateTo(1f,keyframes {
            durationMillis=320
            0.84f at 0 using glide
            1.06f at 208 using glide
        })
    }
    Row(Modifier.fillMaxWidth().heightIn(min = 91.dp).semantics {
        if (order == null) stateDescription = if (expanded) "Expanded" else "Collapsed"
    }.tap(toggle, groupHead=true, source=source, checked = order?.let { chosen })
        .padding(vertical = 9.dp), horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        MuscleFigure(group.id,active=active)
        Column(Modifier.weight(1f).graphicsLayer { translationX=offset.value*density }) {
            if (library != null) {
                Text(group.name, style = typeScale.titleLarge,color=title)
                Small(library)
            } else TargetReadout(group.name,count,goal,titleColor=title)
        }
        if (order == null) Chevron(expanded)
        else Box(Modifier.size(31.dp).graphicsLayer { scaleX=settle.value; scaleY=settle.value }.background(if (chosen) Slate else Color.Transparent,CircleShape)
            .border(1.dp,Color(0xff858382),CircleShape), contentAlignment = Alignment.Center) {
            if (chosen) Text(order.toString(), fontWeight = FontWeight.Bold)
        }
    }
}
@Composable internal fun TargetReadout(title: String, count: Int, goal: Int, group: Boolean = true, titleColor:Color=Ink) {
    val style = if (group) typeScale.titleLarge else type(16,23,FontWeight.Bold)
    if (largeType) {
        Text(title,style = style,color=titleColor)
        Small(qty(count,goal))
    } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, Modifier.weight(1f), style = style,color=titleColor)
        Small(qty(count,goal))
    }
    ProgressIndicator(count,goal)
}
internal fun TargetCategory.displayLabel(peers: List<TargetCategory>): String {
    val number = peers.filter { it.muscleGroupId == muscleGroupId }.indexOfFirst { it.id == id } + 1
    val title = if (number > 0) "Target $number" else name
    return title + when {
        isSkill -> " · Skill"
        isAnchor -> " · Anchor"
        else -> ""
    }
}
