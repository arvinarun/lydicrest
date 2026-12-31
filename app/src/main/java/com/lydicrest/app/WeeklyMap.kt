package com.lydicrest.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.*
import com.lydicrest.app.data.*

// Surface indices are fixed by the exported anatomy model, independent of Library order.
private val regionIds = listOf("neck","chest","biceps","abs","legs","traps","shoulders","back","triceps","forearms")

@Composable
internal fun WeeklyHeading(list: Boolean, change: (Boolean) -> Unit) {
    val narrow = compact || largeType
    Row(Modifier.fillMaxWidth().padding(top=4.dp,bottom=5.dp), verticalAlignment=Alignment.CenterVertically) {
        Text("Weekly targets",Modifier.weight(1f),style=if(narrow) type(19,24,FontWeight.Bold) else typeScale.headlineMedium)
        val shape=RoundedCornerShape(12.dp)
        Row(Modifier.background(Color(0xff1e2226),shape).border(1.dp,Color(0xff394149),shape).padding(4.dp)) {
            listOf("Map","List").forEachIndexed { index, label ->
                val selected=list == (index==1)
                val fill by animateColorAsState(if(selected) Color(0xff40576b) else Color.Transparent,
                    tween(if(MotionOn.current) 200 else 0,easing=CubicBezierEasing(.25f,.1f,.25f,1f)),label="Map mode")
                Box(Modifier.heightIn(min=38.dp).tap({ change(index==1) },radius=9,fill=fill,checked=selected,tab=true)
                    .padding(horizontal=if(narrow) 9.dp else 13.dp),contentAlignment=Alignment.Center) {
                    Text(label,style=type(13,17,FontWeight.SemiBold),color=if(selected) Color(0xffedf5fb) else Color(0xffb9c7d1))
                }
            }
        }
    }
}

private data class Region(val group: MuscleGroup, val targets: List<TargetCategory>, val done: Int, val goal: Int) {
    val percent get() = 100 * done / goal
}

@Composable
internal fun WeeklyMap(groups: List<MuscleGroup>, targets: Map<String,List<TargetCategory>>,
                       names: Map<String,List<String>>, counts: Map<String,Int>) {
    val regions = remember(groups,targets,counts) {
        regionIds.map { id ->
            val group = groups.find { it.id == id } ?: return@map null
            val muscles = targets[id].orEmpty()
            val goal = muscles.sumOf { it.weeklyMinimum }
            if (goal > 0) Region(group,muscles,muscles.credit(counts),goal) else null
        }
    }
    var selected by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(-1) }
    val region = regions.getOrNull(selected)
    Column(Modifier.padding(horizontal=gutter-4.dp).padding(top=4.dp), horizontalAlignment=Alignment.CenterHorizontally) {
        Anatomy(regions, if(region==null) -1 else selected) { selected=it }
        Text("Tap a region to see its weekly sets",Modifier.padding(top=8.dp),style=type(12,17),color=Color(0xffa3b5c5))
    }
    if (region!=null) Overlay(dismiss={ selected=-1 }) { close ->
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text(region.group.name,Modifier.weight(1f),style=typeScale.headlineMedium)
            GlyphButton(12,"Close",action=close)
        }
        Small("${region.done} of ${region.goal} sets · ${region.percent}% this week")
        region.targets.forEach { muscle ->
            Spacer(Modifier.height(12.dp))
            MuscleSummary(muscle, counts[muscle.id] ?: 0, names[muscle.id].orEmpty())
        }
    }
}

