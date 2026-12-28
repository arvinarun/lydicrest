package com.lydicrest.app

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.lazy.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import com.lydicrest.app.data.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope

// Set writes survive lazy-row disposal, tab changes and configuration changes.
class TrainingWrites : ViewModel()

internal val LocalWriteScope = staticCompositionLocalOf<CoroutineScope> { error("No write scope") }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = AppDatabase.get(this)
        val writes = ViewModelProvider(this)[TrainingWrites::class.java]
        setContent { LydicrestScreen(database, writes.viewModelScope) }
    }
}

internal val LocalDefaultWeightUnit = compositionLocalOf { "kg" }

@Composable
internal fun LydicrestScreen(database: AppDatabase, writes: CoroutineScope? = null) {
    var ready by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(database, failed) {
        if (!failed) try {
            database.seedIfEmpty()
            ready = true
        } catch (error: android.database.SQLException) { failed = true }
    }
    if (!ready) {
        MaterialTheme(colorScheme = palette) {
            Surface(Modifier.fillMaxSize()) {
                Box(contentAlignment = Alignment.Center) {
                    if (failed) FluidButton(onClick = { failed = false }) { Text("Couldn’t open training data · Retry") }
                    else StartupPlaceholder()
                }
            }
        }
        return
    }
    val groups by remember(database) { database.dao().observeMuscleGroups() }.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val tabs = remember(database, scope) { TabData(database, scope) }
    val categories by tabs.categories.collectAsState()
    val exercises by tabs.exercises.collectAsState()
    val startup by remember(database) {
        combine(database.dao().observeActiveWorkout(), database.dao().observeDefaultWeightUnit()) { session, unit ->
            session to (unit ?: "kg")
        }
    }.collectAsState(initial = null)
    val activeWorkout = startup?.first
    val defaultWeightUnit = startup?.second ?: "kg"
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
    val counts = remember(weeklyCounts) { weeklyCounts.associate { it.categoryId to it.completedSets } }
    val weeklyTotal = categories.sumOf { counts[it.id] ?: 0 }
    val weeklyMinimum = categories.sumOf { it.weeklyMinimum }
    val repository = remember(database) { WorkoutRepository(database) }
    val homeList = rememberLazyListState()
    var page by rememberSaveable { mutableStateOf(Page.Home) }
    var detailId by rememberSaveable { mutableStateOf("") }
    val state = rememberSaveableStateHolder()
    val home = { page = Page.Home }
    if (startup == null) {
        Box(Modifier.fillMaxSize().background(Ink)) { StartupPlaceholder() }
        return
    }
    BackHandler(activeWorkout == null && page != Page.Home) {
        page = if (page == Page.Detail) Page.History else Page.Home
    }
    MaterialTheme(colorScheme = palette, typography = typeScale, shapes = forms) {
        CompositionLocalProvider(LocalWriteScope provides (writes ?: scope), LocalTabData provides tabs, LocalDefaultWeightUnit provides defaultWeightUnit) {
            Box(Modifier.fillMaxSize().background(Ink)) {
                Atmosphere(page, activeWorkout != null, homeList)
                Scaffold(containerColor = Color.Transparent, contentColor = Oat, topBar = {
                    Row(Modifier.fillMaxWidth().statusBarsPadding().height(48.dp).padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Crest(Modifier.size(30.dp), Cream)
                        Spacer(Modifier.weight(1f))
                        if (page == Page.Home && activeWorkout == null) {
                            FluidTextButton({ page = Page.Settings }, Modifier.background(Color(0xFF29282A), RoundedCornerShape(24.dp))) {
                                Text("Settings", color = Cream)
                            }
                        }
                    }
                }, bottomBar = {
                    if (activeWorkout == null && page in Page.tabs) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Dock(page) { page = it }
                        }
                    }
                }) { padding ->
                    Box(Modifier.padding(padding).consumeWindowInsets(padding).imePadding().fillMaxSize(),
                        contentAlignment = Alignment.TopCenter) {
                        val frame = Modifier.widthIn(max = 720.dp).fillMaxSize()
                        val session = activeWorkout
                        if (session != null) {
                            ActiveWorkoutScreen(session, database, repository, groups, categories, exercises, counts,
                                onFinished = { id ->
                                    // Room can remove the session composable before the transaction returns.
                                    scope.launch {
                                        repository.finishWorkout(id)
                                        detailId = id
                                        page = Page.Detail
                                    }
                                }, modifier = frame)
                        } else Box(frame) {
                            val screen = page
                            val content: @Composable () -> Unit = {
                                when (screen) {
                                    Page.Home -> Dashboard(groups, categories, exercises, counts, weeklyTotal,
                                        weeklyMinimum, clockNow, homeList) { page = it }
                                    Page.Select -> GroupSelectionScreen(groups, categories, counts, home, { ids ->
                                        scope.launch { repository.startWorkout(ids); page = Page.Home }
                                    })
                                    Page.History -> WorkoutHistoryScreen(database, home, {
                                        detailId = it
                                        page = Page.Detail
                                    })
                                    Page.Detail -> WorkoutDetailScreen(detailId, database, groups, categories,
                                        exercises, { page = Page.History })
                                    Page.Progress -> ProgressScreen(database, groups, clockNow)
                                    Page.Library -> LibraryManagerScreen(database, groups, home)
                                    Page.Backup -> ExportScreen(database, home)
                                    Page.Weight -> BodyweightScreen(database, home)
                                    Page.Settings -> SettingsScreen(database, defaultWeightUnit, home)
                                }
                            }
                            // Keep tab positions, but start each new workout or detail visit fresh.
                            if (screen in Page.tabs) state.SaveableStateProvider(screen.name, content)
                            else content()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Dashboard(
    groups: List<MuscleGroup>, categories: List<TargetCategory>, exercises: List<Exercise>,
    counts: Map<String, Int>, total: Int, goal: Int, now: Long, list: LazyListState, go: (Page) -> Unit,
) {
    val date = remember(now) { Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()) }
    val targets = remember(categories) { categories.groupBy { it.muscleGroupId } }
    val exerciseNames = remember(exercises) {
        exercises.groupBy { it.categoryId }.mapValues { (_, items) -> items.map { it.name } }
    }
    LazyColumn(state = list, contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Spacer(Modifier.height(60.dp))
            Wordmark()
            Caption(date.format(DateTimeFormatter.ofPattern("EEEE · d MMMM")))
        }
        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Caption("This week")
                    Text("$total", fontSize = 50.sp, lineHeight = 54.sp, letterSpacing = (-2).sp)
                    Text("of $goal sets", color = Mist)
                }
                WeekDial(total, goal)
            }
            FluidButton(onClick = { go(Page.Select) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text("Start workout   →")
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(Page.Weight, Page.Backup).forEach { target ->
                    FluidTextButton({ go(target) }, Modifier.weight(1f)) { Text(target.title, color = Latte) }
                }
            }
        }
        item { Caption("Weekly targets") }
        items(groups, key = { it.id }) { group ->
            GroupCard(group, targets[group.id].orEmpty(), exerciseNames, counts)
        }
    }
}

@Composable
private fun GroupCard(group: MuscleGroup, categories: List<TargetCategory>, exerciseNames: Map<String, List<String>>, weeklyCounts: Map<String, Int>) {
    var expanded by rememberSaveable(group.id) { mutableStateOf(false) }
    val done = categories.sumOf { weeklyCounts[it.id] ?: 0 }
    val goal = categories.sumOf { it.weeklyMinimum }
    MuscleSection(group.id, group.name, expanded, { expanded = !expanded }, summary = {
        ProgressIndicator(done, goal)
    }) {
        categories.forEach { category ->
            val names = exerciseNames[category.id].orEmpty()
            val qualifier = when {
                category.isSkill -> " · skill"
                category.isAnchor -> " · anchor"
                else -> ""
            }
            Column(Modifier.padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (names.singleOrNull() != category.name || qualifier.isNotEmpty()) {
                    Text("${category.name}$qualifier", style = MaterialTheme.typography.titleSmall)
                }
                ProgressIndicator(weeklyCounts[category.id] ?: 0, category.weeklyMinimum)
                names.forEach { name -> ExerciseRow(name) }
            }
        }
    }
}

