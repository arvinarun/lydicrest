package com.lydicrest.app

import android.net.Uri
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.lydicrest.app.data.*
import java.io.File
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.*

class DataIntegrityTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var db: AppDatabase

    @Before fun open() {
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        runBlocking { db.seedIfEmpty() }
    }

    @After fun close() { db.close() }

    @Test fun formatSelectionIsScopedToOneExerciseAndSurvivesNewWorkouts() = runBlocking {
        val repo = WorkoutRepository(db)
        val dao = db.dao()
        val other = dao.allExercises().first { it.id != "chest_dips_0" }
        val workout = repo.startWorkout(listOf("chest"))
        val entry = requireNotNull(repo.addExercise(workout, "chest_dips_0"))
        repo.addSet(entry)
        val original = dao.getSetsForExercise(entry).single()
        repo.changeSetType(original.id, "WEIGHT_REPS")
        repo.updateSetWeight(original.id, 15.0, "kg")
        repo.updateSetReps(original.id, 8)
        repo.addSet(entry)
        val next = dao.getSetsForExercise(entry).maxBy { it.sortOrder }
        Assert.assertEquals("WEIGHT_REPS", next.measurementType)
        Assert.assertNull(next.weightValue)
        repo.removeSet(next)
        repo.finishWorkout(workout)
        repo.changeSetType(original.id, "REPS_ONLY")
        repo.updateSetReps(original.id, 8)
        val reopened = WorkoutRepository(db)
        val newWorkout = reopened.startWorkout(listOf("chest"))
        val newEntry = requireNotNull(reopened.addExercise(newWorkout, "chest_dips_0"))
        reopened.addSet(newEntry)
        Assert.assertEquals("WEIGHT_REPS", dao.getSetsForExercise(newEntry).single().measurementType)
        Assert.assertEquals(other, dao.getExercise(other.id))
    }

    @Test fun staleRepeatAndDeleteStayConsistent() = runBlocking {
        val repo = WorkoutRepository(db)
        val id = repo.startWorkout(listOf("chest"))
        val row = requireNotNull(repo.addExercise(id, "chest_dips_0"))
        repo.addSet(row, "ADDED_WEIGHT_REPS")
        val draft = db.dao().allLoggedSets().single()
        Assert.assertFalse(repo.repeatSet(row, draft))
        repo.updateSetWeight(draft.id, 12.5, "kg")
        repo.updateSetReps(draft.id, 8)
        val original = db.dao().allLoggedSets().single()
        repo.updateSetReps(draft.id, 9)
        Assert.assertFalse(repo.repeatSet(row, original))
        val current = db.dao().allLoggedSets().single()
        Assert.assertTrue(repo.repeatSet(row, current))
        Assert.assertFalse(repo.repeatSet(row, current))
        Assert.assertEquals(2, db.dao().allLoggedSets().size)
        Assert.assertFalse(repo.deleteFinishedWorkout(id))
        Assert.assertTrue(db.dao().observeSessionTotals().first().isEmpty())
        repo.finishWorkout(id)
        Assert.assertEquals(SessionGroupTotal(id, "Chest", 2), db.dao().observeSessionTotals().first().single())
        Assert.assertTrue(repo.deleteFinishedWorkout(id))
        Assert.assertTrue(db.dao().observeSessionTotals().first().isEmpty())
        Assert.assertTrue(db.dao().allLoggedSets().isEmpty())
        Assert.assertTrue(db.dao().allWorkoutExercises().isEmpty())
    }

    @Test fun restoreUsesApprovedSnapshotEvenWhenFileChanges() = runBlocking {
        val file = File.createTempFile("preview", ".json", context.cacheDir)
        try {
            val uri = Uri.fromFile(file)
            val backup = BackupRepository(db, context.contentResolver)
            val repo = WorkoutRepository(db)
            val workout = repo.startWorkout(listOf("chest"))
            backup.write(uri)
            val preview = backup.inspect(uri)
            repo.finishWorkout(workout)
            file.writeText("{}")
            Assert.assertTrue(runCatching { backup.inspect(uri) }.isFailure)
            Assert.assertNull(db.dao().getActiveWorkout())
            backup.restoreReplacingAll(preview)
            val restored = requireNotNull(db.dao().getActiveWorkout())
            Assert.assertEquals(workout, restored.id)
            Assert.assertFalse(restored.timerRunning)
        } finally {
            file.delete()
        }
    }

    @Test fun sharedGoalsAndWorkoutScopeRoundTrip() = runBlocking {
        val dao = db.dao()
        val library = LibraryRepository(db)
        val exercises = dao.allExercises().associateBy { it.id }
        val chest = "chest_upper"
        suspend fun allocate(id: String, sets: Int) {
            val option = exercises.getValue(id)
            library.saveExercise(option, option.categoryId, option.name, option.defaultMeasurement, sets)
        }
        allocate("chest_upper_0", 2)
        allocate("chest_upper_1", 3)
        val target = requireNotNull(dao.getCategory(chest))
        Assert.assertEquals(5, target.goal)
        library.saveCategory(target, "chest", target.name, false, false, false)
        Assert.assertEquals(0, dao.getCategory(chest)?.goal)
        library.saveCategory(target, "chest", target.name, true, false, false)
        allocate("chest_upper_1", 0)
        val repo = WorkoutRepository(db)
        val id = repo.startWorkout(listOf("chest"), mapOf("chest" to listOf(chest)))
        Assert.assertNull(repo.addExercise(id, "chest_dips_0"))
        val entry = requireNotNull(repo.addExercise(id, "chest_upper_1"))
        repo.addSet(entry)
        val row = dao.getSetsForExercise(entry).single()
        repo.updateSetWeight(row.id, 10.0, "kg")
        repo.updateSetReps(row.id, 10)
        val counts = dao.observeWeeklyCategoryCounts(1, Long.MAX_VALUE).first()
        Assert.assertEquals(listOf(WeeklyCategoryCount(chest, 1)), counts)
        Assert.assertEquals(1, dao.allCategories().credit(counts.associate { it.categoryId to it.completedSets }))
        val file = File.createTempFile("plan", ".json", context.cacheDir)
        try {
            val uri = Uri.fromFile(file)
            val backup = BackupRepository(db, context.contentResolver)
            backup.write(uri)
            allocate("chest_upper_0", 8)
            backup.restoreReplacingAll(backup.inspect(uri))
            db.seedIfEmpty()
            Assert.assertEquals(2, dao.getCategory(chest)?.goal)
            Assert.assertEquals(2, dao.getExercise("chest_upper_0")?.weeklySets)
            Assert.assertEquals(chest, dao.allWorkoutGroups().single().muscles)
            Assert.assertEquals(1, dao.allLoggedSets().size)
        } finally {
            file.delete()
        }
    }

    @Test fun legacyBackupAndPhoneUpgradeKeepExerciseAndSetSnapshots() = runBlocking {
        val dao = db.dao()
        dao.clearExercises()
        dao.clearCategories()
        dao.clearMuscleGroups()
        dao.insertMuscleGroups(LegacyCatalog.groups)
        dao.insertCategories(LegacyCatalog.categories)
        dao.insertExercises(LegacyCatalog.exercises)
        val repo = WorkoutRepository(db)
        val session = repo.startWorkout(listOf("legs"))
        val entry = requireNotNull(repo.addExercise(session, "legs_extensions_0"))
        repo.addSet(entry)
        val row = dao.getSetsForExercise(entry).single()
        repo.updateSetWeight(row.id, 20.0, "kg")
        repo.updateSetReps(row.id, 8)
        val snapshots = dao.allWorkoutExercises()
        val sets = dao.allLoggedSets()
        val file = File.createTempFile("legacy", ".json", context.cacheDir)
        try {
            val backup = BackupRepository(db, context.contentResolver)
            val uri = Uri.fromFile(file)
            backup.write(uri)
            val old = org.json.JSONObject(file.readText()).put("formatVersion", 1)
            for ((key, column) in mapOf("categories" to "enabled", "exercises" to "weeklySets", "workoutGroups" to "muscles")) {
                val rows = old.getJSONArray(key)
                repeat(rows.length()) { rows.getJSONObject(it).remove(column) }
            }
            file.writeText(old.toString())
            db.openHelper.writableDatabase.execSQL("UPDATE exercises SET weeklySets = -1")
            db.seedIfEmpty()
            val migrated = dao.allExercises().toSet()
            Assert.assertEquals(118, dao.allCategories().sumOf { it.goal })
            Assert.assertEquals(snapshots, dao.allWorkoutExercises())
            Assert.assertEquals(sets, dao.allLoggedSets())
            backup.restoreReplacingAll(backup.inspect(uri))
            Assert.assertEquals(migrated, dao.allExercises().toSet())
            Assert.assertEquals(snapshots, dao.allWorkoutExercises())
            Assert.assertEquals(sets, dao.allLoggedSets())
            Assert.assertEquals(listOf(WeeklyCategoryCount("legs_press", 1)),
                dao.observeWeeklyCategoryCounts(1, Long.MAX_VALUE).first())
        } finally {
            file.delete()
        }
    }

    @Test fun activeTargetsAndSavedFormatsFollowTheLibrary() = runBlocking {
        val repo = WorkoutRepository(db)
        val dao = db.dao()
        val session = repo.startWorkout(listOf("chest"))
        Assert.assertNull(repo.addExercise(session, "serratus_0"))
        LibraryRepository(db).setEnabled("chest_upper", false)
        Assert.assertNull(repo.addExercise(session, "chest_upper_0"))
        LibraryRepository(db).setEnabled("chest_upper", true)
        val entry = requireNotNull(repo.addExercise(session, "chest_upper_1"))
        repo.addSet(entry)
        val draft = dao.getSetsForExercise(entry).single()
        repo.changeSetType(draft.id, "PIN_REPS")
        repo.updateSetMachine(draft.id, "Pin", "7")
        repo.updateSetReps(draft.id, 9)
        repo.finishWorkout(session)
        val next = repo.startWorkout(listOf("chest"))
        val nextEntry = requireNotNull(repo.addExercise(next, "chest_upper_1"))
        repo.addSet(nextEntry)
        val set = dao.getSetsForExercise(nextEntry).single()
        Assert.assertEquals("PIN_REPS", set.measurementType)
        Assert.assertNull(set.machineValue)
        Assert.assertNull(set.reps)
    }
}
