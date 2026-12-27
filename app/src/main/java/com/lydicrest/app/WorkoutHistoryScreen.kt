package com.lydicrest.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lydicrest.app.data.AppDatabase
import com.lydicrest.app.data.Exercise
import com.lydicrest.app.data.MuscleGroup
import com.lydicrest.app.data.TargetCategory
import com.lydicrest.app.data.WorkoutRepository
import com.lydicrest.app.data.bestSets
import com.lydicrest.app.data.description
import com.lydicrest.app.data.hasRequiredValues
import com.lydicrest.app.data.isPersonalRecord
import com.lydicrest.app.data.trainingWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun WorkoutHistoryScreen(
    database: AppDatabase,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val workouts by remember(database) { database.dao().observeFinishedWorkouts() }
        .collectAsState(initial = emptyList())
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text("Workout history", style = MaterialTheme.typography.headlineMedium)
                TextButton(onClick = onBack) { Text("Back") }
            }
        }
        if (workouts.isEmpty()) item { Text("No finished workouts yet.") }
        items(workouts, key = { it.id }) { workout ->
            Card(modifier = Modifier.fillMaxWidth().clickable { onOpen(workout.id) }) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(dateLabel(workout.startedAtEpochMs), style = MaterialTheme.typography.titleMedium)
                    Text("Duration ${formatDuration(workout.elapsedBeforeRunMs)}")
                }
            }
        }
    }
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
    val performance by remember(database) { dao.observePerformance() }.collectAsState(initial = emptyList())
    val repository = remember(database) { WorkoutRepository(database) }
    var editing by remember(workoutId) { mutableStateOf(false) }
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
                Text("Workout summary", style = MaterialTheme.typography.headlineMedium)
                TextButton(onClick = onBack) { Text("Back") }
                TextButton(onClick = { editing = true }, enabled = workout != null) { Text("Edit workout") }
                workout?.let {
                    Text(dateLabel(it.startedAtEpochMs), style = MaterialTheme.typography.titleMedium)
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
                        val workoutExerciseIds = sameExercise.map { it.id }.toSet()
                        val currentSets = sets.filter { it.workoutExerciseId in workoutExerciseIds }
                        val priorSets = performance.filter { entry ->
                            entry.exerciseId == sourceId && entry.workoutStartedAtEpochMs < it.startedAtEpochMs
                        }.map { entry -> entry.set }
                        bestSets(currentSets).filter { set -> isPersonalRecord(set, priorSets) }
                            .map { set -> "${sameExercise.first().exerciseNameSnapshot}: ${set.description()}" }
                    }
                    if (records.isNotEmpty()) {
                        Text("Personal records", style = MaterialTheme.typography.titleMedium)
                        records.forEach { Text(it) }
                    }
                }
            }
        }
        items(exercises, key = { it.id }) { exercise ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(exercise.exerciseNameSnapshot, style = MaterialTheme.typography.titleMedium)
                    val exerciseSets = sets.filter { it.workoutExerciseId == exercise.id }
                    if (exerciseSets.isEmpty()) Text("No sets logged")
                    exerciseSets.forEachIndexed { index, set ->
                        Text("${index + 1}. ${if (set.hasRequiredValues()) set.description() else "Incomplete draft"}")
                    }
                }
            }
        }
    }
}

private fun dateLabel(epochMs: Long): String = DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm")
    .format(Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()))
