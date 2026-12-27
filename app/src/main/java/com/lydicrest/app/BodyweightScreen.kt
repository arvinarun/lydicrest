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
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

@Composable
fun BodyweightScreen(database: AppDatabase, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val entries by remember(database) { database.dao().observeBodyweightEntries() }
        .collectAsState(initial = emptyList())
    val repository = remember(database) { BodyweightRepository(database.dao()) }
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("kg") }
    val weight = input.toDoubleOrNull()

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
                Button(
                    onClick = {
                        val value = weight ?: return@Button
                        scope.launch { repository.record(value, unit) }
                        input = ""
                    },
                    enabled = weight != null && weight.isFinite() && weight > 0,
                ) { Text("Log bodyweight") }
            }
        }
        if (entries.isEmpty()) item { Text("No bodyweight entries yet.") }
        items(entries, key = { it.id }) { entry ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("${entry.weightValue} ${entry.weightUnit}", style = MaterialTheme.typography.titleMedium)
                    Text(DateTimeFormatter.ofPattern("d MMM yyyy").format(
                        Instant.ofEpochMilli(entry.recordedAtEpochMs).atZone(ZoneId.systemDefault()),
                    ))
                }
            }
        }
    }
}
