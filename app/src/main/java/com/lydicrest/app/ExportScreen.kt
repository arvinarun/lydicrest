package com.lydicrest.app

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.activity.compose.BackHandler
import com.lydicrest.app.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.*
import java.time.format.DateTimeFormatter

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.CancellationException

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
    Column(modifier.fillMaxSize()) {
        Top({ if (busy) confirmLeave=true else onBack() })
        Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(pagePadding)) {
            if (busy || message.isNotBlank()) Panel(Modifier.semantics { liveRegion=LiveRegionMode.Polite }) {
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth(),color=Blue,trackColor=Track)
                Text(message,color=if(failed) Danger else Ink)
            }
            Heading("Data & backup","Local storage")
            Copy("Full backups include workouts, bodyweight, library and settings. Files are unencrypted. Keep them somewhere private.")
            ActionRow("Create full backup",!busy) { backupLauncher.launch("lydicrest-full-backup.json") }
            ActionRow("Restore backup",!busy) { restoreLauncher.launch(arrayOf("application/json","text/plain")) }
            Section("Analysis only")
            Copy("Excel includes Workouts, Sets, Bodyweight and Targets. Spreadsheets cannot restore data.")
            ActionRow("Excel workbook",!busy) { xlsxLauncher.launch("lydicrest-history.xlsx") }
            ActionRow("Workouts CSV",!busy) { workoutsLauncher.launch("lydicrest-workouts.csv") }
            ActionRow("Bodyweight CSV",!busy) { bodyweightLauncher.launch("lydicrest-bodyweight.csv") }
        }
    }
    if (busy && confirmLeave) Confirm("Leave during transfer?",
        "Leaving can interrupt the transfer. An unfinished export may be incomplete.","Leave","Stay",
        { confirmLeave=false },onBack)
    preview?.let { snapshot ->
        val summary=snapshot.summary
        Confirm("Replace all local data?",buildString {
            append("${summary.workouts} workouts, ${summary.completedSets} completed sets, ${summary.bodyweightEntries} bodyweight entries, ${summary.exercises} exercises and ${summary.challenges} challenges.")
            if (summary.hasActiveWorkout) append(" The backup includes a paused active workout.")
            append(" This replaces all current workouts, library, challenges, settings and bodyweight history. Back up your current data first.")
        },"Replace data",dismiss={preview=null}) {
                    preview = null
                    transfer("Restoring backup…", "Restore failed") {
                        backup.restoreReplacingAll(snapshot)
                        "Backup restored"
                    }
        }
    }
}
