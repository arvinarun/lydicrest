package com.lydicrest.app

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.text.font.FontFamily

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.lydicrest.app.data.bestSets
import com.lydicrest.app.data.canCompleteExercise
import com.lydicrest.app.data.description
import com.lydicrest.app.data.elapsedAt
import com.lydicrest.app.data.hasRequiredValues
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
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
    var selected by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(20.dp)) {
                Heading("Choose muscle groups", "New workout")
                Text("Tap in the order you want to train them.")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FluidTextButton(onClick = onBack) { Text("Back") }
                    FluidButton(onClick = { onStart(selected.toList()) }, enabled = selected.isNotEmpty()) {
                        Text(if (selected.isEmpty()) "Start workout" else "Start · ${selected.size} selected")
                    }
                }
            }
        }
        items(groups, key = { it.id }) { group ->
            val position = selected.indexOf(group.id)
            val toggle = {
                selected = ArrayList(if (group.id in selected) selected - group.id else selected + group.id)
            }
            LedgerRow(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).toggleable(position >= 0, role = Role.Checkbox) { toggle() }) {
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
                        if (position >= 0) Text("#${position + 1}", color = Latte)
                        Checkbox(checked = position >= 0, onCheckedChange = null)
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
    val lastPickedByCategory = remember(priorChoices) {
        priorChoices.distinctBy { it.categoryId }.associate { it.categoryId to it.exerciseId }
    }
    val scope = rememberCoroutineScope()
    var addForGroup by remember { mutableStateOf<String?>(null) }
    var confirmFinish by remember { mutableStateOf(false) }
    var selectedExerciseId by rememberSaveable(workout.id) { mutableStateOf<String?>(null) }
    var showPrevious by rememberSaveable(workout.id) { mutableStateOf(false) }
    val tabPosition = androidx.compose.animation.core.animateFloatAsState(
        if (showPrevious) 1f else 0f, androidx.compose.animation.core.tween(SummitFinish.Tab, easing = glide), label = "Session tab"
    )
    var previousWorkoutId by rememberSaveable(workout.id) { mutableStateOf<String?>(null) }
    BackHandler(enabled = selectedExerciseId != null) { selectedExerciseId = null }
    BackHandler(enabled = showPrevious && previousWorkoutId == null) { showPrevious = false }
    BackHandler(enabled = previousWorkoutId != null) { previousWorkoutId = null }


    val setsByExercise = remember(loggedSets) { loggedSets.groupBy { it.workoutExerciseId } }
    val orderedGroups = workoutGroups.mapNotNull { selected ->
        groups.firstOrNull { it.id == selected.muscleGroupId }
    }

    val currentList = rememberLazyListState()
    val focusedExercise = workoutExercises.firstOrNull { it.id == selectedExerciseId }
    if (previousWorkoutId != null) {
        WorkoutDetailScreen(
            workoutId = previousWorkoutId!!,
            database = database,
            groups = groups,
            categories = categories,
            catalogExercises = exercises,
            onBack = { previousWorkoutId = null },
            modifier = modifier,
        )
    } else if (showPrevious) {
        WorkoutHistoryScreen(
            database = database,
            onBack = { showPrevious = false },
            onOpen = { previousWorkoutId = it },
            embeddedInWorkout = true,
            tabPosition = { tabPosition.value },
            modifier = modifier,
        )
    } else if (focusedExercise != null) {
        ExerciseEntryScreen(
            item = focusedExercise,
            sets = setsByExercise[focusedExercise.id].orEmpty(),
            defaultMeasurement = exercises.firstOrNull { it.id == focusedExercise.exerciseIdSnapshot }?.defaultMeasurement
                ?: "WEIGHT_REPS",
            workout = workout,
            workoutStartEpochMs = workout.startedAtEpochMs,
            database = database,
            repository = repository,
            onBack = { selectedExerciseId = null },
            modifier = modifier,
        )
    } else LazyColumn(
        state = currentList,
        contentPadding = PaddingValues(vertical = 16.dp),
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Panel(Modifier.padding(horizontal = 20.dp)) {
              Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Caption(when {
                    editingCompleted -> "Edit workout"
                    workout.timerRunning -> "Active workout"
                    else -> "Workout paused"
                })
                if (!editingCompleted) SessionTabs(previous = false, position = { tabPosition.value }) { showPrevious = true }
                SessionClock(workout, compact = false)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (editingCompleted) {
                        FluidTextButton(onClick = { onFinished(workout.id) }) { Text("Done") }
                    } else {
                        FluidTextButton(onClick = {
                            scope.launch {
                                if (workout.timerRunning) repository.pauseTimer(workout.id)
                                else repository.resumeTimer(workout.id)
                            }
                        }) { Text(if (workout.timerRunning) "Pause" else "Resume") }
                        FluidButton(onClick = { confirmFinish = true }) { Text("Finish") }
                    }
                }
                HorizontalDivider()
                Text("${loggedSets.count { it.hasRequiredValues() }} sets   ·   ${workoutExercises.count { it.completedAtEpochMs > 0 }} of ${workoutExercises.size} exercises done", color = Mist)
              }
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
                    FluidTextButton(onClick = { addForGroup = group.id }) { Text("+ Exercise") }
                }
            }
            items(workoutExercises.filter { it.muscleGroupIdSnapshot == group.id }, key = { it.id }) { item ->
                WorkoutExerciseRow(
                    item = item,
                    sets = setsByExercise[item.id].orEmpty(),
                    onOpen = { selectedExerciseId = item.id },
                )
            }
        }
    }

    if (addForGroup != null) {
        val groupId = addForGroup!!
        var query by rememberSaveable(groupId) { mutableStateOf("") }
        val options = remember(exercises, categories, groupId, query) {
            val targets = categories.filter { it.muscleGroupId == groupId }.associateBy { it.id }
            val term = query.trim()
            exercises.filter { exercise ->
                val target = targets[exercise.categoryId]
                target != null && (exercise.name.contains(term, true) || target.name.contains(term, true))
            }.groupBy { it.categoryId }
        }
        SummitDialog(
            onDismissRequest = { addForGroup = null },
            title = { Text(groups.firstOrNull { it.id == groupId }?.name ?: "Add exercise") },
            text = {
                Column {
                    androidx.compose.material3.OutlinedTextField(
                        value = query, onValueChange = { query = it }, singleLine = true,
                        modifier = Modifier.fillMaxWidth(), label = { Text("Find exercise") },
                        trailingIcon = { if (query.isNotEmpty()) FluidTextButton({ query = "" }) { Text("Clear") } }
                    )
                    if (options.isEmpty()) Text(if (query.isBlank()) "Add exercises in Library." else "No matching exercises.")
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        categories.filter { it.id in options }.forEach { category ->
                            item(key = category.id) {
                                Column {
                                    Text(category.name, style = MaterialTheme.typography.titleSmall)
                                    ProgressIndicator(weeklyCounts[category.id] ?: 0, category.weeklyMinimum)
                                }
                            }
                            items(options[category.id].orEmpty(), key = { it.id }) { exercise ->
                                FluidTextButton(onClick = {
                                    addForGroup = null
                                    scope.launch {
                                        selectedExerciseId = repository.addExercise(workout.id, exercise.id)
                                    }
                                }, modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.fillMaxWidth()) {
                                        Text(exercise.name)
                                        if (lastPickedByCategory[category.id] == exercise.id) {
                                            Text("Picked last time", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { FluidTextButton(onClick = { addForGroup = null }) { Text("Close") } },
        )
    }

    if (confirmFinish) {
        SummitDialog(
            onDismissRequest = { confirmFinish = false },
            title = { Text("Finish workout?") },
            text = {
                val drafts = loggedSets.count { !it.hasRequiredValues() }
                Text(when {
                    loggedSets.isEmpty() -> "This workout has no sets. Save it to history anyway?"
                    drafts > 0 -> "$drafts unfinished sets will stay in history as drafts. They won’t count toward targets."
                    else -> "The workout and its sets will stay in your history."
                })
            },
            confirmButton = {
                FluidTextButton(onClick = {
                    confirmFinish = false
                    onFinished(workout.id)
                }) { Text("Finish") }
            },
            dismissButton = { FluidTextButton(onClick = { confirmFinish = false }) { Text("Keep training") } },
        )
    }
}

@Composable
private fun WorkoutExerciseRow(
    item: WorkoutExercise,
    sets: List<LoggedSet>,
    onOpen: () -> Unit,
) {
    LedgerRow(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).clickable(onClick = onOpen)) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.exerciseNameSnapshot, style = MaterialTheme.typography.titleMedium)
                Text("${sets.count { it.completedAtEpochMs > 0 && it.hasRequiredValues() }} sets · ${item.categoryNameSnapshot}",
                    style = MaterialTheme.typography.bodySmall)
            }
            Text(if (item.completedAtEpochMs > 0) "✓ Done" else "Open  →",
                color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun ExerciseEntryScreen(
    item: WorkoutExercise,
    sets: List<LoggedSet>,
    defaultMeasurement: String,
    workout: Workout,
    workoutStartEpochMs: Long,
    database: AppDatabase,
    repository: WorkoutRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var setNotice by remember(item.id) { mutableStateOf("") }
    var adding by remember(item.id) { mutableStateOf(false) }
    var confirmRemove by remember(item.id) { mutableStateOf(false) }
    var showStats by rememberSaveable(item.id) { mutableStateOf(false) }
    var editingSet by rememberSaveable(item.id) { mutableStateOf<String?>(null) }
    val priorPerformance by remember(item.exerciseIdSnapshot, workoutStartEpochMs) {
        database.dao().observePriorExercisePerformance(item.exerciseIdSnapshot, workoutStartEpochMs)
    }.collectAsState(initial = emptyList())
    LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    FluidTextButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("← Exercises") }
                    SessionClock(workout, compact = true)
                }
                Caption(item.categoryNameSnapshot)
                Text(item.exerciseNameSnapshot, style = MaterialTheme.typography.headlineMedium)
                Text("${sets.count { it.completedAtEpochMs > 0 && it.hasRequiredValues() }} completed sets")
            }
        }
        if (priorPerformance.isEmpty()) item {
            Text("No earlier sets recorded for this exercise.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        if (priorPerformance.isNotEmpty()) item {
            LedgerRow(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Caption("Last session")
                    val last = priorPerformance.first().workoutId
                    Text(priorPerformance.takeWhile { it.workoutId == last }.joinToString("  /  ") { it.set.description() })
                    FluidTextButton({ showStats = !showStats }) {
                        Text(if (showStats) "Hide comparison" else "Compare sessions")
                        Chevron(showStats)
                    }
                    SummitReveal(showStats) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val best = bestSets(priorPerformance.map { it.set }).take(3)
                            if (best.isNotEmpty()) Text("Best · ${best.joinToString("  /  ") { it.description() }}",
                                style = MaterialTheme.typography.bodySmall)
                            priorPerformance.groupBy { it.workoutId }.values.take(3).forEach { session ->
                                val date = DateTimeFormatter.ofPattern("d MMM yyyy").format(
                                    Instant.ofEpochMilli(session.first().workoutStartedAtEpochMs).atZone(ZoneId.systemDefault()))
                                Text("$date · ${session.joinToString("  /  ") { it.set.description() }}",
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
        itemsIndexed(sets, key = { _, set -> set.id }) { index, set ->
            LedgerRow(modifier = Modifier.fillMaxWidth()) {
                if (set.completedAtEpochMs > 0 && index != sets.lastIndex && editingSet != set.id) {
                    Row(Modifier.fillMaxWidth().clickable { editingSet = set.id }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text("✓  ${index + 1}", color = Amber)
                        Text(set.description(), Modifier.weight(1f).padding(horizontal = 14.dp))
                        Text("Edit", color = Latte)
                    }
                } else Column(Modifier.padding(16.dp)) {
                    SetEditor(index + 1, set, repository)
                    if (editingSet == set.id && index != sets.lastIndex && set.completedAtEpochMs > 0) {
                        FluidTextButton({ editingSet = null }) { Text("Done editing") }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val last = sets.lastOrNull()
                fun append(source: LoggedSet?) {
                    if (adding) return
                    adding = true
                    setNotice = ""
                    editingSet = null
                    scope.launch {
                        try {
                            if (source == null) repository.addSet(item.id, defaultMeasurement)
                            else if (!repository.repeatSet(item.id, source)) {
                                setNotice = "The set changed. Check the latest values before repeating."
                            }
                        } finally { adding = false }
                    }
                }
                if (setNotice.isNotEmpty()) Text(setNotice, color = Latte)
                FluidOutlinedButton({ append(null) }, Modifier.fillMaxWidth(), enabled = !adding) {
                    Text(if (last == null) "+  Add first set" else "+  Add set")
                }
                if (last != null && last.completedAtEpochMs > 0 && last.hasRequiredValues()) {
                    FluidTextButton({ append(last) }, Modifier.fillMaxWidth(), enabled = !adding) {
                        Text("Repeat last set · ${last.description()}")
                    }
                }
                FluidButton(onClick = {
                    scope.launch {
                        if (repository.setExerciseCompleted(item.id, true)) onBack()
                    }
                }, enabled = !adding && canCompleteExercise(sets),
                    modifier = Modifier.fillMaxWidth()) { Text("Complete exercise") }
                if (sets.any { !it.hasRequiredValues() }) Text("Finish every set before completing this exercise.")
                FluidTextButton(onClick = {
                    if (sets.isEmpty()) scope.launch { repository.removeExercise(item); onBack() }
                    else confirmRemove = true
                }) { Text("Remove exercise", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
    if (confirmRemove) {
        SummitDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text("Remove exercise and sets?") },
            text = { Text("This removes ${sets.size} logged sets from this workout.") },
            confirmButton = {
                FluidTextButton(onClick = {
                    confirmRemove = false
                    scope.launch { repository.removeExercise(item); onBack() }
                }) { Text("Remove") }
            },
            dismissButton = { FluidTextButton(onClick = { confirmRemove = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SessionClock(workout: Workout, compact: Boolean) {
    var now by remember(workout.id, workout.timerRunning) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(workout.id, workout.timerRunning) {
        while (workout.timerRunning && workout.finishedAtEpochMs == null) {
            now = System.currentTimeMillis()
            delay(1000L - workout.elapsedAt(now).coerceAtLeast(0L) % 1000L)
        }
    }
    Text(formatDuration(workout.elapsedAt(now)), fontFamily = FontFamily.Monospace,
        color = if (compact) Amber else Oat,
        style = if (compact) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.headlineLarge)
}

fun formatDuration(elapsedMs: Long): String {
    val seconds = elapsedMs / 1000
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val remainingSeconds = seconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, remainingSeconds)
    else "%02d:%02d".format(minutes, remainingSeconds)
}
