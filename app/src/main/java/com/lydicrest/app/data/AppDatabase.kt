package com.lydicrest.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.withTransaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

data class SessionGroupTotal(val workoutId: String, val groupName: String, val saved: Int)

@Dao
interface LydicrestDao {
    @Query("""
        SELECT g.workoutId, m.name AS groupName, COUNT(s.id) AS saved
        FROM workout_groups g JOIN muscle_groups m ON m.id = g.muscleGroupId
        JOIN workouts w ON w.id = g.workoutId
        LEFT JOIN workout_exercises e ON e.workoutId = g.workoutId AND e.muscleGroupIdSnapshot = g.muscleGroupId
        LEFT JOIN logged_sets s ON s.workoutExerciseId = e.id AND s.completedAtEpochMs > 0
        WHERE w.finishedAtEpochMs IS NOT NULL
        GROUP BY g.workoutId, g.muscleGroupId, m.name, g.sortOrder
        ORDER BY g.workoutId, g.sortOrder
    """)
    fun observeSessionTotals(): Flow<List<SessionGroupTotal>>

    @Query("SELECT * FROM muscle_groups ORDER BY sortOrder")
    fun observeMuscleGroups(): Flow<List<MuscleGroup>>

    @Query("SELECT * FROM target_categories ORDER BY muscleGroupId, sortOrder")
    fun observeAllCategories(): Flow<List<TargetCategory>>

    @Query("SELECT * FROM exercises ORDER BY categoryId, sortOrder")
    fun observeAllExercises(): Flow<List<Exercise>>

