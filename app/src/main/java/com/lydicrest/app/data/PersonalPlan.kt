package com.lydicrest.app.data

/** The minimum is shared. Allocations set the budget, never a restriction on what counts. */
val TargetCategory.goal: Int get() = if (enabled && !archived) weeklyMinimum else 0
fun List<TargetCategory>.credit(counts: Map<String, Int>) =
    sumOf { minOf(it.goal, counts[it.id] ?: 0) }

internal data class Plan(
    val groups: List<MuscleGroup>,
    val categories: List<TargetCategory>,
    val exercises: List<Exercise>,
)

object SeedCatalog {
    val groups = listOf("Chest", "Back", "Shoulders", "Traps", "Biceps", "Triceps",
        "Forearms", "Core", "Lower body", "Neck").mapIndexed { index, name ->
        MuscleGroup(when (name) { "Core" -> "abs"; "Lower body" -> "legs"; else -> name.lowercase() }, name, index)
    }
    private val muscles = mutableListOf<TargetCategory>()
    private val choices = mutableListOf<Exercise>()
    val categories: List<TargetCategory> get() = muscles
    val exercises: List<Exercise> get() = choices

    // Keep the IDs used in workout snapshots, including options transferred between muscles.
    private fun muscle(region: String, id: String, name: String, minimum: Int, vararg options: Pair<String, String>,
                       skill: Boolean = false) {
        muscles += TargetCategory(id, region, name, minimum, muscles.count { it.muscleGroupId == region },
            isAnchor = id == "chest_dips", isSkill = skill, enabled = minimum > 0)
        options.forEachIndexed { index, (key, label) ->
            val old = LegacyCatalog.exercises.find { it.id == key }
            choices += Exercise(key, id, label, old?.defaultMeasurement ?: "WEIGHT_REPS", index,
                weeklySets = if (index == 0) minimum else 0)
        }
    }

    init {
        muscle("chest", "chest_upper", "Upper chest", 4,
            "chest_upper_0" to "Incline press", "chest_upper_1" to "Low-to-high cable fly")
        muscle("chest", "chest_dips", "Lower chest", 4,
            "chest_dips_0" to "Weighted dips", "chest_dips_1" to "High-to-low cable fly")
        muscle("chest", "chest_flat", "Overall chest", 4,
            "chest_flat_0" to "Flat press", "chest_flat_1" to "Machine press", "chest_upper_2" to "Pec deck")
        muscle("back", "back_vertical", "Lats", 4,
            "back_vertical_0" to "Weighted pull-ups", "back_vertical_1" to "Lat pulldowns")
        muscle("back", "back_rows", "Upper back", 4,
            "back_rows_0" to "Chest-supported rows", "back_rows_1" to "Seated cable rows")
        muscle("back", "back_extensions", "Lower back", 4, "back_extensions_0" to "Dumbbell back extensions")
        muscle("shoulders", "shoulder_press", "Front delts", 4, "shoulder_press_0" to "Shoulder press")
        muscle("shoulders", "shoulder_lateral", "Side delts", 6, "shoulder_lateral_0" to "Lateral raises")
        muscle("shoulders", "shoulder_rear", "Rear delts", 4,
            "shoulder_rear_0" to "Reverse pec deck", "shoulder_rear_1" to "Cable archer pulls")
        muscle("traps", "shoulder_shrugs", "Traps", 4,
            "shoulder_shrugs_0" to "Dumbbell shrugs", "shoulder_shrugs_1" to "Plate shrugs")
        muscle("biceps", "biceps_incline", "Long head", 4, "biceps_incline_0" to "Incline dumbbell curls")
        muscle("biceps", "biceps_preacher", "Short head", 4, "biceps_preacher_0" to "Preacher curls")
        muscle("biceps", "biceps_hammer", "Brachialis", 4, "biceps_hammer_0" to "Hammer curls")
        muscle("triceps", "triceps_overhead", "Long head", 6,
            "triceps_overhead_0" to "Overhead extensions", "triceps_overhead_1" to "Skull crushers")
        muscle("triceps", "triceps_push", "Lateral & medial heads", 6,
            "triceps_push_0" to "Pushdowns", "triceps_push_1" to "Close-grip press")
        muscle("forearms", "forearms_sulek", "Wrist flexors", 4, "forearms_sulek_0" to "Sulek curls")
        muscle("forearms", "forearms_extensions", "Wrist extensors", 2, "forearms_extensions_0" to "Wrist extensions")
        muscle("forearms", "forearms_reverse", "Brachioradialis", 3, "forearms_carry_1" to "Reverse curls")
        muscle("forearms", "forearms_carry", "Grip", 3, "forearms_carry_0" to "Farmer carries")
        muscle("abs", "abs_crunch", "Upper abs", 6, "abs_crunch_0" to "Ab crunch machine", "abs_cable" to "Cable crunches")
        muscle("abs", "abs_raises", "Lower abs", 2, "abs_raises_0" to "Hanging leg raises")
        muscle("abs", "abs_rotation", "Obliques", 2,
            "abs_rotation_0" to "Decline Russian twists", "abs_rotation_1" to "Landmine rotations")
        muscle("legs", "legs_press", "Quads", 5,
            "legs_press_0" to "Leg press", "legs_press_1" to "Squats", "legs_extensions_0" to "Leg extensions")
        muscle("legs", "legs_curls", "Hamstrings", 5, "legs_curls_0" to "Lying leg curls", "legs_rdls_0" to "Romanian deadlifts")
        muscle("legs", "legs_standing_calves", "Calves", 6,
            "legs_standing_calves_0" to "Standing calf raises", "legs_seated_calves_0" to "Seated calf raises")
        muscle("legs", "legs_tibialis", "Tibialis", 3, "legs_tibialis_0" to "Tibialis raises")
        muscle("legs", "legs_adduction", "Adductors", 2, "legs_adduction_0" to "Hip adduction")
        muscle("neck", "neck_flexions", "Neck flexors", 3, "neck_flexions_0" to "Neck flexions")
        muscle("neck", "neck_extensions", "Neck extensors", 3, "neck_extensions_0" to "Neck extensions")
        muscle("neck", "neck_lateral", "Lateral neck flexors", 3, "neck_lateral_0" to "Lateral neck flexions")

        muscle("legs", "glutes", "Glutes", 0, "glutes_0" to "Hip thrusts")
        muscle("legs", "abductors", "Abductors", 0, "abductors_0" to "Hip abduction")
        muscle("legs", "hip_flexors", "Hip flexors", 0, "hip_flexors_0" to "Cable hip flexion")
        muscle("shoulders", "rotators", "Rotator cuff", 0, "rotators_0" to "Cable external rotations")
        muscle("chest", "serratus", "Serratus anterior", 0, "serratus_0" to "Cable punches")
        muscle("back", "back_muscle_up", "Muscle-up", 0,
            "back_muscle_up_0" to "Long-bar cable muscle-up progression", skill = true)
        muscle("abs", "dragon", "Dragon flag", 0, "abs_crunch_1" to "Dragon flags", skill = true)
    }
}

