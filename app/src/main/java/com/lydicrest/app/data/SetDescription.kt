package com.lydicrest.app.data

fun LoggedSet.description(): String = when (measurementType) {
    "WEIGHT_REPS" -> "${weightValue?.display()} ${weightUnit ?: "kg"} × $reps"
    "ADDED_WEIGHT_REPS" -> "+${weightValue?.display()} ${weightUnit ?: "kg"} × $reps"
    "WEIGHT_TIME" -> "${weightValue?.display()} ${weightUnit ?: "kg"} × ${durationSeconds}s"
    "PIN_REPS" -> "${machineLabel ?: "Pin"} $machineValue × $reps"
    "PIN_TIME" -> "${machineLabel ?: "Pin"} $machineValue × ${durationSeconds}s"
    "REPS_ONLY" -> "$reps reps"
    "TIME_ONLY" -> "${durationSeconds}s"
    else -> "Recorded set"
}

private fun Double.display(): String = if (this % 1.0 == 0.0) toInt().toString() else toString()
