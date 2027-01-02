package com.lydicrest.app

import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.lydicrest.app.data.*
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.*

class ChallengeFlowTest {
    @get:Rule val ui=createComposeRule()
    private val context=InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var db:AppDatabase
    @Before fun open() {
        db=Room.inMemoryDatabaseBuilder(context,AppDatabase::class.java).build()
        runBlocking { db.seedIfEmpty() }
    }
    @After fun close() { db.close() }

    @Test fun backupRestoresChallenges() = runBlocking {
        val today=LocalDate.now()
        val plan=Challenge(name="Read",kind=GoalKind.FIXED,start=today,end=null,unit="pages",
            amount=20,logs=listOf(CheckIn(today,6)),reminder=555,pauses=listOf(today.plusDays(2) to null))
        val file=File.createTempFile("challenge",".json",context.cacheDir)
        try {
            db.challenges().save(plan.row())
            val repo=BackupRepository(db,context.contentResolver)
            repo.write(Uri.fromFile(file))
            val preview=repo.inspect(Uri.fromFile(file))
            db.challenges().clear()
            repo.restoreReplacingAll(preview)
            Assert.assertEquals(plan,db.challenges().all().single().read())
        } finally { file.delete() }
    }

    private fun waitFor(label:String) {
        ui.waitUntil(12000) { ui.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }
        ui.waitForIdle()
    }
    @Test fun homeToProgress() {
        ui.setContent { LydicrestScreen(db) }
        waitFor("Start workout")
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Create challenge"))
        ui.onNodeWithText("Create challenge").performClick()
        waitFor("Challenge name")
        ui.onNodeWithContentDescription("Challenge name").performTextInput("Daily stretch")
        ui.onNodeWithText("Continue").performScrollTo().performClick()
        ui.onNodeWithText("Save challenge").performScrollTo().performClick()
        waitFor("Daily stretch")
        ui.onNodeWithText("Daily stretch").performScrollTo().performClick()
        ui.waitUntil(10000) { runBlocking { db.challenges().all().singleOrNull()?.read()?.logs?.size==1 } }
        ui.onNodeWithText("Progress").performClick()
        waitFor("Challenges")
        ui.onNodeWithText("Challenges").performClick()
        waitFor("100% consistency")
        ui.onNodeWithText("Daily stretch").assertExists()
    }

    @Test fun partialEntriesAndUndo() {
        val c=Challenge(name="Read pages",kind=GoalKind.FIXED,start=LocalDate.now(),end=null,
            unit="pages",amount=12,quick=4)
        runBlocking { db.challenges().save(c.row()) }
        ui.setContent { LydicrestScreen(db) }
        waitFor("Start workout")
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Daily challenges"))
        waitFor("Read pages")
        ui.onNodeWithText("Read pages").performScrollTo().performClick()
        waitFor("+4")
        ui.onNodeWithText("+4").performClick()
        waitFor("+8")
        ui.onNodeWithText("+8").performClick()
        waitFor("12 / 12 pages")
        ui.onNodeWithText("Undo").performClick()
        waitFor("+8")
        Assert.assertEquals(4,runBlocking { db.challenges().all().single().read().logs.single().amount })
    }
}
