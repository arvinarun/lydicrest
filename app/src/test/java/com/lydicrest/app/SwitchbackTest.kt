package com.lydicrest.app

import com.lydicrest.app.data.*
import org.junit.Assert.*
import org.junit.Test
import java.time.*

class SwitchbackTest {
    @Test fun markerAndTrailShareEverySampleAndClampToSummit() {
        val stops=listOf(33 to 200,103 to 193,167 to 171,231 to 158,283 to 134,322 to 79)
        assertEquals(301,switchbackRoute.size)
        for ((i,stop) in stops.withIndex()) {
            val point=waypoint(i/5f)
            assertEquals(stop.first.toFloat(),point.x,.001f)
            assertEquals(stop.second.toFloat(),point.y,.001f)
        }
        switchbackRoute.forEachIndexed { i,p ->
            assertTrue((p-waypoint(i/300f)).getDistance()<.001f)
        }
        assertEquals(waypoint(1f),waypoint(1.59f))
        assertEquals(waypoint(0f),waypoint(-1f))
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
