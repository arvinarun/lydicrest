package com.lydicrest.app.data

import androidx.room.withTransaction
import java.util.UUID

/** Each mutation is persisted before the caller returns. No active workout lives only in UI state. */
class WorkoutRepository(private val database: AppDatabase) {
    private val dao = database.dao()

    suspend fun startWorkout(groupIds: List<String>): String = database.withTransaction {
        require(groupIds.isNotEmpty())
        dao.getActiveWorkout()?.let { return@withTransaction it.id }
        val workout = Workout(UUID.randomUUID().toString(), System.currentTimeMillis())
        dao.insertWorkout(workout)
        dao.insertWorkoutGroups(groupIds.distinct().mapIndexed { index, groupId ->
            WorkoutGroup(workout.id, groupId, index)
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

    suspend fun addExercise(workoutId: String, exerciseId: String) = database.withTransaction {
        val workout = dao.getWorkout(workoutId) ?: return@withTransaction
        if (workout.finishedAtEpochMs != null) return@withTransaction
        val exercise = dao.getExercise(exerciseId) ?: return@withTransaction
        val category = dao.getCategory(exercise.categoryId) ?: return@withTransaction
        val group = dao.getMuscleGroup(category.muscleGroupId) ?: return@withTransaction
        if (exercise.archived || category.archived || dao.selectedGroupCount(workoutId, group.id) == 0) {
            return@withTransaction
        }
        dao.insertWorkoutExercise(WorkoutExercise(
            id = UUID.randomUUID().toString(),
            workoutId = workoutId,
            exerciseIdSnapshot = exercise.id,
            categoryIdSnapshot = category.id,
            muscleGroupIdSnapshot = group.id,
            exerciseNameSnapshot = exercise.name,
            categoryNameSnapshot = category.name,
            muscleGroupNameSnapshot = group.name,
            sortOrder = (dao.maxExerciseOrder(workoutId) ?: -1) + 1,
        ))
    }

    suspend fun removeExercise(item: WorkoutExercise) = database.withTransaction {
        if (dao.getWorkout(item.workoutId)?.finishedAtEpochMs == null) dao.deleteWorkoutExercise(item)
    }

    suspend fun addSet(workoutExerciseId: String, type: String) = database.withTransaction {
        val parent = dao.getWorkoutExercise(workoutExerciseId) ?: return@withTransaction
        if (dao.getWorkout(parent.workoutId)?.finishedAtEpochMs != null) return@withTransaction
        dao.insertLoggedSet(LoggedSet(
            id = UUID.randomUUID().toString(),
            workoutExerciseId = workoutExerciseId,
            sortOrder = (dao.maxSetOrder(workoutExerciseId) ?: -1) + 1,
            measurementType = type,
        ))
    }

    suspend fun removeSet(item: LoggedSet) = database.withTransaction {
        val parent = dao.getWorkoutExercise(item.workoutExerciseId) ?: return@withTransaction
        if (dao.getWorkout(parent.workoutId)?.finishedAtEpochMs == null) dao.deleteLoggedSet(item)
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

    private suspend fun mutateSet(id: String, change: (LoggedSet) -> LoggedSet) = database.withTransaction {
        val original = dao.getLoggedSet(id) ?: return@withTransaction
        val changed = change(original)
        val completedAt = if (changed.hasRequiredValues()) {
            original.completedAtEpochMs.takeIf { it > 0 } ?: System.currentTimeMillis()
        } else 0
        dao.updateLoggedSet(changed.copy(completedAtEpochMs = completedAt))
    }
}

fun Workout.elapsedAt(nowEpochMs: Long): Long = elapsedBeforeRunMs +
    if (timerRunning) (nowEpochMs - (timerRunStartedAtEpochMs ?: nowEpochMs)).coerceAtLeast(0) else 0

fun LoggedSet.hasRequiredValues(): Boolean = when (measurementType) {
    "WEIGHT_REPS", "ADDED_WEIGHT_REPS" -> weightValue != null && weightValue >= 0 && reps != null && reps > 0
    "WEIGHT_TIME" -> weightValue != null && weightValue >= 0 && durationSeconds != null && durationSeconds > 0
    "PIN_REPS" -> !machineValue.isNullOrBlank() && reps != null && reps > 0
    "PIN_TIME" -> !machineValue.isNullOrBlank() && durationSeconds != null && durationSeconds > 0
    "REPS_ONLY" -> reps != null && reps > 0
    "TIME_ONLY" -> durationSeconds != null && durationSeconds > 0
    else -> false
}