@Composable
private fun Anatomy(regions: List<Region?>, selected: Int, open: (Int)->Unit) {
    var hover by remember { mutableIntStateOf(-1) }
    var pointed by remember { mutableIntStateOf(-1) }
    val focus = when { selected>=0 -> selected; hover>=0 -> hover; else -> pointed }
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(360f/308f)) {
        val unit = maxWidth/360f
        val density=LocalDensity.current
        Body(regions,focus,selected,Modifier.matchParentSize().drawWithCache {
            val glow = android.graphics.RadialGradient(180f,117.04f,175.65f,0x25426484,0x00426484,android.graphics.Shader.TileMode.CLAMP)
            glow.setLocalMatrix(android.graphics.Matrix().apply { setScale(1f, .62f*308/180,180f,117.04f) })
            val paint = android.graphics.Paint().apply { shader=glow }
            onDrawBehind {
                val c=drawContext.canvas.nativeCanvas
                c.save()
                c.scale(size.width/360f,size.height/308f)
                c.drawRect(0f,0f,360f,308f,paint)
                c.restore()
            }
        },{ pointed=it },open)
        regions.forEachIndexed { i, region ->
            if(region==null) return@forEachIndexed
            val right=i>=5
            val source=remember(i) { MutableInteractionSource() }
            val over by source.collectIsHoveredAsState()
            val focused by source.collectIsFocusedAsState()
            val pressed by source.collectIsPressedAsState()
            DisposableEffect(i,over,focused,pressed) {
                if(over || focused || pressed) hover=i
                onDispose { if (hover==i) hover=-1 }
            }
            Column(Modifier.align(if(right) Alignment.TopEnd else Alignment.TopStart)
                .offset(y=unit*(54*labelRows[i])).fillMaxWidth(.18f).fillMaxHeight(.1745f)
                .semantics { contentDescription="${region.group.name}, ${region.percent}%, ${region.done} of ${region.goal} weekly sets" }
                .clickable(source,null,role=androidx.compose.ui.semantics.Role.Button) { open(i) }
                .padding(start=if(right) 0.dp else unit*3.6f,end=if(right) unit*3.6f else 0.dp,top=unit*3.6f),
                verticalArrangement=Arrangement.Top,horizontalAlignment=if(right) Alignment.End else Alignment.Start) {
                val size=unit.value/density.fontScale
                Text(region.group.name, color=Color(0xffcad7e3),maxLines=1,softWrap=false,overflow=androidx.compose.ui.text.style.TextOverflow.Visible,
                    style=type(12,14,FontWeight.SemiBold).copy(fontSize=(11.592f*size).sp,lineHeight=(13.33f*size).sp,letterSpacing=(-.02f).em))
                Text(buildAnnotatedString {
                    append(region.percent.toString())
                    withStyle(SpanStyle(color=Color(0xffa6c1d6),fontSize=(12.24f*size).sp,fontWeight=FontWeight.Medium,letterSpacing=0.sp)) { append(" %") }
                },color=if(over) Color(0xffa6d6ff) else Color(0xffeef7ff),
                    style=type(19,19,FontWeight.SemiBold).copy(fontSize=(19.62f*size).sp,lineHeight=(19.62f*size).sp,letterSpacing=(-.05f).em))
            }
        }
    }
}


private val labelRows=intArrayOf(0,1,2,3,4,0,1,4,2,3)
private val leaders=listOf(
    "M3 43H114",
    "M3 97H58L85 65H106",
    "M3 151H49L68 102L89 81",
    "M3 205H61L84 156L115 100",
    "M3 259H68L108 166",
    "M357 43H284L250 50",
    "M357 97H296L278 60H268",
    "M357 259H291L272 163L251 100",
    "M357 151H311L287 86H273",
    "M357 205H302L298 151L292 119L282 112",
  )
private val dotX=floatArrayOf(114f,106f,89f,115f,108f,250f,268f,251f,273f,282f)
private val dotY=floatArrayOf(43f,65f,81f,100f,166f,50f,60f,100f,86f,112f)

