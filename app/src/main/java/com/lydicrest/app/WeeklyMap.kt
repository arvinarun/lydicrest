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
import kotlinx.coroutines.delay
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
            Link("Close",action=close)
        }
        Small("${region.done} of ${region.goal} sets · ${region.percent}% this week")
        region.targets.forEach { muscle ->
            Spacer(Modifier.height(15.dp))
            Line()
            Spacer(Modifier.height(15.dp))
            TargetReadout(muscle.displayLabel(),counts[muscle.id] ?: 0,muscle.weeklyMinimum,false)
            names[muscle.id].orEmpty().forEach { name ->
                Spacer(Modifier.height(9.dp))
                Text(name,style=type(15,22),color=Color(0xffbdcad5))
            }
            Spacer(Modifier.height(5.dp))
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
                .offset(y=unit*(54*(i%5))).fillMaxWidth(.18f).fillMaxHeight(.1745f)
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


private val leaders=listOf(
    "M2 44H87L114 43","M2 98H59L78 76L106 65","M2 152H52L64 113L89 81",
    "M2 206H65L83 152L115 100","M2 260H68L98 193L108 166","M358 44H295L250 50",
    "M358 98H301L283 62L268 60","M358 152H307L290 94L279 78L257 76",
    "M358 206H300L290 140L273 86","M358 260H295L286 172L282 112"
)
private val dotX=floatArrayOf(114f,106f,89f,115f,108f,250f,268f,257f,273f,282f)
private val dotY=floatArrayOf(43f,65f,81f,100f,166f,50f,60f,76f,86f,112f)

@Composable
private fun Body(regions:List<Region?>,focus:Int,selected:Int,modifier:Modifier,point:(Int)->Unit,open:(Int)->Unit) {
    val motion=MotionOn.current
    val focusedWindow=androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused
    var visible by remember { mutableStateOf(false) }
    val image=remember { android.graphics.Bitmap.createBitmap(720,570,android.graphics.Bitmap.Config.ARGB_8888) }
    val surface=remember { ByteArray(720*570) { -1 } }
    val frame=remember { mutableIntStateOf(0) }
    val progress=regions.map { if(it==null) -1.0 else it.done.toDouble()/it.goal }
    val raster=remember(progress) { AnatomyRaster(progress) }
    LaunchedEffect(visible,focusedWindow,raster,motion,focus,selected) {
        if (!visible) return@LaunchedEffect
        do {
            val now=android.os.SystemClock.uptimeMillis()
            val breath=if(motion) .5-.5*kotlin.math.cos((now%5500)*2*Math.PI/5500) else 0.0
            withContext(Dispatchers.Default) { synchronized(raster) { raster.draw(breath,focus) } }
            image.setPixels(raster.pixels,0,720,0,0,720,570)
            raster.ids.copyInto(surface)
            frame.intValue++
            if (!motion || !focusedWindow || selected>=0) break
            delay((33-(android.os.SystemClock.uptimeMillis()-now)).coerceAtLeast(1))
        } while(true)
    }
    fun hit(x:Float,y:Float,w:Int):Int {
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
    val dest=remember { android.graphics.Rect(0,0,360,285) }
    val filter=remember { android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG) }
    Canvas(modifier.onGloballyPositioned { visible=!it.boundsInWindow().isEmpty }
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
        val c=drawContext.canvas.nativeCanvas
        c.save()
        c.scale(size.width/360f,size.width/360f)
        if(frame.intValue>0) c.drawBitmap(image,null,dest,filter)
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
