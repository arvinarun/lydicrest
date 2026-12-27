package com.lydicrest.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.lydicrest.app.data.AppDatabase
import com.lydicrest.app.data.Exercise
import com.lydicrest.app.data.MuscleGroup
import com.lydicrest.app.data.TargetCategory
import com.lydicrest.app.data.WorkoutRepository
import com.lydicrest.app.data.trainingWeek
import com.lydicrest.app.data.nextLocalMidnightEpochMs
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = AppDatabase.get(this)
        setContent { LydicrestScreen(database) }
    }
}

private val LydicrestColors = darkColorScheme(
    primary = Color(0xFFE8BC82),
    onPrimary = Color(0xFF211A12),
    secondary = Color(0xFFAEC5C0),
    background = Color(0xFF141719),
    surface = Color(0xFF202528),
    surfaceVariant = Color(0xFF2C3335),
    surfaceContainer = Color(0xFF202528),
    surfaceContainerHigh = Color(0xFF2B3134),
    outline = Color(0xFF566063),
    onSurface = Color(0xFFF2EEE7),
    onSurfaceVariant = Color(0xFFC0C8C6),
)

private val baseType = Typography()
private val LydicrestType = Typography(
    headlineLarge = baseType.headlineLarge.copy(fontFamily = FontFamily.SansSerif),
    headlineMedium = baseType.headlineMedium.copy(fontFamily = FontFamily.SansSerif),
    titleLarge = baseType.titleLarge.copy(fontFamily = FontFamily.SansSerif),
    titleMedium = baseType.titleMedium.copy(fontFamily = FontFamily.SansSerif),
    titleSmall = baseType.titleSmall.copy(fontFamily = FontFamily.SansSerif),
    bodyLarge = baseType.bodyLarge.copy(fontFamily = FontFamily.SansSerif),
    bodyMedium = baseType.bodyMedium.copy(fontFamily = FontFamily.SansSerif),
    bodySmall = baseType.bodySmall.copy(fontFamily = FontFamily.SansSerif),
    labelLarge = baseType.labelLarge.copy(fontFamily = FontFamily.SansSerif),
    labelMedium = baseType.labelMedium.copy(fontFamily = FontFamily.SansSerif),
    labelSmall = baseType.labelSmall.copy(fontFamily = FontFamily.SansSerif),
)

internal val LocalDefaultWeightUnit = compositionLocalOf { "kg" }

