package com.lydicrest.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedCatalogTest {
    @Test fun allWeeklyTargetsMatchHandover() {
        assertEquals(9, SeedCatalog.groups.size)
        assertEquals(32, SeedCatalog.categories.size)
        assertEquals(111, SeedCatalog.categories.sumOf { it.weeklyMinimum })
        assertEquals(4, SeedCatalog.categories.single { it.id == "back_muscle_up" }.weeklyMinimum)
        assertTrue(SeedCatalog.categories.single { it.id == "back_muscle_up" }.isSkill)
    }

    @Test fun alternativesShareTheirTarget() {
        val alternatives = SeedCatalog.exercises.filter { it.categoryId == "chest_upper" }
        assertEquals(3, alternatives.size)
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
}
