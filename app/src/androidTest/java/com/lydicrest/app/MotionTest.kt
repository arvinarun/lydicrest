package com.lydicrest.app

import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Rule
import org.junit.Test

class MotionTest {
    @get:Rule val ui = createComposeRule()

    @Test fun loadingFeedbackIsDelayedAndClearsWithContent() {
        ui.mainClock.autoAdvance = false
        var loading by mutableStateOf(true)
        ui.setContent { if (loading) StartupPlaceholder() else Text("Ready") }
        val placeholder = ui.onNodeWithContentDescription("Loading training data")
        ui.mainClock.advanceTimeBy(64)
        placeholder.assertDoesNotExist()
        ui.mainClock.advanceTimeBy(144)
        placeholder.assertExists()
        ui.runOnIdle { loading = false }
        ui.mainClock.advanceTimeByFrame()
        placeholder.assertDoesNotExist()
        ui.onNodeWithText("Ready").assertExists()
    }

    @Test fun buttonCommitsOnReleaseAndIgnoresFurtherTapsWhenDisabled() {
        var count by mutableIntStateOf(0)
        ui.setContent {
            FluidButton({ count++ }, enabled = count == 0) { Text("Save") }
        }
        val button = ui.onNodeWithText("Save")
        button.performTouchInput { down(center) }
        ui.runOnIdle { check(count == 0) }
        button.performTouchInput { up() }
        button.assertIsNotEnabled()
        button.performTouchInput { click() }
        ui.runOnIdle { check(count == 1) }
    }

    @Test fun muscleHeaderAcceptsReversalBeforeExpansionFinishes() {
        ui.mainClock.autoAdvance = false
        var open by mutableStateOf(false)
        ui.setContent {
            MuscleSection("chest", "Chest", open, { open = !open }, {}) {
                Text("Weighted dips")
            }
        }
        val header = ui.onNodeWithText("Chest")
        header.performClick()
        ui.mainClock.advanceTimeBy(64)
        header.assert(hasStateDescription("Expanded"))
        header.performClick()
        ui.mainClock.advanceTimeBy(240)
        header.assert(hasStateDescription("Collapsed"))
        ui.onNodeWithText("Weighted dips").assertDoesNotExist()
        header.performClick()
        ui.mainClock.advanceTimeBy(240)
        ui.onNodeWithText("Weighted dips").assertIsDisplayed()
    }
}
