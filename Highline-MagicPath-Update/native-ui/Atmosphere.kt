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
import androidx.compose.ui.layout.layout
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

import android.animation.ValueAnimator
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle

private val easeInOut = CubicBezierEasing(.42f,0f,.58f,1f)
private val easeIn = CubicBezierEasing(.42f,0f,1f,1f)

@Composable
internal fun motionEnabled(): Boolean {
    val resolver = LocalContext.current.contentResolver
    var enabled by remember { mutableStateOf(ValueAnimator.areAnimatorsEnabled()) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                enabled = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
            }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return enabled
}


@Composable internal fun Landscape(total: Int, goal: Int, list: LazyListState) {
    val owner = LocalView.current.findViewTreeLifecycleOwner()
    val moving = MotionOn.current
    val inView by remember(list) { derivedStateOf { list.firstVisibleItemIndex == 0 } }
    val phases = remember { List(3) { Animatable(0f) } }
    LaunchedEffect(inView,moving,owner) {
        if (moving && inView && owner != null) owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            phases.forEachIndexed { index, phase ->
                launch {
                    val duration = 6000 - 1000 * index
                    var target = if (phase.targetValue == 0f && phase.value > 0f) 0f else 1f
                    while (true) {
                        withInfiniteAnimationFrameMillis { }
                        phase.animateTo(target,tween((kotlin.math.abs(target-phase.value)*duration).toInt().coerceAtLeast(1), easing = LinearEasing))
                        target = 1f-target
                    }
                }
            }
        }
    }
    val zoom = LocalDensity.current.fontScale.coerceAtLeast(1f)
    Box(Modifier.fillMaxWidth().height((270*zoom).dp).clipToBounds().background(Ground)) {
        Ridge(Modifier.matchParentSize(),0)
        phases.forEachIndexed { i, phase ->
            // Alpha compositing clips to the layer's own bounds. Retain the SVG
            // overhang during translation and rotation, then crop at the sky.
            val side = when (i) {
                0 -> (36 + 12 * zoom).dp
                1 -> 40.dp
                else -> 0.dp
            }
            val vertical = when (i) {
                0 -> 44.dp
                1 -> 14.dp
                else -> 0.dp
            }
            Ridge(Modifier.matchParentSize().layout { measurable, constraints ->
                val dx = side.roundToPx()
                val dy = vertical.roundToPx()
                val width = constraints.maxWidth
                val height = constraints.maxHeight
                val layer = measurable.measure(Constraints.fixed(width + 2 * dx, height + 2 * dy))
                layout(width, height) { layer.place(-dx, -dy) }
            }.graphicsLayer {
                val f = if (moving) easeInOut.transform(phase.value) else .5f
                when (i) {
                    0 -> {
                        translationX = (-27f+61*f)*density
                        translationY = (-10f+25*f)*density
                        rotationZ = -3f+8*f
                        alpha = .68f+.32f*f
                    }
                    1 -> {
                        translationX = (38f-73*f)*density
                        translationY = (7f-19*f)*density
                        alpha = .52f+.48f*f
                    }
                    else -> { translationY = (3f-7*f)*size.height/270; alpha = .45f+.55f*f }
                }
            }.padding(horizontal = side, vertical = vertical),i+1)
        }
        Ridge(Modifier.matchParentSize(),4)
        Column(Modifier.padding(horizontal = gutter, vertical = 4.dp)) {
            Text("Lydicrest",style = type(32,36,FontWeight.Bold,-1.7f), color = Action)
            Spacer(Modifier.height(if (compact) 18.dp else 23.dp))
            val z = if (total > 999) 34 else 55
            Row {
                Text(total.toString(),Modifier.alignByBaseline(), style = type(z,z,FontWeight.Bold,-z*.055f))
                Text(if (total == 1) "set" else "sets",Modifier.padding(start = 6.dp).alignByBaseline(),style = type(17,24,FontWeight.Medium))
            }
            Text(if (goal>0) "Weekly goal · $goal sets" else "This week",Modifier.padding(top = 4.dp),
                style = type(if (compact) 13 else 14,20,FontWeight.Medium), color = Muted)
        }
        Ascent(total,goal)
    }
}

private val stops = listOf(Offset(33f,196f),Offset(99f,185f),Offset(163f,170f),
    Offset(212f,153f),Offset(256f,142f),Offset(322f,79f))

