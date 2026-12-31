package com.lydicrest.app

import android.graphics.*
import androidx.core.graphics.PathParser
import kotlin.math.abs
import kotlin.math.roundToInt

// Alpine atlasSurface. Keep the original M/L/Q contours and precompute the
// displacement of every control point so breathing never reparses SVG paths.
private val numbers=Regex("-?[0-9.]+")
// Only the fixed, local Alpine path strings are used as keys.
private val contoursByPath=mutableMapOf<String,Geometry>()
private class Geometry(data:String) {
    val ops=data.filter { it in "MLQZ" }
    val values=numbers.findAll(data).map { it.value.toFloat() }.toList().toFloatArray()
    val shift=FloatArray(values.size) { i ->
        val v=(1f-abs(values[i or 1]-60f)/56f).coerceAtLeast(0f)
        v*v*(3-2*v)*(if(i%2==0) .021f*values[i] else -2.4f)
    }
}
private class Contour(data:String,val gradient: Shader?,val bright:Boolean) {
    private val shape=contoursByPath.getOrPut(data) { Geometry(data) }
    private val ops=shape.ops
    private val values=shape.values
    private val shift=shape.shift
    val path=Path()
    private val fixed=shift.all { it==0f }
    fun pose(t:Float) {
        if(fixed && !path.isEmpty) return
        path.rewind()
        var i=0
        fun next():Float = values[i]+shift[i++]*t
        for(op in ops) when(op) {
            'M' -> path.moveTo(next(),next())
            'L' -> path.lineTo(next(),next())
            'Q' -> path.quadTo(next(),next(),next(),next())
            'Z' -> path.close()
        }
    }
}

