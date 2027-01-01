package com.lydicrest.app.data

import androidx.room.withTransaction
import java.util.UUID

/** Each mutation is persisted before the caller returns. No active workout lives only in UI state. */
class WorkoutRepository(private val database: AppDatabase) {
    private val dao = database.dao()

    suspend fun startWorkout(groupIds: List<String>, muscles: Map<String, List<String>> = emptyMap()): String = database.withTransaction {
        require(groupIds.isNotEmpty())
        dao.getActiveWorkout()?.let { return@withTransaction it.id }
        val workout = Workout(UUID.randomUUID().toString(), System.currentTimeMillis())
        dao.insertWorkout(workout)
        dao.insertWorkoutGroups(groupIds.distinct().mapIndexed { index, groupId ->
            val selection = muscles[groupId].orEmpty()
            require(selection.all { dao.getCategory(it)?.muscleGroupId == groupId })
            WorkoutGroup(workout.id, groupId, index, selection.joinToString(","))
        })
        workout.id
    }

    suspend fun pauseTimer(id: String) = database.withTransaction {
        val workout = dao.getWorkout(id) ?: return@withTransaction
        if (workout.finishedAtEpochMs != null || !workout.timerRunning) return@withTransaction
        val now = System.currentTimeMillis()
        dao.updateWorkout(workout.copy(
            elapsedBeforeRunMs = workout.elapsedAt(now),
            timerRunStartedAtEpochMs = null,
            timerRunning = false,
        ))
    }

    suspend fun resumeTimer(id: String) = database.withTransaction {
        val workout = dao.getWorkout(id) ?: return@withTransaction
        if (workout.finishedAtEpochMs != null || workout.timerRunning) return@withTransaction
        dao.updateWorkout(workout.copy(
            timerRunStartedAtEpochMs = System.currentTimeMillis(),
            timerRunning = true,
        ))
    }

    suspend fun finishWorkout(id: String) = database.withTransaction {
        val workout = dao.getWorkout(id) ?: return@withTransaction
        if (workout.finishedAtEpochMs != null) return@withTransaction
        val now = System.currentTimeMillis()
        dao.updateWorkout(workout.copy(
            finishedAtEpochMs = now,
            elapsedBeforeRunMs = workout.elapsedAt(now),
            timerRunStartedAtEpochMs = null,
            timerRunning = false,
        ))
    }

    suspend fun deleteFinishedWorkout(id: String): Boolean = database.withTransaction {
        val workout = dao.getWorkout(id) ?: return@withTransaction false
        if (workout.finishedAtEpochMs == null) return@withTransaction false
        dao.deleteSetsForWorkout(id)
        dao.deleteExercisesForWorkout(id)
        dao.deleteGroupsForWorkout(id)
        dao.deleteWorkoutRow(id)
        true
    }

    suspend fun addExercise(workoutId: String, exerciseId: String): String? = database.withTransaction {
        val workout = dao.getWorkout(workoutId) ?: return@withTransaction null
        val exercise = dao.getExercise(exerciseId) ?: return@withTransaction null
        val category = dao.getCategory(exercise.categoryId) ?: return@withTransaction null
        if (workout.finishedAtEpochMs == null && (category.goal == 0 || exercise.archived)) return@withTransaction null
        val group = dao.getMuscleGroup(category.muscleGroupId) ?: return@withTransaction null
        val selection = dao.selectedMuscles(workoutId, group.id) ?: return@withTransaction null
        if (selection.isNotEmpty()) {
            val ids = selection.split(',')
            if (category.id !in ids && ids.any { dao.getCategory(it)?.muscleGroupId == group.id }) return@withTransaction null
        }
        val id = UUID.randomUUID().toString()
        dao.insertWorkoutExercise(WorkoutExercise(
            id = id,
            workoutId = workoutId,
            exerciseIdSnapshot = exercise.id,
            categoryIdSnapshot = category.id,
            muscleGroupIdSnapshot = group.id,
            exerciseNameSnapshot = exercise.name,
            categoryNameSnapshot = category.name,
            muscleGroupNameSnapshot = group.name,
            sortOrder = (dao.maxExerciseOrder(workoutId) ?: -1) + 1,
        ))
        id
    }

    suspend fun removeExercise(item: WorkoutExercise) = dao.deleteWorkoutExercise(item)

    suspend fun setExerciseCompleted(id: String, completed: Boolean): Boolean = database.withTransaction {
        val exercise = dao.getWorkoutExercise(id) ?: return@withTransaction false
        if (completed) {
            val sets = dao.getSetsForExercise(id)
            if (!canCompleteExercise(sets)) return@withTransaction false
        }
        dao.updateWorkoutExercise(exercise.copy(
            completedAtEpochMs = if (completed) System.currentTimeMillis() else 0,
        ))
        true
    }

    suspend fun addSet(workoutExerciseId: String, type: String? = null) = database.withTransaction {
        val parent = dao.getWorkoutExercise(workoutExerciseId) ?: return@withTransaction
        val workout = dao.getWorkout(parent.workoutId) ?: return@withTransaction
        if (type != null && workout.finishedAtEpochMs == null) rememberFormat(parent.exerciseIdSnapshot, type)
        dao.insertLoggedSet(LoggedSet(
            id = UUID.randomUUID().toString(),
            workoutExerciseId = workoutExerciseId,
            sortOrder = (dao.maxSetOrder(workoutExerciseId) ?: -1) + 1,
            measurementType = type ?: dao.getExercise(parent.exerciseIdSnapshot)?.defaultMeasurement ?: "WEIGHT_REPS",
        ))
        if (parent.completedAtEpochMs > 0) dao.updateWorkoutExercise(parent.copy(completedAtEpochMs = 0))
    }

