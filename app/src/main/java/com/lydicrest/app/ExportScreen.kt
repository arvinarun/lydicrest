package com.lydicrest.app

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.BackHandler
import androidx.compose.ui.semantics.*
import kotlinx.coroutines.CancellationException
import androidx.compose.ui.unit.dp
import com.lydicrest.app.data.AppDatabase
import com.lydicrest.app.data.CsvExporter
import com.lydicrest.app.data.BackupRepository
import com.lydicrest.app.data.BackupPreview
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
    var preview by remember { mutableStateOf<BackupPreview?>(null) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()
    var confirmLeave by remember { mutableStateOf(false) }
    BackHandler(busy) { confirmLeave = true }

    fun transfer(status: String, failure: String, operation: suspend () -> String) {
        if (busy) return
        busy = true
        failed = false
        message = status
        scope.launch {
            try {
                launch { scroll.scrollTo(0) }
                message = operation()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                failed = true
                message = "$failure. ${error.localizedMessage ?: "Check file access and try again."}"
            } finally {
                busy = false
                confirmLeave = false
            }
        }
    }

    val workoutsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) transfer("Exporting workouts…", "Export failed") {
            exporter.writeWorkouts(uri)
            "Workout CSV saved"
        }
    }
    val bodyweightLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) transfer("Exporting bodyweight…", "Export failed") {
            exporter.writeBodyweight(uri)
            "Bodyweight CSV saved"
        }
    }
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) transfer("Creating backup…", "Backup failed") {
            backup.write(uri)
            "Full backup saved"
        }
    }
    val xlsxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    ) { uri ->
        if (uri != null) transfer("Exporting workbook…", "Export failed") {
            xlsx.write(uri)
            "Excel workbook saved"
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) transfer("Checking backup…", "Could not open backup") {
            preview = backup.inspect(uri)
            ""
        }
    }

    Column(modifier = modifier.fillMaxSize().verticalScroll(scroll).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Heading("Data & backup", "Storage", { if (busy) confirmLeave = true else onBack() })
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (message.isNotBlank()) Text(message, color = if (failed) MaterialTheme.colorScheme.error else Amber,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        LedgerRow {
            Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Caption("Full backup")
                Text("Save workouts, bodyweight, settings and your library in one unencrypted JSON file. Choose a private location.")
                FluidButton({ backupLauncher.launch("lydicrest-full-backup.json") }, Modifier.fillMaxWidth(),
                    enabled = !busy) { Text("Create full backup") }
                FluidOutlinedButton({ restoreLauncher.launch(arrayOf("application/json", "text/plain")) },
                    Modifier.fillMaxWidth(), enabled = !busy) { Text("Restore backup") }
            }
        }
        LedgerRow {
            Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Caption("Spreadsheets")
                Text("For analysis only. Use a full backup to restore the app.", color = Mist)
                FluidOutlinedButton({ xlsxLauncher.launch("lydicrest-history.xlsx") }, Modifier.fillMaxWidth(),
                    enabled = !busy) { Text("Excel workbook") }
                FluidTextButton({ workoutsLauncher.launch("lydicrest-workouts.csv") }, enabled = !busy) { Text("Workouts · CSV") }
                FluidTextButton({ bodyweightLauncher.launch("lydicrest-bodyweight.csv") }, enabled = !busy) { Text("Bodyweight · CSV") }
            }
        }
    }

    if (busy && confirmLeave) AlertDialog(
        onDismissRequest = { confirmLeave = false },
        title = { Text("Leave during transfer?") },
        text = { Text("Leaving can interrupt the transfer. An unfinished export may be incomplete.") },
        confirmButton = { FluidTextButton(onBack) { Text("Leave") } },
        dismissButton = { FluidTextButton({ confirmLeave = false }) { Text("Stay") } },
    )
    preview?.let { snapshot ->
        val summary = snapshot.summary
        AlertDialog(
            onDismissRequest = { preview = null },
            title = { Text("Replace all local data?") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Selected backup: ${summary.workouts} workouts, ${summary.completedSets} completed sets, ${summary.bodyweightEntries} bodyweight entries, and ${summary.exercises} exercises.")
                    if (summary.hasActiveWorkout) Text("The backup includes a paused active workout.")
                    Text("Restoring replaces all current workouts, exercise library entries, and bodyweight history. Create a backup of current data first if you need it.")
                }
            },
            confirmButton = {
                FluidTextButton(onClick = {
                    preview = null
                    transfer("Restoring backup…", "Restore failed") {
                        backup.restoreReplacingAll(snapshot)
                        "Backup restored"
                    }
                }) { Text("Replace data") }
            },
            dismissButton = { FluidTextButton(onClick = { preview = null }) { Text("Cancel") } },
        )
    }
}
