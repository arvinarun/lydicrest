package com.lydicrest.app.data

import android.content.ContentResolver
import android.net.Uri
import androidx.room.withTransaction
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Portable full-data backup. Parsing and validation finish before the replace transaction begins. */
class BackupRepository(private val database: AppDatabase, private val resolver: ContentResolver) {
    suspend fun write(uri: Uri) = withContext(Dispatchers.IO) {
        val dao = database.dao()
        val data = database.withTransaction {
            BackupData(
                challenges = database.challenges().all().map { it.read() },
                groups = dao.allMuscleGroups(),
                categories = dao.allCategories(),
                exercises = dao.allExercises(),
                workouts = dao.allWorkouts().map { workout ->
                    if (workout.finishedAtEpochMs == null && workout.timerRunning) {
                        workout.copy(
                            elapsedBeforeRunMs = workout.elapsedAt(System.currentTimeMillis()),
                            timerRunStartedAtEpochMs = null,
                            timerRunning = false,
                        )
                    } else workout
                },
                workoutGroups = dao.allWorkoutGroups(),
                workoutExercises = dao.allWorkoutExercises(),
                sets = dao.allLoggedSets(),
                bodyweight = dao.allBodyweightEntries(),
                defaultWeightUnit = dao.getSettings()?.defaultWeightUnit ?: "kg",
            )
        }
        validateBackup(data)
        val bytes = encode(data).toString().toByteArray(StandardCharsets.UTF_8)
        require(bytes.size <= 50_000_000) { "Backup exceeds the 50 MB restore limit" }
        val stream = resolver.openOutputStream(uri, "wt") ?: throw IOException("Could not open backup destination")
        stream.use { it.write(bytes) }
    }

    internal suspend fun inspect(uri: Uri): BackupPreview = withContext(Dispatchers.IO) {
        val data = readValidated(uri)
        BackupPreview(data, BackupSummary(
            challenges = data.challenges.size,
            workouts = data.workouts.size,
            completedSets = data.sets.count { it.completedAtEpochMs > 0 },
            bodyweightEntries = data.bodyweight.size,
            exercises = data.exercises.size,
            hasActiveWorkout = data.workouts.any { it.finishedAtEpochMs == null },
        ))
    }

    internal suspend fun restoreReplacingAll(preview: BackupPreview) = withContext(Dispatchers.IO) {
        // Only restore the exact snapshot approved in the confirmation dialog.
        val data = preview.data
        val dao = database.dao()
        database.withTransaction {
            database.challenges().clear()
            data.challenges.forEach { database.challenges().save(it.row()) }
            dao.clearLoggedSets()
            dao.clearWorkoutExercises()
            dao.clearWorkoutGroups()
            dao.clearWorkouts()
            dao.clearBodyweightEntries()
            dao.clearExercises()
            dao.clearCategories()
            dao.clearMuscleGroups()
            dao.clearSettings()

            dao.insertMuscleGroups(data.groups)
            dao.insertCategories(data.categories)
            dao.insertExercises(data.exercises)
            dao.restoreWorkouts(data.workouts)
            dao.restoreWorkoutGroups(data.workoutGroups)
            dao.restoreWorkoutExercises(data.workoutExercises)
            dao.restoreLoggedSets(data.sets)
            dao.restoreBodyweightEntries(data.bodyweight)
            dao.saveSettings(AppSettings(defaultWeightUnit = data.defaultWeightUnit))
        }
    }

    private fun readValidated(uri: Uri): BackupData {
        val stream = resolver.openInputStream(uri) ?: throw IOException("Could not open backup file")
        val bytes = stream.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                if (output.size() + count > 50_000_000) throw IOException("Backup file is too large")
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
        val data = decode(JSONObject(String(bytes, StandardCharsets.UTF_8)))
        validateBackup(data)
        return data
    }
}

internal class BackupPreview(val data: BackupData, val summary: BackupSummary)

data class BackupSummary(
    val workouts: Int,
    val completedSets: Int,
    val bodyweightEntries: Int,
    val exercises: Int,
    val hasActiveWorkout: Boolean,
    val challenges:Int = 0,
)

