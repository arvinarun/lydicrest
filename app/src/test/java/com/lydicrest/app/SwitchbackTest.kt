package com.lydicrest.app

import com.lydicrest.app.data.*
import org.junit.Assert.*
import org.junit.Test
import java.time.*

class SwitchbackTest {
    @Test fun markerAndTrailShareEverySampleAndClampToSummit() {
        assertEquals(481, switchbackRoute.size)
        fun checkPin(sets: Int, x: Float, y: Float) {
            val point = climbed(sets / 118f).last().at
            assertEquals(x, point.x, .001f)
            assertEquals(y, point.y, .001f)
        }
        // Reference coordinates from the handoff's five preview states.
        checkPin(0, 28.00000f, 221.00000f)
        checkPin(8, 59.63291f, 214.21802f)
        checkPin(47, 152.58131f, 187.71162f)
        checkPin(92, 275.26279f, 139.59102f)
        checkPin(118, 322.00000f, 79.00000f)
        assertEquals(switchbackRoute, climbed(1.59f))
        assertEquals(listOf(switchbackRoute.first()), climbed(-1f))
        val lengths = switchbackRoute.zipWithNext { a, b -> (b.at - a.at).getDistance().toDouble() }
        var distance = 0.0
        val total = lengths.sum()
        lengths.forEachIndexed { i, length ->
            distance += length
            val tip = climbed((distance / total).toFloat()).last()
            assertTrue((tip.at - switchbackRoute[i+1].at).getDistance() < .001f)
        }
    }

    @Test fun timelinePreservesSessionStartUnitsAndIndependentScales() {
        val period=ReviewPeriod(YearMonth.of(2026,12),LocalDate.of(2026,12,29),ZoneOffset.UTC)
        val start=Instant.parse("2026-12-01T10:30:00Z").toEpochMilli()
        val first=LoggedSet("1","entry",0,"WEIGHT_REPS",22.0,"kg",10,completedAtEpochMs=start+5000)
        val second=first.copy(id="2",sortOrder=1,reps=8)
        val timed=LoggedSet("3","other",0,"TIME_ONLY",durationSeconds=60,completedAtEpochMs=start-60000)
        val report=buildExerciseReport(listOf(PerformanceEntry(second,"e","recent",start),
            PerformanceEntry(timed,"e","older",start-120000),
            PerformanceEntry(first,"e","recent",start)),period)
        assertEquals(listOf(first,second),report.sessions.first().map { it.set })
        assertEquals(start,report.bests.single { it.set==first }.workoutStartedAtEpochMs)
        assertEquals("22 kg × 10",report.bests.single { it.set==first }.set.description())
        assertEquals(mapOf(false to 10,true to 60),report.peaks)
        assertEquals(6,report.months.size)
        assertEquals(3,report.months.values.last().size)
        assertTrue(buildExerciseReport(emptyList(),period).sessions.isEmpty())
    }
}
