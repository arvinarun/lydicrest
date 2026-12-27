package com.lydicrest.app.data

import androidx.room.withTransaction
import java.time.LocalDate
import java.time.ZoneId

/** Optional, clearly marked sample history for debug builds. Never runs on app startup. */
class DemoHistoryRepository(private val database: AppDatabase) {
    private val dao = database.dao()

    suspend fun addSamples(): Int {
        database.seedIfEmpty()
        return database.withTransaction {
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            var added = 0
            samples.forEach { sample ->
                if (dao.getWorkout(sample.id) != null) return@forEach
                val start = today.minusDays(sample.daysAgo).atTime(12, 0)
                    .atZone(zone).toInstant().toEpochMilli()
                val duration = 55 * 60_000L
                val exercises = sample.exercises.map { spec ->
                    val exercise = requireNotNull(dao.getExercise(spec.exerciseId)) { "Sample exercise is missing" }
                    val category = requireNotNull(dao.getCategory(exercise.categoryId)) { "Sample category is missing" }
                    val group = requireNotNull(dao.getMuscleGroup(category.muscleGroupId)) { "Sample group is missing" }
                    Triple(spec, exercise, category to group)
                }
                dao.insertWorkout(Workout(sample.id, start, start + duration, duration, null, false))
                dao.insertWorkoutGroups(exercises.map { it.third.second.id }.distinct().mapIndexed { index, groupId ->
                    WorkoutGroup(sample.id, groupId, index)
                })
                exercises.forEachIndexed { exerciseIndex, (spec, exercise, categoryAndGroup) ->
                    val (category, group) = categoryAndGroup
                    val entryId = "${sample.id}-exercise-$exerciseIndex"
                    dao.insertWorkoutExercise(WorkoutExercise(
                        id = entryId,
                        workoutId = sample.id,
                        exerciseIdSnapshot = exercise.id,
                        categoryIdSnapshot = category.id,
                        muscleGroupIdSnapshot = group.id,
                        exerciseNameSnapshot = exercise.name,
                        categoryNameSnapshot = category.name,
                        muscleGroupNameSnapshot = group.name,
                        sortOrder = exerciseIndex,
                        completedAtEpochMs = start + (exerciseIndex * 15 + 22) * 60_000L,
                    ))
                    spec.sets.forEachIndexed { setIndex, set ->
                        dao.insertLoggedSet(LoggedSet(
                            id = "$entryId-set-$setIndex",
                            workoutExerciseId = entryId,
                            sortOrder = setIndex,
                            measurementType = spec.type,
                            weightValue = set.weight,
                            weightUnit = if (set.weight != null) "kg" else null,
                            reps = set.reps,
                            completedAtEpochMs = start + (exerciseIndex * 15 + 10 + setIndex * 5) * 60_000L,
                        ))
                    }
                }
                added++
            }
            added
        }
    }

    suspend fun removeSamples(): Int = database.withTransaction {
        var removed = 0
        samples.forEach { sample ->
            if (dao.getWorkout(sample.id)?.finishedAtEpochMs == null) return@forEach
            dao.deleteSetsForWorkout(sample.id)
            dao.deleteExercisesForWorkout(sample.id)
            dao.deleteGroupsForWorkout(sample.id)
            dao.deleteWorkoutRow(sample.id)
            removed++
        }
        removed
    }

    companion object {
        const val PREFIX = "demo-history-"
        fun isSample(id: String): Boolean = id.startsWith(PREFIX)

        private data class SampleSet(val weight: Double? = null, val reps: Int)
        private data class SampleExercise(val exerciseId: String, val type: String, val sets: List<SampleSet>)
        private data class SampleWorkout(val id: String, val daysAgo: Long, val exercises: List<SampleExercise>)

        private val samples = listOf(
            SampleWorkout("${PREFIX}1", 2, listOf(
                SampleExercise("chest_dips_0", "ADDED_WEIGHT_REPS", listOf(SampleSet(15.0, 6), SampleSet(15.0, 5))),
                SampleExercise("back_vertical_0", "ADDED_WEIGHT_REPS", listOf(SampleSet(10.0, 5), SampleSet(10.0, 4))),
            )),
            SampleWorkout("${PREFIX}2", 7, listOf(
                SampleExercise("chest_dips_0", "ADDED_WEIGHT_REPS", listOf(SampleSet(12.5, 8), SampleSet(12.5, 7))),
                SampleExercise("back_vertical_1", "WEIGHT_REPS", listOf(SampleSet(50.0, 10), SampleSet(50.0, 9))),
            )),
            SampleWorkout("${PREFIX}3", 14, listOf(
                SampleExercise("legs_press_0", "WEIGHT_REPS", listOf(SampleSet(100.0, 10), SampleSet(100.0, 8))),
                SampleExercise("abs_raises_0", "REPS_ONLY", listOf(SampleSet(reps = 12), SampleSet(reps = 10))),
            )),
        )
    }
}