internal data class BackupData(
    val groups: List<MuscleGroup>,
    val categories: List<TargetCategory>,
    val exercises: List<Exercise>,
    val workouts: List<Workout>,
    val workoutGroups: List<WorkoutGroup>,
    val workoutExercises: List<WorkoutExercise>,
    val sets: List<LoggedSet>,
    val bodyweight: List<BodyweightEntry>,
    val defaultWeightUnit: String = "kg",
    val challenges:List<Challenge> = emptyList(),
)

private fun encode(data: BackupData): JSONObject = JSONObject().apply {
    put("format", "lydicrest-full-backup")
    put("formatVersion", 3)
    put("challenges", array(data.challenges) { it.json() })
    put("defaultWeightUnit", data.defaultWeightUnit)
    put("groups", array(data.groups) { record("id" to it.id, "name" to it.name, "sortOrder" to it.sortOrder) })
    put("categories", array(data.categories) { record(
        "id" to it.id, "muscleGroupId" to it.muscleGroupId, "name" to it.name,
        "weeklyMinimum" to it.weeklyMinimum, "sortOrder" to it.sortOrder,
        "enabled" to it.enabled, "isAnchor" to it.isAnchor, "isSkill" to it.isSkill, "archived" to it.archived,
    ) })
    put("exercises", array(data.exercises) { record(
        "id" to it.id, "categoryId" to it.categoryId, "name" to it.name,
        "weeklySets" to it.weeklySets, "defaultMeasurement" to it.defaultMeasurement, "sortOrder" to it.sortOrder, "archived" to it.archived,
    ) })
    put("workouts", array(data.workouts) { record(
        "id" to it.id, "startedAtEpochMs" to it.startedAtEpochMs, "finishedAtEpochMs" to it.finishedAtEpochMs,
        "elapsedBeforeRunMs" to it.elapsedBeforeRunMs, "timerRunStartedAtEpochMs" to it.timerRunStartedAtEpochMs,
        "timerRunning" to it.timerRunning,
    ) })
    put("workoutGroups", array(data.workoutGroups) { record(
        "muscles" to it.muscles, "workoutId" to it.workoutId, "muscleGroupId" to it.muscleGroupId, "sortOrder" to it.sortOrder,
    ) })
    put("workoutExercises", array(data.workoutExercises) { record(
        "id" to it.id, "workoutId" to it.workoutId, "exerciseIdSnapshot" to it.exerciseIdSnapshot,
        "categoryIdSnapshot" to it.categoryIdSnapshot, "muscleGroupIdSnapshot" to it.muscleGroupIdSnapshot,
        "exerciseNameSnapshot" to it.exerciseNameSnapshot, "categoryNameSnapshot" to it.categoryNameSnapshot,
        "muscleGroupNameSnapshot" to it.muscleGroupNameSnapshot, "sortOrder" to it.sortOrder,
        "completedAtEpochMs" to it.completedAtEpochMs,
    ) })
    put("sets", array(data.sets) { record(
        "id" to it.id, "workoutExerciseId" to it.workoutExerciseId, "sortOrder" to it.sortOrder,
        "measurementType" to it.measurementType, "weightValue" to it.weightValue,
        "weightUnit" to it.weightUnit, "reps" to it.reps, "durationSeconds" to it.durationSeconds,
        "machineLabel" to it.machineLabel, "machineValue" to it.machineValue,
        "completedAtEpochMs" to it.completedAtEpochMs,
    ) })
    put("bodyweight", array(data.bodyweight) { record(
        "id" to it.id, "recordedAtEpochMs" to it.recordedAtEpochMs,
        "weightValue" to it.weightValue, "weightUnit" to it.weightUnit,
    ) })
}

