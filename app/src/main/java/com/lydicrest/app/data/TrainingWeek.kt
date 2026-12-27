package com.lydicrest.app.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

data class TrainingWeek(val startEpochMs: Long, val endEpochMs: Long)

/** Monday-to-Monday boundaries in the device's local calendar, including DST changes. */
fun trainingWeek(now: Instant, zone: ZoneId): TrainingWeek {
    val monday = now.atZone(zone).toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return TrainingWeek(
        startEpochMs = monday.atStartOfDay(zone).toInstant().toEpochMilli(),
        endEpochMs = monday.plusWeeks(1).atStartOfDay(zone).toInstant().toEpochMilli(),
    )
}
