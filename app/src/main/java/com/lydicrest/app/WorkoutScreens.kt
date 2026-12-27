package com.lydicrest.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lydicrest.app.data.AppDatabase
import com.lydicrest.app.data.Exercise
import com.lydicrest.app.data.LoggedSet
import com.lydicrest.app.data.MuscleGroup
import com.lydicrest.app.data.TargetCategory
import com.lydicrest.app.data.Workout
import com.lydicrest.app.data.WorkoutExercise
import com.lydicrest.app.data.WorkoutRepository
import com.lydicrest.app.data.description
import com.lydicrest.app.data.elapsedAt
import com.lydicrest.app.data.hasRequiredValues
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GroupSelectionScreen(
    groups: List<MuscleGroup>,
    categories: List<TargetCategory>,
    weeklyCounts: Map<String, Int>,
    onBack: () -> Unit,
    onStart: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = remember { mutableStateListOf<String>() }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Choose muscle groups", style = MaterialTheme.typography.headlineMedium)
                Text("Tap in the order you want to train them.")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onBack) { Text("Back") }
                    Button(onClick = { onStart(selected.toList()) }, enabled = selected.isNotEmpty()) {
                        Text("Start workout")
                    }
                }
            }
        }
        items(groups, key = { it.id }) { group ->
            val position = selected.indexOf(group.id)
            val toggle = { if (position >= 0) selected.remove(group.id) else selected.add(group.id) }
            Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).clickable { toggle() }) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(group.name, style = MaterialTheme.typography.titleMedium)
                        val groupCategories = categories.filter { it.muscleGroupId == group.id }
                        ProgressIndicator(
                            groupCategories.sumOf { weeklyCounts[it.id] ?: 0 },
                            groupCategories.sumOf { it.weeklyMinimum },
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (position >= 0) Text("${position + 1}")
                        Checkbox(checked = position >= 0, onCheckedChange = { toggle() })
                    }
                }
            }
        }
    }
}

