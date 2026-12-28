package com.lydicrest.app

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.AnimatedVisibility

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.lydicrest.app.data.AppDatabase
import com.lydicrest.app.data.BodyweightRepository
import com.lydicrest.app.data.convertWeight
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

@Composable
fun BodyweightScreen(database: AppDatabase, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val defaultUnit = LocalDefaultWeightUnit.current
    val entries by remember(database) { database.dao().observeBodyweightEntries() }
        .collectAsState(initial = emptyList())
    val repository = remember(database) { BodyweightRepository(database.dao()) }
    val scope = LocalWriteScope.current
    var saving by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf("") }
    var input by rememberSaveable { mutableStateOf("") }
    var unit by rememberSaveable(defaultUnit) { mutableStateOf(defaultUnit) }
    var dateText by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val weight = input.toDoubleOrNull()
    val date = runCatching { LocalDate.parse(dateText) }.getOrNull()
        ?.takeIf { it.year >= 1971 && !it.isAfter(LocalDate.now()) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Heading("Bodyweight", "Measurements", onBack)
                entries.firstOrNull()?.let { latest ->
                    Panel {
                        Column(Modifier.padding(18.dp)) {
                            Caption("Latest entry")
                            Text("${latest.weightValue} ${latest.weightUnit}", style = MaterialTheme.typography.headlineLarge)
                            Text(Instant.ofEpochMilli(latest.recordedAtEpochMs).atZone(ZoneId.systemDefault())
                                .format(DateTimeFormatter.ofPattern("d MMM yyyy")), color = Mist)
                        }
                    }
                }
                Caption("New measurement")
                OutlinedTextField(
                    value = input,
                    supportingText = if (input.isNotBlank() && (weight == null || !weight.isFinite() || weight <= 0)) { { Text("Enter a weight above zero.") } } else null,
                    isError = input.isNotBlank() && (weight == null || !weight.isFinite() || weight <= 0),
                    onValueChange = { input = it.replace(',', '.') },
                    label = { Text("Bodyweight ($unit)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FluidTextButton(onClick = {
                    val nextUnit = if (unit == "kg") "lb" else "kg"
                    input.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }
                        ?.let { input = convertWeight(it, unit, nextUnit).toString() }
                    unit = nextUnit
                }) {
                    Text("Unit: $unit · tap to change")
                }
                OutlinedTextField(
                    value = dateText,
                    isError = date == null,
                    supportingText = if (date == null) { { Text("Use YYYY-MM-DD, from 1971 through today.") } } else null,
                    onValueChange = { dateText = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FluidButton(
                    onClick = {
                        if (saving) return@FluidButton
                        val value = weight ?: return@FluidButton
                        val selectedDate = date ?: return@FluidButton
                        val selectedUnit = unit
                        val epochMs = selectedDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        saving = true
                        scope.launch {
                            try {
                                repository.record(value, selectedUnit, epochMs)
                                if (input.toDoubleOrNull() == value && unit == selectedUnit) input = ""
                                feedback = "Saved $value $selectedUnit"
                            } finally { saving = false }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !saving && weight != null && weight.isFinite() && weight > 0 && date != null,
                ) { Text(if (saving) "Saving…" else "Log bodyweight") }
            }
        }
        if (feedback.isNotEmpty()) item { Text(feedback, color = Amber) }
        if (entries.isEmpty()) item { EmptyNote("No entries yet", "Log your first measurement above.") }
        else item { Caption("Measurement history") }
        items(entries, key = { it.id }) { entry ->
            var editing by remember(entry.id) { mutableStateOf(false) }
            var editText by remember(entry.id) { mutableStateOf(entry.weightValue.toString()) }
            var editUnit by remember(entry.id) { mutableStateOf(entry.weightUnit) }
            var editDateText by remember(entry.id) {
                mutableStateOf(Instant.ofEpochMilli(entry.recordedAtEpochMs).atZone(ZoneId.systemDefault()).toLocalDate().toString())
            }
            var confirmDelete by remember(entry.id) { mutableStateOf(false) }
            val editWeight = editText.toDoubleOrNull()
            val editDate = runCatching { LocalDate.parse(editDateText) }.getOrNull()
                ?.takeIf { it.year >= 1971 && !it.isAfter(LocalDate.now()) }
            LedgerRow(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${entry.weightValue} ${entry.weightUnit}", style = MaterialTheme.typography.titleMedium)
                    Text(DateTimeFormatter.ofPattern("d MMM yyyy").format(
                        Instant.ofEpochMilli(entry.recordedAtEpochMs).atZone(ZoneId.systemDefault()),
                    ))
                    FluidTextButton(onClick = {
                        editing = !editing
                        confirmDelete = false
                        editText = entry.weightValue.toString()
                        editUnit = entry.weightUnit
                        editDateText = Instant.ofEpochMilli(entry.recordedAtEpochMs).atZone(ZoneId.systemDefault()).toLocalDate().toString()
                    }) { Text(if (editing) "Cancel" else "Edit") }
                    AnimatedVisibility(editing) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editText,
                            isError = editWeight == null || !editWeight.isFinite() || editWeight <= 0,
                            onValueChange = { editText = it.replace(',', '.') },
                            label = { Text("Bodyweight ($editUnit)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        FluidTextButton(onClick = {
                            val nextUnit = if (editUnit == "kg") "lb" else "kg"
                            editText.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }
                                ?.let { editText = convertWeight(it, editUnit, nextUnit).toString() }
                            editUnit = nextUnit
                        }) { Text("Unit: $editUnit · tap to change") }
                        OutlinedTextField(
                            value = editDateText,
                            isError = editDate == null,
                            supportingText = if (editDate == null) { { Text("Use YYYY-MM-DD, from 1971 through today.") } } else null,
                            onValueChange = { editDateText = it },
                            label = { Text("Date (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        FluidButton(
                            onClick = {
                                val value = editWeight ?: return@FluidButton
                                val selectedDate = editDate ?: return@FluidButton
                                val selectedUnit = editUnit
                                val oldDate = Instant.ofEpochMilli(entry.recordedAtEpochMs).atZone(ZoneId.systemDefault()).toLocalDate()
                                val epochMs = if (selectedDate == oldDate) entry.recordedAtEpochMs else
                                    selectedDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                scope.launch { repository.update(entry, value, selectedUnit, epochMs); feedback = "Measurement updated" }
                                editing = false
                            },
                            enabled = editWeight != null && editWeight.isFinite() && editWeight > 0 && editDate != null,
                        ) { Text("Save") }
                        FluidTextButton(onClick = { confirmDelete = true }) { Text("Delete entry") }
                        if (confirmDelete) {
                            Text("Delete this bodyweight entry?")
                            FluidTextButton(onClick = {
                                scope.launch { repository.delete(entry); feedback = "Entry removed" }
                            }) { Text("Confirm delete") }
                            FluidTextButton(onClick = { confirmDelete = false }) { Text("Keep entry") }
                        }
                        }
                    }
                }
            }
        }
    }
}
