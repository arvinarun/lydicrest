package com.lydicrest.app

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.activity.compose.BackHandler
import com.lydicrest.app.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.*
import java.time.format.DateTimeFormatter

import android.content.pm.ApplicationInfo

@Composable
fun WorkoutHistoryScreen(
    database: AppDatabase,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    embeddedInWorkout: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isDebugBuild = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    val workouts by LocalTabData.current.history.collectAsState()
    val repository = remember(database) { WorkoutRepository(database) }
    val demoRepository = remember(database) { DemoHistoryRepository(database) }
    val scope = rememberCoroutineScope()
    var deleteId by remember { mutableStateOf<String?>(null) }
    var confirmRemoveSamples by remember { mutableStateOf(false) }
    var samplesOpen by rememberSaveable { mutableStateOf(false) }
    var sampleMessage by remember { mutableStateOf("") }
    val totals by LocalTabData.current.totals.collectAsState()
    val summary=remember(totals) { totals.groupBy { it.workoutId } }
    LazyColumn(modifier.fillMaxSize(),contentPadding=pagePadding) {
        item {
            Heading(if(embeddedInWorkout) "Previous workouts" else "History","${workouts.size} sessions")
            if (isDebugBuild && !embeddedInWorkout) {
                Row(Modifier.heightIn(min=48.dp).tap({samplesOpen=!samplesOpen}),
                    verticalAlignment=Alignment.CenterVertically) {
                    Text("Sample tools · Debug",style=typeScale.labelLarge,color=Action)
                    Chevron(samplesOpen)
                }
                Reveal(samplesOpen) {
                    Column {
                        Copy("Samples affect all training reports.")
                        Link("Add sample workouts") {
                    scope.launch {
                        sampleMessage = try {
                            val added = demoRepository.addSamples()
                            if (added > 0) "Added $added sample workouts" else "Sample workouts are already present"
                        } catch (error: Exception) {
                            "Could not add samples: ${error.localizedMessage ?: "Unknown error"}"
                        }
                    }
                        }
                        if(workouts.any { DemoHistoryRepository.isSample(it.id) })
                            Link("Remove samples",color=Danger) { confirmRemoveSamples=true }
                        if(sampleMessage.isNotEmpty()) Small(sampleMessage)
                    }
                }
            }
            if(workouts.isEmpty()) EmptyNote("Your training log is empty","Finish a workout to see its sets, duration and records.")
        }
        itemsIndexed(workouts,key={ _,w -> w.id }) { i,workout ->
            val rows=summary[workout.id].orEmpty()
            Column(Modifier.arrival(wait=if(i==1)40 else 0)) {
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f).tap({ onOpen(workout.id) }).padding(vertical=18.dp),
                        verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Small(dateLabel(workout.startedAtEpochMs)+if(DemoHistoryRepository.isSample(workout.id)) " · Sample" else "")
                        Text(rows.joinToString(" / ") { it.groupName },style=type(21,26,FontWeight.Bold,-.63f))
                        Small("${formatDuration(workout.elapsedBeforeRunMs)} · ${rows.sumOf { it.saved }} sets")
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            Text("View summary",style=typeScale.labelLarge,color=Action)
                            Glyph(5)
                        }
                    }
                    GlyphButton(8,"Delete workout") { deleteId=workout.id }
                }
                Line()
            }
        }
    }
    deleteId?.let { id ->
        DeleteWorkout(workouts.find { it.id==id },{deleteId=null}) {
            deleteId=null
            scope.launch { repository.deleteFinishedWorkout(id) }
        }
    }
    if (confirmRemoveSamples) Confirm("Remove sample workouts?",
        "This removes all labeled sample workouts and their sets. Your other workouts stay in history.",
        "Remove samples","Keep samples",{confirmRemoveSamples=false}) {
            confirmRemoveSamples = false
            scope.launch { sampleMessage = "Removed ${demoRepository.removeSamples()} sample workouts" }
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
    live: Workout? = null,
) {
    val dao = database.dao()
    val workout by remember(workoutId) { dao.observeWorkout(workoutId) }.collectAsState(initial = null)
    val workoutGroups by remember(workoutId) { dao.observeWorkoutGroups(workoutId) }
        .collectAsState(initial = emptyList())
    val exercises by remember(workoutId) { dao.observeWorkoutExercises(workoutId) }
        .collectAsState(initial = emptyList())
    val sets by remember(workoutId) { dao.observeLoggedSets(workoutId) }
        .collectAsState(initial = emptyList())
    val performance by remember(database, workoutId) { dao.observeRecordHistory(workoutId) }.collectAsState(initial = emptyList())
    val priorByExercise = remember(performance) { performance.groupBy { it.exerciseId } }
    val setsByExercise = remember(sets) { sets.groupBy { it.workoutExerciseId } }
    val repository = remember(database) { WorkoutRepository(database) }
    val scope = rememberCoroutineScope()
    var editing by rememberSaveable(workoutId) { mutableStateOf(false) }
    var confirmDelete by remember(workoutId) { mutableStateOf(false) }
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
    val current=workout ?: return
    Column(modifier.fillMaxSize()) {
        Top(onBack,if(live!=null) "Previous" else "Back") { if (live!=null) SessionClock(live,true) }
        LazyColumn(Modifier.fillMaxSize().arrival(340,1),contentPadding=pagePadding) {
            item {
                Heading("Workout summary",dateLabel(current.startedAtEpochMs)+if (DemoHistoryRepository.isSample(current.id)) " · Sample" else "")
                Panel(banner=true) {
                    Text("${sets.count { it.hasRequiredValues() }} sets　/　${formatDuration(current.elapsedBeforeRunMs)}",
                        Modifier.padding(vertical=6.dp),style=typeScale.headlineMedium)
                }
                Actions {
                    Link("Edit workout",Modifier.weight(1f)) { editing=true }
                    VerticalDivider(color=Rule)
                    Link("Delete workout",Modifier.weight(1f),Danger,enabled=current.finishedAtEpochMs!=null) { confirmDelete=true }
                }
                    val records = exercises.groupBy { it.exerciseIdSnapshot }.flatMap { (sourceId, sameExercise) ->
                        val currentSets = sameExercise.flatMap { setsByExercise[it.id].orEmpty() }
                        val priorSets = priorByExercise[sourceId].orEmpty().map { entry -> entry.set }
                        bestSets(currentSets).filter { set -> isPersonalRecord(set, priorSets) }
                            .map { set -> "${sameExercise.first().exerciseNameSnapshot}: ${set.description()}" }
                    }
                if(records.isNotEmpty()) Panel {
                    Text("Personal records",fontWeight=FontWeight.Bold)
                    records.forEach { Copy(it) }
                }
            }
            itemsIndexed(workoutGroups,key={ _,g -> g.muscleGroupId }) { i,selected ->
                val group=groups.find { it.id==selected.muscleGroupId } ?: return@itemsIndexed
                val targets=categories.filter { it.muscleGroupId==group.id }
                val before=targets.sumOf { beforeByCategory[it.id] ?: 0 }
                val after=targets.sumOf { afterByCategory[it.id] ?: 0 }
                val entries=exercises.filter { it.muscleGroupIdSnapshot==group.id }
                Column(Modifier.arrival(wait=if(i==1)40 else 0).padding(top=8.dp,bottom=16.dp)) {
                    Section(group.name)
                    if(entries.isEmpty()) Copy("No exercises logged")
                    Small("Week · $before → $after sets")
                    entries.forEach { entry ->
                        Text(entry.exerciseNameSnapshot,Modifier.padding(top=16.dp,bottom=8.dp),style=typeScale.titleLarge)
                        if(entry.exerciseNameSnapshot!=entry.categoryNameSnapshot) Small(entry.categoryNameSnapshot)
                        val logged=setsByExercise[entry.id].orEmpty()
                        if(logged.isEmpty()) Copy("No sets")
                        logged.forEachIndexed { j,set ->
                            Copy("${j+1}　"+if(set.hasRequiredValues()) set.description() else "Incomplete · Draft")
                        }
                    }
                }
                Line()
            }
        }
    }
    if(confirmDelete) DeleteWorkout(current,{confirmDelete=false}) {
        confirmDelete=false
        scope.launch { if(repository.deleteFinishedWorkout(workoutId)) onBack() }
    }
}

@Composable private fun DeleteWorkout(workout:Workout?, dismiss:()->Unit, accept:()->Unit) {
    Confirm("Delete this workout?",(workout?.let { dateLabel(it.startedAtEpochMs) } ?: "This workout")+
        " and all its sets will be permanently removed.","Delete","Keep workout",dismiss,accept)
}


private val historyDate = DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm")
internal fun dateLabel(epochMs: Long): String = historyDate
    .format(Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()))
