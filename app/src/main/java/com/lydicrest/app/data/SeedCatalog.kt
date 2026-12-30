package com.lydicrest.app.data

/** IDs stay stable across app updates and are never derived from editable display names. */
internal object LegacyCatalog {
    val groups = listOf(
        MuscleGroup("chest", "Chest", 0),
        MuscleGroup("back", "Back", 1),
        MuscleGroup("shoulders", "Shoulders & traps", 2),
        MuscleGroup("biceps", "Biceps", 3),
        MuscleGroup("triceps", "Triceps", 4),
        MuscleGroup("forearms", "Forearms", 5),
        MuscleGroup("abs", "Abs", 6),
        MuscleGroup("legs", "Legs", 7),
        MuscleGroup("neck", "Neck", 8),
    )

    private data class TargetSpec(
        val id: String,
        val group: String,
        val label: String,
        val minimum: Int,
        val alternatives: List<String>,
        val anchor: Boolean = false,
        val skill: Boolean = false,
        val measurement: String = "WEIGHT_REPS",
    )

    private val specs = listOf(
        TargetSpec("chest_dips", "chest", "Weighted dips", 4, listOf("Weighted dips"), anchor = true, measurement = "ADDED_WEIGHT_REPS"),
        TargetSpec("chest_upper", "chest", "Upper chest alternatives", 4, listOf("Incline Smith press", "Low-to-high cable fly", "Pec deck")),
        TargetSpec("chest_flat", "chest", "Flat press alternatives", 4, listOf("Flat dumbbell press", "Machine press")),

        TargetSpec("back_vertical", "back", "Vertical pull alternatives", 4, listOf("Weighted pull-ups", "Lat pulldowns")),
        TargetSpec("back_rows", "back", "Row alternatives", 4, listOf("Chest-supported rows", "Seated cable rows")),
        TargetSpec("back_muscle_up", "back", "Cable muscle-up progression", 4, listOf("Long-bar cable muscle-up progression"), skill = true),
        TargetSpec("back_extensions", "back", "Back extensions", 4, listOf("Dumbbell back extensions")),

        TargetSpec("shoulder_press", "shoulders", "Shoulder press", 4, listOf("Machine shoulder press")),
        TargetSpec("shoulder_lateral", "shoulders", "Lateral raises", 6, listOf("Seated dumbbell lateral raises")),
        TargetSpec("shoulder_rear", "shoulders", "Rear delts", 4, listOf("Reverse pec deck")),
        TargetSpec("shoulder_shrugs", "shoulders", "Shrug alternatives", 4, listOf("Dumbbell shrugs", "Plate shrugs")),

        TargetSpec("biceps_incline", "biceps", "Incline curls", 4, listOf("Incline dumbbell curls")),
        TargetSpec("biceps_preacher", "biceps", "Preacher curls", 3, listOf("Preacher curls")),
        TargetSpec("biceps_hammer", "biceps", "Hammer curls", 3, listOf("Hammer curls")),

        TargetSpec("triceps_overhead", "triceps", "Overhead extensions", 4, listOf("Overhead extensions")),
        TargetSpec("triceps_push", "triceps", "Pushdown / press alternatives", 4, listOf("Single-arm pushdowns", "Close-grip press")),

        TargetSpec("forearms_sulek", "forearms", "Cable forearm pushdowns", 4, listOf("Straight-bar cable forearm pushdowns (Sulek curls / meow meows)")),
        TargetSpec("forearms_carry", "forearms", "Carry / reverse curl alternatives", 4, listOf("Farmer carries", "Reverse curls")),
        TargetSpec("forearms_extensions", "forearms", "Wrist extensions", 2, listOf("Wrist extensions")),

        TargetSpec("abs_crunch", "abs", "Crunch / dragon flag alternatives", 6, listOf("Ab crunch machine", "Dragon flags")),
        TargetSpec("abs_rotation", "abs", "Rotation alternatives", 2, listOf("Decline Russian twists", "Landmine rotations")),
        TargetSpec("abs_raises", "abs", "Hanging leg raises", 2, listOf("Hanging leg raises"), measurement = "REPS_ONLY"),

        TargetSpec("legs_press", "legs", "Leg press / squat alternatives", 3, listOf("Leg press", "Squats")),
        TargetSpec("legs_extensions", "legs", "Leg extensions", 2, listOf("Leg extensions")),
        TargetSpec("legs_curls", "legs", "Lying leg curls", 2, listOf("Lying leg curls")),
        TargetSpec("legs_rdls", "legs", "Romanian deadlifts", 3, listOf("Romanian deadlifts (RDLs)")),
        TargetSpec("legs_standing_calves", "legs", "Standing calf raises", 3, listOf("Standing calf raises")),
        TargetSpec("legs_seated_calves", "legs", "Seated calf raises", 3, listOf("Seated calf raises")),
        TargetSpec("legs_tibialis", "legs", "Tibialis raises", 3, listOf("Tibialis raises")),
        TargetSpec("legs_adduction", "legs", "Hip adduction", 2, listOf("Hip adduction")),

        TargetSpec("neck_extensions", "neck", "Neck extensions", 3, listOf("Neck extensions")),
        TargetSpec("neck_flexions", "neck", "Neck flexions", 3, listOf("Neck flexions")),
    )

    val categories: List<TargetCategory> = specs.groupBy { it.group }.flatMap { (_, targets) ->
        targets.mapIndexed { index, target ->
            TargetCategory(target.id, target.group, target.label, target.minimum, index, target.anchor, target.skill)
        }
    }

    val exercises: List<Exercise> = specs.flatMap { target ->
        target.alternatives.mapIndexed { index, name ->
            val measurement = when (name) {
                "Weighted pull-ups", "Weighted dips" -> "ADDED_WEIGHT_REPS"
                "Farmer carries" -> "WEIGHT_TIME"
                "Dragon flags", "Hanging leg raises" -> "REPS_ONLY"
                else -> target.measurement
            }
            Exercise("${target.id}_$index", target.id, name, measurement, index)
        }
    }
}
