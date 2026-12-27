package com.lydicrest.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import com.lydicrest.app.data.LoggedSet
import com.lydicrest.app.data.WorkoutRepository
import com.lydicrest.app.data.convertWeight
import kotlinx.coroutines.launch

internal val measurementTypes = listOf(
    "WEIGHT_REPS" to "Weight + reps",
    "ADDED_WEIGHT_REPS" to "Added weight + reps",
    "WEIGHT_TIME" to "Weight + time",
    "PIN_REPS" to "Pin / level + reps",
    "PIN_TIME" to "Pin / level + time",
    "REPS_ONLY" to "Reps only",
    "TIME_ONLY" to "Time only",
)

@Composable
fun SetEditor(number: Int, set: LoggedSet, repository: WorkoutRepository) {
    val scope = rememberCoroutineScope()
    val defaultUnit = LocalDefaultWeightUnit.current
    var type by remember(set.id) { mutableStateOf(set.measurementType) }
    var expanded by remember(set.id) { mutableStateOf(false) }
    var weightText by remember(set.id) { mutableStateOf(set.weightValue?.toString() ?: "") }
    var weightUnit by remember(set.id, defaultUnit) { mutableStateOf(set.weightUnit ?: defaultUnit) }
    var repsText by remember(set.id) { mutableStateOf(set.reps?.toString() ?: "") }
    var durationText by remember(set.id) { mutableStateOf(set.durationSeconds?.toString() ?: "") }
    var machineLabel by remember(set.id) { mutableStateOf(set.machineLabel ?: "Pin") }
    var machineValue by remember(set.id) { mutableStateOf(set.machineValue ?: "") }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Set $number", style = MaterialTheme.typography.titleSmall)
            TextButton(onClick = { scope.launch { repository.removeSet(set) } }) { Text("Remove") }
        }
        TextButton(onClick = { expanded = true }) {
            Text(measurementTypes.firstOrNull { it.first == type }?.second ?: "Choose measurement")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            measurementTypes.forEach { (code, label) ->
                DropdownMenuItem(text = { Text(label) }, onClick = {
                    expanded = false
                    if (type != code) {
                        type = code
                        weightText = ""
                        repsText = ""
                        durationText = ""
                        machineLabel = "Pin"
                        machineValue = ""
                        scope.launch { repository.changeSetType(set.id, code) }
                    }
                })
            }
        }

        if (type == "WEIGHT_REPS" || type == "ADDED_WEIGHT_REPS" || type == "WEIGHT_TIME") {
            TextButton(onClick = {
                val nextUnit = if (weightUnit == "kg") "lb" else "kg"
                weightText.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }
                    ?.let { weightText = convertWeight(it, weightUnit, nextUnit).toString() }
                weightUnit = nextUnit
                val validWeight = weightText.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }
                scope.launch { repository.updateSetWeight(set.id, validWeight, nextUnit) }
            }) { Text("Unit: $weightUnit · tap to change") }
            OutlinedTextField(
                value = weightText,
                onValueChange = { text ->
                    weightText = text
                    val parsed = text.toDoubleOrNull()
                    if (text.isBlank() || (parsed != null && parsed.isFinite() && parsed >= 0)) {
                        val selectedUnit = weightUnit
                        scope.launch { repository.updateSetWeight(set.id, parsed, selectedUnit) }
                    }
                },
                label = { Text(if (type == "ADDED_WEIGHT_REPS") "Additional weight ($weightUnit)" else "Weight ($weightUnit)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (type == "PIN_REPS" || type == "PIN_TIME") {
            OutlinedTextField(
                value = machineLabel,
                onValueChange = { text ->
                    machineLabel = text
                    scope.launch { repository.updateSetMachine(set.id, text.takeIf { it.isNotBlank() }, machineValue.takeIf { it.isNotBlank() }) }
                },
                label = { Text("Load label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = machineValue,
                onValueChange = { text ->
                    machineValue = text
                    scope.launch { repository.updateSetMachine(set.id, machineLabel.takeIf { it.isNotBlank() }, text.takeIf { it.isNotBlank() }) }
                },
                label = { Text("Pin / level value") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (type == "WEIGHT_REPS" || type == "ADDED_WEIGHT_REPS" || type == "PIN_REPS" || type == "REPS_ONLY") {
            OutlinedTextField(
                value = repsText,
                onValueChange = { text ->
                    repsText = text
                    if (text.isBlank() || text.toIntOrNull() != null) {
                        scope.launch { repository.updateSetReps(set.id, text.toIntOrNull()) }
                    }
                },
                label = { Text("Reps") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (type == "WEIGHT_TIME" || type == "PIN_TIME" || type == "TIME_ONLY") {
            OutlinedTextField(
                value = durationText,
                onValueChange = { text ->
                    durationText = text
                    if (text.isBlank() || text.toIntOrNull() != null) {
                        scope.launch { repository.updateSetDuration(set.id, text.toIntOrNull()) }
                    }
                },
                label = { Text("Seconds") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
