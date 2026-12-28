package com.lydicrest.app.data

import android.content.ContentResolver
import android.net.Uri
import androidx.room.withTransaction
import java.io.BufferedWriter
import java.io.IOException
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CsvExporter(private val database: AppDatabase, private val resolver: ContentResolver) {
    suspend fun writeWorkouts(uri: Uri) = withContext(Dispatchers.IO) {
        val dao = database.dao()
        val snapshot = database.withTransaction {
            WorkoutExportSnapshot(
                workouts = dao.allFinishedWorkouts(),
                selectedGroups = dao.allWorkoutGroups(),
                exercises = dao.allWorkoutExercises(),
                sets = dao.allLoggedSets(),
                muscleGroups = dao.allMuscleGroups(),
                categories = dao.allCategories(),
            )
        }
        val groupsById = snapshot.muscleGroups.associateBy { it.id }
        val targetsById = snapshot.categories.associateBy { it.id }
        val selectionsByWorkout = snapshot.selectedGroups.groupBy { it.workoutId }
        val exercisesByWorkout = snapshot.exercises.groupBy { it.workoutId }
        val setsByExercise = snapshot.sets.groupBy { it.workoutExerciseId }

        writer(uri).use { out ->
            out.csvRow(
                "workout_id", "started_at_local", "finished_at_local", "workout_duration_seconds", "selected_groups",
                "workout_exercise_id", "exercise_source_id", "exercise_name", "muscle_group", "category_id", "category_name", "current_weekly_target", "exercise_completed_at_local",
                "set_order", "measurement_type", "weight_value", "weight_unit", "reps", "set_duration_seconds",
                "machine_label", "machine_value", "completed_at_local", "complete",
            )
            snapshot.workouts.forEach { workout ->
                val selectedNames = selectionsByWorkout[workout.id].orEmpty()
                    .joinToString(" | ") { groupsById[it.muscleGroupId]?.name ?: it.muscleGroupId }
                val base = listOf(
                    workout.id,
                    localTime(workout.startedAtEpochMs),
                    workout.finishedAtEpochMs?.let(::localTime),
                    workout.elapsedBeforeRunMs / 1000,
                    selectedNames,
                )
                val exercises = exercisesByWorkout[workout.id].orEmpty()
                if (exercises.isEmpty()) out.csvRow(*(base + List(18) { "" }).toTypedArray())
                exercises.forEach { exercise ->
                    val exerciseValues = listOf(
                        exercise.id,
                        exercise.exerciseIdSnapshot,
                        exercise.exerciseNameSnapshot,
                        exercise.muscleGroupNameSnapshot,
                        exercise.categoryIdSnapshot,
                        exercise.categoryNameSnapshot,
                        targetsById[exercise.categoryIdSnapshot]?.weeklyMinimum,
                        exercise.completedAtEpochMs.takeIf { it > 0 }?.let(::localTime),
                    )
                    val sets = setsByExercise[exercise.id].orEmpty()
                    if (sets.isEmpty()) out.csvRow(*(base + exerciseValues + List(10) { "" }).toTypedArray())
                    sets.forEach { set ->
                        val setValues = listOf(
                            set.sortOrder + 1,
                            set.measurementType,
                            set.weightValue,
                            set.weightUnit,
                            set.reps,
                            set.durationSeconds,
                            set.machineLabel,
                            set.machineValue,
                            set.completedAtEpochMs.takeIf { it > 0 }?.let(::localTime),
                            set.hasRequiredValues(),
                        )
                        out.csvRow(*(base + exerciseValues + setValues).toTypedArray())
                    }
                }
            }
        }
    }

    suspend fun writeBodyweight(uri: Uri) = withContext(Dispatchers.IO) {
        val entries = database.dao().allBodyweightEntries()
        writer(uri).use { out ->
            out.csvRow("recorded_at_local", "weight_value", "weight_unit")
            entries.forEach { out.csvRow(localTime(it.recordedAtEpochMs), it.weightValue, it.weightUnit) }
        }
    }

    private fun writer(uri: Uri): BufferedWriter {
        val stream = resolver.openOutputStream(uri, "wt") ?: throw IOException("Could not open export destination")
        return BufferedWriter(OutputStreamWriter(stream, StandardCharsets.UTF_8)).apply { write("\uFEFF") }
    }
}

private data class WorkoutExportSnapshot(
    val workouts: List<Workout>,
    val selectedGroups: List<WorkoutGroup>,
    val exercises: List<WorkoutExercise>,
    val sets: List<LoggedSet>,
    val muscleGroups: List<MuscleGroup>,
    val categories: List<TargetCategory>,
)

private fun localTime(epochMs: Long): String = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(
    Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()),
)

private fun BufferedWriter.csvRow(vararg values: Any?) {
    write(csvLine(values.toList()))
    newLine()
}

internal fun csvLine(values: List<Any?>): String = values.joinToString(",") { value ->
    val raw = value?.toString().orEmpty()
    // CSV quoting alone does not stop spreadsheets evaluating user-entered formulas.
    val cell = if (value is String && raw.trimStart().firstOrNull() in listOf('=', '+', '-', '@')) {
        "'$raw"
    } else raw
    "\"${cell.replace("\"", "\"\"")}\""
}
