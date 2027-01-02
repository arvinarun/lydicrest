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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.Bundle
import androidx.compose.ui.platform.LocalDensity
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
        MaterialTheme(colorScheme = palette, typography = typeScale) {
            Surface(Modifier.fillMaxSize(), color = Ground) {
                Column(Modifier.systemBarsPadding()) {
                    Top()
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (failed) Column(Modifier.padding(18.dp)) {
                        Section("Couldn’t open training data")
                        Primary("Retry") { failed = false }
                    }
                    else StartupPlaceholder()
                    }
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
    val planned = remember(categories) { categories.filter { it.goal > 0 } }
    val activeGroups = remember(groups, planned) { groups.filter { g -> planned.any { it.muscleGroupId == g.id } } }
    val weeklyTotal = remember(planned,counts) { planned.credit(counts) }
    val weeklyMinimum = remember(planned) { planned.sumOf { it.weeklyMinimum } }
    val repository = remember(database) { WorkoutRepository(database) }
    val homeList = rememberLazyListState()
    var page by rememberSaveable { mutableStateOf(Page.Home) }
    var detailId by rememberSaveable { mutableStateOf("") }
    val state = rememberSaveableStateHolder()
    val home = { page = Page.Home }
    if (startup == null) {
        MaterialTheme(colorScheme = palette, typography = typeScale) {
            Surface(Modifier.fillMaxSize(), color = Ground) {
                Column(Modifier.systemBarsPadding()) { Top(); StartupPlaceholder() }
            }
        }
        return
    }
    val settings = { page = Page.Settings }
    var tuckedAway by rememberSaveable { mutableStateOf<String?>(null) }
    val inWorkout = activeWorkout != null && tuckedAway != activeWorkout.id
    val returnToWorkout = { tuckedAway = null; page = Page.Home }
    BackHandler(!inWorkout && page != Page.Home) {
        page = when(page) {
            Page.Detail -> Page.History
            Page.Weight, Page.Backup -> Page.Settings
            else -> Page.Home
        }
    }
    var progressDetail by rememberSaveable { mutableStateOf<String?>(null) }
    val isRoot = !inWorkout && page in Page.tabs && !(page == Page.Progress && progressDetail != null)
    val previous = remember { mutableStateOf(page) }
    val direction = remember(page) { if (page.ordinal < previous.value.ordinal) -1 else 1 }
    SideEffect { previous.value = page }
    MaterialTheme(colorScheme = palette, typography = typeScale, shapes = forms) {
        CompositionLocalProvider(LocalMapCache provides remember(database) { MapCache() }, LocalWriteScope provides (writes ?: scope), LocalTabData provides tabs,
            LocalDefaultWeightUnit provides defaultWeightUnit, LocalContentColor provides Ink,
            MotionOn provides motionEnabled()) {
            ChallengeHost(database) {
            Box(Modifier.fillMaxSize().background(Ground).systemBarsPadding().imePadding(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max=600.dp).fillMaxSize().drawWithCache {
                    val wash = Brush.radialGradient(listOf(Color(0x882b2f33),Color.Transparent),
                        Offset(size.width*.92f,0f),size.height*.52f)
                    onDrawBehind {
                        scale(size.width*1.1f/(size.height*.52f).coerceAtLeast(1f),1f,Offset(size.width*.92f,0f)) {
                            drawRect(wash,topLeft=Offset(-size.height,0f),size=Size(size.width+2*size.height,size.height))
                        }
                    }
                }) {
                    if (isRoot) Top(date = clockNow, settings = if (page==Page.Home) settings else null)
                    Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                        val session = activeWorkout
                        if (session != null && inWorkout) {
                            state.SaveableStateProvider("session-${session.id}") {
                                ActiveWorkoutScreen(session,database,repository,groups,categories,exercises,counts,
                                    onBrowse = { destination ->
                                        tuckedAway = session.id
                                        page = destination
                                    },
                                    onFinished = { id ->
                                        scope.launch {
                                            repository.finishWorkout(id)
                                            state.removeState("session-$id")
                                            detailId = id
                                            page = Page.Detail
                                        }
                                    })
                            }
                        } else {
                            val screen = page
                            val content: @Composable () -> Unit = {
                                Box(Modifier.fillMaxSize().arrival(340,direction)) {
                                    when (screen) {
                                        Page.Home -> Dashboard(activeGroups,planned,exercises,counts,weeklyTotal,weeklyMinimum,homeList,session != null) {
                                            if (session != null) returnToWorkout() else page = Page.Select
                                        }
                                        Page.Select -> GroupSelectionScreen(activeGroups,planned,counts,home,{ ids, muscles ->
                                            scope.launch { repository.startWorkout(ids, muscles); page = Page.Home }
                                        })
                                        Page.History -> WorkoutHistoryScreen(database,home,{ detailId = it; page = Page.Detail })
                                        Page.Detail -> WorkoutDetailScreen(detailId,database,groups,categories,exercises,{ page = Page.History })
                                        Page.Progress -> ProgressScreen(database,groups,clockNow,progressDetail) { progressDetail = it }
                                        Page.Library -> LibraryManagerScreen(database,groups,home)
                                        Page.Backup -> ExportScreen(database,settings)
                                        Page.Weight -> BodyweightScreen(database,settings)
                                        Page.Settings -> SettingsScreen(database,defaultWeightUnit,home) { page = it }
                                    }
                                }
                            }
                            if (screen in Page.tabs) state.SaveableStateProvider(screen.name,content)
                            else key(screen) { content() }
                        }
                    }
                    val homeActionOffscreen by remember(homeList) {
                        derivedStateOf { homeList.firstVisibleItemIndex > 0 }
                    }
                    if (isRoot && activeWorkout != null && (page != Page.Home || homeActionOffscreen)) {
                        Row(Modifier.fillMaxWidth().background(Wash).tap(returnToWorkout)
                            .heightIn(min=52.dp).padding(horizontal=gutter),
                            verticalAlignment=Alignment.CenterVertically,
                            horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                            Text("Return to workout", Modifier.weight(1f), style=typeScale.labelLarge, color=Action)
                            SessionClock(activeWorkout,true)
                            Glyph(5)
                        }
                    }
                    if (isRoot) Rail(Page.tabs.map { it.title },Page.tabs.indexOf(page),dock=true) { page = Page.tabs[it] }
                }
            }
        }
    }
    }
}

