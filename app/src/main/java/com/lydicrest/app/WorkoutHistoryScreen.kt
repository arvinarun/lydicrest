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



@Composable
fun WorkoutHistoryScreen(
    database: AppDatabase,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    embeddedInWorkout: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val workouts by LocalTabData.current.history.collectAsState()
    val repository = remember(database) { WorkoutRepository(database) }
    val scope = rememberCoroutineScope()
    var deleteId by remember { mutableStateOf<String?>(null) }
    val totals by LocalTabData.current.totals.collectAsState()
    val summary=remember(totals) { totals.groupBy { it.workoutId } }
    LazyColumn(modifier.fillMaxSize(),contentPadding=pagePadding) {
        item {
            Heading(if(embeddedInWorkout) "Previous workouts" else "History","${workouts.size} sessions")
            if(workouts.isEmpty()) EmptyNote("Your training log is empty","Finish a workout to see its sets, duration and records.")
        }
        itemsIndexed(workouts,key={ _,w -> w.id }) { i,workout ->
            val rows=summary[workout.id].orEmpty()
            val source=remember { MutableInteractionSource() }
            val pressed by source.collectIsPressedAsState()
            val hovered by source.collectIsHoveredAsState()
            val spec=tween<Float>(if(MotionOn.current) 320 else 0,easing=glide)
            val tileScale=animateFloatAsState(if(pressed) .94f else 1f,spec,label="Date scale")
            val tileShift=animateFloatAsState(if(pressed) 1f else if(hovered) -2f else 0f,spec,label="Date shift")
            val detailShift=animateFloatAsState(if(pressed) 4f else if(hovered) 3f else 0f,spec,label="Session shift")
            Column(Modifier.arrival(wait=if(i==1)40 else 0).padding(vertical=6.dp)
                .background(SurfaceTone, RoundedCornerShape(17.dp)).padding(start=14.dp,end=4.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.weight(1f).tap({ onOpen(workout.id) },source=source).padding(vertical=13.dp),
                        horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically) {
                        val start=Instant.ofEpochMilli(workout.startedAtEpochMs).atZone(ZoneId.systemDefault())
                        Column(Modifier.graphicsLayer { scaleX=tileScale.value; scaleY=tileScale.value; translationY=tileShift.value*density }.widthIn(min=43.dp).background(Wash,RoundedCornerShape(13.dp)).padding(6.dp,9.dp),
                            horizontalAlignment=Alignment.CenterHorizontally) {
                            Text(start.format(DateTimeFormatter.ofPattern("MMM")).uppercase(),style=typeScale.labelSmall,color=Blue)
                            Text(start.dayOfMonth.toString(),style=typeScale.headlineMedium)
                        }
                        Column(Modifier.weight(1f).graphicsLayer { translationX=detailShift.value*density },verticalArrangement=Arrangement.spacedBy(4.dp)) {
                            Small(start.format(DateTimeFormatter.ofPattern("yyyy · HH:mm"))+
                                if(DemoHistoryRepository.isSample(workout.id)) " · Sample" else "")
                            Text(rows.joinToString(" / ") { it.groupName },style=typeScale.titleLarge)
                            Small("${rows.sumOf { it.saved }} sets  ·  ${formatDuration(workout.elapsedBeforeRunMs)}")
                            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                Text("View summary",style=typeScale.labelLarge,color=Action)
                                Glyph(5)
                            }
                        }
                    }
                    GlyphButton(8,"Delete workout") { deleteId=workout.id }
                }
            }
        }
    }
    deleteId?.let { id ->
        DeleteWorkout(workouts.find { it.id==id },{deleteId=null}) {
            deleteId=null
            scope.launch { repository.deleteFinishedWorkout(id) }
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
                Heading("Workout summary",sessionRange(current)+if (DemoHistoryRepository.isSample(current.id)) " · Sample" else "")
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
                Column(Modifier.arrival(wait=if(i==1)40 else 0).padding(vertical=7.dp)
                    .background(SurfaceTone,RoundedCornerShape(17.dp)).padding(16.dp)) {
                    val count = entries.sumOf { entry -> setsByExercise[entry.id].orEmpty().count { it.hasRequiredValues() } }
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        MuscleFigure(group.id,true)
                        Column(Modifier.weight(1f)) {
                            Text(group.name,style=typeScale.titleLarge)
                            Small("Week · $before → $after sets")
                        }
                        Small("$count sets",color=Action)
                    }
                    if(entries.isEmpty()) Small("No exercises logged",Modifier.padding(top=10.dp))
                    entries.forEach { entry ->
                        Spacer(Modifier.height(12.dp))
                        Line()
                        Text(entry.exerciseNameSnapshot,Modifier.padding(top=14.dp,bottom=8.dp),style=typeScale.titleLarge)
                        categories.find { it.id == entry.categoryIdSnapshot }?.let { Small(it.displayLabel(categories)) } ?: Small(entry.categoryNameSnapshot)
                        val logged=setsByExercise[entry.id].orEmpty()
                        if(logged.isEmpty()) Copy("No sets")
                        logged.forEachIndexed { j,set ->
                            Row(Modifier.fillMaxWidth().padding(vertical=4.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                                Text("Set ${j+1}",color=Blue,style=type(13,23,FontWeight.SemiBold))
                                Text(if(set.hasRequiredValues()) set.description() else "Incomplete · Draft",Modifier.weight(1f))
                            }
                        }
                    }
                }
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

internal fun sessionRange(workout: Workout, zone: ZoneId = ZoneId.systemDefault()): String {
    val start = Instant.ofEpochMilli(workout.startedAtEpochMs).atZone(zone)
    val end = workout.finishedAtEpochMs?.let { Instant.ofEpochMilli(it).atZone(zone) }
        ?: return historyDate.format(start)
    val endFormat = if (start.toLocalDate() == end.toLocalDate()) DateTimeFormatter.ofPattern("HH:mm") else historyDate
    return historyDate.format(start) + " – " + endFormat.format(end)
}
