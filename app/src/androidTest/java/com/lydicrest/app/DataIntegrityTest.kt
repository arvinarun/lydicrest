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
}