    @Query("SELECT COUNT(*) FROM muscle_groups")
    suspend fun muscleGroupCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMuscleGroups(items: List<MuscleGroup>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(items: List<TargetCategory>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExercises(items: List<Exercise>)

    @Insert suspend fun insertCategory(item: TargetCategory)
    @Insert suspend fun insertExercise(item: Exercise)
    @Query("SELECT EXISTS(SELECT 1 FROM exercises WHERE weeklySets < 0)")
    suspend fun needsPlanUpgrade(): Boolean
    @androidx.room.Upsert suspend fun putRegions(items: List<MuscleGroup>)
    @androidx.room.Upsert suspend fun putMuscles(items: List<TargetCategory>)
    @androidx.room.Upsert suspend fun putChoices(items: List<Exercise>)
    @Delete suspend fun removeMerged(items: List<TargetCategory>)
    @Query("UPDATE target_categories SET weeklyMinimum = (SELECT COALESCE(SUM(weeklySets), 0) FROM exercises WHERE categoryId = :id AND archived = 0) WHERE id = :id")
    suspend fun refreshMinimum(id: String)
    @Update suspend fun updateCategory(item: TargetCategory)
    @Update suspend fun updateExercise(item: Exercise)

    @Query("SELECT MAX(sortOrder) FROM target_categories WHERE muscleGroupId = :groupId")
    suspend fun maxCategoryOrder(groupId: String): Int?

    @Query("SELECT MAX(sortOrder) FROM exercises WHERE categoryId = :categoryId")
    suspend fun maxLibraryExerciseOrder(categoryId: String): Int?

    @Query("SELECT * FROM workouts WHERE finishedAtEpochMs IS NULL ORDER BY startedAtEpochMs DESC LIMIT 1")
    fun observeActiveWorkout(): Flow<Workout?>

    @Query("SELECT * FROM workouts WHERE finishedAtEpochMs IS NULL ORDER BY startedAtEpochMs DESC LIMIT 1")
    suspend fun getActiveWorkout(): Workout?

    @Query("SELECT * FROM workouts WHERE id = :id LIMIT 1")
    suspend fun getWorkout(id: String): Workout?

    @Query("SELECT * FROM workouts WHERE id = :id LIMIT 1")
    fun observeWorkout(id: String): Flow<Workout?>

    @Query("SELECT * FROM workouts WHERE finishedAtEpochMs IS NOT NULL ORDER BY finishedAtEpochMs DESC")
    fun observeFinishedWorkouts(): Flow<List<Workout>>

    @Query("SELECT * FROM workouts WHERE finishedAtEpochMs IS NOT NULL AND startedAtEpochMs >= :start AND startedAtEpochMs < :endMs")
    fun reviewWorkouts(start: Long, endMs: Long): Flow<List<Workout>>

    @Query("""
        SELECT s.*, e.exerciseIdSnapshot AS exerciseId, COALESCE(c.muscleGroupId, e.muscleGroupIdSnapshot) AS groupId
        FROM logged_sets s JOIN workout_exercises e ON e.id = s.workoutExerciseId
        LEFT JOIN exercises x ON x.id = e.exerciseIdSnapshot
        LEFT JOIN target_categories c ON c.id = x.categoryId
        WHERE s.completedAtEpochMs > 0 AND s.completedAtEpochMs >= :start AND s.completedAtEpochMs < :endMs
    """)
    fun reviewSets(start: Long, endMs: Long): Flow<List<ReviewRow>>

    @Query("SELECT * FROM bodyweight_entries ORDER BY recordedAtEpochMs DESC")
    fun observeBodyweightEntries(): Flow<List<BodyweightEntry>>

    @Query("SELECT defaultWeightUnit FROM app_settings WHERE id = 1 LIMIT 1")
    fun observeDefaultWeightUnit(): Flow<String?>

    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): AppSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSettings(settings: AppSettings)

    @Query("SELECT * FROM muscle_groups ORDER BY sortOrder")
    suspend fun allMuscleGroups(): List<MuscleGroup>

    @Query("SELECT * FROM target_categories")
    suspend fun allCategories(): List<TargetCategory>

    @Query("SELECT * FROM exercises")
    suspend fun allExercises(): List<Exercise>

    @Query("SELECT * FROM workouts")
    suspend fun allWorkouts(): List<Workout>

    @Query("SELECT * FROM workouts WHERE finishedAtEpochMs IS NOT NULL ORDER BY startedAtEpochMs")
    suspend fun allFinishedWorkouts(): List<Workout>

    @Query("SELECT * FROM workout_groups ORDER BY workoutId, sortOrder")
    suspend fun allWorkoutGroups(): List<WorkoutGroup>

    @Query("SELECT * FROM workout_exercises ORDER BY workoutId, sortOrder")
    suspend fun allWorkoutExercises(): List<WorkoutExercise>

    @Query("SELECT * FROM logged_sets ORDER BY workoutExerciseId, sortOrder")
    suspend fun allLoggedSets(): List<LoggedSet>

    @Query("SELECT * FROM bodyweight_entries ORDER BY recordedAtEpochMs")
    suspend fun allBodyweightEntries(): List<BodyweightEntry>

    @Query("SELECT * FROM workout_groups WHERE workoutId = :workoutId ORDER BY sortOrder")
    fun observeWorkoutGroups(workoutId: String): Flow<List<WorkoutGroup>>

    @Query("SELECT * FROM workout_exercises WHERE workoutId = :workoutId ORDER BY sortOrder")
    fun observeWorkoutExercises(workoutId: String): Flow<List<WorkoutExercise>>

    @Query("SELECT logged_sets.* FROM logged_sets INNER JOIN workout_exercises ON logged_sets.workoutExerciseId = workout_exercises.id WHERE workout_exercises.workoutId = :workoutId ORDER BY workout_exercises.sortOrder, logged_sets.sortOrder")
    fun observeLoggedSets(workoutId: String): Flow<List<LoggedSet>>

    @Query("SELECT COALESCE(x.categoryId, workout_exercises.categoryIdSnapshot) AS categoryId, workout_exercises.exerciseIdSnapshot AS exerciseId FROM workout_exercises LEFT JOIN exercises x ON x.id = workout_exercises.exerciseIdSnapshot INNER JOIN workouts ON workout_exercises.workoutId = workouts.id WHERE workouts.startedAtEpochMs < :currentWorkoutStartEpochMs ORDER BY workouts.startedAtEpochMs DESC, workout_exercises.sortOrder DESC")
    fun observePriorChoices(currentWorkoutStartEpochMs: Long): Flow<List<PriorChoice>>

    @Query("SELECT logged_sets.*, workout_exercises.exerciseIdSnapshot AS exerciseId, workout_exercises.workoutId AS workoutId, workouts.startedAtEpochMs AS workoutStartedAtEpochMs FROM logged_sets INNER JOIN workout_exercises ON logged_sets.workoutExerciseId = workout_exercises.id INNER JOIN workouts ON workout_exercises.workoutId = workouts.id WHERE logged_sets.completedAtEpochMs > 0 AND workouts.startedAtEpochMs < (SELECT startedAtEpochMs FROM workouts WHERE id = :workoutId) AND workout_exercises.exerciseIdSnapshot IN (SELECT exerciseIdSnapshot FROM workout_exercises WHERE workoutId = :workoutId)")
    fun observeRecordHistory(workoutId: String): Flow<List<PerformanceEntry>>

    @Query("SELECT logged_sets.*, workout_exercises.exerciseIdSnapshot AS exerciseId, workout_exercises.workoutId AS workoutId, workouts.startedAtEpochMs AS workoutStartedAtEpochMs FROM logged_sets INNER JOIN workout_exercises ON logged_sets.workoutExerciseId = workout_exercises.id INNER JOIN workouts ON workout_exercises.workoutId = workouts.id WHERE workout_exercises.exerciseIdSnapshot = :exerciseId AND logged_sets.completedAtEpochMs > 0 ORDER BY logged_sets.completedAtEpochMs DESC")
    fun observeExercisePerformance(exerciseId: String): Flow<List<PerformanceEntry>>

    @Query("SELECT logged_sets.*, workout_exercises.exerciseIdSnapshot AS exerciseId, workout_exercises.workoutId AS workoutId, workouts.startedAtEpochMs AS workoutStartedAtEpochMs FROM logged_sets INNER JOIN workout_exercises ON logged_sets.workoutExerciseId = workout_exercises.id INNER JOIN workouts ON workout_exercises.workoutId = workouts.id WHERE workout_exercises.exerciseIdSnapshot = :exerciseId AND workouts.startedAtEpochMs < :currentWorkoutStartEpochMs AND logged_sets.completedAtEpochMs > 0 ORDER BY workouts.startedAtEpochMs DESC, logged_sets.sortOrder")
    fun observePriorExercisePerformance(exerciseId: String, currentWorkoutStartEpochMs: Long): Flow<List<PerformanceEntry>>

    @Query("SELECT logged_sets.* FROM logged_sets INNER JOIN workout_exercises ON logged_sets.workoutExerciseId = workout_exercises.id INNER JOIN workouts ON workout_exercises.workoutId = workouts.id WHERE workout_exercises.exerciseIdSnapshot = :exerciseId AND workouts.startedAtEpochMs < :currentWorkoutStartEpochMs AND logged_sets.completedAtEpochMs > 0 ORDER BY workouts.startedAtEpochMs DESC, logged_sets.completedAtEpochMs DESC, logged_sets.sortOrder DESC LIMIT 1")
    fun observePreviousSet(exerciseId: String, currentWorkoutStartEpochMs: Long): Flow<LoggedSet?>

    @Query("SELECT * FROM exercises WHERE id = :id LIMIT 1")
    suspend fun getExercise(id: String): Exercise?

    @Query("SELECT * FROM workout_exercises WHERE id = :id LIMIT 1")
    suspend fun getWorkoutExercise(id: String): WorkoutExercise?

    @Query("SELECT * FROM logged_sets WHERE id = :id LIMIT 1")
    suspend fun getLoggedSet(id: String): LoggedSet?

    @Query("SELECT * FROM logged_sets WHERE workoutExerciseId = :workoutExerciseId ORDER BY sortOrder")
    suspend fun getSetsForExercise(workoutExerciseId: String): List<LoggedSet>

    @Query("""
        SELECT COALESCE(x.categoryId, w.categoryIdSnapshot) AS categoryId, COUNT(*) AS completedSets
        FROM logged_sets s JOIN workout_exercises w ON s.workoutExerciseId = w.id
        LEFT JOIN exercises x ON x.id = w.exerciseIdSnapshot
        WHERE s.completedAtEpochMs >= :startEpochMs AND s.completedAtEpochMs < :endEpochMs
        GROUP BY COALESCE(x.categoryId, w.categoryIdSnapshot)
    """)
    fun observeWeeklyCategoryCounts(startEpochMs: Long, endEpochMs: Long): Flow<List<WeeklyCategoryCount>>

@Query("SELECT workout_exercises.muscleGroupIdSnapshot AS groupId, COUNT(*) AS completedSets FROM logged_sets INNER JOIN workout_exercises ON logged_sets.workoutExerciseId = workout_exercises.id WHERE logged_sets.completedAtEpochMs >= :startEpochMs AND logged_sets.completedAtEpochMs < :endEpochMs GROUP BY workout_exercises.muscleGroupIdSnapshot")
    fun observeHistoricalCounts(startEpochMs: Long, endEpochMs: Long): Flow<List<HistoricalGroupCount>>

    @Query("SELECT muscles FROM workout_groups WHERE workoutId = :workoutId AND muscleGroupId = :groupId")
    suspend fun selectedMuscles(workoutId: String, groupId: String): String?

    @Query("SELECT * FROM target_categories WHERE id = :id LIMIT 1")
    suspend fun getCategory(id: String): TargetCategory?

    @Query("SELECT * FROM muscle_groups WHERE id = :id LIMIT 1")
    suspend fun getMuscleGroup(id: String): MuscleGroup?

    @Query("SELECT MAX(sortOrder) FROM workout_exercises WHERE workoutId = :workoutId")
    suspend fun maxExerciseOrder(workoutId: String): Int?

    @Query("SELECT MAX(sortOrder) FROM logged_sets WHERE workoutExerciseId = :workoutExerciseId")
    suspend fun maxSetOrder(workoutExerciseId: String): Int?

    @Insert suspend fun insertWorkout(item: Workout)
    @Insert suspend fun insertWorkoutGroups(items: List<WorkoutGroup>)
    @Insert suspend fun insertWorkoutExercise(item: WorkoutExercise)
    @Insert suspend fun insertLoggedSet(item: LoggedSet)
    @Insert suspend fun insertBodyweightEntry(item: BodyweightEntry)
    @Update suspend fun updateBodyweightEntry(item: BodyweightEntry)
    @Delete suspend fun deleteBodyweightEntry(item: BodyweightEntry)
    @Insert suspend fun restoreWorkouts(items: List<Workout>)
    @Insert suspend fun restoreWorkoutGroups(items: List<WorkoutGroup>)
    @Insert suspend fun restoreWorkoutExercises(items: List<WorkoutExercise>)
    @Insert suspend fun restoreLoggedSets(items: List<LoggedSet>)
    @Insert suspend fun restoreBodyweightEntries(items: List<BodyweightEntry>)

    @Query("DELETE FROM logged_sets") suspend fun clearLoggedSets()
    @Query("DELETE FROM logged_sets WHERE workoutExerciseId IN (SELECT id FROM workout_exercises WHERE workoutId = :workoutId)")
    suspend fun deleteSetsForWorkout(workoutId: String)
    @Query("DELETE FROM workout_exercises WHERE workoutId = :workoutId") suspend fun deleteExercisesForWorkout(workoutId: String)
    @Query("DELETE FROM workout_groups WHERE workoutId = :workoutId") suspend fun deleteGroupsForWorkout(workoutId: String)
    @Query("DELETE FROM workouts WHERE id = :workoutId") suspend fun deleteWorkoutRow(workoutId: String)
    @Query("DELETE FROM workout_exercises") suspend fun clearWorkoutExercises()
    @Query("DELETE FROM workout_groups") suspend fun clearWorkoutGroups()
    @Query("DELETE FROM workouts") suspend fun clearWorkouts()
    @Query("DELETE FROM bodyweight_entries") suspend fun clearBodyweightEntries()
    @Query("DELETE FROM app_settings") suspend fun clearSettings()
    @Query("DELETE FROM exercises") suspend fun clearExercises()
    @Query("DELETE FROM target_categories") suspend fun clearCategories()
    @Query("DELETE FROM muscle_groups") suspend fun clearMuscleGroups()
    @Update suspend fun updateWorkout(item: Workout)
    @Update suspend fun updateWorkoutExercise(item: WorkoutExercise)
    @Update suspend fun updateLoggedSet(item: LoggedSet)
    @Delete suspend fun deleteWorkoutExercise(item: WorkoutExercise)
    @Delete suspend fun deleteLoggedSet(item: LoggedSet)
}

data class HistoricalGroupCount(val groupId: String, val completedSets: Int)
data class WeeklyCategoryCount(val categoryId: String, val completedSets: Int)

data class PriorChoice(val categoryId: String, val exerciseId: String)

data class ReviewRow(@Embedded val set: LoggedSet, val exerciseId: String, val groupId: String)

data class PerformanceEntry(
    @Embedded val set: LoggedSet,
    val exerciseId: String,
    val workoutId: String,
    val workoutStartedAtEpochMs: Long,
)

@Database(
    entities = [
        MuscleGroup::class, TargetCategory::class, Exercise::class,
        Workout::class, WorkoutGroup::class, WorkoutExercise::class,
        LoggedSet::class, BodyweightEntry::class, AppSettings::class, ChallengeRow::class,
    ],
    version = 5,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): LydicrestDao
    abstract fun challenges(): ChallengeDao

