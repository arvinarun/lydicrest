package com.lydicrest.app.data

import org.junit.Assert.assertThrows
import org.junit.Test

class BackupValidationTest {
    @Test fun completedSetsMustContainTheirRequiredValues() {
        val group = MuscleGroup("g", "Chest", 0)
        val category = TargetCategory("c", "g", "Press", 4, 0)
        val exercise = Exercise("e", "c", "Press")
        val workout = Workout("w", 1_000, finishedAtEpochMs = 2_000, timerRunStartedAtEpochMs = null, timerRunning = false)
        val workoutExercise = WorkoutExercise("we", "w", "e", "c", "g", "Press", "Press", "Chest", 0)
        val validSet = LoggedSet("s", "we", 0, "WEIGHT_REPS", weightValue = 40.0, weightUnit = "kg", reps = 8, completedAtEpochMs = 1_500)
        val backup = BackupData(listOf(group), listOf(category), listOf(exercise), listOf(workout),
            listOf(WorkoutGroup("w", "g", 0)), listOf(workoutExercise), listOf(validSet), emptyList())

        validateBackup(backup)
        assertThrows(IllegalArgumentException::class.java) {
            validateBackup(backup.copy(workoutGroups = emptyList()))
        }
        assertThrows(IllegalArgumentException::class.java) {
            validateBackup(backup.copy(exercises = listOf(exercise.copy(defaultMeasurement = "UNKNOWN"))))
        }
        assertThrows(IllegalArgumentException::class.java) {
            validateBackup(backup.copy(sets = listOf(validSet.copy(id = " "))))
        }
        assertThrows(IllegalArgumentException::class.java) {
            validateBackup(backup.copy(sets = listOf(validSet.copy(reps = null))))
        }
        validateBackup(backup.copy(defaultWeightUnit = "lb"))
        assertThrows(IllegalArgumentException::class.java) {
            validateBackup(backup.copy(defaultWeightUnit = "invalid"))
        }
    }
}