private fun decode(root: JSONObject): BackupData {
    val legacy = root.getInt("formatVersion") == 1
    require(root.getString("format") == "lydicrest-full-backup" && root.getInt("formatVersion") in 1..3) {
        "Unsupported Lydicrest backup"
    }
    val parsed = BackupData(
        challenges = if(root.getInt("formatVersion") >= 3) root.records("challenges") { readChallenge(it) } else emptyList(),
        groups = root.records("groups") { MuscleGroup(it.getString("id"), it.getString("name"), it.getInt("sortOrder")) },
        categories = root.records("categories") { TargetCategory(
            id = it.getString("id"), muscleGroupId = it.getString("muscleGroupId"), name = it.getString("name"),
            weeklyMinimum = it.getInt("weeklyMinimum"), sortOrder = it.getInt("sortOrder"),
            enabled = legacy || it.getBoolean("enabled"), isAnchor = it.getBoolean("isAnchor"), isSkill = it.getBoolean("isSkill"), archived = it.getBoolean("archived"),
        ) },
        exercises = root.records("exercises") { Exercise(
            id = it.getString("id"), categoryId = it.getString("categoryId"), name = it.getString("name"),
            weeklySets = if (legacy) 0 else it.getInt("weeklySets"), defaultMeasurement = it.getString("defaultMeasurement"), sortOrder = it.getInt("sortOrder"),
            archived = it.getBoolean("archived"),
        ) },
        workouts = root.records("workouts") { Workout(
            id = it.getString("id"), startedAtEpochMs = it.getLong("startedAtEpochMs"),
            finishedAtEpochMs = it.longOrNull("finishedAtEpochMs"),
            elapsedBeforeRunMs = it.getLong("elapsedBeforeRunMs"),
            timerRunStartedAtEpochMs = it.longOrNull("timerRunStartedAtEpochMs"),
            timerRunning = it.getBoolean("timerRunning"),
        ) },
        workoutGroups = root.records("workoutGroups") { WorkoutGroup(
            it.getString("workoutId"), it.getString("muscleGroupId"), it.getInt("sortOrder"),
            if (legacy) "" else it.getString("muscles"),
        ) },
        workoutExercises = root.records("workoutExercises") { WorkoutExercise(
            id = it.getString("id"), workoutId = it.getString("workoutId"),
            exerciseIdSnapshot = it.getString("exerciseIdSnapshot"), categoryIdSnapshot = it.getString("categoryIdSnapshot"),
            muscleGroupIdSnapshot = it.getString("muscleGroupIdSnapshot"), exerciseNameSnapshot = it.getString("exerciseNameSnapshot"),
            categoryNameSnapshot = it.getString("categoryNameSnapshot"), muscleGroupNameSnapshot = it.getString("muscleGroupNameSnapshot"),
            sortOrder = it.getInt("sortOrder"), completedAtEpochMs = it.optLong("completedAtEpochMs", 0),
        ) },
        sets = root.records("sets") { LoggedSet(
            id = it.getString("id"), workoutExerciseId = it.getString("workoutExerciseId"),
            sortOrder = it.getInt("sortOrder"), measurementType = it.getString("measurementType"),
            weightValue = it.doubleOrNull("weightValue"), weightUnit = it.stringOrNull("weightUnit"),
            reps = it.intOrNull("reps"), durationSeconds = it.intOrNull("durationSeconds"),
            machineLabel = it.stringOrNull("machineLabel"), machineValue = it.stringOrNull("machineValue"),
            completedAtEpochMs = it.getLong("completedAtEpochMs"),
        ) },
        bodyweight = root.records("bodyweight") { BodyweightEntry(
            id = it.getString("id"), recordedAtEpochMs = it.getLong("recordedAtEpochMs"),
            weightValue = it.getDouble("weightValue"), weightUnit = it.getString("weightUnit"),
        ) },
        defaultWeightUnit = root.optString("defaultWeightUnit", "kg"),
    )
    if (!legacy) return parsed
    validateBackup(parsed)
    val plan = upgradePlan(parsed.groups, parsed.categories, parsed.exercises)
    return parsed.copy(groups = plan.groups, categories = plan.categories, exercises = plan.exercises)
}

