package com.lydicrest.app.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

data class TrainingWeek(val startEpochMs: Long, val endEpochMs: Long)
data class TrainingMonth(val startEpochMs: Long, val endEpochMs: Long)

/** Monday-to-Monday boundaries in the device's local calendar, including DST changes. */
fun trainingWeek(now: Instant, zone: ZoneId): TrainingWeek {
    val monday = now.atZone(zone).toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return TrainingWeek(
        startEpochMs = monday.atStartOfDay(zone).toInstant().toEpochMilli(),
        endEpochMs = monday.plusWeeks(1).atStartOfDay(zone).toInstant().toEpochMilli(),
    )
}

fun trainingMonth(now: Instant, zone: ZoneId): TrainingMonth {
    val firstDay = now.atZone(zone).toLocalDate().withDayOfMonth(1)
    return TrainingMonth(
        startEpochMs = firstDay.atStartOfDay(zone).toInstant().toEpochMilli(),
        endEpochMs = firstDay.plusMonths(1).atStartOfDay(zone).toInstant().toEpochMilli(),
    )
}

fun nextLocalMidnightEpochMs(now: Instant, zone: ZoneId): Long =
    now.atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
