package com.lydicrest.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import com.lydicrest.app.data.MuscleGroup
import com.lydicrest.app.data.bestSets
import com.lydicrest.app.data.description
import com.lydicrest.app.data.trainingWeek
import com.lydicrest.app.data.trainingMonth
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun ProgressScreen(
    database: AppDatabase,
    groups: List<MuscleGroup>,
    nowEpochMs: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dao = database.dao()
    val categories by remember(database) { dao.observeAllCategories() }.collectAsState(initial = emptyList())
    val exercises by remember(database) { dao.observeAllExercises() }.collectAsState(initial = emptyList())
    var selectedExerciseId by remember { mutableStateOf<String?>(null) }
    val performance by remember(database, selectedExerciseId) {
        dao.observeExercisePerformance(selectedExerciseId.orEmpty())
    }.collectAsState(initial = emptyList())
    val finishedWorkouts by remember(database) { dao.observeFinishedWorkouts() }.collectAsState(initial = emptyList())
    var monthOffset by remember { mutableStateOf(0) }
    val week = remember(nowEpochMs) { trainingWeek(Instant.ofEpochMilli(nowEpochMs), ZoneId.systemDefault()) }
    val monthInstant = remember(nowEpochMs, monthOffset) {
        Instant.ofEpochMilli(nowEpochMs).atZone(ZoneId.systemDefault()).plusMonths(monthOffset.toLong()).toInstant()
    }
    val month = remember(monthInstant) { trainingMonth(monthInstant, ZoneId.systemDefault()) }
    val weeklyCounts by remember(database, week) { dao.observeWeeklyCategoryCounts(week.startEpochMs, week.endEpochMs) }
        .collectAsState(initial = emptyList())
    val monthlyCounts by remember(database, month) { dao.observeWeeklyCategoryCounts(month.startEpochMs, month.endEpochMs) }
        .collectAsState(initial = emptyList())
    BackHandler(enabled = selectedExerciseId != null) { selectedExerciseId = null }
    val weeklyByCategory = weeklyCounts.associate { it.categoryId to it.completedSets }
    val monthlyByCategory = monthlyCounts.associate { it.categoryId to it.completedSets }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val selected = exercises.firstOrNull { it.id == selectedExerciseId }
        if (selected != null) {
            val history = performance
            item {
                Column {
                    Text(selected.name, style = MaterialTheme.typography.headlineMedium)
                    TextButton(onClick = { selectedExerciseId = null }) { Text("Back to progress") }
                    Text("${history.size} completed sets")
                }
            }
            if (history.isEmpty()) item { Text("No recorded sets yet.") }
            if (history.isNotEmpty()) item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Best logged", style = MaterialTheme.typography.titleMedium)
                        bestSets(history.map { it.set }).forEach { Text(it.description()) }
                    }
                }
            }
            items(history, key = { it.set.id }) { entry ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(entry.set.description(), style = MaterialTheme.typography.titleMedium)
                        Text(DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm").format(
                            Instant.ofEpochMilli(entry.workoutStartedAtEpochMs).atZone(ZoneId.systemDefault()),
                        ))
                    }
                }
            }
        } else {
            item {
                Column {
                    Text("Progress", style = MaterialTheme.typography.headlineMedium)
                    TextButton(onClick = onBack) { Text("Back") }
                    val monthlyWorkouts = finishedWorkouts.filter { it.startedAtEpochMs >= month.startEpochMs && it.startedAtEpochMs < month.endEpochMs }
                    Row {
                        TextButton(onClick = { monthOffset-- }) { Text("Previous") }
                        TextButton(onClick = { monthOffset++ }, enabled = monthOffset < 0) { Text("Next") }
                    }
                    Text(DateTimeFormatter.ofPattern("MMMM yyyy").format(monthInstant.atZone(ZoneId.systemDefault())),
                        style = MaterialTheme.typography.titleMedium)
                    Text("${monthlyCounts.sumOf { it.completedSets }} sets · ${monthlyWorkouts.size} workouts")
                    Text("Workout time · ${formatDuration(monthlyWorkouts.sumOf { it.elapsedBeforeRunMs })}")
                }
            }
            groups.forEach { group ->
                item(key = "group_${group.id}") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(group.name, style = MaterialTheme.typography.titleLarge)
                            val targets = categories.filter { it.muscleGroupId == group.id && !it.archived }
                            ProgressIndicator(
                                targets.sumOf { weeklyByCategory[it.id] ?: 0 },
                                targets.sumOf { it.weeklyMinimum },
                            )
                            Text("Selected month · ${targets.sumOf { monthlyByCategory[it.id] ?: 0 }} sets")
                            categories.filter { it.muscleGroupId == group.id }.forEach { target ->
                                exercises.filter { it.categoryId == target.id }.forEach { exercise ->
                                    TextButton(onClick = { selectedExerciseId = exercise.id }) { Text(exercise.name) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