@Composable
private fun LydicrestScreen(database: AppDatabase) {
    LaunchedEffect(database) { database.seedIfEmpty() }
    val groups by remember(database) { database.dao().observeMuscleGroups() }.collectAsState(initial = emptyList())
    val categories by remember(database) { database.dao().observeCategories() }.collectAsState(initial = emptyList())
    val exercises by remember(database) { database.dao().observeExercises() }.collectAsState(initial = emptyList())
    val activeWorkout by remember(database) { database.dao().observeActiveWorkout() }.collectAsState(initial = null)
    val defaultWeightUnit by remember(database) { database.dao().observeDefaultWeightUnit() }.collectAsState(initial = null)
    var clockNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            val nextMidnight = nextLocalMidnightEpochMs(Instant.ofEpochMilli(System.currentTimeMillis()), ZoneId.systemDefault())
            delay((nextMidnight - System.currentTimeMillis()).coerceAtLeast(1_000))
            clockNow = System.currentTimeMillis()
        }
    }
    val week = remember(clockNow) { trainingWeek(Instant.ofEpochMilli(clockNow), ZoneId.systemDefault()) }
    val weeklyCounts by remember(database, week) {
        database.dao().observeWeeklyCategoryCounts(week.startEpochMs, week.endEpochMs)
    }.collectAsState(initial = emptyList())
    val counts = weeklyCounts.associate { it.categoryId to it.completedSets }
    val weeklyTotal = categories.sumOf { counts[it.id] ?: 0 }
    val weeklyMinimum = categories.sumOf { it.weeklyMinimum }
    val repository = remember(database) { WorkoutRepository(database) }
    val scope = rememberCoroutineScope()
    var selecting by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showBodyweight by remember { mutableStateOf(false) }
    var showLibraryManager by remember { mutableStateOf(false) }
    var showExport by remember { mutableStateOf(false) }
    var showProgress by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var selectedWorkoutId by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = activeWorkout == null &&
        (selectedWorkoutId != null || showHistory || showBodyweight || showLibraryManager || showExport || showProgress || showSettings || selecting)) {
        when {
            selectedWorkoutId != null -> selectedWorkoutId = null
            showHistory -> showHistory = false
            showBodyweight -> showBodyweight = false
            showLibraryManager -> showLibraryManager = false
            showExport -> showExport = false
            showProgress -> showProgress = false
            showSettings -> showSettings = false
            selecting -> selecting = false
        }
    }

    MaterialTheme(colorScheme = LydicrestColors, typography = LydicrestType) {
        Scaffold { padding ->
            CompositionLocalProvider(LocalDefaultWeightUnit provides (defaultWeightUnit ?: "kg")) {
            when {
                activeWorkout != null -> ActiveWorkoutScreen(
                    workout = activeWorkout!!,
                    database = database,
                    repository = repository,
                    groups = groups,
                    categories = categories,
                    exercises = exercises,
                    weeklyCounts = counts,
                    onFinished = { id ->
                        selectedWorkoutId = id
                        showHistory = true
                    },
                    modifier = Modifier.padding(padding),
                )
                selectedWorkoutId != null -> WorkoutDetailScreen(
                    workoutId = selectedWorkoutId!!,
                    database = database,
                    groups = groups,
                    categories = categories,
                    catalogExercises = exercises,
                    onBack = { selectedWorkoutId = null },
                    modifier = Modifier.padding(padding),
                )
                showHistory -> WorkoutHistoryScreen(
                    database = database,
                    onBack = { showHistory = false },
                    onOpen = { selectedWorkoutId = it },
                    modifier = Modifier.padding(padding),
                )
                showBodyweight -> BodyweightScreen(
                    database = database,
                    onBack = { showBodyweight = false },
                    modifier = Modifier.padding(padding),
                )
                showLibraryManager -> LibraryManagerScreen(
                    database = database,
                    groups = groups,
                    onBack = { showLibraryManager = false },
                    modifier = Modifier.padding(padding),
                )
                showExport -> ExportScreen(
                    database = database,
                    onBack = { showExport = false },
                    modifier = Modifier.padding(padding),
                )
                showProgress -> ProgressScreen(
                    database = database,
                    groups = groups,
                    nowEpochMs = clockNow,
                    onBack = { showProgress = false },
                    modifier = Modifier.padding(padding),
                )
                showSettings -> SettingsScreen(
                    database = database,
                    defaultWeightUnit = defaultWeightUnit ?: "kg",
                    onBack = { showSettings = false },
                    modifier = Modifier.padding(padding),
                )
                selecting -> GroupSelectionScreen(
                    groups = groups,
                    categories = categories,
                    weeklyCounts = counts,
                    onBack = { selecting = false },
                    onStart = { ids ->
                        scope.launch {
                            repository.startWorkout(ids)
                            selecting = false
                        }
                    },
                    modifier = Modifier.padding(padding),
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text("Lydicrest", style = MaterialTheme.typography.headlineLarge)
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("YOUR WEEK", color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.labelLarge)
                                    Text("$weeklyTotal of $weeklyMinimum sets", style = MaterialTheme.typography.headlineMedium)
                                    ProgressIndicator(weeklyTotal, weeklyMinimum)
                                    Button(onClick = { selecting = true }, modifier = Modifier.fillMaxWidth()) {
                                        Text("Start workout")
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = { showHistory = true }, modifier = Modifier.weight(1f)) { Text("History") }
                                OutlinedButton(onClick = { showProgress = true }, modifier = Modifier.weight(1f)) { Text("Progress") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = { showBodyweight = true }, modifier = Modifier.weight(1f)) { Text("Bodyweight") }
                                OutlinedButton(onClick = { showLibraryManager = true }, modifier = Modifier.weight(1f)) { Text("Library") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                TextButton(onClick = { showExport = true }) { Text("Export and backup") }
                                TextButton(onClick = { showSettings = true }) { Text("Settings") }
                            }
                            Text("Muscle groups", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                    items(groups, key = { it.id }) { group ->
                        GroupCard(
                            group = group,
                            categories = categories.filter { it.muscleGroupId == group.id },
                            exercises = exercises,
                            weeklyCounts = counts,
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun GroupCard(group: MuscleGroup, categories: List<TargetCategory>, exercises: List<Exercise>, weeklyCounts: Map<String, Int>) {
    var expanded by remember(group.id) { mutableStateOf(false) }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(group.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Hide exercises" else "Show exercises") }
            }
            ProgressIndicator(categories.sumOf { weeklyCounts[it.id] ?: 0 }, categories.sumOf { it.weeklyMinimum })
            if (expanded) categories.forEach { category ->
                Column {
                    val qualifier = when {
                        category.isSkill -> " · skill"
                        category.isAnchor -> " · anchor"
                        else -> ""
                    }
                    Text("${category.name} · ${category.weeklyMinimum}$qualifier", style = MaterialTheme.typography.titleSmall)
                    ProgressIndicator(weeklyCounts[category.id] ?: 0, category.weeklyMinimum)
                    Text(
                        exercises.filter { it.categoryId == category.id }.joinToString(" / ") { it.name },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

