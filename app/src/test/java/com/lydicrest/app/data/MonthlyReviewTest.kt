package com.lydicrest.app.data

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class MonthlyReviewTest {
    private val date = LocalDate.of(2024, 3, 12)
    private val period = ReviewPeriod(YearMonth.from(date), date, ZoneId.of("America/New_York"))
    private fun row(time: Long, reps: Int = 8, unit: String = "kg", id: String = "lift") =
        ReviewSet(id, "back", LoggedSet("$time-$reps", "entry", 0, "WEIGHT_REPS",
            weightValue = 30.0, weightUnit = unit, reps = reps, completedAtEpochMs = time))

    @Test fun equalDaysAcrossDaylightSaving() {
        assertEquals(12, period.previousDays)
        assertEquals(287L, (period.end - period.start) / 3600000)
        val data = listOf(period.priorStart, period.priorEnd, period.start, period.end - 1, period.end, 0L)
        val r = monthlyReview(period, emptyList(), data.map { row(it) })
        assertEquals(1, r.priorCount)
        assertEquals(2, r.setCount)
        assertEquals(mapOf(1 to 1, 12 to 1), r.setsByDay)
        assertEquals(2, r.groups["back"])
    }

    @Test fun compareFullPastMonthsAndClampShortMonths() {
        val full = ReviewPeriod(YearMonth.of(2024, 2), date, period.zone)
        assertEquals(29, full.days)
        assertEquals(31, full.previousDays)
        assertEquals(full.end, period.start)
        assertEquals(29, period.copy(today = date.withDayOfMonth(31)).previousDays)
    }

    @Test fun repeatedSessionsCountOneDayAndExcludeUnfinished() {
        val a = Workout("a", period.start, period.start + 3000, 3000)
        val r = monthlyReview(period, listOf(a, a.copy(id = "b"), a.copy(id = "c", finishedAtEpochMs = null)), emptyList())
        assertEquals(2, r.sessions)
        assertEquals(mapOf(1 to 2), r.days)
        assertEquals(6000L, r.timeMs)
    }

    @Test fun onlyImprovedComparableBestsCountOnce() {
        val a = period.priorStart
        val b = period.start
        val r = monthlyReview(period, emptyList(), listOf(row(a), row(a, 10), row(b, 11), row(b, 12),
            row(b, 20, id = "new"), row(a, id = "units"), row(b, 11, "lb", "units"),
            row(a, id = "tie"), row(b, id = "tie"), row(b, 0)))
        assertEquals(2, r.comparable)
        assertEquals(10, r.gains.single().before.reps)
        assertEquals(12, r.gains.single().after.reps)
        assertEquals(5, r.setCount)
    }

    @Test fun trendIncludesZeroMonthsAcrossNewYear() {
        val months = exerciseMonths(listOf(row(period.priorStart).set, row(period.end).set,
            row(period.start).set, row(period.start, 0).set), period)
        assertEquals(YearMonth.of(2023, 10), months.keys.first())
        assertEquals(listOf(0, 0, 0, 0, 1, 1), months.values.map { it.size })
    }

    @Test fun emptyPeriodHasNoGains() {
        val r = monthlyReview(period, emptyList(), emptyList())
        assertEquals(0, r.comparable)
        assertTrue(r.gains.isEmpty())
        assertTrue(r.groups.isEmpty())
    }
}
