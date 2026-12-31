package com.lydicrest.app

import androidx.compose.ui.res.painterResource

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

// Exact 24-unit icon paths from Highline Source/Lydicrest.tsx.
private val paths = listOf(
  "M3 11 12 3l9 8v10h-6v-7H9v7H3Z",
  "M4 20v-6m7 6V4m7 16V9",
  "M3 12a9 9 0 1 0 3-6L3 9m0-6v6h6m3-1v5l3 2",
  "M12 6Q8 3 2 4V19Q8 18 12 21ZM12 6Q16 3 22 4V19Q16 18 12 21Z",
  "M4 7h8m4 0h4M4 17h3m4 0h9M16 7a2 2 0 1 1-4 0 2 2 0 1 1 4 0M11 17a2 2 0 1 1-4 0 2 2 0 1 1 4 0",
  "M4 12h16m-7-7 7 7-7 7",
  "M20 12H4m7 7-7-7 7-7",
  "M6 9l6 6 6-6",
  "M4 7h16M9 7V4h6v3M6 7l1 14h10l1-14m-6 4v6",
  "M4 4h16v16H4zM8 9q4-4 8 0m-4 2 2-3",
  "M5 4h14l2 4v12H3V8zM3 8h18m-11 4h4",
  "M4 12l5 5L20 6",
  "M6 6l12 12M18 6 6 18",
  "M12 4v16M4 12h16",
).map { PathParser().parsePathString(it).toPath() }

@Composable internal fun Glyph(index: Int, tint: Color = Action, modifier: Modifier = Modifier) {
    Canvas(modifier.size(21.dp)) {
        scale(size.width / 24f, pivot = Offset.Zero) {
            drawPath(paths[index], tint, style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
@Composable internal fun Chevron(open: Boolean) {
    val angle = animateFloatAsState(if (open) 180f else 0f, tween(240,easing = glide), label = "Expand")
    Glyph(7, Ink, Modifier.graphicsLayer { rotationZ = angle.value })
}
@Composable internal fun Rail(labels: List<String>, index: Int, modifier: Modifier = Modifier,
    dock: Boolean = false, counts: List<String>? = null, position: (() -> Float)? = null, choose: (Int) -> Unit) {
    val animated = animateFloatAsState(index.toFloat(), tween(260,easing = glide), label = "Selection")
    val sign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    Box(modifier.background(if (dock) SurfaceTone else Wash, RoundedCornerShape(if (dock) 0.dp else 16.dp))) {
        if (dock) Line()
        Box(Modifier.matchParentSize()) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(1f/labels.size).graphicsLayer {
                translationX = sign * size.width * (position?.invoke() ?: animated.value)
            }, contentAlignment = Alignment.TopCenter) {
                if (dock) Spacer(Modifier.size(38.dp,4.dp).background(Blue,
                    RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp)))
                else Spacer(Modifier.fillMaxSize().padding(3.dp).shadow(3.dp,RoundedCornerShape(13.dp))
                    .background(Rule,RoundedCornerShape(13.dp)))
            }
        }
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            labels.forEachIndexed { i, label ->
                val selected = index == i
                val color = if (selected) Action else Muted
                Column(Modifier.weight(1f).heightIn(min = if (dock) 72.dp else 53.dp)
                    .tap({ if (!selected) choose(i) }, radius = if (dock) 0 else 16, checked = selected, tab = true)
                    .padding(3.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (dock) 5.dp else 0.dp, Alignment.CenterVertically)) {
                    if (dock) DockGlyph(i,color,selected)
                    Text(label, color = color, style = type(if (dock || compact) 12 else 14, if (dock) 15 else 20,FontWeight.SemiBold),
                        textAlign = TextAlign.Center)
                    if (counts!=null) Small(counts[i])
                }
            }
        }
    }
}
@Composable internal fun Top(back: (() -> Unit)? = null, label: String = "Back", date: Long? = null,
    settings: (() -> Unit)? = null, content: @Composable RowScope.() -> Unit = {}) {
    Column(Modifier.background(Ground)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(gutter,4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 13.dp)) {
            Icon(painterResource(R.drawable.crest), "Lydicrest", Modifier.size(32.dp), Blue)
            if (back != null) {
                Link(label, icon = 6, action = back)
                Spacer(Modifier.weight(1f))
            }
            if (date != null) {
                Text(Instant.ofEpochMilli(date).atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("EEEE dd MMM")).uppercase(),
                    Modifier.weight(1f), style = typeScale.labelSmall, textAlign = TextAlign.End, color = Muted)
                if (settings != null) GlyphButton(4,"Settings",action = settings)
            }
            content()
        }
        if (date == null) Line() else Spacer(Modifier.height(1.dp))
    }
}

