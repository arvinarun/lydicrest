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
import kotlin.math.sin
import kotlin.math.cos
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
    val heightPx=with(LocalDensity.current) { (270*fontScale.coerceAtLeast(1f)).dp.roundToPx() }
    val inView by remember(list,heightPx) { derivedStateOf {
        list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset < heightPx
    } }
    val focused=androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused
    // Observe time only from draw/layer blocks. The list and text never recompose per frame.
    val time = remember { mutableLongStateOf(0L) }
    val wave = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(inView,moving,owner,focused) {
        if (!moving) {
            time.longValue = 0
            wave.floatValue = 0f
        } else if (inView && focused && owner != null) owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var last = withInfiniteAnimationFrameMillis { it }
            var drawn = last
            while (true) {
                val now = withInfiniteAnimationFrameMillis { it }
                time.longValue += now - last
                last = now
                if (now - drawn > 30) {
                    wave.floatValue += minOf(now - drawn,50L) / 1000f
                    drawn = now
                }
            }
        }
    }
    val zoom = LocalDensity.current.fontScale.coerceAtLeast(1f)
    Box(Modifier.fillMaxWidth().height((270*zoom).dp).clipToBounds().background(Ground)) {
        Ridge(Modifier.matchParentSize(),0)
        Aurora(Modifier.matchParentSize(),wave)
        for (i in 2..3) {
            val silk = i == 2
            val side = if (silk) (42+24*zoom).dp else 8.dp
            val vertical = if (silk) 56.dp else 8.dp
            Ridge(Modifier.matchParentSize().layout { measurable, constraints ->
                val dx = side.roundToPx()
                val dy = vertical.roundToPx()
                val width = constraints.maxWidth
                val height = constraints.maxHeight
                val layer = measurable.measure(Constraints.fixed(width + 2 * dx, height + 2 * dy))
                layout(width,height) { layer.place(-dx,-dy) }
            }.graphicsLayer {
                if (moving) {
                    val cycle = if (silk) 13000L else 17000L
                    val p = (time.longValue % cycle).toFloat()/cycle
                    val first = if (silk) .32f else .4f
                    val second = if (silk) .68f else .7f
                    val f = easeInOut.transform(when {
                        p < first -> p/first
                        p < second -> (p-first)/(second-first)
                        else -> (p-second)/(1f-second)
                    })
                    fun step(a:Float,b:Float,c:Float) = when {
                        p < first -> a+(b-a)*f
                        p < second -> b+(c-b)*f
                        else -> c+(a-c)*f
                    }
                    val sx=(size.width-2*side.toPx())/400
                    val sy=(size.height-2*vertical.toPx())/270
                    if (silk) {
                        transformOrigin=TransformOrigin((side.toPx()+260*sx)/size.width,(vertical.toPx()+94.5f*sy)/size.height)
                        translationX=step(-22f,20f,34f)*sx
                        translationY=step(5f,-12f,7f)*sy
                        rotationZ=step(-3f,5f,-4f)
                        alpha=step(.5f,.95f,.65f)
                    } else {
                        translationX=step(-4f,6f,2f)*sx
                        translationY=step(1f,-5f,3f)*sy
                        alpha=step(.48f,1f,.75f)
                    }
                }
            }.padding(horizontal=side,vertical=vertical),i)
        }
        Ridge(Modifier.matchParentSize(),4)
        val steps = remember(total, goal) { climbed(if (goal > 0) total.toFloat()/goal else 0f) }
        MountainPass(steps)
        Ridge(Modifier.matchParentSize(),5)
        Column(Modifier.padding(horizontal = gutter, vertical = 4.dp)) {
            Text("Lydicrest",style = type(32,36,FontWeight.Bold,-1.7f), color = Action)
            Spacer(Modifier.height(25.dp))
            val shade=with(LocalDensity.current) { Shadow(Color(0x800d141d),Offset(0f,1.dp.toPx()),6.dp.toPx()) }
            Text("THIS WEEK",color=Color(0xffafc9dc),style=type(11,16,FontWeight.SemiBold,1.85f,true).copy(shadow=shade))
            val z=when { total>999 -> 34; total>99 -> 46; else -> 58 }
            Row(Modifier.padding(top=3.dp),horizontalArrangement=Arrangement.spacedBy(if(compact) 6.dp else 10.dp)) {
                Text(total.toString(),Modifier.alignByBaseline(),color=Color(0xfff6fbff),
                    style=type(z,z,FontWeight.Bold,-z*.055f).copy(shadow=shade))
                Text(if(goal>0) "of $goal sets" else if(total==1) "set" else "sets",
                    Modifier.alignByBaseline(),color=Color(0xffd5e0ec),
                    style=type(if(compact) 14 else 16,21,FontWeight.Medium).copy(shadow=shade))
            }
        }
        Ascent(total,goal,steps.last().at)
    }
}

