package com.lydicrest.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PerformanceRulesTest {
    @Test fun pinLevelsAreNeverComparedAsWeightsOrToEachOther() {
        val pin7 = LoggedSet("a", "exercise", 0, "PIN_REPS", reps = 12, machineLabel = "Pin", machineValue = "7")
        val pin8 = pin7.copy(id = "b", reps = 6, machineValue = "8")
        assertFalse(pin8.isBetterThan(pin7))
        assertTrue(isPersonalRecord(pin8, listOf(pin7)))
    }

    @Test fun repOnlyRecordUsesLoggedReps() {
        val ten = LoggedSet("a", "exercise", 0, "REPS_ONLY", reps = 10)
        val twelve = ten.copy(id = "b", reps = 12)
        assertTrue(twelve.isBetterThan(ten))
        assertFalse(ten.isBetterThan(twelve))
    }

    @Test fun incompatibleUnitsDoNotCompete() {
        val kg = LoggedSet("a", "exercise", 0, "WEIGHT_REPS", weightValue = 40.0, weightUnit = "kg", reps = 10)
        val lb = kg.copy(id = "b", weightValue = 80.0, weightUnit = "lb")
        assertFalse(lb.isBetterThan(kg))
        assertTrue(isPersonalRecord(lb, listOf(kg)))
    }
}