@Composable
fun ActiveWorkoutScreen(
    workout: Workout,
    database: AppDatabase,
    repository: WorkoutRepository,
    groups: List<MuscleGroup>,
    categories: List<TargetCategory>,
    exercises: List<Exercise>,
    weeklyCounts: Map<String, Int>,
    onFinished: (String) -> Unit,
    editingCompleted: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val dao = database.dao()
    val workoutGroups by remember(workout.id) { dao.observeWorkoutGroups(workout.id) }
        .collectAsState(initial = emptyList())
    val workoutExercises by remember(workout.id) { dao.observeWorkoutExercises(workout.id) }
        .collectAsState(initial = emptyList())
    val loggedSets by remember(workout.id) { dao.observeLoggedSets(workout.id) }
        .collectAsState(initial = emptyList())
    val priorChoices by remember(workout.id) { dao.observePriorChoices(workout.startedAtEpochMs) }
        .collectAsState(initial = emptyList())
    val lastPickedByCategory = priorChoices.distinctBy { it.categoryId }
        .associate { it.categoryId to it.exerciseId }
    val scope = rememberCoroutineScope()
    var now by remember(workout.id) { mutableLongStateOf(System.currentTimeMillis()) }
    var addForGroup by remember { mutableStateOf<String?>(null) }
    var confirmFinish by remember { mutableStateOf(false) }

    LaunchedEffect(workout.id, workout.timerRunning) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    val orderedGroups = workoutGroups.mapNotNull { selected ->
        groups.firstOrNull { it.id == selected.muscleGroupId }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(if (editingCompleted) "Edit workout" else "Active workout", style = MaterialTheme.typography.headlineMedium)
                Text(formatDuration(workout.elapsedAt(now)), style = MaterialTheme.typography.headlineLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (editingCompleted) {
                        TextButton(onClick = { onFinished(workout.id) }) { Text("Done") }
                    } else {
                        TextButton(onClick = {
                            scope.launch {
                                if (workout.timerRunning) repository.pauseTimer(workout.id)
                                else repository.resumeTimer(workout.id)
                            }
                        }) { Text(if (workout.timerRunning) "Pause" else "Resume") }
                        TextButton(onClick = { confirmFinish = true }) { Text("Finish") }
                    }
                }
                Text("${loggedSets.count { it.hasRequiredValues() }} completed sets")
            }
        }
        orderedGroups.forEach { group ->
            item(key = "group_${group.id}") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(group.name, style = MaterialTheme.typography.titleLarge)
                        val groupCategories = categories.filter { it.muscleGroupId == group.id }
                        ProgressIndicator(
                            groupCategories.sumOf { weeklyCounts[it.id] ?: 0 },
                            groupCategories.sumOf { it.weeklyMinimum },
                        )
                    }
                    TextButton(onClick = { addForGroup = group.id }) { Text("Add exercise") }
                }
            }
            items(workoutExercises.filter { it.muscleGroupIdSnapshot == group.id }, key = { it.id }) { item ->
                WorkoutExerciseCard(
                    item = item,
                    sets = loggedSets.filter { it.workoutExerciseId == item.id },
                    defaultMeasurement = exercises.firstOrNull { it.id == item.exerciseIdSnapshot }?.defaultMeasurement
                        ?: "WEIGHT_REPS",
                    workoutStartEpochMs = workout.startedAtEpochMs,
                    database = database,
                    repository = repository,
                )
            }
        }
    }

    if (addForGroup != null) {
        val groupId = addForGroup!!
        AlertDialog(
            onDismissRequest = { addForGroup = null },
            title = { Text("Add exercise") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                    categories.filter { it.muscleGroupId == groupId }.forEach { category ->
                        item(key = category.id) {
                            Column {
                                Text(category.name, style = MaterialTheme.typography.titleSmall)
                                ProgressIndicator(weeklyCounts[category.id] ?: 0, category.weeklyMinimum)
                            }
                        }
                        items(exercises.filter { it.categoryId == category.id }, key = { it.id }) { exercise ->
                            TextButton(onClick = {
                                addForGroup = null
                                scope.launch { repository.addExercise(workout.id, exercise.id) }
                            }) {
                                Column {
                                    Text(exercise.name)
                                    if (lastPickedByCategory[category.id] == exercise.id) {
                                        Text("Picked last time", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { addForGroup = null }) { Text("Close") } },
        )
    }

    if (confirmFinish) {
        AlertDialog(
            onDismissRequest = { confirmFinish = false },
            title = { Text("Finish workout?") },
            text = { Text("The workout and its sets will stay in your history.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmFinish = false
                    scope.launch {
                        repository.finishWorkout(workout.id)
                        onFinished(workout.id)
                    }
                }) { Text("Finish") }
            },
            dismissButton = { TextButton(onClick = { confirmFinish = false }) { Text("Keep training") } },
        )
    }
}

@Composable
private fun WorkoutExerciseCard(
    item: WorkoutExercise,
    sets: List<LoggedSet>,
    defaultMeasurement: String,
    workoutStartEpochMs: Long,
    database: AppDatabase,
    repository: WorkoutRepository,
) {
    val scope = rememberCoroutineScope()
    var confirmRemove by remember(item.id) { mutableStateOf(false) }
    val previousSet by remember(item.exerciseIdSnapshot, workoutStartEpochMs) {
        database.dao().observePreviousSet(item.exerciseIdSnapshot, workoutStartEpochMs)
    }.collectAsState(initial = null)
    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(item.exerciseNameSnapshot, style = MaterialTheme.typography.titleMedium)
            Text(item.categoryNameSnapshot, style = MaterialTheme.typography.bodySmall)
            previousSet?.let { Text("Previous: ${it.description()}", style = MaterialTheme.typography.bodySmall) }
            sets.forEachIndexed { index, set ->
                SetEditor(index + 1, set, repository)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { scope.launch { repository.addSet(item.id, defaultMeasurement) } }) {
                    Text("Add set")
                }
                TextButton(onClick = {
                    if (sets.isEmpty()) scope.launch { repository.removeExercise(item) }
                    else confirmRemove = true
                }) {
                    Text("Remove exercise")
                }
            }
        }
    }
    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text("Remove exercise and sets?") },
            text = { Text("This removes ${sets.size} logged sets from this workout.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmRemove = false
                    scope.launch { repository.removeExercise(item) }
                }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("Cancel") } },
        )
    }
}

fun formatDuration(elapsedMs: Long): String {
    val seconds = elapsedMs / 1000
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val remainingSeconds = seconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, remainingSeconds)
    else "%02d:%02d".format(minutes, remainingSeconds)
}