// The twenty contours share the curtain's first curve. Reuse paths across frames.
@Composable private fun Aurora(modifier: Modifier, wave: FloatState) {
    val curve = remember { Path() }
    val stroke = remember { Stroke(.8f) }
    Canvas(modifier.graphicsLayer()) {
        val t=wave.floatValue
        val a=sin(t*.68f)
        val b=sin(t*.47f+1)
        val c=sin(t*.84f+2)
        val d=sin(t*.36f)
        scale(size.width/400,size.height/270,Offset.Zero) {
            for (j in 0..20) {
                val i=maxOf(0,j-1)
                val q=i/20f
                val x=213+45*a+14*cos(t*.96f+q)
                val y=100+15*b-48*q+7*sin(t*.92f+q*2)
                curve.reset()
                curve.moveTo(-100f,75+32*c-i*3)
                curve.cubicTo(50f,19+30*d-i*2,x-94,y-13+37*c,x,y)
                curve.cubicTo(x+94,y+13-37*c,324+32*b,8+24*a-i*.9f,520f,48+26*d-i)
                if(j==0) {
                    curve.lineTo(520f,-90f)
                    curve.lineTo(-100f,-90f)
                    curve.close()
                    val curtain=Brush.verticalGradient(0f to Color(0x007c9ab1),.68f to Color(0x527c9ab1),
                        1f to Color(0xc9bfe0ec),startY=-90f,endY=curve.getBounds().bottom)
                    drawPath(curve,curtain,alpha=.78f)
                } else drawPath(curve,Color(0xffbfe0ec),alpha=.26f-i*.012f,style=stroke)
            }
        }
    }
}

@Composable private fun BoxScope.Ascent(total: Int, goal: Int, pin: Offset) {
    val summit = pin.y < 116f
    val base = pin.y > 209f
    BoxWithConstraints(Modifier.matchParentSize().semantics { contentDescription=qty(total,goal) }) {
        val x=maxWidth*(pin.x/400)
        val y=maxHeight*(pin.y/270)
        Canvas(Modifier.absoluteOffset(x-25.dp,y-25.dp).size(50.dp)) {
            drawCircle(Brush.radialGradient(listOf(Color(0xaaa1cfff),Color.Transparent)))
            drawCircle(Color(0x22bfe4ff),11.5.dp.toPx())
            drawCircle(Color(0xffbadff1),8.dp.toPx())
            drawCircle(Color(0xff172933),6.5.dp.toPx())
            drawCircle(Color(0xfff5fcff),4.5.dp.toPx())
        }
        if (!base && !summit) Spacer(Modifier.absoluteOffset(x-.75.dp,y+5.5.dp).size(1.5.dp,9.dp)
            .background(Brush.verticalGradient(listOf(Color(0xffc3e8ff),Color(0x77b7dbed)))))
        Row(Modifier.align(androidx.compose.ui.AbsoluteAlignment.TopLeft)
            .absoluteOffset(x, y + when {
                summit -> (-15.5).dp
                base -> 2.5.dp
                else -> 15.5.dp
            }).graphicsLayer {
                val shift = when {
                    summit -> 12.5.dp.toPx()
                    base -> 13.5.dp.toPx()
                    else -> -size.width / 2
                }
                translationX = shift.coerceAtMost((maxWidth-x-2.dp).toPx()-size.width)
                    .coerceAtLeast(-x.toPx()+2.dp.toPx())
            }, horizontalArrangement=Arrangement.spacedBy(1.dp)) {
            val shade=with(LocalDensity.current) { Shadow(Color(0xff0b1118),Offset(0f,1.dp.toPx()),5.dp.toPx()) }
            Text(if(goal>0) "${100L*total/goal}" else "—",Modifier.alignByBaseline(),
                color=Color(0xfff1faff), style=type(if (summit) 16 else 18,20,FontWeight.Bold,-.6f).copy(shadow=shade))
            if(goal>0) Text("%",Modifier.alignByBaseline(),color=Color(0xffcce0f1),
                style=type(12,12,FontWeight.SemiBold).copy(shadow=shade))
        }
    }
}

@Composable internal fun Begin(start: () -> Unit, ongoing: Boolean = false) {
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
            Text(if (ongoing) "Return to workout" else "Start workout",Modifier.weight(1f),style = type(17,23,FontWeight.SemiBold))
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
