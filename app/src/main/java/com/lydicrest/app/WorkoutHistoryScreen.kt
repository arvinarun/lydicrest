package com.lydicrest.app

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lydicrest.app.data.AppDatabase
import com.lydicrest.app.data.description
import com.lydicrest.app.data.hasRequiredValues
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
    val groups by remember(database) { dao.observeMuscleGroups() }.collectAsState(initial = emptyList())

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text("Workout summary", style = MaterialTheme.typography.headlineMedium)
                TextButton(onClick = onBack) { Text("Back") }
                workout?.let {
                    Text(dateLabel(it.startedAtEpochMs), style = MaterialTheme.typography.titleMedium)
                    Text("${sets.count { set -> set.hasRequiredValues() }} completed sets · ${formatDuration(it.elapsedBeforeRunMs)}")
                    Text(workoutGroups.mapNotNull { selected ->
                        groups.firstOrNull { group -> group.id == selected.muscleGroupId }?.name
                    }.joinToString(" · "))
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
