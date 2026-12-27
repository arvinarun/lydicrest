package com.lydicrest.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutRulesTest {
    @Test fun runningTimerUsesSavedEpochAcrossRestart() {
        val workout = Workout(
            id = "sample",
            startedAtEpochMs = 1_000,
            elapsedBeforeRunMs = 30_000,
            timerRunStartedAtEpochMs = 100_000,
            timerRunning = true,
        )
        assertEquals(45_000L, workout.elapsedAt(115_000))
        assertEquals(30_000L, workout.copy(timerRunStartedAtEpochMs = null, timerRunning = false).elapsedAt(115_000))
    }

    @Test fun onlyFullyEnteredSetsCountAsCompleted() {
        val blank = LoggedSet("set", "exercise", 0, "WEIGHT_REPS", completedAtEpochMs = 1)
        assertFalse(blank.hasRequiredValues())
        assertFalse(blank.copy(weightValue = 40.0).hasRequiredValues())
        assertTrue(blank.copy(weightValue = 40.0, reps = 10).hasRequiredValues())
        assertTrue(blank.copy(measurementType = "PIN_TIME", machineLabel = "Level", machineValue = "7", durationSeconds = 30).hasRequiredValues())
        assertFalse(blank.copy(measurementType = "TIME_ONLY", durationSeconds = 0).hasRequiredValues())
    }

    @Test fun editingOldWorkoutKeepsSetInOriginalWeek() {
        val finished = Workout("w", 1_000, finishedAtEpochMs = 5_000, timerRunning = false)
        val draft = LoggedSet("s", "e", 0, "REPS_ONLY")
        val completed = draft.copy(reps = 10)
        assertEquals(5_000L, completedAtAfterEdit(draft, completed, finished, 900_000))
        assertEquals(4_000L, completedAtAfterEdit(completed.copy(completedAtEpochMs = 4_000), completed, finished, 900_000))
        assertEquals(0L, completedAtAfterEdit(completed, draft, finished, 900_000))
    }

    @Test fun exerciseCompletionRequiresPersistedValidSets() {
        val draft = LoggedSet("s", "e", 0, "REPS_ONLY", reps = 10)
        assertFalse(canCompleteExercise(emptyList()))
        assertFalse(canCompleteExercise(listOf(draft)))
        assertTrue(canCompleteExercise(listOf(draft.copy(completedAtEpochMs = 1_000))))
        assertFalse(canCompleteExercise(listOf(draft.copy(completedAtEpochMs = 1_000), draft.copy(id = "s2"))))
    }
}