internal class AlpineSurface(private val progress:List<Double>,private val focus:Int) {
    private fun tone(id:Int,k:Double):Int {
        val f=progress.getOrNull(id) ?: -1.0
        val factor=k*when(focus) { -1 -> 1.0; id -> 1.19; else -> .74 }
        fun channel(value:Double)=(value*factor).roundToInt().coerceIn(0,255)
        return Color.rgb(channel(if(f<0) 50.0 else 67+103*f),channel(if(f<0) 62.0 else 83+130*f),channel(if(f<0) 74.0 else 99+146*f))
    }
    private fun contours(back:Boolean)=buildList {
        fun fill(id:Int,d:String,lo:Int,hi:Int) {
            val colors=intArrayOf(tone(id,.62),tone(id,1.12),tone(id,.86),tone(id,.58))
            add(Contour(d,LinearGradient(lo.toFloat(),0f,hi.toFloat(),0f,colors,floatArrayOf(0f,.37f,.8f,1f),Shader.TileMode.CLAMP),false))
        }
        fun trace(d:String,bright:Boolean=false) { add(Contour(d,null,bright)) }
        val skin="M0 28L9 27L9 39Q10 44 29 48Q40 49 40 65L43 89Q51 100 51 111L56 129L60 136L61 147L58 154L56 153L53 145L51 139L48 144L47 141L49 131L38 112L34 99L26 78L19 102L21 122Q29 142 25 165L21 191Q26 209 21 227L17 251L18 264L24 274L23 278L10 278L7 275L8 253L4 224Q2 213 6 191L1 154L0 148"
        fill(-1,skin,0,41)
        fill(0,"M1 30L9 30L9 42L2 51Z",0,10)
        fill(5,if(back) "M.4 33L8 32Q7 44 28 48Q12 54 11 66L1 86Z" else "M10 41L27 48L12 49L5 51Z",0,24)
        if(!back) {
            fill(1,"M1 54Q9 48 21 51L29 63Q22 76 5 73Q1 72 1 68Z",0,31)
            trace("M4 55Q12 51 20 53M5 70Q18 71 25 64",true)
            fill(3,"M12 76L25 69L20 90L18 108L21 119L9 130L11 104Z",9,25)
            repeat(4) { j ->
                val y=75+j*11
                fill(3,"M1 ${y+1}Q6 ${y-2} 10 ${y}L10 ${y+8}L1 ${y+if(j==3) 24 else 10}Z",0,11)
            }
            trace("M12 80L21 74M12 86L21 80M12 92L20 86M12 98L19 92M13 120L17 105")
        } else {
            fill(7,"M2 87L13 60L25 55L27 75Q19 88 18 101L6 118Z",0,28)
            fill(7,"M12 61L21 54L28 66L23 78L9 72Z",7,29)
            fill(7,"M1 89L7 112L18 100L21 122L1 137Z",0,21)
            fill(4,"M1 137L18 121Q25 129 25 145Q20 157 2 150Z",0,27)
            trace("M4 88L19 81M6 94L14 90M1 40L1 80M14 61L24 66",true)
        }
        fill(6,"M21 49Q39 45 40 67L39 71Q34 62 28 63Z",21,40)
        if(back) fill(8,"M28 64Q41 62 42 89L38 85L34 94L27 78Z",26,42) else fill(2,"M28 65Q40 62 40 83L36 91Q27 84 28 65Z",26,42)
        fill(9,"M42 90Q50 97 51 111L56 128L50 130Q36 109 36 96L41 105Z",36,54)
        trace("M31 54Q37 55 38 62M35 70L38 80M44 96L52 123M53 134L56 143M55 136L59 147",true)
        trace("M41 100L50 126M51 137L54 134M54 140L58 152M56 140L60 150")
        if(!back) {
            fill(4,"M3 141L21 123Q29 144 24 165L18 186L13 183L8 189L4 170Z",2,27)
            fill(4,"M18 129Q23 150 14 182Q7 166 12 144Z",8,22)
            trace("M24 142Q24 163 17 177M7 154L10 182M11 194L17 194",true)
        } else {
            fill(4,"M3 152Q14 156 25 148L20 188L14 181L8 189Z",1,26)
            trace("M19 155L13 179L8 162M23 155L19 179")
        }
        fill(4,if(back) "M8 196Q1 215 8 227L13 231L15 205L17 228Q28 218 19 196L13 202Z" else "M7 198L14 203L20 197Q26 212 15 248L13 228L8 223Z",4,24)
        trace("M9 202L13 221M18 202L15 233M11 236L13 261M10 268L17 265M13 274L14 277M17 273L19 277",true)
        trace(skin,true)
    }
    private val views=listOf(contours(false),contours(true))
    private val skull=PathParser.createPathFromPathData("M-11 18Q-12 5 0 5Q12 5 11 18L13 18L11 26L9 27L7 32L3 35H-3L-7 32L-9 27L-11 26L-13 18Z")!!
    private val face=listOf("M-9 17L-6 26L-3 31M9 17L6 26L3 31M-8 19L-3 20M8 19L3 20M0 20L-1 25H1M-2 29H2","M-9 26Q0 32 9 26").map { PathParser.createPathFromPathData(it)!! }
    private val steel=LinearGradient(-12f,0f,12f,0f,intArrayOf(0xff344351.toInt(),0xff647786.toInt(),0xff263543.toInt()),floatArrayOf(0f,.4f,1f),Shader.TileMode.CLAMP)
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeJoin=Paint.Join.ROUND; strokeCap=Paint.Cap.ROUND }
    private val shading=Paint(Paint.FILTER_BITMAP_FLAG).apply {
        alpha=71
        xfermode=PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
    }
    private val bounds=Rect(0,0,360,285)
    fun draw(c:Canvas,depth:Bitmap?,breath:Float) {
        c.saveLayer(0f,0f,360f,285f,null)
        views.forEachIndexed { i, parts ->
            c.save()
            c.translate(if(i==0) 120f else 240f,3f)
            c.scale(.9f,1f)
            for(part in parts) part.pose(breath)
            for(side in -1..1 step 2) {
                c.save()
                c.scale(side.toFloat(),1f)
                for(part in parts) {
                    if(part.gradient!=null) {
                        pen.style=Paint.Style.FILL
                        pen.color=Color.WHITE
                        pen.shader=part.gradient
                        c.drawPath(part.path,pen)
                        pen.shader=null
                    }
                    pen.style=Paint.Style.STROKE
                    pen.color=when { part.gradient!=null -> 0xff0f1923.toInt(); part.bright -> 0x69e4f4ff; else -> 0xa0101a23.toInt() }
                    pen.strokeWidth=when { part.gradient!=null -> .65f; part.bright -> .85f; else -> .74f }
                    c.drawPath(part.path,pen)
                }
                c.restore()
            }
            pen.style=Paint.Style.FILL
            pen.color=Color.WHITE
            pen.shader=steel
            c.drawPath(skull,pen)
            pen.shader=null
            pen.style=Paint.Style.STROKE
            pen.strokeWidth=.5f
            pen.color=0xffa5bfd1.toInt()
            c.drawPath(skull,pen)
            pen.color=0x99182431.toInt()
            c.drawPath(face[i],pen)
            c.restore()
        }
        if(depth!=null) c.drawBitmap(depth,null,bounds,shading)
        c.restore()
    }
}