    // Compare the displayed snapshot inside the transaction so a stale or double tap cannot copy the wrong load.
    suspend fun repeatSet(exerciseId: String, expectedLast: LoggedSet): Boolean = database.withTransaction {
        val parent = dao.getWorkoutExercise(exerciseId) ?: return@withTransaction false
        val workout = dao.getWorkout(parent.workoutId) ?: return@withTransaction false
        val last = dao.getSetsForExercise(exerciseId).maxByOrNull { it.sortOrder } ?: return@withTransaction false
        if (last != expectedLast || !last.hasRequiredValues() || last.completedAtEpochMs <= 0) {
            return@withTransaction false
        }
        dao.insertLoggedSet(last.repeated(UUID.randomUUID().toString(), workout, System.currentTimeMillis()))
        if (workout.finishedAtEpochMs == null) rememberFormat(parent.exerciseIdSnapshot, last.measurementType)
        if (parent.completedAtEpochMs > 0) dao.updateWorkoutExercise(parent.copy(completedAtEpochMs = 0))
        true
    }

    suspend fun removeSet(item: LoggedSet) = database.withTransaction {
        val parent = dao.getWorkoutExercise(item.workoutExerciseId) ?: return@withTransaction
        dao.deleteLoggedSet(item)
        if (parent.completedAtEpochMs > 0) dao.updateWorkoutExercise(parent.copy(completedAtEpochMs = 0))
    }

    suspend fun changeSetType(id: String, type: String) = mutateSet(id) {
        it.copy(
            measurementType = type,
            weightValue = null,
            weightUnit = null,
            reps = null,
            durationSeconds = null,
            machineLabel = null,
            machineValue = null,
            completedAtEpochMs = 0,
        )
    }

    suspend fun updateSetWeight(id: String, value: Double?, unit: String) = mutateSet(id) {
        require(value == null || (value.isFinite() && value >= 0))
        it.copy(weightValue = value, weightUnit = unit)
    }

    suspend fun updateSetReps(id: String, value: Int?) = mutateSet(id) { it.copy(reps = value) }

    suspend fun updateSetDuration(id: String, value: Int?) = mutateSet(id) { it.copy(durationSeconds = value) }

    suspend fun updateSetMachine(id: String, label: String?, value: String?) = mutateSet(id) {
        it.copy(machineLabel = label, machineValue = value)
    }

    private suspend fun rememberFormat(exerciseId: String, format: String) {
        val exercise = dao.getExercise(exerciseId) ?: return
        if (exercise.defaultMeasurement != format) dao.updateExercise(exercise.copy(defaultMeasurement = format))
    }

    private suspend fun mutateSet(id: String, change: (LoggedSet) -> LoggedSet) = database.withTransaction {
        val original = dao.getLoggedSet(id) ?: return@withTransaction
        val parent = dao.getWorkoutExercise(original.workoutExerciseId) ?: return@withTransaction
        val workout = dao.getWorkout(parent.workoutId) ?: return@withTransaction
        val changed = change(original)
        // Historical corrections must not change the default for future training.
        val firstSave = original.completedAtEpochMs == 0L && changed.hasRequiredValues()
        if (workout.finishedAtEpochMs == null && (firstSave || changed.measurementType != original.measurementType)) {
            rememberFormat(parent.exerciseIdSnapshot, changed.measurementType)
        }
        val completedAt = completedAtAfterEdit(original, changed, workout, System.currentTimeMillis())
        dao.updateLoggedSet(changed.copy(completedAtEpochMs = completedAt))
        if (parent.completedAtEpochMs > 0) dao.updateWorkoutExercise(parent.copy(completedAtEpochMs = 0))
    }
}

fun Workout.elapsedAt(nowEpochMs: Long): Long = elapsedBeforeRunMs +
    if (timerRunning) (nowEpochMs - (timerRunStartedAtEpochMs ?: nowEpochMs)).coerceAtLeast(0) else 0

internal fun LoggedSet.repeated(newId: String, workout: Workout, now: Long): LoggedSet {
    require(hasRequiredValues() && completedAtEpochMs > 0 && newId != id)
    return copy(id = newId, sortOrder = sortOrder + 1, completedAtEpochMs = workout.finishedAtEpochMs ?: now)
}

fun LoggedSet.hasRequiredValues(): Boolean = when (measurementType) {
    "WEIGHT_REPS", "ADDED_WEIGHT_REPS" -> weightValue != null && weightValue >= 0 && reps != null && reps > 0
    "WEIGHT_TIME" -> weightValue != null && weightValue >= 0 && durationSeconds != null && durationSeconds > 0
    "PIN_REPS" -> !machineValue.isNullOrBlank() && reps != null && reps > 0
    "PIN_TIME" -> !machineValue.isNullOrBlank() && durationSeconds != null && durationSeconds > 0
    "REPS_ONLY" -> reps != null && reps > 0
    "TIME_ONLY" -> durationSeconds != null && durationSeconds > 0
    else -> false
}

fun canCompleteExercise(sets: List<LoggedSet>): Boolean =
    sets.isNotEmpty() && sets.all { it.completedAtEpochMs > 0 && it.hasRequiredValues() }

fun completedAtAfterEdit(original: LoggedSet, changed: LoggedSet, workout: Workout, nowEpochMs: Long): Long =
    if (!changed.hasRequiredValues()) 0
    else original.completedAtEpochMs.takeIf { it > 0 } ?: workout.finishedAtEpochMs ?: nowEpochMs
