package com.lydicrest.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

@Dao
interface LydicrestDao {
    @Query("SELECT * FROM muscle_groups ORDER BY sortOrder")
    fun observeMuscleGroups(): Flow<List<MuscleGroup>>

    @Query("SELECT * FROM target_categories WHERE archived = 0 ORDER BY muscleGroupId, sortOrder")
    fun observeCategories(): Flow<List<TargetCategory>>

    @Query("SELECT * FROM exercises WHERE archived = 0 ORDER BY categoryId, sortOrder")
    fun observeExercises(): Flow<List<Exercise>>

    @Query("SELECT COUNT(*) FROM muscle_groups")
    suspend fun muscleGroupCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMuscleGroups(items: List<MuscleGroup>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(items: List<TargetCategory>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExercises(items: List<Exercise>)
}

@Database(
    entities = [
        MuscleGroup::class, TargetCategory::class, Exercise::class,
        Workout::class, WorkoutGroup::class, WorkoutExercise::class,
        LoggedSet::class, BodyweightEntry::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): LydicrestDao

    suspend fun seedIfEmpty() = withTransaction {
        if (dao().muscleGroupCount() == 0) {
            dao().insertMuscleGroups(SeedCatalog.groups)
            dao().insertCategories(SeedCatalog.categories)
            dao().insertExercises(SeedCatalog.exercises)
        }
    }

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "lydicrest.db",
            ).build().also { instance = it }
        }
    }
}

