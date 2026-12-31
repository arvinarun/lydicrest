package com.lydicrest.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.input.key.Key
import org.junit.*

@OptIn(ExperimentalTestApi::class)
class DailyPeakTest {
    @get:Rule val ui=createComposeRule()
    @Test fun touchAndKeyboard() {
        ui.setContent { DailyPeak(listOf(0,5,1,0,4,0)) }
        val chart=ui.onNode(hasContentDescription("Daily sets:",substring=true))
        ui.onNodeWithText("Day 5 · 4 sets").assertExists()
        chart.performTouchInput { click(centerLeft) }
        ui.onNodeWithText("Day 1 · 0 sets").assertExists()
        chart.performTouchInput { swipeRight() }
        ui.onNodeWithText("Day 6 · 0 sets").assertExists()
        chart.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.RequestFocus)
        chart.performKeyInput { pressKey(Key.DirectionLeft) }
        ui.onNodeWithText("Day 5 · 4 sets").assertExists()
        chart.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress) { it(2f) }
        ui.onNodeWithText("Day 3 · 1 set").assertExists()
    }
    @Test fun oneDay() {
        ui.setContent { DailyPeak(listOf(0)) }
        ui.onNodeWithText("Day 1 · 0 sets").assertExists()
    }
}