package com.lydicrest.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var unit by remember(defaultUnit) { mutableStateOf(defaultUnit) }
    var dateText by remember { mutableStateOf(LocalDate.now().toString()) }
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
                Text("Bodyweight", style = MaterialTheme.typography.headlineMedium)
                TextButton(onClick = onBack) { Text("Back") }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("Bodyweight ($unit)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = {
                    val nextUnit = if (unit == "kg") "lb" else "kg"
                    input.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }
                        ?.let { input = convertWeight(it, unit, nextUnit).toString() }
                    unit = nextUnit
                }) {
                    Text("Unit: $unit · tap to change")
                }
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        val value = weight ?: return@Button
                        val selectedDate = date ?: return@Button
                        val selectedUnit = unit
                        val epochMs = selectedDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        scope.launch { repository.record(value, selectedUnit, epochMs) }
                        input = ""
                    },
                    enabled = weight != null && weight.isFinite() && weight > 0 && date != null,
                ) { Text("Log bodyweight") }
            }
        }
        if (entries.isEmpty()) item { Text("No bodyweight entries yet.") }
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
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${entry.weightValue} ${entry.weightUnit}", style = MaterialTheme.typography.titleMedium)
                    Text(DateTimeFormatter.ofPattern("d MMM yyyy").format(
                        Instant.ofEpochMilli(entry.recordedAtEpochMs).atZone(ZoneId.systemDefault()),
                    ))
                    TextButton(onClick = {
                        editing = !editing
                        confirmDelete = false
                        editText = entry.weightValue.toString()
                        editUnit = entry.weightUnit
                        editDateText = Instant.ofEpochMilli(entry.recordedAtEpochMs).atZone(ZoneId.systemDefault()).toLocalDate().toString()
                    }) { Text(if (editing) "Cancel" else "Edit") }
                    if (editing) {
                        OutlinedTextField(
                            value = editText,
                            onValueChange = { editText = it },
                            label = { Text("Bodyweight ($editUnit)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        TextButton(onClick = {
                            val nextUnit = if (editUnit == "kg") "lb" else "kg"
                            editText.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }
                                ?.let { editText = convertWeight(it, editUnit, nextUnit).toString() }
                            editUnit = nextUnit
                        }) { Text("Unit: $editUnit · tap to change") }
                        OutlinedTextField(
                            value = editDateText,
                            onValueChange = { editDateText = it },
                            label = { Text("Date (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = {
                                val value = editWeight ?: return@Button
                                val selectedDate = editDate ?: return@Button
                                val selectedUnit = editUnit
                                val oldDate = Instant.ofEpochMilli(entry.recordedAtEpochMs).atZone(ZoneId.systemDefault()).toLocalDate()
                                val epochMs = if (selectedDate == oldDate) entry.recordedAtEpochMs else
                                    selectedDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                scope.launch { repository.update(entry, value, selectedUnit, epochMs) }
                                editing = false
                            },
                            enabled = editWeight != null && editWeight.isFinite() && editWeight > 0 && editDate != null,
                        ) { Text("Save") }
                        TextButton(onClick = { confirmDelete = true }) { Text("Delete entry") }
                        if (confirmDelete) {
                            Text("Delete this bodyweight entry?")
                            TextButton(onClick = {
                                scope.launch { repository.delete(entry) }
                            }) { Text("Confirm delete") }
                            TextButton(onClick = { confirmDelete = false }) { Text("Keep entry") }
                        }
                    }
                }
            }
        }
    }
}