// Keep each selection animation local to its canvas. A new selection cancels the old clock.
private val switchEase = CubicBezierEasing(.42f,0f,.58f,1f)
private val traceEase = CubicBezierEasing(0f,0f,.58f,1f)
private val rewindEase = CubicBezierEasing(.45f,0f,.16f,1f)
private val leafEase=CubicBezierEasing(.38f,0f,.21f,1f)
private val leafTimes=floatArrayOf(0f,.24f,.5f,.8f,1f)
private val leaves=listOf(
    floatArrayOf(17f,3f,22f,4f,22f,19f,17f,18f,0f),
    floatArrayOf(16f,1f,20f,2f,19f,17f,15f,17f,.7f),
    floatArrayOf(13f,2f,13f,1f,11f,16f,11f,17f,1f),
    floatArrayOf(9f,1f,5f,2f,4f,17f,9f,17f,.6f),
    floatArrayOf(7f,3f,2f,4f,2f,19f,7f,18f,0f)
)

@Composable private fun DockGlyph(index:Int, tint:Color, selected:Boolean) {
    val animate=selected && MotionOn.current
    val duration=when(index) { 0->520; 1->610; 2->620; else->700 }
    val clock=remember(index,animate) { Animatable(if(animate) 0f else duration.toFloat()) }
    LaunchedEffect(clock) {
        if(animate) clock.animateTo(duration.toFloat(),tween(duration,easing=LinearEasing))
    }
    val door=remember { PathMeasure().apply { setPath(paths[0],false) } }
    val segment=remember { Path() }
    val stroke=remember { Stroke(1.8f,cap=StrokeCap.Round,join=StrokeJoin.Round) }
    Canvas(Modifier.size(21.dp)) {
        val ms=clock.value
        scale(size.width/24f,pivot=Offset.Zero) {
            when(index) {
                0 -> {
                    segment.reset()
                    door.getSegment(0f,door.length*(.12f+.88f*traceEase.transform(ms/520f)),segment,true)
                    drawPath(segment,tint,style=stroke)
                }
                1 -> repeat(3) { j ->
                    val t=((ms-65*j)/480).coerceIn(0f,1f)
                    val height=when {
                        t<.28f -> 1f-.55f*switchEase.transform(t/.28f)
                        t<.6f -> .45f+.73f*switchEase.transform((t-.28f)/.32f)
                        else -> 1.18f-.18f*switchEase.transform((t-.6f)/.4f)
                    }
                    val x=4f+7*j
                    val length=when(j) { 0->6; 1->16; else->11 }
                    scale(1f,height,Offset(x,20f)) {
                        drawLine(tint,Offset(x,20f),Offset(x,20f-length),1.8f,StrokeCap.Round)
                    }
                }
                2 -> {
                    rotate(360f*(1f-rewindEase.transform(ms/620f)),Offset(12f,12f)) {
                        drawPath(path("M3 12a9 9 0 1 0 3-6L3 9m0-6v6h6"),tint,style=stroke)
                    }
                    drawPath(path("M12 8v5l3 2"),tint,style=stroke)
                }
                else -> {
                    drawPath(paths[3],tint,style=stroke)
                    if(animate && ms<700f) {
                        val t=ms/700f
                        val i=leafTimes.indexOfFirst { it>t }-1
                        val f=leafEase.transform((t-leafTimes[i])/(leafTimes[i+1]-leafTimes[i]))
                        fun at(k:Int)=leaves[i][k]*(1-f)+leaves[i+1][k]*f
                        segment.reset()
                        segment.moveTo(12f,6f)
                        segment.quadraticTo(at(0),at(1),at(2),at(3))
                        segment.lineTo(at(4),at(5))
                        segment.quadraticTo(at(6),at(7),12f,21f)
                        segment.close()
                        drawPath(segment,tint,alpha=at(8))
                        drawPath(segment,tint,alpha=at(8),style=Stroke(1f))
                    }
                }
            }
        }
    }
}
