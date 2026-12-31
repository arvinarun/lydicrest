package com.lydicrest.app

import kotlin.math.*

private class Solid(val id:Int, val start:Int, val rings: Array<DoubleArray>)

// MagicPath buildBody. Each cross section stores y, lateral center, depth and two radii.
// Interpolate once at the export's half-unit resolution, before the breathing deformation.
private val solids by lazy { buildList<Solid> {
    fun loft(id:Int, mirror:Boolean, rows:DoubleArray) {
        val end=rows.size-5
        val start=(rows[0]*2).toInt()
        for(side in 1 downTo (if(mirror) -1 else 1) step 2) {
            var b=0
            val rings=Array((rows[end]*2).toInt()-start) { row ->
                val y=(start+row)*.5
                while(rows[b+5]<=y) b+=5
                val t=(y-rows[b])/(rows[b+5]-rows[b])
                DoubleArray(4) { j ->
                    val a=rows[max(0,b-5)+j+1]
                    val v=rows[b+j+1]
                    val c=rows[b+6+j]
                    val d=rows[min(end,b+10)+j+1]
                    (if(j==0) side else 1)*(v+.5*t*(c-a+t*(2*a-5*v+4*c-d+t*(3*(v-c)+d-a))))
                }
            }
            add(Solid(id,start,rings))
        }
    }
    // torso
    loft(-1,false,doubleArrayOf(
        41.0, 0.0, 0.0, 7.0, 5.0,
        50.0, 0.0, 0.0, 26.0, 11.0,
        66.0, 0.0, 0.0, 26.0, 15.0,
        87.0, 0.0, 0.0, 21.0, 13.0,
        104.0, 0.0, 0.0, 18.0, 11.0,
        126.0, 0.0, 0.0, 22.0, 13.0,
        139.0, 0.0, 0.0, 20.0, 12.0,
        148.0, 0.0, 0.0, 4.0, 5.0
    ))
    // head
    loft(-1,false,doubleArrayOf(
        5.0, 0.0, 0.0, 2.0, 3.0,
        8.0, 0.0, 0.0, 9.0, 10.0,
        16.0, 0.0, 0.0, 11.5, 13.0,
        24.0, 0.0, 1.0, 10.0, 12.0,
        32.0, 0.0, 4.0, 7.0, 9.0,
        36.0, 0.0, 7.0, 3.0, 5.0
    ))
    // ear
    loft(-1,true,doubleArrayOf(
        19.0, 11.0, 0.0, 0.4, 1.0,
        21.0, 11.0, 0.0, 1.7, 2.0,
        27.0, 10.0, 0.0, 0.6, 1.0
    ))
    // cervical
    loft(0,false,doubleArrayOf(
        25.0, 0.0, 0.0, 8.0, 8.0,
        39.0, 0.0, 0.0, 9.0, 9.0,
        49.0, 0.0, 0.0, 15.0, 12.0
    ))
    // sternomastoid
    loft(0,true,doubleArrayOf(
        28.0, 8.0, 4.0, 1.0, 2.0,
        40.0, 6.0, 7.0, 2.3, 3.0,
        50.0, 2.0, 11.0, 1.0, 2.0
    ))
    // trapezius
    loft(5,true,doubleArrayOf(
        33.0, 4.0, -6.0, 4.0, 3.0,
        43.0, 7.0, -6.0, 7.0, 5.0,
        50.0, 13.0, -6.0, 13.0, 6.0,
        58.0, 8.0, -10.0, 8.0, 6.0,
        72.0, 4.0, -14.0, 4.0, 4.0,
        86.0, 2.0, -13.0, 2.0, 2.0
    ))
    // pectoral
    loft(1,true,doubleArrayOf(
        49.0, 11.0, 10.0, 5.0, 2.0,
        54.0, 13.0, 11.0, 12.0, 6.0,
        65.0, 12.0, 12.0, 11.6, 7.0,
        71.0, 10.0, 13.0, 9.0, 5.0,
        74.0, 8.0, 14.0, 4.0, 2.0
    ))
    // deltoid
    loft(6,true,doubleArrayOf(
        48.0, 27.0, 0.0, 2.0, 3.0,
        52.0, 29.0, 0.0, 7.0, 8.0,
        60.0, 30.0, 0.0, 8.0, 10.0,
        67.0, 32.0, 0.0, 6.0, 8.0,
        74.0, 35.0, 0.0, 2.0, 4.0
    ))
    // upperArm
    loft(-1,true,doubleArrayOf(
        60.0, 31.0, 0.0, 6.0, 6.0,
        78.0, 34.0, 0.0, 7.6, 7.0,
        92.0, 39.0, 0.0, 5.4, 5.0,
        100.0, 41.0, 0.0, 5.0, 4.0
    ))
    // biceps
    loft(2,true,doubleArrayOf(
        64.0, 30.0, 6.0, 2.0, 2.0,
        76.0, 33.0, 5.0, 6.8, 5.4,
        85.0, 35.0, 5.0, 5.0, 4.5,
        94.0, 39.0, 4.0, 1.0, 1.0
    ))
    // triceps
    loft(8,true,doubleArrayOf(
        62.0, 31.0, -6.0, 3.0, 3.0,
        73.0, 34.0, -5.0, 7.4, 6.0,
        84.0, 37.0, -4.0, 6.0, 5.0,
        94.0, 39.0, -3.0, 2.0, 2.0
    ))
    // brachioradialis
    loft(9,true,doubleArrayOf(
        89.0, 40.0, 0.0, 4.0, 4.0,
        99.0, 43.0, 0.0, 6.6, 7.0,
        111.0, 47.0, 1.0, 5.5, 5.0,
        128.0, 53.0, 2.0, 3.6, 3.5,
        133.0, 54.0, 2.0, 3.0, 3.0
    ))
    // flexor
    loft(9,true,doubleArrayOf(
        96.0, 39.0, 3.0, 2.0, 2.0,
        105.0, 42.0, 4.0, 3.8, 4.0,
        124.0, 51.0, 4.0, 1.0, 1.0
    ))
    // extensor
    loft(9,true,doubleArrayOf(
        93.0, 41.0, -3.0, 1.0, 2.0,
        103.0, 46.0, -4.0, 4.0, 4.0,
        124.0, 52.0, -2.0, 1.0, 2.0
    ))
    // palm
    loft(-1,true,doubleArrayOf(
        127.0, 53.0, 2.0, 3.4, 3.0,
        135.0, 55.0, 2.0, 4.6, 5.0,
        141.0, 56.0, 2.0, 4.0, 4.0,
        151.0, 57.0, 2.0, 1.8, 1.0
    ))
    // thumb
    loft(-1,true,doubleArrayOf(
        130.0, 51.0, 3.0, 1.0, 1.0,
        135.0, 50.0, 4.0, 2.0, 2.0,
        142.0, 48.0, 5.0, 0.6, 1.0
    ))
    // latissimus
    loft(7,true,doubleArrayOf(
        56.0, 19.0, -7.0, 5.0, 3.0,
        68.0, 17.0, -10.0, 9.0, 6.0,
        83.0, 14.0, -10.0, 9.0, 6.0,
        99.0, 10.0, -10.0, 7.0, 4.0,
        114.0, 6.0, -10.0, 2.0, 2.0
    ))
    // infraspinatus
    loft(7,true,doubleArrayOf(
        53.0, 19.0, -9.0, 2.0, 2.0,
        62.0, 19.0, -12.0, 7.0, 5.0,
        73.0, 14.0, -14.0, 4.0, 3.0,
        77.0, 12.0, -12.0, 2.0, 1.0
    ))
    // lumbar
    loft(7,true,doubleArrayOf(
        80.0, 4.0, -12.0, 2.0, 2.0,
        103.0, 5.0, -10.0, 5.0, 4.0,
        119.0, 7.0, -10.0, 7.0, 4.0,
        136.0, 3.0, -11.0, 3.0, 2.0
    ))
    // oblique
    loft(3,true,doubleArrayOf(
        73.0, 20.0, 6.0, 3.0, 4.0,
        86.0, 16.0, 7.0, 6.0, 5.0,
        104.0, 14.0, 7.0, 5.0, 4.0,
        119.0, 14.0, 8.0, 6.0, 4.0,
        134.0, 8.0, 10.0, 2.0, 2.0
    ))
    for (j in 0..3) {
        val y=74.0+j*11
        val z=doubleArrayOf(14.0,12.7,11.5,11.5)[j]
        loft(3,true,doubleArrayOf(
            y,5.0,z,2.0,1.0,
            y+3,5.0,z,4.7,3.4,
            y+9,5.0,z,4.5,3.2,
            y+(if(j==3) 21 else 11),4.0,z,2.0,1.4
        ))
    }
    // gluteal
    loft(4,true,doubleArrayOf(
        118.0, 13.0, -7.0, 4.0, 4.0,
        133.0, 12.0, -8.0, 12.0, 9.0,
        147.0, 12.0, -7.0, 12.0, 8.0,
        154.0, 13.0, -6.0, 5.0, 3.0
    ))
    // thigh
    loft(4,true,doubleArrayOf(
        124.0, 13.0, 0.0, 9.0, 9.0,
        141.0, 13.0, 1.0, 13.0, 14.0,
        159.0, 14.0, 1.0, 12.0, 12.0,
        183.0, 13.0, 2.0, 8.0, 8.0,
        195.0, 13.0, 2.0, 7.0, 7.0,
        201.0, 13.0, 1.0, 6.0, 5.0
    ))
    // quad
    loft(4,true,doubleArrayOf(
        130.0, 14.0, 9.0, 2.0, 3.0,
        147.0, 14.0, 11.0, 7.0, 6.0,
        166.0, 13.0, 10.0, 5.0, 4.5,
        186.0, 13.0, 8.0, 1.0, 2.0
    ))
    // outerQuad
    loft(4,true,doubleArrayOf(
        134.0, 23.0, 4.0, 1.0, 2.0,
        153.0, 22.0, 6.0, 5.0, 6.0,
        170.0, 20.0, 7.0, 4.0, 5.0,
        184.0, 17.0, 7.0, 1.0, 2.0
    ))
    // innerQuad
    loft(4,true,doubleArrayOf(
        149.0, 6.0, 6.0, 2.0, 2.0,
        173.0, 8.0, 8.0, 4.5, 5.0,
        184.0, 9.0, 8.0, 4.0, 4.0,
        189.0, 11.0, 7.0, 2.0, 2.0
    ))
    // hamstring
    loft(4,true,doubleArrayOf(
        148.0, 16.0, -8.0, 7.0, 5.0,
        163.0, 16.0, -8.0, 9.0, 6.0,
        181.0, 17.0, -5.0, 5.0, 4.0,
        193.0, 18.0, -3.0, 1.0, 1.0
    ))
    // patella
    loft(-1,true,doubleArrayOf(
        185.0, 13.0, 8.0, 2.0, 2.0,
        192.0, 13.0, 8.0, 5.0, 3.0,
        198.0, 13.0, 7.0, 2.0, 2.0
    ))
    // shin
    loft(4,true,doubleArrayOf(
        194.0, 13.0, 0.0, 6.0, 6.0,
        212.0, 13.0, -1.0, 9.0, 9.0,
        234.0, 13.0, -1.0, 6.0, 6.0,
        253.0, 13.0, 0.0, 4.0, 4.0,
        265.0, 13.0, 0.0, 4.0, 4.0
    ))
    // gastrocnemius
    loft(4,true,doubleArrayOf(
        197.0, 11.0, -4.0, 2.0, 2.0,
        211.0, 11.0, -7.0, 7.0, 6.0,
        224.0, 11.0, -6.0, 6.0, 5.0,
        240.0, 13.0, -4.0, 1.0, 2.0
    ))
    // soleus
    loft(4,true,doubleArrayOf(
        198.0, 17.0, -3.0, 1.0, 2.0,
        211.0, 18.0, -5.0, 5.0, 5.0,
        226.0, 17.0, -5.0, 3.0, 3.0,
        232.0, 16.0, -4.0, 1.0, 1.0
    ))
    // tibialis
    loft(4,true,doubleArrayOf(
        199.0, 16.0, 4.0, 1.0, 2.0,
        211.0, 17.0, 4.0, 4.5, 4.0,
        234.0, 15.0, 4.0, 2.0, 2.0,
        250.0, 14.0, 3.0, 1.0, 1.0
    ))
    // foot
    loft(-1,true,doubleArrayOf(
        254.0, 13.0, 0.0, 4.0, 5.0,
        265.0, 14.0, 3.0, 5.0, 9.0,
        274.0, 16.0, 7.0, 8.0, 14.0,
        278.0, 16.0, 7.0, 7.0, 12.0
    ))
} }

