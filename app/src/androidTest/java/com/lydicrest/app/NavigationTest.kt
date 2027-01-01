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
            ui.onNode(hasText("Progress") and hasClickAction()).assertIsSelected()
            ui.onNodeWithText("History").performTouchInput { click() }
            ui.mainClock.advanceTimeBy(32)
            ui.onNode(hasText("History") and hasClickAction()).assertIsSelected()
        } finally {
            ui.mainClock.autoAdvance = true
        }
        awaitText("Your training log is empty")
        ui.onNodeWithText("Sample tools · Debug").assertDoesNotExist()
    }

    @Test fun homeMapOpensWeeklyMuscleBreakdown() {
        scrollTo("Chest")
        ui.onNodeWithContentDescription("Chest, 0%, 0 of 12 weekly sets").performClick()
        awaitText("0 of 12 sets · 0% this week")
        ui.onNodeWithText("Upper chest").assertExists()
        ui.onNodeWithContentDescription("Close").performClick()
        ui.waitUntil(6000) { ui.onAllNodesWithContentDescription("Close").fetchSemanticsNodes().isEmpty() }
        ui.onNodeWithText("Map").assertIsSelected()
    }

    @Test fun homeRetainsExpandedTargetsAcrossTabChanges() {
        tap("List")
        scrollTo("Chest")
        tap("Chest")
        scrollTo("Upper chest")
        scrollTo("Overall chest")
        scrollTo("Weighted dips")
        tap("History")
        tap("Home")
        scrollTo("Weighted dips")
    }

    @Test fun libraryCanPauseAMuscleWithoutLosingItsSets() {
        tap("Library")
        val chest = hasText("Chest") and hasStateDescription("Collapsed")
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(chest)
        ui.onNode(chest).performClick()
        scrollTo("Upper chest")
        ui.onAllNodesWithText("4 sets per week")[0].performScrollTo().performClick()
        ui.waitUntil(6000) { runBlocking { db.dao().getCategory("chest_upper")?.enabled == false } }
        val muscle = runBlocking { db.dao().getCategory("chest_upper") }
        Assert.assertEquals(false, muscle?.enabled)
        Assert.assertEquals(4, muscle?.weeklyMinimum)
        tap("Home")
        tap("List")
        scrollTo("Chest")
        tap("Chest")
        scrollTo("Weighted dips")
        ui.onNodeWithText("Upper chest").assertDoesNotExist()
        ui.onNodeWithText("Incline press").assertDoesNotExist()
    }

    @Test fun enableUnplannedMuscleAndEditItsAllocation() {
        tap("Library")
        val chest = hasText("Chest") and hasStateDescription("Collapsed")
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(chest)
        ui.onNode(chest).performClick()
        scrollTo("Set weekly minimum")
        tap("Set weekly minimum")
        awaitText("Edit exercise")
        ui.onNodeWithContentDescription("Weekly sets").performScrollTo().performTextInput("3")
        ui.onNodeWithText("Save").performScrollTo().performClick()
        ui.waitUntil(6000) { runBlocking { db.dao().getCategory("serratus")?.weeklyMinimum == 3 } }
        tap("Home")
        tap("List")
        scrollTo("Chest")
        tap("Chest")
        scrollTo("Serratus anterior")
    }

    @Test fun exerciseRowsOpenHistoryAndEditing() {
        tap("Progress")
        awaitText("Groups")
        ui.onNodeWithContentDescription("Next month").assertIsNotEnabled()
        ui.onNodeWithContentDescription("Previous month").performClick()
        tap("This month")
        awaitText("Groups")
        scrollTo("Groups")
        tap("Groups")
        scrollTo("Muscle coverage")
        scrollTo("Improved")
        tap("Improved")
        scrollTo("Improved bests")
        scrollTo("Search exercises")
        ui.onNode(hasSetTextAction()).performTextInput("Weighted dips")
        val result = hasText("Weighted dips") and hasText("Chest · All time")
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(result)
        ui.onNode(result).performClick()
        awaitText("0 COMPLETED SETS")
        tap("Back")
        tap("Library")
        ui.onNodeWithText("Show archived").assertDoesNotExist()
        val chest = hasText("Chest") and hasStateDescription("Collapsed")
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(chest)
        ui.onNode(chest).performClick()
        val dips = hasText("Weighted dips")
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(dips)
        ui.onNodeWithText("Weighted dips · Edit").assertDoesNotExist()
        ui.onNodeWithText("+ Exercise").assertDoesNotExist()
        ui.onAllNodesWithText("Edit target")[1].performScrollTo().performClick()
        awaitText("Edit weekly target")
        ui.onNodeWithText("+ Exercise").performScrollTo().assertIsDisplayed()
        ui.onNode(dips and hasClickAction() and !hasSetTextAction()).performScrollTo().performClick()
        awaitText("Edit exercise")
        ui.onNodeWithText("Archive").assertDoesNotExist()
    }

    @Test fun navigationAndSettings() {
        ui.onNodeWithText("Home").assertIsSelected()
        tap("Progress")
        awaitText("MONTHLY TOTALS")
        ui.onNode(hasText("Progress") and hasClickAction()).assertIsSelected()
        ui.onNodeWithText("Home").assertIsNotSelected()
        tap("History")
        awaitText("Your training log is empty")
        tap("Library")
        awaitText("Find an exercise or target")
        ui.onNode(hasSetTextAction()).performTextInput("no such exercise")
        scrollTo("No matches. Clear the search or change group.")
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasSetTextAction())
        ui.onNodeWithContentDescription("Clear").performClick()
        tap("Home")
        ui.onNodeWithText("Bodyweight").assertDoesNotExist()
        ui.onNodeWithText("Data & backup").assertDoesNotExist()
        ui.onNodeWithContentDescription("Settings").performClick()
        ui.onNodeWithText("kg").assertIsSelected()
        tap("lb")
        ui.waitUntil(6000) { runBlocking { db.dao().getSettings()?.defaultWeightUnit == "lb" } }
        ui.waitUntil(6000) {
            ui.onAllNodes(hasText("lb") and isSelected()).fetchSemanticsNodes().size == 1
        }
        ui.onNodeWithText("Bodyweight").performScrollTo().performClick()
        awaitText("Weight")
        ui.onNodeWithContentDescription("Weight").performTextInput("160,5")
        scrollTo("Log bodyweight")
        tap("Log bodyweight")
        ui.waitUntil(6000) { runBlocking { db.dao().allBodyweightEntries().singleOrNull()?.weightValue == 160.5 } }
        tap("Back")
        ui.onNodeWithText("Data & backup").performScrollTo().performClick()
        awaitText("Create full backup")
        tap("Back")
        awaitText("Settings")
        tap("Back")
        awaitText("Lydicrest")
    }

    @Test fun workoutThroughHistory() {
        tap("Start workout")
        tap("Chest")
        ui.onNodeWithText("All muscles").assertDoesNotExist()
        tap("Upper chest")
        tap("Overall chest")
        ui.onNodeWithText("Serratus anterior").assertDoesNotExist()
        tap("Lower chest")
        ui.onNodeWithText("Choose a muscle in each region").assertIsNotEnabled()
        tap("Lower chest")
        tap("Start · 1 selected")
        tap("Pause")
        tap("Resume")
        tap("Previous")
        awaitText("Previous workouts")
        ui.onNodeWithText("Previous").assertIsSelected()
        tap("Current")
        scrollTo("Exercise")
        ui.onNodeWithText("Current").assertIsSelected()
        tap("Exercise")
        awaitText("Exercise or target")
        ui.onNode(hasSetTextAction()).performTextInput("no matches")
        awaitText("No matches. Clear search to try again.")
        ui.onNodeWithContentDescription("Clear").performClick()
        awaitText("Weighted dips")
        ui.onNodeWithText("Incline press").assertDoesNotExist()
        ui.onNode(hasText("Weighted dips") and hasClickAction()).performClick()
        awaitText("Exercises")
        scrollTo("Add first set")
        tap("Add first set")
        ui.waitUntil(6000) {
            val list = ui.onNode(hasScrollToIndexAction()).fetchSemanticsNode()
            list.config[androidx.compose.ui.semantics.SemanticsProperties.CollectionInfo].rowCount >= 3
        }
        scrollTo("Added weight")
        ui.onNodeWithContentDescription("Added weight").performTextInput("15")
        scrollTo("Reps")
        ui.onNodeWithContentDescription("Reps").performTextInput("8")
        ui.waitUntil(6000) { runBlocking { db.dao().allLoggedSets().singleOrNull()?.completedAtEpochMs ?: 0L } > 0 }
        scrollTo("Added weight + reps")
        tap("Added weight + reps")
        ui.onNode(hasText("Added weight + reps") and isSelected()).assertExists()
        ui.onNode(hasScrollToIndexAction() and hasAnyAncestor(isPopup())).performScrollToNode(hasText("Reps only"))
        tap("Reps only")
        awaitText("Change set format?")
        tap("Cancel")
        awaitText("Added weight")
        Assert.assertTrue(runBlocking {
            val saved = db.dao().allLoggedSets().single()
            saved.measurementType == "ADDED_WEIGHT_REPS" && saved.reps == 8 && saved.weightValue == 15.0
        })
        val repeat = hasText("Repeat last set", substring = true) and hasClickAction()
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(repeat)
        ui.onNode(repeat).performClick()
        ui.waitUntil(6000) { runBlocking { db.dao().allLoggedSets().size == 2 } }
        Assert.assertTrue(runBlocking { db.dao().allLoggedSets().all { it.reps == 8 && it.weightValue == 15.0 } })
        scrollTo("Set 1")
        ui.onNode(hasText("Set 1") and hasText("+15 kg × 8") and hasText("Edit")).assertExists()
        tap("Complete exercise")
        scrollTo("✓ Done")
        tap("Finish workout")
        awaitText("Keep training")
        ui.onNode(hasText("Finish") and hasAnyAncestor(isDialog())).performClick()
        awaitText("Workout summary")
        scrollTo("Delete workout")
        tap("Delete workout")
        awaitText("Keep workout")
        ui.onNode(hasText("Delete") and hasAnyAncestor(isDialog())).performClick()
        awaitText("Your training log is empty")
        Assert.assertTrue(runBlocking { db.dao().allLoggedSets().isEmpty() })
        tap("Home")
        tap("Start workout")
        awaitText("New workout")
        ui.onNodeWithText("Start").assertIsNotEnabled()
        tap("Home")
        awaitText("Lydicrest")
    }

    @Test fun leaveAndResume() {
        tap("Start workout")
        tap("Chest")
        awaitText("Upper chest")
        ui.onNodeWithText("Serratus anterior").assertDoesNotExist()
        tap("Start · 1 selected")
        tap("Pause")
        awaitText("Resume")
        tap("Library")
        awaitText("Find an exercise or target")
        tap("Return to workout")
        awaitText("Resume")
        tap("Home")
        tap("Return to workout")
        awaitText("Resume")
        scrollTo("Exercise")
        tap("Exercise")
        awaitText("Exercise or target")
        ui.onNode(hasSetTextAction()).performTextInput("Cable punches")
        awaitText("No matches. Clear search to try again.")
        ui.onNodeWithContentDescription("Clear").performClick()
        tap("Incline press")
        tap("Add first set")
        awaitText("Weight + reps")
        tap("Weight + reps")
        tap("Pin / level + reps")
        awaitText("Machine label")
        scrollTo("Pin / level")
        ui.onNodeWithContentDescription("Pin / level").performTextInput("7")
        scrollTo("Reps")
        ui.onNodeWithContentDescription("Reps").performTextInput("9")
        ui.waitUntil(6000) { runBlocking { db.dao().allLoggedSets().singleOrNull()?.reps == 9 } }
        ui.onNodeWithContentDescription("Minimize workout").performClick()
        tap("Return to workout")
        awaitText("Exercises")
        scrollTo("Pin / level")
        ui.onNodeWithContentDescription("Pin / level").assertTextContains("7")
        tap("Complete exercise")
        awaitText("Resume")
        Assert.assertEquals(false,runBlocking { db.dao().getActiveWorkout()?.timerRunning })
        Assert.assertEquals("PIN_REPS",runBlocking { db.dao().getExercise("chest_upper_0")?.defaultMeasurement })
    }
}
