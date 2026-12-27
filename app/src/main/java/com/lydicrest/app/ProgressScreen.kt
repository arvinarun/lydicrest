package com.lydicrest.app

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.clickable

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
    var selectedExerciseId by rememberSaveable { mutableStateOf<String?>(null) }
    val performance by remember(database, selectedExerciseId) {
        dao.observeExercisePerformance(selectedExerciseId.orEmpty())
    }.collectAsState(initial = emptyList())
    val finishedWorkouts by remember(database) { dao.observeFinishedWorkouts() }.collectAsState(initial = emptyList())
    var monthOffset by rememberSaveable { mutableStateOf(0) }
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

    val overview = rememberLazyListState()
    val detail = rememberLazyListState()
    LazyColumn(
        state = if (selectedExerciseId == null) overview else detail,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val selected = exercises.firstOrNull { it.id == selectedExerciseId }
        if (selected != null) {
            val history = performance.filter { it.exerciseId == selected.id }
            item {
                Column {
                    Heading(selected.name, "All sessions", { selectedExerciseId = null })
                    Text("${history.size} completed sets")
                }
            }
            if (history.isEmpty()) item { EmptyNote("No recorded sets", "Completed sets for this exercise will appear here.") }
            if (history.isNotEmpty()) item {
                Panel(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Best logged", style = MaterialTheme.typography.titleMedium)
                        bestSets(history.map { it.set }).forEach { Text(it.description()) }
                    }
                }
            }
            items(history, key = { it.set.id }) { entry ->
                Panel(modifier = Modifier.fillMaxWidth()) {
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
                Heading("Progress", "Training log")
            }
            item {
                Panel {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val monthlyWorkouts = finishedWorkouts.filter { it.startedAtEpochMs >= month.startEpochMs && it.startedAtEpochMs < month.endEpochMs }
                    Caption("Monthly totals")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { monthOffset-- }) { Text("Previous") }
                        TextButton(onClick = { monthOffset++ }, enabled = monthOffset < 0) { Text("Next") }
                    }
                    Text(DateTimeFormatter.ofPattern("MMMM yyyy").format(monthInstant.atZone(ZoneId.systemDefault())),
                        style = MaterialTheme.typography.headlineMedium)
                    Text("${monthlyCounts.sumOf { it.completedSets }} sets · ${monthlyWorkouts.size} workouts")
                    val daily = monthlyWorkouts.groupingBy {
                        Instant.ofEpochMilli(it.startedAtEpochMs).atZone(ZoneId.systemDefault()).dayOfMonth
                    }.eachCount()
                    val days = monthInstant.atZone(ZoneId.systemDefault()).toLocalDate().lengthOfMonth()
                    if (daily.isNotEmpty()) {
                        Canvas(Modifier.fillMaxWidth().height(36.dp).semantics {
                            contentDescription = "Workout days: " + daily.keys.sorted().joinToString()
                        }) {
                            val step = size.width / days
                            val peak = daily.values.maxOrNull() ?: 1
                            for (day in 1..days) {
                                val n = daily[day] ?: 0
                                for (level in 0..3) drawCircle(
                                    if (n * 4 > level * peak) Amber else androidx.compose.ui.graphics.Color(0xFF554B45),
                                    minOf(step / 3, 2.6.dp.toPx()), Offset((day - .5f)*step, size.height*(3.5f-level)/4)
                                )
                            }
                        }
                        Text("${daily.size} training days · 1–$days", color = Mist, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Workout time · ${formatDuration(monthlyWorkouts.sumOf { it.elapsedBeforeRunMs })}")
                }
            }
            }
            item { Caption("This week · tap a group for history") }
            groups.forEach { group ->
                item(key = "group_${group.id}") {
                    var expanded by rememberSaveable { mutableStateOf(false) }
                    Panel(modifier = Modifier.clickable { expanded = !expanded }) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(group.name + if (expanded) "  −" else "  +", style = MaterialTheme.typography.titleLarge)
                            val targets = categories.filter { it.muscleGroupId == group.id && !it.archived }
                            ProgressIndicator(
                                targets.sumOf { weeklyByCategory[it.id] ?: 0 },
                                targets.sumOf { it.weeklyMinimum },
                            )
                            Text("Selected month · ${categories.filter { it.muscleGroupId == group.id }.sumOf { monthlyByCategory[it.id] ?: 0 }} sets")
                            if (expanded) categories.filter { it.muscleGroupId == group.id }.forEach { target ->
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