@Composable private fun BoxScope.Ascent(total: Int,goal: Int) {
    val v = if (goal > 0) (total.toFloat()/goal).coerceIn(0f,1f) else 0f
    val k = (5*v).toInt().coerceAtMost(4)
    val pin = stops[k]+(stops[k+1]-stops[k])*(5*v-k)
    val progress = remember { Animatable(0f) }
    LaunchedEffect(v) { progress.snapTo(0f); progress.animateTo(1f,tween(800,easing = glide)) }
    Canvas(Modifier.matchParentSize().semantics { contentDescription = qty(total,goal) }) {
        scale(size.width/400,size.height/270,Offset.Zero) {
            val line = path("M33 196L99 185L163 170L212 153L256 142L322 79")
            drawPath(line,Trail,alpha=.85f,style = Stroke(1.4f,pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f,5f))))
            stops.forEachIndexed { i, p ->
                drawCircle(if (i<=5*v) Trail else Wash,2.7f,p)
                drawCircle(Trail,2.7f,p,style=Stroke(1f))
            }
            val flag = path("M322 78V58l15 4-15 5")
            drawPath(flag,Color(0xff9dbed1))
            drawPath(flag,Trail,style=Stroke(1.3f))
            val completed = Path().apply {
                moveTo(33f,196f)
                for (i in 1..k) lineTo(stops[i].x,stops[i].y)
                lineTo(pin.x,pin.y)
            }
            val measure = PathMeasure().apply { setPath(completed,false) }
            val segment = Path()
            measure.getSegment(0f,measure.length*progress.value,segment,true)
            drawPath(segment,Trail,style=Stroke(3.2f,cap=StrokeCap.Round))
        }
    }
    BoxWithConstraints(Modifier.matchParentSize()) {
        val x = maxWidth*(pin.x/400)
        val y = maxHeight*(pin.y/270)
        Box(Modifier.align(androidx.compose.ui.AbsoluteAlignment.TopLeft).absoluteOffset(x-19.dp,y-19.dp)
            .size(38.dp).background(Brush.radialGradient(listOf(Color(0xccbfe0ec),Color.Transparent)))) {
            Spacer(Modifier.align(Alignment.Center).size(21.dp).background(Color(0x38bfe0ec),CircleShape)
                .padding(4.dp).background(Trail,CircleShape).border(2.dp,Wash,CircleShape))
        }
        Row(Modifier.align(androidx.compose.ui.AbsoluteAlignment.TopLeft)
            .absoluteOffset(x,y+16.dp).graphicsLayer {
                translationX = (-size.width/2).coerceAtLeast(-x.toPx()+2.dp.toPx())
            },verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Canvas(Modifier.size(17.dp,14.dp)) {
                val ridge = Path().apply {
                    moveTo(0f,size.height)
                    lineTo(size.width*.42f,0f)
                    lineTo(size.width*.64f,size.height*.58f)
                    lineTo(size.width*.76f,size.height*.36f)
                    lineTo(size.width,size.height)
                    close()
                }
                drawPath(ridge,Blue)
                val ice = Path().apply {
                    moveTo(size.width*.21f,size.height*.5f)
                    lineTo(size.width*.42f,0f)
                    lineTo(size.width*.6f,size.height*.48f)
                    lineTo(size.width*.42f,size.height*.31f)
                    close()
                }
                drawPath(ice,Trail)
            }
            Text(if (goal>0) "${100L*total/goal}%" else "—", color = Trail,
                style = type(16,19,FontWeight.Bold).copy(shadow = Shadow(Ground, Offset(0f, 1f), 5f)))
        }
    }
}

@Composable internal fun Begin(start: () -> Unit) {
    var fired by remember { mutableStateOf(false) }
    val motion = MotionOn.current
    val source = remember { MutableInteractionSource() }
    val hover by source.collectIsHoveredAsState()
    val sheen = animateFloatAsState(if (fired) .12f else if (hover) -.73f else -1.2f,
        tween(if (fired) 320 else 350,easing = if (fired) CubicBezierEasing(0f,0f,.58f,1f) else glide),label = "Launch light")
    val phase = remember { Animatable(0f) }
    LaunchedEffect(fired) {
        if (fired) {
            if (motion) {
                launch { phase.animateTo(1f,tween(320,easing = LinearEasing)) }
                delay(335)
            }
            start()
        }
    }
    val shape = RoundedCornerShape(16.dp)
    Box(Modifier.padding(horizontal = gutter).fillMaxWidth().heightIn(min = 60.dp).graphicsLayer {
        val f = phase.value
        val t = if (f < .35f) f/.35f else (1f-f)/.65f
        scaleX = 1f-.031f*glide.transform(t)
        scaleY = scaleX
    }.tap({ if (!fired) fired = true },radius = 16,source = source,elevation = 4)
        .clip(shape).highGradient(110,0f to Slate,.58f to Color(0xff394c5d),1f to Color(0xff2a3743))
        .border(1.dp,Brush.verticalGradient(0f to Color(0x889cb3c7),.15f to Color(0x2e9cb3c7)),shape),
        contentAlignment = Alignment.CenterStart) {
        Spacer(Modifier.matchParentSize().graphicsLayer { translationX = size.width*sheen.value }
            .drawBehind { val shift = size.height * .325f
                drawPath(Path().apply { moveTo(shift,0f); lineTo(size.width+shift,0f); lineTo(size.width-shift,size.height); lineTo(-shift,size.height); close() },
                    Brush.horizontalGradient(listOf(Color.Transparent,Color(0x839dbed1)))) })
        Row(Modifier.fillMaxWidth().padding(20.dp,10.dp),horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(30.dp,26.dp).graphicsLayer {
                val f = easeInOut.transform(1f-kotlin.math.abs(phase.value*2-1))
                rotationZ = -32f*(1-f)
                translationY = -6.dp.toPx()*f
            }) {
                scale(size.width/32,pivot = Offset.Zero) {
                    drawPath(path("M2 12h28M5 7v10m5-14v18M22 3v18m5-14v10"),Trail,style=Stroke(2.5f,cap=StrokeCap.Round))
                }
            }
            Text("Start workout",Modifier.weight(1f),style = type(17,23,FontWeight.SemiBold))
            Canvas(Modifier.size(44.dp,20.dp).graphicsLayer {
                val f = phase.value
                translationX = (if (f<.3f) -5*easeIn.transform(f/.3f) else -5+73*easeIn.transform((f-.3f)/.7f))*density
            }) {
                scale(size.width/44,pivot=Offset.Zero) {
                    repeat(3) { i -> translate(i*12f) {
                        drawPath(path("M4 3l7 7-7 7"),Trail,alpha = listOf(.28f,.58f,1f)[i],
                            style=Stroke(2.2f,cap=StrokeCap.Round,join=StrokeJoin.Round))
                    } }
                }
            }
        }
    }
}


