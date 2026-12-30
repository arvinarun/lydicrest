package com.lydicrest.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedCatalogTest {
    @Test fun allWeeklyTargetsMatchHandover() {
        assertEquals(10, SeedCatalog.groups.size)
        assertEquals(30, SeedCatalog.categories.count { it.goal > 0 })
        assertEquals(118, SeedCatalog.categories.sumOf { it.weeklyMinimum })
        assertEquals(0, SeedCatalog.categories.single { it.id == "back_muscle_up" }.weeklyMinimum)
        assertTrue(SeedCatalog.categories.single { it.id == "back_muscle_up" }.isSkill)
    }

    @Test fun alternativesShareTheirTarget() {
        val alternatives = SeedCatalog.exercises.filter { it.categoryId == "chest_upper" }
        assertEquals(2, alternatives.size)
        assertEquals(1, alternatives.map { it.categoryId }.distinct().size)
        assertEquals(4, SeedCatalog.categories.single { it.id == "chest_upper" }.weeklyMinimum)
    }

    @Test fun wristExtensionsAreSeparateFromSulekCurls() {
        val sulek = SeedCatalog.exercises.single { it.categoryId == "forearms_sulek" }
        val wrist = SeedCatalog.exercises.single { it.categoryId == "forearms_extensions" }
        assertTrue(sulek.name.contains("Sulek curls"))
        assertEquals("Wrist extensions", wrist.name)
        assertEquals(2, SeedCatalog.categories.single { it.id == "forearms_extensions" }.weeklyMinimum)
    }

    @Test fun alternativeCreditAndExcessStayWithinMuscle() {
        val counts = mapOf("chest_upper" to 7, "chest_flat" to 1, "glutes" to 8)
        assertEquals(5, SeedCatalog.categories.credit(counts))
        SeedCatalog.categories.forEach { muscle ->
            assertEquals(muscle.weeklyMinimum, SeedCatalog.exercises.filter { it.categoryId == muscle.id }.sumOf { it.weeklySets })
        }
    }

    @Test fun upgradeRetainsIdsAndPersonalEdits() {
        val plan = upgradePlan(LegacyCatalog.groups, LegacyCatalog.categories, LegacyCatalog.exercises)
        assertEquals(SeedCatalog.categories.toSet(), plan.categories.toSet())
        assertEquals(SeedCatalog.exercises.toSet(), plan.exercises.toSet())
        assertTrue(plan.exercises.map { it.id }.containsAll(LegacyCatalog.exercises.map { it.id }))
        val edited = LegacyCatalog.exercises.map {
            if (it.id == "chest_upper_2") it.copy(name="Fly machine", defaultMeasurement="REPS_ONLY") else it
        }
        val custom = upgradePlan(LegacyCatalog.groups, LegacyCatalog.categories.map {
            if (it.id == "legs_rdls") it.copy(weeklyMinimum=5) else it
        }, edited)
        val fly = custom.exercises.single { it.id == "chest_upper_2" }
        assertEquals("Fly machine", fly.name)
        assertEquals("chest_flat", fly.categoryId)
        assertEquals("REPS_ONLY", fly.defaultMeasurement)
        assertEquals(7, custom.categories.single { it.id == "legs_curls" }.weeklyMinimum)
    }
}