@Composable
private fun Body(regions:List<Region?>,focus:Int,selected:Int,modifier:Modifier,point:(Int)->Unit,open:(Int)->Unit) {
    val motion=MotionOn.current
    val focusedWindow=androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused
    var visible by remember { mutableStateOf(false) }
    val progress=remember(regions) { regions.map { if(it==null) -1.0 else it.done.toDouble()/it.goal } }
    val cache=LocalMapCache.current
    val frame=remember(progress) { mutableStateOf(cache?.current?.takeIf { it.progress==progress }) }
    LaunchedEffect(visible,focusedWindow,progress,motion,focus,selected) {
        if (!visible) return@LaunchedEffect
        // Allocate large buffers off the UI thread. Retain a single pose across Home visits.
        val buffers=frame.value ?: withContext(Dispatchers.Default) { MapBuffers(progress) }
        cache?.current=buffers
        var start=android.os.SystemClock.uptimeMillis()
        while(true) {
            val breath=if(motion) .5-.5*kotlin.math.cos((start%5500)*2*Math.PI/5500) else 0.0
            withContext(Dispatchers.Default) { buffers.calculate(breath,focus) }
            buffers.publish(breath,focus)
            frame.value=buffers
            if (!motion || !focusedWindow || selected>=0) break
            // Follow the display clock, skipping missed poses instead of queuing up frames.
            var next=start
            while(next-start<32) next=withInfiniteAnimationFrameMillis { it }
            start=next
        }
    }
    fun hit(x:Float,y:Float,w:Int):Int {
        val surface=frame.value?.surface ?: return -1
        val px=(x*720/w).toInt()
        val py=(y*720/w).toInt()
        if(py !in 0..569) return -1
        for(d in intArrayOf(0,4,9,15)) {
            for(i in intArrayOf(py*720+px+d*720,py*720+px-d*720,py*720+px+d,py*720+px-d)) {
                val id=surface.getOrNull(i)?.toInt() ?: continue
                if(regions.getOrNull(id)!=null) return id
            }
        }
        return -1
    }
    val lines=remember { leaders.map { androidx.core.graphics.PathParser.createPathFromPathData(it)!! } }
    val paint=remember { android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        strokeJoin=android.graphics.Paint.Join.ROUND
        typeface=android.graphics.Typeface.MONOSPACE
        textAlign=android.graphics.Paint.Align.CENTER
        letterSpacing=.2f
        textSize=10f
    } }
    val alpha=regions.indices.map {
        animateFloatAsState(if(focus>=0 && focus!=it) .36f else 1f,
            tween(if(motion) 200 else 0,easing=CubicBezierEasing(.25f,.1f,.25f,1f)),label="Leader")
    }
    val atlas=remember(progress,focus) { cache?.surface(progress,focus) ?: AlpineSurface(progress,focus) }
    Box(modifier.onGloballyPositioned { visible=!it.boundsInWindow().isEmpty }
        .pointerInput(regions) {
            detectTapGestures { pos -> val id=hit(pos.x,pos.y,size.width); if(id>=0) { point(-1); open(id) } }
        }.pointerInput(regions) {
            awaitPointerEventScope {
                while(true) {
                    val e=awaitPointerEvent()
                    val p=e.changes.first()
                    if(e.type==PointerEventType.Exit) point(-1)
                    else if(p.type==PointerType.Mouse) point(hit(p.position.x,p.position.y,size.width))
                }
            }
        }) {
        // Keep static callouts and the background out of the breathing layer.
        Canvas(Modifier.matchParentSize().graphicsLayer()) {
            val c=drawContext.canvas.nativeCanvas
            c.save()
            c.scale(size.width/360f,size.width/360f)
            val pose=frame.value
            atlas.draw(c,pose?.image,pose?.breath ?: 0f)
            c.restore()
        }
        Canvas(Modifier.matchParentSize().graphicsLayer()) {
            val c=drawContext.canvas.nativeCanvas
            c.save()
            c.scale(size.width/360f,size.width/360f)
            paint.style=android.graphics.Paint.Style.FILL
            paint.color=0xffa3b5c5.toInt()
            c.drawText("FRONT",120f,299f,paint)
            c.drawText("BACK",240f,299f,paint)
            lines.forEachIndexed { i,line ->
                if(regions[i]==null) return@forEachIndexed
                val opacity=(255*alpha[i].value).toInt()
                paint.style=android.graphics.Paint.Style.STROKE
                paint.strokeWidth=if(focus==i) 1.5f else .85f
                paint.color=if(focus==i) -1 else 0xff94b2ca.toInt()
                paint.alpha=opacity
                c.drawPath(line,paint)
                paint.style=android.graphics.Paint.Style.FILL
                paint.color=0xffe3f4ff.toInt()
                paint.alpha=opacity
                c.drawCircle(dotX[i],dotY[i],2.25f,paint)
                paint.style=android.graphics.Paint.Style.STROKE
                paint.strokeWidth=.8f
                paint.color=0xff293742.toInt()
                paint.alpha=opacity
                c.drawCircle(dotX[i],dotY[i],2.25f,paint)
            }
            c.restore()
        }
    }
}

internal val LocalMapCache=staticCompositionLocalOf<MapCache?> { null }
internal class MapCache {
    var current:MapBuffers?=null
    private var colors:List<Double>?=null
    private var normal:AlpineSurface?=null

    fun surface(progress:List<Double>,focus:Int):AlpineSurface {
        if(focus>=0) return AlpineSurface(progress,focus)
        if(colors!=progress) {
            normal=AlpineSurface(progress,-1)
            colors=progress
        }
        return checkNotNull(normal)
    }
}

// Only the worker touches the depth buffer. The canvas and hit test read the
// last published snapshot on the main thread, never a frame in progress.
internal class MapBuffers(val progress:List<Double>) {
    private val raster=AnatomyRaster(progress)
    val image=android.graphics.Bitmap.createBitmap(720,570,android.graphics.Bitmap.Config.ARGB_8888)
    val surface=ByteArray(720*570) { -1 }
    var breath by mutableStateOf(0f,neverEqualPolicy())
        private set
    private var lastFocus:Int?=null

    @Synchronized fun calculate(pose:Double,focus:Int) = raster.draw(pose,focus)

    fun publish(pose:Double,focus:Int) {
        val full=lastFocus!=focus
        val width=AnatomyRaster.W
        val top=if(full) 0 else AnatomyRaster.FIRST
        val end=if(full) AnatomyRaster.H else AnatomyRaster.END
        val left=if(full) 0 else AnatomyRaster.LEFT
        val right=if(full) width else AnatomyRaster.RIGHT
        image.setPixels(raster.pixels,top*width+left,width,left,top,right-left,end-top)
        raster.ids.copyInto(surface,top*width,top*width,end*width)
        lastFocus=focus
        breath=pose.toFloat()
    }
}