@Composable
private fun Dashboard(
    groups: List<MuscleGroup>, categories: List<TargetCategory>, exercises: List<Exercise>,
    counts: Map<String, Int>, total: Int, goal: Int, list: LazyListState, ongoing: Boolean, start: () -> Unit,
) {
    var listMode by rememberSaveable { mutableStateOf(false) }
    val targets = remember(categories) { categories.groupBy { it.muscleGroupId } }
    val exerciseNames = remember(exercises) {
        exercises.groupBy { it.categoryId }.mapValues { (_, items) -> items.map { it.name } }
    }
    LazyColumn(state = list, contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Box {
                Landscape(total,goal,list)
                Column {
                    Spacer(Modifier.height((270*LocalDensity.current.fontScale.coerceAtLeast(1f)-17).dp))
                    Begin(start, ongoing)
                }
            }
            Box(Modifier.padding(horizontal = gutter)) { WeeklyHeading(listMode) { listMode = it } }
        }
        if (groups.isEmpty()) item {
            Box(Modifier.padding(horizontal=gutter, vertical=16.dp)) { Copy("Choose exercises and weekly sets in Library to build your plan.") }
        }
        if (groups.isNotEmpty() && !listMode) item(key="weekly-map") {
            WeeklyMap(groups,targets,exerciseNames,counts)
        }
        if (listMode) itemsIndexed(groups,key={ _,g -> g.id }) { i,group ->
            Column(Modifier.padding(horizontal = gutter).arrival(wait = if (i%2==0) 40 else 0)) {
                GroupCard(group,targets[group.id].orEmpty(),exerciseNames,counts)
            }
        }
        item(key="daily-challenges") { DailyChecklist() }
    }
}

@Composable
private fun GroupCard(group: MuscleGroup, categories: List<TargetCategory>, exerciseNames: Map<String, List<String>>, weeklyCounts: Map<String, Int>) {
    var expanded by rememberSaveable(group.id) { mutableStateOf(false) }
    val done = categories.credit(weeklyCounts)
    val goal = categories.sumOf { it.weeklyMinimum }
    GroupHeader(group,done,goal,expanded) { expanded = !expanded }
    Reveal(expanded) {
        MuscleDeck {
            categories.forEach { target ->
                MuscleSummary(target,weeklyCounts[target.id] ?: 0,exerciseNames[target.id].orEmpty())
            }
        }
    }
    Line()
}
