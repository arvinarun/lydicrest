package com.lydicrest.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import android.net.Uri
import androidx.compose.ui.unit.dp
import com.lydicrest.app.data.AppDatabase
import com.lydicrest.app.data.CsvExporter
import com.lydicrest.app.data.BackupRepository
import com.lydicrest.app.data.BackupSummary
import com.lydicrest.app.data.XlsxExporter
import kotlinx.coroutines.launch

@Composable
fun ExportScreen(database: AppDatabase, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val exporter = remember(database, context) { CsvExporter(database, context.contentResolver) }
    val backup = remember(database, context) { BackupRepository(database, context.contentResolver) }
    val xlsx = remember(database, context) { XlsxExporter(database, context.contentResolver) }
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf("") }
    var restoreUri by remember { mutableStateOf<Uri?>(null) }
    var restoreSummary by remember { mutableStateOf<BackupSummary?>(null) }
    val workoutsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) scope.launch {
            message = "Exporting workouts…"
            message = try {
                exporter.writeWorkouts(uri)
                "Workout CSV saved"
            } catch (error: Exception) {
                "Export failed: ${error.localizedMessage ?: "Unknown error"}"
            }
        }
    }
    val bodyweightLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) scope.launch {
            message = "Exporting bodyweight…"
            message = try {
                exporter.writeBodyweight(uri)
                "Bodyweight CSV saved"
            } catch (error: Exception) {
                "Export failed: ${error.localizedMessage ?: "Unknown error"}"
            }
        }
    }
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            message = "Creating backup…"
            message = try {
                backup.write(uri)
                "Full backup saved"
            } catch (error: Exception) {
                "Backup failed: ${error.localizedMessage ?: "Unknown error"}"
            }
        }
    }
    val xlsxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    ) { uri ->
        if (uri != null) scope.launch {
            message = "Exporting workbook…"
            message = try {
                xlsx.write(uri)
                "Excel workbook saved"
            } catch (error: Exception) {
                "Export failed: ${error.localizedMessage ?: "Unknown error"}"
            }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            message = "Checking backup…"
            try {
                val summary = backup.inspect(uri)
                restoreSummary = summary
                restoreUri = uri
                message = ""
            } catch (error: Exception) {
                restoreSummary = null
                restoreUri = null
                message = "Invalid backup: ${error.localizedMessage ?: "Could not read file"}"
            }
        }
    }

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Data & backup", style = MaterialTheme.typography.headlineMedium)
        TextButton(onClick = onBack) { Text("Back") }
        Button(onClick = { workoutsLauncher.launch("lydicrest-workouts.csv") }) { Text("Export workouts CSV") }
        Button(onClick = { bodyweightLauncher.launch("lydicrest-bodyweight.csv") }) { Text("Export bodyweight CSV") }
        Button(onClick = { xlsxLauncher.launch("lydicrest-history.xlsx") }) { Text("Export Excel workbook") }
        Button(onClick = { backupLauncher.launch("lydicrest-full-backup.json") }) { Text("Create full backup") }
        Button(onClick = { restoreLauncher.launch(arrayOf("application/json", "text/plain")) }) { Text("Restore backup") }
        if (message.isNotEmpty()) Text(message)
    }

    restoreUri?.let { selectedUri ->
        val summary = restoreSummary ?: return@let
        AlertDialog(
            onDismissRequest = { restoreUri = null; restoreSummary = null },
            title = { Text("Replace all local data?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Selected backup: ${summary.workouts} workouts, ${summary.completedSets} completed sets, ${summary.bodyweightEntries} bodyweight entries, and ${summary.exercises} exercises.")
                    if (summary.hasActiveWorkout) Text("The backup includes a paused active workout.")
                    Text("Restoring replaces all current workouts, exercise library entries, and bodyweight history. Create a backup of current data first if you need it.")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    restoreUri = null
                    restoreSummary = null
                    scope.launch {
                        message = "Restoring backup…"
                        message = try {
                            backup.restoreReplacingAll(selectedUri)
                            "Backup restored"
                        } catch (error: Exception) {
                            "Restore failed: ${error.localizedMessage ?: "Invalid backup"}"
                        }
                    }
                }) { Text("Replace data") }
            },
            dismissButton = { TextButton(onClick = { restoreUri = null; restoreSummary = null }) { Text("Cancel") } },
        )
    }
}