internal fun validateBackup(data: BackupData) {
    require(data.challenges.distinctBy { it.id }.size == data.challenges.size)
    require(data.defaultWeightUnit == "kg" || data.defaultWeightUnit == "lb")
    require(data.groups.isNotEmpty()) { "Backup has no muscle groups" }
    fun <T> unique(items: List<T>, id: (T) -> String) = require(items.all { id(it).isNotBlank() } && items.map(id).distinct().size == items.size) {
        "Backup contains blank or duplicate IDs"
    }
    unique(data.groups) { it.id }
    unique(data.categories) { it.id }
    unique(data.exercises) { it.id }
    unique(data.workouts) { it.id }
    unique(data.workoutExercises) { it.id }
    unique(data.sets) { it.id }
    unique(data.bodyweight) { it.id }
    require(data.workoutGroups.map { it.workoutId to it.muscleGroupId }.distinct().size == data.workoutGroups.size)
    val groupIds = data.groups.map { it.id }.toSet()
    val categoryIds = data.categories.map { it.id }.toSet()
    val workoutIds = data.workouts.map { it.id }.toSet()
    val workoutExerciseIds = data.workoutExercises.map { it.id }.toSet()
    require(data.categories.all { it.muscleGroupId in groupIds && it.weeklyMinimum >= 0 })
    require(data.exercises.all { it.categoryId in categoryIds && it.weeklySets >= 0 })
    require(data.workoutGroups.all { it.workoutId in workoutIds && it.muscleGroupId in groupIds })
    val selections = data.workoutGroups.map { it.workoutId to it.muscleGroupId }.toSet()
    val formats = setOf("WEIGHT_REPS", "ADDED_WEIGHT_REPS", "WEIGHT_TIME", "PIN_REPS", "PIN_TIME", "REPS_ONLY", "TIME_ONLY")
    require(data.exercises.all { it.defaultMeasurement in formats } && data.sets.all { it.measurementType in formats }) {
        "Unknown exercise format"
    }
    require(data.workoutExercises.all { (it.workoutId to it.muscleGroupIdSnapshot) in selections }) {
        "Workout contains an exercise outside its selected groups"
    }
    require(data.workouts.filter { it.finishedAtEpochMs == null }.all { active ->
        data.workoutGroups.any { it.workoutId == active.id }
    }) { "Active workout has no selected groups" }
    require(data.workoutExercises.all { it.completedAtEpochMs >= 0 })
    require(data.sets.all { it.workoutExerciseId in workoutExerciseIds })
    require(data.workouts.all { it.startedAtEpochMs > 0 && it.elapsedBeforeRunMs >= 0 &&
        (it.finishedAtEpochMs == null || it.finishedAtEpochMs >= it.startedAtEpochMs) &&
        (!it.timerRunning || (it.finishedAtEpochMs == null && it.timerRunStartedAtEpochMs != null)) })
    require(data.sets.all { it.completedAtEpochMs >= 0 &&
        (it.completedAtEpochMs == 0L || it.hasRequiredValues()) &&
        (it.weightUnit == null || it.weightUnit == "kg" || it.weightUnit == "lb") })
    require(data.sets.all { it.weightValue == null || (it.weightValue.isFinite() && it.weightValue >= 0) })
    require(data.bodyweight.all { it.recordedAtEpochMs > 0 && it.weightValue.isFinite() && it.weightValue > 0 &&
        (it.weightUnit == "kg" || it.weightUnit == "lb") })
    require(data.workouts.count { it.finishedAtEpochMs == null } <= 1) { "Backup contains multiple active workouts" }
}

private fun record(vararg values: Pair<String, Any?>): JSONObject = JSONObject().apply {
    values.forEach { (key, value) -> put(key, value ?: JSONObject.NULL) }
}

private fun <T> array(items: List<T>, encode: (T) -> JSONObject): JSONArray = JSONArray().apply {
    items.forEach { put(encode(it)) }
}

private fun <T> JSONObject.records(name: String, decode: (JSONObject) -> T): List<T> {
    val source = getJSONArray(name)
    return (0 until source.length()).map { decode(source.getJSONObject(it)) }
}

private fun JSONObject.stringOrNull(name: String): String? = if (isNull(name)) null else getString(name)
private fun JSONObject.longOrNull(name: String): Long? = if (isNull(name)) null else getLong(name)
private fun JSONObject.intOrNull(name: String): Int? = if (isNull(name)) null else getInt(name)
private fun JSONObject.doubleOrNull(name: String): Double? = if (isNull(name)) null else getDouble(name)
