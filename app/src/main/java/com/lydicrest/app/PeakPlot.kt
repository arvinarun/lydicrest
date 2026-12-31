package com.lydicrest.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable internal fun DailyPeak(values:List<Int>) {
    if(values.isEmpty()) return
    val last=values.lastIndex
    var day by rememberSaveable(values) { mutableIntStateOf(values.indexOfLast { it>0 }.coerceAtLeast(0)) }
    val index=day.coerceIn(0,last)
    val note="Day ${index+1} · ${values[index]} "+if(values[index]==1) "set" else "sets"
    Spacer(Modifier.padding(top=16.dp,bottom=15.dp).fillMaxWidth().height(1.dp).background(Color(0x14ffffff)))
    Row(Modifier.fillMaxWidth().heightIn(min=30.dp),horizontalArrangement=Arrangement.SpaceBetween) {
        Text("Daily sets",style=type(13,19,FontWeight.Bold),color=Color(0xffc1d7e7))
        Text(note,style=type(13,19),color=Color(0xffc1d7e7))
    }
    var focus by remember { mutableStateOf(false) }
    fun select(x:Float,w:Int) {
        day=(((x/w*320-9)/302)*last).roundToInt().coerceIn(0,last)
    }
    PeakPlot(values,index,false,Modifier.fillMaxWidth().aspectRatio(320f/104f)
        .then(if(focus) Modifier.border(1.dp,Color(0xffa6c1d6),androidx.compose.foundation.shape.RoundedCornerShape(9.dp)) else Modifier)
        .semantics {
            contentDescription="Daily sets: "+values.joinToString()
            stateDescription=note
            progressBarRangeInfo=ProgressBarRangeInfo(index.toFloat(),0f..last.toFloat(),(last-1).coerceAtLeast(0))
            setProgress { day=it.roundToInt().coerceIn(0,last); true }
        }
        .onKeyEvent {
            if(it.type!=KeyEventType.KeyDown) return@onKeyEvent false
            day=when(it.key) {
                Key.DirectionLeft, Key.DirectionDown -> (index-1).coerceAtLeast(0)
                Key.DirectionRight, Key.DirectionUp -> (index+1).coerceAtMost(last)
                else -> return@onKeyEvent false
            }
            true
        }.onFocusChanged { focus=it.isFocused }.focusable()
        .pointerInput(last) { detectTapGestures { select(it.x,size.width) } }
        .pointerInput(last) { detectHorizontalDragGestures(onDragStart={ select(it.x,size.width) }) { change,_ ->
            select(change.position.x,size.width)
        } })
}

@Composable internal fun MonthlySparkline(volume:IntArray) {
    val width=(LocalConfiguration.current.screenWidthDp*.21f).coerceIn(64f,88f)
    PeakPlot(volume.toList(),volume.lastIndex,true,Modifier.width(width.dp).aspectRatio(88f/37f)
        .semantics { contentDescription="Monthly sets, oldest first: "+volume.joinToString() })
}

@Composable private fun PeakPlot(values:List<Int>,index:Int,mini:Boolean,modifier:Modifier) {
    val width=if(mini) 88f else 320f
    val base=if(mini) 31f else 81f
    val top=if(mini) 6f else 15f
    val peak=values.max().coerceAtLeast(1)
    val points=remember(values) { values.mapIndexed { i,v ->
        Offset(if(values.size==1) width/2 else 9f+(width-18)*i/values.lastIndex,base-(base-top)*v/peak)
    } }
    val line=remember(points) { Path().apply {
        moveTo(points.first().x,points.first().y)
        for(i in 1..points.lastIndex) {
            val a=points[i-1]
            val b=points[i]
            val mid=(a.x+b.x)/2
            cubicTo(mid,a.y,mid,b.y,b.x,b.y)
        }
    } }
    val area=remember(line) { Path().apply { addPath(line); lineTo(points.last().x,base); lineTo(points.first().x,base); close() } }
    val measure=remember(line) { PathMeasure().apply { setPath(line,false) } }
    val trace=remember { Path() }
    val pen=remember { android.graphics.Paint(1).apply {
        textSize=11f
        textAlign=android.graphics.Paint.Align.CENTER
        color=0xffb6c4cf.toInt()
    } }
    val motion=MotionOn.current
    val fraction=remember(line,motion) { Animatable(if(motion) 0f else 1f) }
    LaunchedEffect(fraction) { if(motion) fraction.animateTo(1f,tween(720,easing=CubicBezierEasing(.2f,.8f,.2f,1f))) }
    Canvas(modifier) {
        scale(size.width/width,pivot=Offset.Zero) {
            if(!mini) for(y in floatArrayOf(top,(top+base)/2,base)) {
                drawLine(Color(0x33aec6d6),Offset(9f,y),Offset(311f,y),1f,pathEffect=PathEffect.dashPathEffect(floatArrayOf(2f,4f)))
            }
            if(peak>0 && values.any { it>0 }) drawPath(area,Brush.verticalGradient(
                listOf(Color(0x7aa6dafa),Color(0x0680b6de)),startY=top,endY=base))
            trace.reset()
            measure.getSegment(0f,measure.length*fraction.value,trace,true)
            drawPath(trace,Color(0xffaacde5),style=Stroke(if(mini) 2f else 1.7f))
            val p=points[index]
            if(!mini) drawLine(Color(0xffcbe6fa),p,Offset(p.x,base),1f,pathEffect=PathEffect.dashPathEffect(floatArrayOf(2f,3f)))
            points.forEachIndexed { i,pt ->
                if(values[i]>0 || mini || index==i) {
                    val r=if(mini) 1.8f else 2.8f
                    drawCircle(Color(0xff26333e),r,pt)
                    drawCircle(Color(0xffb9d7eb),r,pt,style=Stroke(1.2f))
                }
                if(!mini && (i==0 || i==values.lastIndex || (i%7==0 && values.lastIndex-i>=3)))
                    drawContext.canvas.nativeCanvas.drawText((i+1).toString(),pt.x,100f,pen)
            }
            drawCircle(Color(0x38b7e0ff),if(mini) 5f else 8f,p)
            drawCircle(Color(0xffe5f6ff),if(mini) 3f else 4.2f,p)
        }
    }
}
