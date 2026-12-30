package com.lydicrest.app.data

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "muscle_groups")
data class MuscleGroup(
    @PrimaryKey val id: String,
    val name: String,
    val sortOrder: Int,
)

/** A single weekly target. Alternatives share a category; independent exercises do not. */
@Entity(
    tableName = "target_categories",
    foreignKeys = [ForeignKey(entity = MuscleGroup::class, parentColumns = ["id"], childColumns = ["muscleGroupId"])],
    indices = [Index("muscleGroupId")],
)
data class TargetCategory(
    @PrimaryKey val id: String,
    val muscleGroupId: String,
    val name: String,
    val weeklyMinimum: Int,
    val sortOrder: Int,
    val isAnchor: Boolean = false,
    val isSkill: Boolean = false,
    val archived: Boolean = false,
    @ColumnInfo(defaultValue = "1") val enabled: Boolean = true,
)

@Entity(
    tableName = "exercises",
    foreignKeys = [ForeignKey(entity = TargetCategory::class, parentColumns = ["id"], childColumns = ["categoryId"])],
    indices = [Index("categoryId")],
)
data class Exercise(
    @PrimaryKey val id: String,
    val categoryId: String,
    val name: String,
    val defaultMeasurement: String = "WEIGHT_REPS",
    val sortOrder: Int = 0,
    val archived: Boolean = false,
    @ColumnInfo(defaultValue = "-1") val weeklySets: Int = 0,
)

@Entity(tableName = "workouts")
data class Workout(
    @PrimaryKey val id: String,
    val startedAtEpochMs: Long,
    val finishedAtEpochMs: Long? = null,
    val elapsedBeforeRunMs: Long = 0,
    val timerRunStartedAtEpochMs: Long? = startedAtEpochMs,
    val timerRunning: Boolean = true,
)

@Entity(
    tableName = "workout_groups",
    primaryKeys = ["workoutId", "muscleGroupId"],
    foreignKeys = [
        ForeignKey(entity = Workout::class, parentColumns = ["id"], childColumns = ["workoutId"]),
        ForeignKey(entity = MuscleGroup::class, parentColumns = ["id"], childColumns = ["muscleGroupId"]),
    ],
    indices = [Index("muscleGroupId")],
)
data class WorkoutGroup(
    val workoutId: String,
    val muscleGroupId: String,
    val sortOrder: Int,
    @ColumnInfo(defaultValue = "''") val muscles: String = "",
)

@Entity(
    tableName = "workout_exercises",
    foreignKeys = [ForeignKey(entity = Workout::class, parentColumns = ["id"], childColumns = ["workoutId"])],
    indices = [Index("workoutId"), Index("exerciseIdSnapshot")],
)
data class WorkoutExercise(
    @PrimaryKey val id: String,
    val workoutId: String,
    val exerciseIdSnapshot: String,
    val categoryIdSnapshot: String,
    val muscleGroupIdSnapshot: String,
    val exerciseNameSnapshot: String,
    val categoryNameSnapshot: String,
    val muscleGroupNameSnapshot: String,
    val sortOrder: Int,
    @ColumnInfo(defaultValue = "0") val completedAtEpochMs: Long = 0,
)

@Entity(
    tableName = "logged_sets",
    foreignKeys = [ForeignKey(entity = WorkoutExercise::class, parentColumns = ["id"], childColumns = ["workoutExerciseId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("workoutExerciseId")],
)
data class LoggedSet(
    @PrimaryKey val id: String,
    val workoutExerciseId: String,
    val sortOrder: Int,
    val measurementType: String,
    val weightValue: Double? = null,
    val weightUnit: String? = null,
    val reps: Int? = null,
    val durationSeconds: Int? = null,
    val machineLabel: String? = null,
    val machineValue: String? = null,
    /** Zero means an incomplete draft. Set when all required values first become valid. */
    val completedAtEpochMs: Long = 0,
)

@Entity(tableName = "bodyweight_entries")
data class BodyweightEntry(
    @PrimaryKey val id: String,
    val recordedAtEpochMs: Long,
    val weightValue: Double,
    val weightUnit: String,
)

@Entity(tableName = "app_settings")
data class AppSettings(
    @PrimaryKey val id: Int = 1,
    val defaultWeightUnit: String = "kg",
)