// A worker owns all scratch buffers. The UI gets the completed pixels and the
// matching surface IDs together, so a tap always follows the visible muscle.
internal class AnatomyRaster(progress:List<Double>) {
    companion object {
        const val W=720
        const val H=570
        // The lift has support at y=11..231, plus the six-pixel projection offset.
        // Leave a guard row on either side for edge lighting and depth hole fills.
        const val FIRST=15
        const val END=240
        const val LEFT=110
        const val RIGHT=609
    }
    val pixels=IntArray(W*H)
    val ids=ByteArray(W*H)
    private val depth=FloatArray(W*H)
    private val light=FloatArray(W*H)
    private val colors=listOf(doubleArrayOf(63.0,75.0,87.0))+progress.map { t ->
        if(t<0) doubleArrayOf(47.0,56.0,66.0) else doubleArrayOf(73+95*t,89+122*t,104+136*t)
    }

    private var previousFocus:Int?=null
    private var previousPose=Double.NaN

    // Only the upper body moves. Preserve stationary depth, IDs and colour between
    // poses, but always reshade the whole surface for a focus change.
    fun draw(b:Double,focus:Int) {
        val full=previousFocus!=focus
        if(!full && previousPose==b) return
        val start=if(full) 0 else FIRST
        val end=if(full) H else END
        depth.fill(-100f,start*W,end*W)
        ids.fill(-1,start*W,end*W)
        pixels.fill(0,start*W,end*W)
        for(part in solids) {
            val rings=part.rings
            val first=max(-5,start-6-part.start)
            val limit=min(rings.size,end-6-part.start)
            for(row in first until limit) {
                val y=part.start+row
                val chest=max(0.0,1-abs(y-121)/111.0)
                val lift=b*chest*chest*(3-2*chest)
                val pos=row+4.8*lift
                val lo=floor(pos).toInt()
                if(lo !in rings.indices) continue
                val f=pos-lo
                val a=rings[lo]
                val u=rings.getOrNull(lo+1) ?: a
                val x=(a[0]+f*(u[0]-a[0]))*(1+.021*lift)
                val z=a[1]+f*(u[1]-a[1])
                val rad=(a[2]+f*(u[2]-a[2]))*(1+.017*lift)*1.8
                val h=(a[3]+f*(u[3]-a[3]))*(1+.035*lift)
                for(side in 1 downTo -1 step 2) {
                    val center=(if(side==1) 240 else 480)+side*x*1.8
                    for(j in ceil(center-rad).toInt()..floor(center+rad).toInt()) {
                        val n=(j-center)/rad
                        val q=sqrt(max(0.0,1-n*n))
                        val d=side*z+h*q
                        val i=(y+6)*W+j
                        if(depth[i]>=d) continue
                        depth[i]=d.toFloat()
                        ids[i]=part.id.toByte()
                        val n4=n*n*n*n
                        light[i]=(.47+.58*q-.21*n+.28*n4*n4).toFloat()
                    }
                }
            }
        }
        for(y in max(1,start) until min(H-1,end)) for(i in y*W+LEFT until y*W+RIGHT) {
            if(depth[i]==-100f && depth[i-W]>-100f && depth[i+W]>-100f) {
                depth[i]=(depth[i-W]+depth[i+W])/2
                ids[i]=ids[i-W]
                light[i]=light[i-W]
            }
        }
        for(y in max(2,start) until min(H-2,end)) for(i in y*W+LEFT until y*W+RIGHT) {
            if(depth[i]==-100f) continue
            val id=ids[i].toInt()
            val rgb=colors[id+1]
            val dy=depth[i+W].toDouble()-depth[i-W]
            var k=light[i]+.17*dy.coerceIn(-1.0,1.0)+.08*max(0.0,1-y/270.0)
            if(ids[i-1]!=ids[i] || ids[i-W]!=ids[i]) k*=.69
            if(focus>=0) k*=if(id==focus) 1.32 else .73
            val rim=if(depth[i-1]==-100f || depth[i-W]==-100f || depth[i+1]==-100f) 43 else 0
            pixels[i]=0xff000000.toInt() or (channel(rgb[0]*k+rim) shl 16) or
                (channel(rgb[1]*k+rim) shl 8) or channel(rgb[2]*k+rim)
        }
        previousFocus=focus
        previousPose=b
    }
    private fun channel(value:Double)=value.roundToInt().coerceIn(0,255)
}
