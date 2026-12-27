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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = AppDatabase.get(this)
        setContent { LydicrestScreen(database) }
    }
}

internal val LocalDefaultWeightUnit = compositionLocalOf { "kg" }

@Composable
internal fun LydicrestScreen(database: AppDatabase) {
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
    var page by rememberSaveable { mutableStateOf(Page.Home) }
    var detailId by rememberSaveable { mutableStateOf("") }
    val state = rememberSaveableStateHolder()
    val home = { page = Page.Home }
    BackHandler(activeWorkout == null && page != Page.Home) {
        page = if (page == Page.Detail) Page.History else Page.Home
    }
    MaterialTheme(colorScheme = palette, typography = typeScale, shapes = forms) {
        CompositionLocalProvider(LocalDefaultWeightUnit provides (defaultWeightUnit ?: "kg")) {
            Box(Modifier.fillMaxSize().background(Ink)) {
                Atmosphere(page, activeWorkout != null)
                Scaffold(containerColor = Color.Transparent, bottomBar = {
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
                        } else AnimatedContent(
                            targetState = page, modifier = frame, label = "Page",
                            transitionSpec = {
                                (fadeIn(tween(95, easing = glide)) togetherWith fadeOut(tween(65))).using(null)
                            }
                        ) { screen ->
                            val content: @Composable () -> Unit = {
                                when (screen) {
                                    Page.Home -> Dashboard(groups, categories, exercises, counts, weeklyTotal,
                                        weeklyMinimum, clockNow) { page = it }
                                    Page.Select -> GroupSelectionScreen(groups, categories, counts, home, { ids ->
                                        scope.launch { repository.startWorkout(ids); page = Page.Home }
                                    })
                                    Page.History -> WorkoutHistoryScreen(database, home, {
                                        detailId = it
                                        page = Page.Detail
                                    })
                                    Page.Detail -> WorkoutDetailScreen(detailId, database, groups, categories,
                                        exercises, { page = Page.History })
                                    Page.Progress -> ProgressScreen(database, groups, clockNow, home)
                                    Page.Library -> LibraryManagerScreen(database, groups, home)
                                    Page.Backup -> ExportScreen(database, home)
                                    Page.Weight -> BodyweightScreen(database, home)
                                    Page.Settings -> SettingsScreen(database, defaultWeightUnit ?: "kg", home)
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
    counts: Map<String, Int>, total: Int, goal: Int, now: Long, go: (Page) -> Unit,
) {
    val date = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val stack = maxWidth < 290.dp * androidx.compose.ui.platform.LocalDensity.current.fontScale
                val settings: @Composable () -> Unit = {
                    FluidTextButton(onClick = { go(Page.Settings) }, modifier = Modifier.glass(RoundedCornerShape(24.dp))) {
                        Text("Settings")
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Caption(date.format(DateTimeFormatter.ofPattern("EEE · d MMM")))
                            if (!stack) Wordmark()
                        }
                        settings()
                    }
                    if (stack) Wordmark()
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp))) {
                Column(Modifier.fillMaxWidth().ridgeline().padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Caption("This week")
                            Text("$total", fontSize = 46.sp, lineHeight = 52.sp, letterSpacing = (-1.5).sp, fontWeight = FontWeight.Medium)
                            Text("of $goal sets", color = Mist)
                        }
                        WeekDial(total, goal)
                    }
                    FluidButton(onClick = { go(Page.Select) }, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)) {
                        Text("Start workout   →")
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(Page.Weight, Page.Backup).forEach { target ->
                    FluidOutlinedButton({ go(target) }, Modifier.weight(1f).heightIn(min = 50.dp),
                        contentPadding = PaddingValues(8.dp)) { Text(target.title) }
                }
            }
        }
        item { Caption("Weekly targets") }
        items(groups, key = { it.id }) { group ->
            GroupCard(group, categories.filter { it.muscleGroupId == group.id }, exercises, counts)
        }
    }
}

@Composable
private fun GroupCard(group: MuscleGroup, categories: List<TargetCategory>, exercises: List<Exercise>, weeklyCounts: Map<String, Int>) {
    var expanded by rememberSaveable(group.id) { mutableStateOf(false) }
    Panel(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(group.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                FluidTextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Less  −" else "Details  +") }
            }
            ProgressIndicator(categories.sumOf { weeklyCounts[it.id] ?: 0 }, categories.sumOf { it.weeklyMinimum })
            AnimatedVisibility(expanded, enter = fadeIn(tween(125)) + expandVertically(tween(205, easing = glide)),
                exit = fadeOut(tween(85)) + shrinkVertically(tween(150, easing = glide))) { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { categories.forEach { category ->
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
            } }
        }
    }
}

