package com.lydicrest.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class TrainingWeekTest {
    @Test fun sundayAndMondayUseDifferentLocalWeeks() {
        val zone = ZoneId.of("Asia/Colombo")
        val sunday = trainingWeek(Instant.parse("2026-12-27T18:20:00Z"), zone)
        val monday = trainingWeek(Instant.parse("2026-12-27T18:40:00Z"), zone)
        assertEquals(LocalDate.of(2026, 12, 21), Instant.ofEpochMilli(sunday.startEpochMs).atZone(zone).toLocalDate())
        assertEquals(LocalDate.of(2026, 12, 28), Instant.ofEpochMilli(monday.startEpochMs).atZone(zone).toLocalDate())
    }

    @Test fun weekBoundaryUsesLocalCalendarThroughDaylightSaving() {
        val zone = ZoneId.of("America/New_York")
        val week = trainingWeek(Instant.parse("2026-03-05T12:00:00Z"), zone)
        assertEquals(167L * 60 * 60 * 1000, week.endEpochMs - week.startEpochMs)
    }

    @Test fun monthBoundaryUsesLocalMidnight() {
        val zone = ZoneId.of("Asia/Colombo")
        val month = trainingMonth(Instant.parse("2026-12-31T18:20:00Z"), zone)
        assertEquals(LocalDate.of(2026, 12, 1), Instant.ofEpochMilli(month.startEpochMs).atZone(zone).toLocalDate())
        assertEquals(LocalDate.of(2027, 1, 1), Instant.ofEpochMilli(month.endEpochMs).atZone(zone).toLocalDate())
    }

    @Test fun nextRefreshUsesLocalMidnightAcrossDaylightSaving() {
        val zone = ZoneId.of("America/New_York")
        val next = nextLocalMidnightEpochMs(Instant.parse("2026-03-08T12:00:00Z"), zone)
        assertEquals(LocalDate.of(2026, 3, 9), Instant.ofEpochMilli(next).atZone(zone).toLocalDate())
    }
}