private val merged = mapOf("legs_extensions" to "legs_press", "legs_rdls" to "legs_curls",
    "legs_seated_calves" to "legs_standing_calves")

/** Shared by v3 database upgrades and v1 JSON imports. Only replace unchanged factory values. */
internal fun upgradePlan(groups: List<MuscleGroup>, categories: List<TargetCategory>, exercises: List<Exercise>): Plan {
    val old = LegacyCatalog.categories.associateBy { it.id }
    val original = LegacyCatalog.exercises.associateBy { it.id }
    val regions = groups.associateBy { it.id }.toMutableMap()
    val targets = categories.associateBy { it.id }.toMutableMap()
    val items = exercises.associateBy { it.id }.toMutableMap()
    val standard = groups.map { it.id }.containsAll(LegacyCatalog.groups.map { it.id })
    if (standard) {
        SeedCatalog.groups.forEach { group ->
            val existing = regions[group.id]
            regions[group.id] = if (existing == null || existing.name == LegacyCatalog.groups.find { it.id == group.id }?.name)
                group else existing.copy(sortOrder = group.sortOrder)
        }
        val transfers = merged.filter { (from, to) ->
            val source = targets[from]
            source != null && source.name == old[from]?.name && source.muscleGroupId == "legs" &&
                !source.archived && targets[to]?.muscleGroupId == "legs"
        }
        SeedCatalog.categories.forEach { seed ->
            val current = targets[seed.id]
            val base = old[seed.id]
            if (current == null) targets[seed.id] = seed
            else if (base != null) {
                val parts = listOf(seed.id) + transfers.filterValues { it == seed.id }.keys
                val custom = parts.any { targets[it]?.weeklyMinimum != old[it]?.weeklyMinimum }
                val minimum = if (custom) parts.sumOf { targets.getValue(it).weeklyMinimum } else seed.weeklyMinimum
                targets[seed.id] = current.copy(
                    name = if (current.name == base.name) seed.name else current.name,
                    muscleGroupId = if (current.muscleGroupId == base.muscleGroupId) seed.muscleGroupId else current.muscleGroupId,
                    sortOrder = seed.sortOrder, weeklyMinimum = minimum, enabled = minimum > 0)
            }
        }
        transfers.keys.forEach { targets.remove(it) }
        SeedCatalog.exercises.forEach { seed ->
            val current = items[seed.id]
            val base = original[seed.id]
            if (current == null) items[seed.id] = seed
            else if (base != null) items[seed.id] = current.copy(
                name = if (current.name == base.name) seed.name else current.name,
                categoryId = if (current.categoryId == base.categoryId && (base.categoryId !in merged || base.categoryId in transfers))
                    seed.categoryId else current.categoryId,
                sortOrder = seed.sortOrder)
        }
        items.replaceAll { _, item -> item.copy(categoryId = transfers[item.categoryId] ?: item.categoryId) }
    }
    val first = items.values.filterNot { it.archived }.sortedBy { it.sortOrder }.groupBy { it.categoryId }
    items.replaceAll { _, item ->
        val sets = if (first[item.categoryId]?.firstOrNull()?.id == item.id) targets.getValue(item.categoryId).weeklyMinimum else 0
        item.copy(weeklySets = sets)
    }
    return Plan(regions.values.toList(), targets.values.toList(), items.values.toList())
}
