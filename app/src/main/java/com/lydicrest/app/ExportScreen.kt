package com.lydicrest.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
        restoreUri = uri
    }

    Column(modifier = modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
        AlertDialog(
            onDismissRequest = { restoreUri = null },
            title = { Text("Replace all local data?") },
            text = { Text("This restore replaces the current workouts, exercise library, and bodyweight history with the selected backup. Make a backup of current data first if you need it.") },
            confirmButton = {
                TextButton(onClick = {
                    restoreUri = null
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
            dismissButton = { TextButton(onClick = { restoreUri = null }) { Text("Cancel") } },
        )
    }
}
