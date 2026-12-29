package com.lydicrest.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class ReviewPeriod(val month: YearMonth, val today: LocalDate, val zone: ZoneId) {
    val previous: YearMonth = month.minusMonths(1)
    val days = if (month == YearMonth.from(today)) today.dayOfMonth else month.lengthOfMonth()
    val previousDays = if (month == YearMonth.from(today)) minOf(days, previous.lengthOfMonth())
        else previous.lengthOfMonth()
    private fun boundary(date: LocalDate) = date.atStartOfDay(zone).toInstant().toEpochMilli()
    val start = boundary(month.atDay(1))
    val end = boundary(month.atDay(days).plusDays(1))
    val priorStart = boundary(previous.atDay(1))
    val priorEnd = boundary(previous.atDay(previousDays).plusDays(1))
}

data class ReviewSet(val exerciseId: String, val groupId: String, val set: LoggedSet)

fun exerciseMonths(sets: List<LoggedSet>, period: ReviewPeriod): Map<YearMonth, List<LoggedSet>> {
    val first = period.month.minusMonths(5)
    val start = first.atDay(1).atStartOfDay(period.zone).toInstant().toEpochMilli()
    val byMonth = sets.filter { it.completedAtEpochMs in start until period.end && it.hasRequiredValues() }
        .groupBy { YearMonth.from(Instant.ofEpochMilli(it.completedAtEpochMs).atZone(period.zone)) }
    return (0L..5L).associate { offset ->
        val month = first.plusMonths(offset)
        month to byMonth[month].orEmpty()
    }
}

data class Gain(val exerciseId: String, val before: LoggedSet, val after: LoggedSet)
data class MonthlyReview(
    val sessions: Int,
    val timeMs: Long,
    val days: Map<Int, Int>,
    val setCount: Int,
    val priorCount: Int,
    val priorSessions: Int,
    val priorTimeMs: Long,
    val groups: Map<String, Int>,
    val priorGroups: Map<String, Int>,
    val comparable: Int,
    val gains: List<Gain>,
    val exerciseCounts: Map<String, Int>,
    val setsByDay: Map<Int, Int> = emptyMap()
)

// Sessions follow their start date. Set totals follow completion, as on Home.
fun monthlyReview(period: ReviewPeriod, workouts: List<Workout>, sets: List<ReviewSet>): MonthlyReview {
    val sessions = workouts.filter { it.finishedAtEpochMs != null }
    val current = sessions.filter { it.startedAtEpochMs in period.start until period.end }
    val prior = sessions.filter { it.startedAtEpochMs in period.priorStart until period.priorEnd }
    val days = current.groupingBy {
        Instant.ofEpochMilli(it.startedAtEpochMs).atZone(period.zone).dayOfMonth
    }.eachCount()
    val logged = sets.filter { it.set.completedAtEpochMs > 0 && it.set.hasRequiredValues() }
    val now = logged.filter { it.set.completedAtEpochMs in period.start until period.end }
    val before = logged.filter { it.set.completedAtEpochMs in period.priorStart until period.priorEnd }
    fun best(rows: List<ReviewSet>) = rows.groupBy { it.exerciseId to it.set.recordKey() }
        .mapValues { (_, entries) -> entries.map { it.set }.reduce { a, b -> if (b.isBetterThan(a)) b else a } }
    val baseline = best(before)
    val matches = best(now).filterKeys { it in baseline }
    val gains = matches.mapNotNull { (key, candidate) ->
        val previous = baseline.getValue(key)
        if (candidate.isBetterThan(previous)) Gain(key.first, previous, candidate) else null
    }.sortedByDescending { it.after.completedAtEpochMs }.distinctBy { it.exerciseId }
    return MonthlyReview(
        current.size, current.sumOf { it.elapsedBeforeRunMs }, days, now.size,
        before.size, prior.size, prior.sumOf { it.elapsedBeforeRunMs },
        now.groupingBy { it.groupId }.eachCount(), before.groupingBy { it.groupId }.eachCount(),
        matches.keys.map { it.first }.distinct().size, gains, now.groupingBy { it.exerciseId }.eachCount(),
        now.groupingBy { Instant.ofEpochMilli(it.set.completedAtEpochMs).atZone(period.zone).dayOfMonth }.eachCount()
    )
}