    suspend fun seedIfEmpty() = withTransaction {
        if (dao().muscleGroupCount() == 0) {
            dao().insertMuscleGroups(SeedCatalog.groups)
            dao().insertCategories(SeedCatalog.categories)
            dao().insertExercises(SeedCatalog.exercises)
        } else if (dao().needsPlanUpgrade()) {
            val categories = dao().allCategories()
            val plan = upgradePlan(dao().allMuscleGroups(), categories, dao().allExercises())
            dao().putRegions(plan.groups)
            dao().putMuscles(plan.categories)
            dao().putChoices(plan.exercises)
            dao().removeMerged(categories.filter { old -> plan.categories.none { it.id == old.id } })
        }
        if (dao().getSettings() == null) dao().saveSettings(AppSettings())
    }

    companion object {
        @Volatile private var instance: AppDatabase? = null
        internal val migration4To5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS challenges (id TEXT NOT NULL PRIMARY KEY, payload TEXT NOT NULL)")
            }
        }
        internal val migration3To4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercises ADD COLUMN weeklySets INTEGER NOT NULL DEFAULT -1")
                db.execSQL("ALTER TABLE target_categories ADD COLUMN enabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE workout_groups ADD COLUMN muscles TEXT NOT NULL DEFAULT ''")
            }
        }
        private val migration1To2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workout_exercises ADD COLUMN completedAtEpochMs INTEGER NOT NULL DEFAULT 0")
            }
        }
        private val migration2To3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS app_settings (id INTEGER NOT NULL, defaultWeightUnit TEXT NOT NULL, PRIMARY KEY(id))")
                db.execSQL("INSERT INTO app_settings (id, defaultWeightUnit) VALUES (1, 'kg')")
            }
        }

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "lydicrest.db",
            ).addMigrations(migration1To2, migration2To3, migration3To4, migration4To5).build().also { instance = it }
        }
    }
}
