package com.lydicrest.app

import org.junit.Assert.*
import org.junit.Test

class AnatomyRasterTest {
    @Test fun incrementalPosesMatchColdRenderingAcrossFocusAndPhaseChanges() {
        val goals=List(10) { if(it==4) -1.0 else it/10.0 }
        val live=AnatomyRaster(goals)
        val cold=AnatomyRaster(goals)
        for(focus in listOf(-1,3,7,-1)) {
            for(phase in listOf(0.0,0.125,0.5,1.0,0.375,0.375,0.0)) {
                live.draw(phase,focus)
                // A change of focus forces the reference to refresh the entire image.
                cold.draw(phase,9)
                cold.draw(phase,focus)
                assertArrayEquals(cold.ids,live.ids)
                assertArrayEquals(cold.pixels,live.pixels)
            }
        }
    }
    @Test fun matchesMagicPathSurfaceAndLight() {
        val model=AnatomyRaster(List(10) { it/10.0 })
        fun checkFrame(b:Double,focus:Int,hash:Int,channels:Long) {
            model.draw(b,focus)
            assertEquals(hash,model.ids.contentHashCode())
            val sum=model.pixels.sumOf { p -> (0..3).sumOf { ((p ushr (it*8)) and 255).toLong() } }
            assertEquals(channels.toDouble(), sum.toDouble(), 100.0)
        }
        checkFrame(0.0,-1,-1260948510,54613820L)
        checkFrame(0.5,1,534726586,46953830L)
        checkFrame(1.0,-1,1734315292,55382375L)
    }
}