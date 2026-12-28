package com.lydicrest.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.lydicrest.app.data.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.*

class NavigationTest {
    @get:Rule val ui = createComposeRule()
    private lateinit var db: AppDatabase

    @Before fun open() {
        db = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext, AppDatabase::class.java
        ).build()
        ui.setContent { Box(Modifier.widthIn(max = 320.dp)) { LydicrestScreen(db) } }
        awaitText("Lydicrest")
    }

    @After fun close() { db.close() }

    private fun awaitText(text: String) {
        ui.waitUntil(6000) { ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        ui.waitForIdle()
    }

    private fun tap(text: String) {
        awaitText(text)
        ui.onNode(hasText(text) and hasClickAction()).performClick()
    }

    private fun scrollTo(text: String) {
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(text))
    }

    @Test fun anotherTabAcceptsTouchWhileTheIndicatorMoves() {
        ui.mainClock.autoAdvance = false
        try {
            ui.onNodeWithText("Progress").performTouchInput { click() }
            ui.mainClock.advanceTimeBy(32)
            ui.onNodeWithText("Progress").assertIsSelected()
            ui.onNodeWithText("History").performTouchInput { click() }
            ui.mainClock.advanceTimeBy(32)
            ui.onNodeWithText("History").assertIsSelected()
        } finally {
            ui.mainClock.autoAdvance = true
        }
        awaitText("Your training log is empty")
    }

    @Test fun homeRetainsExpandedTargetsAcrossTabChanges() {
        scrollTo("Chest")
        tap("Chest")
        scrollTo("Weighted dips")
        tap("History")
        tap("Home")
        scrollTo("Weighted dips")
    }

    @Test fun exerciseRowsOpenHistoryAndEditing() {
        tap("Progress")
        awaitText("Groups")
        ui.onNodeWithContentDescription("Next").assertIsNotEnabled()
        ui.onNodeWithContentDescription("Previous").performClick()
        tap("This month")
        awaitText("Groups")
        tap("Groups")
        scrollTo("Where your sets went")
        tap("Improved")
        scrollTo("Improved exercises")
        scrollTo("Find an exercise")
        ui.onNode(hasSetTextAction()).performTextInput("Weighted dips")
        val result = hasText("Weighted dips") and hasText("All time  →")
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(result)
        ui.onNode(result).performClick()
        awaitText("ALL SESSIONS")
        tap("Library")
        ui.onNodeWithText("Show archived").assertDoesNotExist()
        val chest = hasText("Chest") and hasStateDescription("Collapsed")
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(chest)
        ui.onNode(chest).performClick()
        val dips = hasText("Weighted dips") and hasText("Edit")
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(dips)
        ui.onNode(dips).performClick()
        awaitText("Edit exercise")
        ui.onNodeWithText("Archive").assertDoesNotExist()
    }

    @Test fun navigationAndSettings() {
        ui.onNodeWithText("Home").assertIsSelected()
        tap("Progress")
        awaitText("MONTHLY TOTALS")
        ui.onNodeWithText("Progress").assertIsSelected()
        ui.onNodeWithText("Home").assertIsNotSelected()
        tap("History")
        awaitText("Your training log is empty")
        tap("Library")
        awaitText("Find an exercise or target")
        ui.onNode(hasSetTextAction()).performTextInput("no such exercise")
        scrollTo("No matches")
        scrollTo("Find an exercise or target")
        tap("Clear")
        tap("Home")
        tap("Settings")
        ui.onNodeWithText("kg").assertIsSelected()
        tap("lb")
        ui.waitUntil(6000) { runBlocking { db.dao().getSettings()?.defaultWeightUnit == "lb" } }
        ui.waitUntil(6000) {
            ui.onAllNodes(hasText("lb") and isSelected()).fetchSemanticsNodes().size == 1
        }
        tap("←  Back")
        tap("Bodyweight")
        awaitText("Bodyweight (lb)")
        ui.onNodeWithText("Bodyweight (lb)").performTextInput("160,5")
        scrollTo("Log bodyweight")
        tap("Log bodyweight")
        ui.waitUntil(6000) { runBlocking { db.dao().allBodyweightEntries().singleOrNull()?.weightValue == 160.5 } }
        scrollTo("←  Back")
        tap("←  Back")
        tap("Data & backup")
        awaitText("Create full backup")
        tap("←  Back")
        awaitText("Lydicrest")
    }

    @Test fun workoutThroughHistory() {
        tap("Start workout   →")
        tap("Chest")
        tap("Start · 1 selected")
        tap("Pause")
        tap("Resume")
        tap("Previous")
        awaitText("Previous workouts")
        ui.onNodeWithText("Previous").assertIsSelected()
        tap("Current")
        awaitText("+ Exercise")
        ui.onNodeWithText("Current").assertIsSelected()
        tap("+ Exercise")
        awaitText("Find exercise")
        ui.onNode(hasSetTextAction()).performTextInput("no matches")
        awaitText("No matching exercises.")
        tap("Clear")
        awaitText("Weighted dips")
        ui.onNode(hasText("Weighted dips") and hasClickAction()).performClick()
        awaitText("← Exercises")
        scrollTo("+  Add first set")
        tap("+  Add first set")
        scrollTo("Additional weight (kg)")
        ui.onNodeWithText("Additional weight (kg)").performTextInput("15")
        scrollTo("Reps")
        ui.onNodeWithText("Reps").performTextInput("8")
        ui.waitUntil(6000) { runBlocking { db.dao().allLoggedSets().singleOrNull()?.completedAtEpochMs ?: 0L } > 0 }
        scrollTo("Added weight + reps")
        tap("Added weight + reps")
        ui.onNode(hasText("Added weight + reps") and isSelected()).assertExists()
        tap("Reps only")
        awaitText("Change set format?")
        tap("Cancel")
        awaitText("Additional weight (kg)")
        Assert.assertTrue(runBlocking {
            val saved = db.dao().allLoggedSets().single()
            saved.measurementType == "ADDED_WEIGHT_REPS" && saved.reps == 8 && saved.weightValue == 15.0
        })
        val repeat = hasText("Repeat last set", substring = true) and hasClickAction()
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(repeat)
        ui.onNode(repeat).performClick()
        ui.waitUntil(6000) { runBlocking { db.dao().allLoggedSets().size == 2 } }
        Assert.assertTrue(runBlocking { db.dao().allLoggedSets().all { it.reps == 8 && it.weightValue == 15.0 } })
        scrollTo("Complete exercise")
        tap("Complete exercise")
        scrollTo("✓ Done")
        scrollTo("Finish")
        tap("Finish")
        awaitText("Keep training")
        ui.onNode(hasText("Finish") and hasAnyAncestor(isDialog())).performClick()
        awaitText("Workout summary")
        scrollTo("Delete workout")
        tap("Delete workout")
        awaitText("Keep workout")
        ui.onNode(hasText("Delete workout") and hasAnyAncestor(isDialog())).performClick()
        awaitText("Your training log is empty")
        Assert.assertTrue(runBlocking { db.dao().allLoggedSets().isEmpty() })
        tap("Home")
        tap("Start workout   →")
        awaitText("Choose muscle groups")
        ui.onNodeWithText("Start workout").assertIsNotEnabled()
        tap("Back")
        awaitText("Lydicrest")
    }
}
