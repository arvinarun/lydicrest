package com.lydicrest.app.data

import java.util.Locale

/** A record is compared only within a compatible measurement and unit/load label. */
fun LoggedSet.recordKey(): String = when (measurementType) {
    "WEIGHT_REPS", "ADDED_WEIGHT_REPS", "WEIGHT_TIME" -> "$measurementType:${weightUnit ?: "kg"}"
    "PIN_REPS", "PIN_TIME" -> "$measurementType:${machineLabel.orEmpty().trim().lowercase(Locale.ROOT)}:${machineValue.orEmpty().trim()}"
    else -> measurementType
}

fun LoggedSet.isBetterThan(other: LoggedSet): Boolean {
    if (recordKey() != other.recordKey()) return false
    return when (measurementType) {
        "WEIGHT_REPS", "ADDED_WEIGHT_REPS" ->
            compareValuesBy(this, other, { it.weightValue ?: 0.0 }, { it.reps ?: 0 }) > 0
        "WEIGHT_TIME" ->
            compareValuesBy(this, other, { it.weightValue ?: 0.0 }, { it.durationSeconds ?: 0 }) > 0
        "PIN_REPS", "REPS_ONLY" -> (reps ?: 0) > (other.reps ?: 0)
        "PIN_TIME", "TIME_ONLY" -> (durationSeconds ?: 0) > (other.durationSeconds ?: 0)
        else -> false
    }
}

fun bestSets(sets: List<LoggedSet>): List<LoggedSet> = sets.filter { it.hasRequiredValues() }
    .groupBy { it.recordKey() }
    .values.map { comparable -> comparable.reduce { best, candidate ->
        if (candidate.isBetterThan(best)) candidate else best
    } }

fun isPersonalRecord(candidate: LoggedSet, earlierSets: List<LoggedSet>): Boolean {
    if (!candidate.hasRequiredValues()) return false
    val earlierBest = bestSets(earlierSets).firstOrNull { it.recordKey() == candidate.recordKey() }
    return earlierBest == null || candidate.isBetterThan(earlierBest)
}
