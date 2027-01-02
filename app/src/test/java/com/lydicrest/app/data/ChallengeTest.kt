package com.lydicrest.app.data

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ChallengeTest {
    private val jan=LocalDate.of(2027,1,1)
    private val goal=Challenge(name="Push-ups",kind=GoalKind.GROW,start=jan,end=jan.plusDays(364),unit="reps",amount=1)
    private fun log(day:Long,n:Int=1)=CheckIn(jan.plusDays(day),n)
    @Test fun calendarAndLeapYears() {
        assertEquals(365L,goal.stats(jan.plusYears(1)).days.last().target)
        assertEquals(66795L,goal.stats(jan.plusYears(1)).days.sumOf { it.target })
        assertEquals(366,goal.copy(start=jan.plusYears(1),end=jan.plusYears(2).minusDays(1)).stats(jan.plusYears(2)).days.size)
    }
    @Test fun breaksAndOpenDaysDoNotBreakStreaks() {
        val c=goal.copy(interval=2,pauses=listOf(jan.plusDays(2) to jan.plusDays(3)),logs=listOf(log(0),log(4,2)))
        assertEquals(2,c.stats(jan.plusDays(6)).streak)
        assertEquals(0,c.stats(jan.plusDays(7)).streak)
        assertEquals(2,c.stats(jan.plusDays(7)).best)
        assertEquals(3,c.copy(logs=c.logs+log(6,3)).stats(jan.plusDays(7)).streak)
    }
    @Test fun completionProgressAndPartialEntries() {
        val c=goal.copy(byCompletion=true,increment=3,cap=6,logs=listOf(log(0),log(2,1),log(2,3)))
        assertEquals(listOf(1L,4L,4L,6L),c.stats(jan.plusDays(3)).days.map { it.target })
        assertEquals(4L,c.copy(logs=c.logs.dropLast(1)).stats(jan.plusDays(3)).days.last().target)
    }
    @Test fun weeklyAndCustomSchedules() {
        val c=goal.copy(kind=GoalKind.WEEK,amount=2,logs=listOf(log(2),log(5)))
        assertEquals(1,c.stats(jan.plusDays(9)).streak)
        assertEquals(0,c.stats(jan.plusDays(14)).streak)
        assertEquals(2,goal.copy(weekdays=1).stats(jan.plusDays(13)).days.size)
    }
    @Test fun cumulativeStopsWhenComplete() {
        val c=goal.copy(kind=GoalKind.TOTAL,amount=10,logs=listOf(log(0,6),log(1,5)))
        val report=c.stats(jan.plusDays(5))
        assertEquals(11L,report.total)
        assertEquals(4L,report.days.last().target)
        assertEquals(2,report.completed)
        assertNull(report.on(jan.plusDays(2)))
    }
}
