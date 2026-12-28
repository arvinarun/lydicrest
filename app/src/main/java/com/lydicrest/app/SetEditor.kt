package com.lydicrest.app

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.Box

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
    val scope = LocalWriteScope.current
    val defaultUnit = LocalDefaultWeightUnit.current
    var type by remember(set.id) { mutableStateOf(set.measurementType) }
    var expanded by remember(set.id) { mutableStateOf(false) }
    var weightText by remember(set.id) { mutableStateOf(set.weightValue?.toString() ?: "") }
    var weightUnit by remember(set.id, defaultUnit) { mutableStateOf(set.weightUnit ?: defaultUnit) }
    var repsText by remember(set.id) { mutableStateOf(set.reps?.toString() ?: "") }
    var durationText by remember(set.id) { mutableStateOf(set.durationSeconds?.toString() ?: "") }
    var machineLabel by remember(set.id) { mutableStateOf(set.machineLabel ?: "Pin") }
    var machineValue by remember(set.id) { mutableStateOf(set.machineValue ?: "") }

    var pending by remember(set.id) { mutableStateOf<String?>(null) }
    fun switchFormat(code: String) {
        type = code
        weightText = ""
        weightUnit = defaultUnit
        repsText = ""
        durationText = ""
        machineLabel = "Pin"
        machineValue = ""
        scope.launch { repository.changeSetType(set.id, code) }
    }
    pending?.let { action ->
        val remove = action == "remove"
        AlertDialog(onDismissRequest = { pending = null },
            title = { Text(if (remove) "Remove set $number?" else "Change set format?") },
            text = { Text("This clears the values for set $number.") },
            confirmButton = { FluidTextButton({
                pending = null
                if (remove) scope.launch { repository.removeSet(set) } else switchFormat(action)
            }) { Text(if (remove) "Remove" else "Change format", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { FluidTextButton({ pending = null }) { Text("Cancel") } })
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Caption("Set $number" + if (set.completedAtEpochMs > 0) "  ·  Saved" else "  ·  Draft")
            FluidTextButton(onClick = { pending = "remove" }) { Text("Remove") }
        }
        Box {
        FluidTextButton(onClick = { expanded = true }) {
            Text(measurementTypes.firstOrNull { it.first == type }?.second ?: "Choose measurement")
            Chevron(expanded)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            measurementTypes.forEach { (code, label) ->
                DropdownMenuItem(text = { Text(if (code == type) "✓  $label" else label) }, onClick = {
                    expanded = false
                    if (type != code) {
                        if (listOf(weightText, repsText, durationText, machineValue).any { it.isNotBlank() })
                            pending = code
                        else switchFormat(code)
                    }
                })
            }
        }
        }

        if (type == "WEIGHT_REPS" || type == "ADDED_WEIGHT_REPS" || type == "WEIGHT_TIME") {
            FluidTextButton(onClick = {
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
                    val parsed = text.replace(',', '.').toDoubleOrNull()
                    if (text.isBlank() || (parsed != null && parsed.isFinite() && parsed >= 0)) {
                        weightText = text.replace(',', '.')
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
                isError = repsText.toIntOrNull() == 0,
                supportingText = if (repsText.toIntOrNull() == 0) { { Text("Enter at least one rep") } } else null,
                onValueChange = { text ->
                    if (text.isEmpty() || (text.toIntOrNull() ?: -1) >= 0) {
                        repsText = text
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
                isError = durationText.toIntOrNull() == 0,
                supportingText = if (durationText.toIntOrNull() == 0) { { Text("Enter at least one second") } } else null,
                onValueChange = { text ->
                    if (text.isEmpty() || (text.toIntOrNull() ?: -1) >= 0) {
                        durationText = text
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
