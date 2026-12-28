package com.lydicrest.app

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.HorizontalDivider

import android.content.pm.ApplicationInfo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.lydicrest.app.data.AppDatabase
import com.lydicrest.app.data.Exercise
import com.lydicrest.app.data.MuscleGroup
import com.lydicrest.app.data.TargetCategory
import com.lydicrest.app.data.WorkoutRepository
import com.lydicrest.app.data.DemoHistoryRepository
import com.lydicrest.app.data.bestSets
import com.lydicrest.app.data.description
import com.lydicrest.app.data.hasRequiredValues
import com.lydicrest.app.data.isPersonalRecord
import com.lydicrest.app.data.trainingWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

@Composable
fun WorkoutHistoryScreen(
    database: AppDatabase,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    embeddedInWorkout: Boolean = false,
    modifier: Modifier = Modifier,
    tabPosition: (() -> Float)? = null,
) {
    val context = LocalContext.current
    val isDebugBuild = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    val workouts by LocalTabData.current.history.collectAsState()
    val repository = remember(database) { WorkoutRepository(database) }
    val demoRepository = remember(database) { DemoHistoryRepository(database) }
    val scope = rememberCoroutineScope()
    var deleteId by remember { mutableStateOf<String?>(null) }
    var confirmRemoveSamples by remember { mutableStateOf(false) }
    var samplesOpen by rememberSaveable { mutableStateOf(false) }
    var sampleMessage by remember { mutableStateOf("") }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Heading(if (embeddedInWorkout) "Previous workouts" else "History", "${workouts.size} sessions")
                if (embeddedInWorkout) SessionTabs(previous = true, position = tabPosition, switch = onBack)
            }
        }
        if (isDebugBuild && !embeddedInWorkout) item {
            FluidTextButton({ samplesOpen = !samplesOpen }) { Text("Sample tools"); Chevron(samplesOpen) }
        }
        if (isDebugBuild && samplesOpen) item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FluidButton(onClick = {
                    scope.launch {
                        sampleMessage = try {
                            val added = demoRepository.addSamples()
                            if (added > 0) "Added $added sample workouts" else "Sample workouts are already present"
                        } catch (error: Exception) {
                            "Could not add samples: ${error.localizedMessage ?: "Unknown error"}"
                        }
                    }
                }) { Text("Add sample workouts") }
                if (workouts.any { DemoHistoryRepository.isSample(it.id) }) {
                    FluidTextButton(onClick = { confirmRemoveSamples = true }) { Text("Remove sample workouts") }
                }
                Text("Samples affect progress until removed.", style = MaterialTheme.typography.bodySmall)
                if (sampleMessage.isNotEmpty()) Text(sampleMessage, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (workouts.isEmpty()) item { EmptyNote("Your training log is empty", "Finish a workout to see its sets, duration and records.") }
        items(workouts, key = { it.id }) { workout ->
            LedgerRow(modifier = Modifier.fillMaxWidth().clickable { onOpen(workout.id) }) {
                Column(modifier = Modifier.padding(vertical = 12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(dateLabel(workout.startedAtEpochMs), Modifier.weight(1f).padding(end = 8.dp), style = MaterialTheme.typography.titleMedium)
                        Text(formatDuration(workout.elapsedBeforeRunMs), color = Latte)
                    }
                    if (DemoHistoryRepository.isSample(workout.id)) Text("Sample workout",
                        color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text("View summary  →", Modifier.weight(1f), color = Mist, style = MaterialTheme.typography.bodySmall)
                        FluidTextButton(onClick = { deleteId = workout.id }) {
                            Text("Delete workout", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
    if (deleteId != null) ConfirmDeleteWorkoutDialog(
        onDismiss = { deleteId = null },
        onConfirm = {
            deleteId?.let { id ->
                deleteId = null
                scope.launch { repository.deleteFinishedWorkout(id) }
            }
        },
    )
    if (confirmRemoveSamples) AlertDialog(
        onDismissRequest = { confirmRemoveSamples = false },
        title = { Text("Remove sample workouts?") },
        text = { Text("This removes all labeled sample workouts and their sets. Your other workouts stay in history.") },
        confirmButton = { FluidTextButton(onClick = {
            confirmRemoveSamples = false
            scope.launch { sampleMessage = "Removed ${demoRepository.removeSamples()} sample workouts" }
        }) { Text("Remove samples") } },
        dismissButton = { FluidTextButton(onClick = { confirmRemoveSamples = false }) { Text("Keep samples") } },
    )
}

@Composable
fun WorkoutDetailScreen(
    workoutId: String,
    database: AppDatabase,
    groups: List<MuscleGroup>,
    categories: List<TargetCategory>,
    catalogExercises: List<Exercise>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dao = database.dao()
    val workout by remember(workoutId) { dao.observeWorkout(workoutId) }.collectAsState(initial = null)
    val workoutGroups by remember(workoutId) { dao.observeWorkoutGroups(workoutId) }
        .collectAsState(initial = emptyList())
    val exercises by remember(workoutId) { dao.observeWorkoutExercises(workoutId) }
        .collectAsState(initial = emptyList())
    val sets by remember(workoutId) { dao.observeLoggedSets(workoutId) }
        .collectAsState(initial = emptyList())
    val performance by remember(database, workoutId) { dao.observeRecordHistory(workoutId) }.collectAsState(initial = emptyList())
    val priorByExercise = remember(performance) { performance.groupBy { it.exerciseId } }
    val setsByExercise = remember(sets) { sets.groupBy { it.workoutExerciseId } }
    val repository = remember(database) { WorkoutRepository(database) }
    val scope = rememberCoroutineScope()
    var editing by rememberSaveable(workoutId) { mutableStateOf(false) }
    var confirmDelete by remember(workoutId) { mutableStateOf(false) }
    BackHandler(enabled = editing) { editing = false }
    val week = workout?.let { trainingWeek(Instant.ofEpochMilli(it.startedAtEpochMs), ZoneId.systemDefault()) }
    val weeklyCounts by remember(database, week) {
        dao.observeWeeklyCategoryCounts(week?.startEpochMs ?: 0, week?.endEpochMs ?: 0)
    }.collectAsState(initial = emptyList())
    val beforeEnd = workout?.startedAtEpochMs ?: 0
    val afterEnd = minOf((workout?.finishedAtEpochMs ?: 0) + 1, week?.endEpochMs ?: 0)
    val beforeCounts by remember(database, week, beforeEnd) {
        dao.observeWeeklyCategoryCounts(week?.startEpochMs ?: 0, beforeEnd)
    }.collectAsState(initial = emptyList())
    val afterCounts by remember(database, week, afterEnd) {
        dao.observeWeeklyCategoryCounts(week?.startEpochMs ?: 0, afterEnd)
    }.collectAsState(initial = emptyList())
    val beforeByCategory = beforeCounts.associate { it.categoryId to it.completedSets }
    val afterByCategory = afterCounts.associate { it.categoryId to it.completedSets }

    if (editing && workout != null) {
        ActiveWorkoutScreen(
            workout = workout!!,
            database = database,
            repository = repository,
            groups = groups,
            categories = categories,
            exercises = catalogExercises,
            weeklyCounts = weeklyCounts.associate { it.categoryId to it.completedSets },
            onFinished = { editing = false },
            editingCompleted = true,
            modifier = modifier,
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Heading("Workout summary", "Session details", onBack)
                HorizontalDivider()
                FluidOutlinedButton(onClick = { editing = true }, enabled = workout != null) { Text("Edit workout") }
                FluidTextButton(onClick = { confirmDelete = true }, enabled = workout?.finishedAtEpochMs != null) {
                    Text("Delete workout", color = MaterialTheme.colorScheme.error)
                }
                workout?.let {
                    Text(dateLabel(it.startedAtEpochMs), style = MaterialTheme.typography.titleMedium)
                    if (DemoHistoryRepository.isSample(it.id)) Text("Sample workout",
                        color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                    Text("${sets.count { set -> set.hasRequiredValues() }} completed sets · ${formatDuration(it.elapsedBeforeRunMs)}")
                    Text(workoutGroups.mapNotNull { selected ->
                        groups.firstOrNull { group -> group.id == selected.muscleGroupId }?.name
                    }.joinToString(" · "))
                    workoutGroups.forEach { selected ->
                        val group = groups.firstOrNull { it.id == selected.muscleGroupId } ?: return@forEach
                        val targets = categories.filter { it.muscleGroupId == group.id }
                        val minimum = targets.sumOf { it.weeklyMinimum }
                        val before = targets.sumOf { beforeByCategory[it.id] ?: 0 }
                        val after = targets.sumOf { afterByCategory[it.id] ?: 0 }
                        Text("${group.name}: $before/$minimum → $after/$minimum weekly sets")
                    }
                    val records = exercises.groupBy { it.exerciseIdSnapshot }.flatMap { (sourceId, sameExercise) ->
                        val currentSets = sameExercise.flatMap { setsByExercise[it.id].orEmpty() }
                        val priorSets = priorByExercise[sourceId].orEmpty().map { entry -> entry.set }
                        bestSets(currentSets).filter { set -> isPersonalRecord(set, priorSets) }
                            .map { set -> "${sameExercise.first().exerciseNameSnapshot}: ${set.description()}" }
                    }
                    if (records.isNotEmpty()) {
                        Caption("Personal records")
                        records.forEach { Text(it) }
                    }
                }
            }
        }
        items(exercises, key = { it.id }) { exercise ->
            LedgerRow(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(exercise.exerciseNameSnapshot, color = Amber, style = MaterialTheme.typography.titleMedium)
                    val exerciseSets = setsByExercise[exercise.id].orEmpty()
                    if (exerciseSets.isEmpty()) Text("No sets logged")
                    exerciseSets.forEachIndexed { index, set ->
                        Text("${index + 1}. ${if (set.hasRequiredValues()) set.description() else "Incomplete draft"}")
                    }
                }
            }
        }
    }
    if (confirmDelete) ConfirmDeleteWorkoutDialog(
        onDismiss = { confirmDelete = false },
        onConfirm = {
            confirmDelete = false
            scope.launch {
                if (repository.deleteFinishedWorkout(workoutId)) onBack()
            }
        },
    )
}

@Composable
private fun ConfirmDeleteWorkoutDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete this workout?") },
        text = { Text("This permanently removes its exercises and sets. Weekly progress and records will update.") },
        confirmButton = { FluidTextButton(onClick = onConfirm) { Text("Delete workout", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { FluidTextButton(onClick = onDismiss) { Text("Keep workout") } },
    )
}

private val historyDate = DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm")
private fun dateLabel(epochMs: Long): String = historyDate
    .format(Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()))
