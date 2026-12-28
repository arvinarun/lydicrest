package com.lydicrest.app.data

import org.junit.Assert.*
import org.junit.Test

class ReleaseRulesTest {
    private val set = LoggedSet("a", "row", 2, "PIN_REPS", reps = 10,
        machineLabel = "Level", machineValue = "4", completedAtEpochMs = 1500)

    @Test fun repeatingCreatesANewCompletedSetWithoutChangingLoad() {
        val repeated = set.repeated("b", Workout("w", 1000), 2500)
        assertEquals(set.copy(id = "b", sortOrder = 3, completedAtEpochMs = 2500), repeated)
    }

    @Test fun repeatingWhileEditingKeepsTheHistoricalTimestamp() {
        val finished = Workout("w", 1000, finishedAtEpochMs = 2000, timerRunning = false)
        assertEquals(2000L, set.repeated("b", finished, 9999).completedAtEpochMs)
    }

    @Test fun draftsCannotBeRepeated() {
        assertThrows(IllegalArgumentException::class.java) {
            set.copy(completedAtEpochMs = 0).repeated("b", Workout("w", 1000), 2000)
        }
    }

    @Test fun protectSpreadsheetCellsWithoutChangingNumbers() {
        assertEquals("\"'=1+1\",\"'  @name\",\"-3\",\"row\"", csvLine(listOf("=1+1", "  @name", -3, "row")))
    }
}
