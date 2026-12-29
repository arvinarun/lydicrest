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
fun GroupSelectionScreen(
    groups: List<MuscleGroup>,
    categories: List<TargetCategory>,
    weeklyCounts: Map<String, Int>,
    onBack: () -> Unit,
    onStart: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selected by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    Column(modifier.fillMaxSize()) {
        Top(onBack,"Home")
        LazyColumn(Modifier.weight(1f),contentPadding=pagePadding) {
            item {
                Heading("New workout","01 / Choose groups")
                Copy("Tap in training order. Tap again to remove.")
            }
            itemsIndexed(groups,key={ _,g -> g.id }) { i,group ->
                val targets=categories.filter { it.muscleGroupId==group.id }
                Column(Modifier.arrival(wait=if(i%2==0)40 else 0)) {
                    GroupHeader(group,targets.sumOf { weeklyCounts[it.id] ?: 0 },targets.sumOf { it.weeklyMinimum },
                        order=selected.indexOf(group.id)+1) {
                        selected=ArrayList(if(group.id in selected) selected-group.id else selected+group.id)
                    }
                    Line()
                }
            }
        }
        Footer(if(selected.isEmpty()) "Start" else "Start · ${selected.size} selected",selected.isNotEmpty()) {
            onStart(selected.toList())
        }
    }
}

@Composable
fun ActiveWorkoutScreen(
    workout: Workout,
    database: AppDatabase,
    repository: WorkoutRepository,
    groups: List<MuscleGroup>,
    categories: List<TargetCategory>,
    exercises: List<Exercise>,
    weeklyCounts: Map<String, Int>,
    onFinished: (String) -> Unit,
    editingCompleted: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val dao = database.dao()
    val workoutGroups by remember(workout.id) { dao.observeWorkoutGroups(workout.id) }
        .collectAsState(initial = emptyList())
    val workoutExercises by remember(workout.id) { dao.observeWorkoutExercises(workout.id) }
        .collectAsState(initial = emptyList())
    val loggedSets by remember(workout.id) { dao.observeLoggedSets(workout.id) }
        .collectAsState(initial = emptyList())
    val priorChoices by remember(workout.id) { dao.observePriorChoices(workout.startedAtEpochMs) }
        .collectAsState(initial = emptyList())
    val lastPickedByCategory = remember(priorChoices) {
        priorChoices.distinctBy { it.categoryId }.associate { it.categoryId to it.exerciseId }
    }
    val scope = rememberCoroutineScope()
    var addForGroup by remember { mutableStateOf<String?>(null) }
    var confirmFinish by remember { mutableStateOf(false) }
    var selectedExerciseId by rememberSaveable(workout.id) { mutableStateOf<String?>(null) }
    var showPrevious by rememberSaveable(workout.id) { mutableStateOf(false) }
    val tabPosition = androidx.compose.animation.core.animateFloatAsState(
        if (showPrevious) 1f else 0f, androidx.compose.animation.core.tween(260, easing = glide), label = "Session tab"
    )
    var previousWorkoutId by rememberSaveable(workout.id) { mutableStateOf<String?>(null) }
    BackHandler(enabled = selectedExerciseId != null) { selectedExerciseId = null }
    BackHandler(enabled = showPrevious && previousWorkoutId == null) { showPrevious = false }
    BackHandler(enabled = previousWorkoutId != null) { previousWorkoutId = null }


    val setsByExercise = remember(loggedSets) { loggedSets.groupBy { it.workoutExerciseId } }
    val orderedGroups = workoutGroups.mapNotNull { selected ->
        groups.firstOrNull { it.id == selected.muscleGroupId }
    }

    val currentList = rememberLazyListState()
    val focusedExercise = workoutExercises.firstOrNull { it.id == selectedExerciseId }
    if (previousWorkoutId != null) {
        WorkoutDetailScreen(
            workoutId = previousWorkoutId!!,
            database = database,
            groups = groups,
            categories = categories,
            catalogExercises = exercises,
            onBack = { previousWorkoutId = null },
            modifier = modifier, live = workout,
        )
    } else if (focusedExercise != null) {
        ExerciseEntryScreen(
            item = focusedExercise,
            categories = categories,
            sets = setsByExercise[focusedExercise.id].orEmpty(),
            defaultMeasurement = exercises.firstOrNull { it.id == focusedExercise.exerciseIdSnapshot }?.defaultMeasurement
                ?: "WEIGHT_REPS",
            workout = workout,
            workoutStartEpochMs = workout.startedAtEpochMs,
            database = database,
            repository = repository,
            onBack = { selectedExerciseId = null },
            modifier = modifier,
        )
    } else Column(modifier.fillMaxSize()) {
        if (editingCompleted) Top({ onFinished(workout.id) })
        else Top {
            Rail(listOf("Current","Previous"),if(showPrevious) 1 else 0,Modifier.weight(1f),
                position={ tabPosition.value }) { showPrevious=it==1 }
            if (showPrevious) SessionClock(workout,true)
        }
        if (showPrevious) {
            WorkoutHistoryScreen(database,{ showPrevious=false },{ previousWorkoutId=it },true,
                Modifier.fillMaxSize().arrival(340,1))
        } else {
            LazyColumn(Modifier.weight(1f).arrival(340,-1),state=currentList,contentPadding=pagePadding) {
                item {
                    if (editingCompleted) Heading("Edit workout",dateLabel(workout.startedAtEpochMs)+" · "+formatDuration(workout.elapsedBeforeRunMs))
                    else Panel(banner=true) {
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                            Column(Modifier.weight(1f)) {
                                SessionClock(workout,false)
                                Small("Elapsed time")
                            }
                            Link(if(workout.timerRunning) "Pause" else "Resume",soft=true) {
                                scope.launch {
                                    if (workout.timerRunning) repository.pauseTimer(workout.id)
                                    else repository.resumeTimer(workout.id)
                                }
                            }
                        }
                    }
                    Copy("${loggedSets.count { it.hasRequiredValues() }} saved sets　·　${workoutExercises.count { it.completedAtEpochMs > 0 }} / ${workoutExercises.size} exercises done")
                }
                orderedGroups.forEachIndexed { i,group ->
                    val groupItems=workoutExercises.filter { it.muscleGroupIdSnapshot==group.id }
                    item(key="group_${group.id}") {
                        val targets=categories.filter { it.muscleGroupId==group.id }
                        val done=targets.sumOf { weeklyCounts[it.id] ?: 0 }
                        val goal=targets.sumOf { it.weeklyMinimum }
                        Column(Modifier.arrival(wait=if (i==1) 40 else 0).padding(top=8.dp)) {
                            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                MuscleFigure(group.id,true)
                                Text("${i+1}. ${group.name}",Modifier.weight(1f).padding(top=21.dp,bottom=12.dp),style=typeScale.headlineMedium)
                                Small(qty(done,goal))
                            }
                            ProgressIndicator(done,goal)
                            if (groupItems.isEmpty()) Small("Choose your first exercise",Modifier.padding(top=14.dp))
                        }
                    }
                    items(groupItems,key={ it.id }) { entry ->
                        val saved=setsByExercise[entry.id].orEmpty().count { it.completedAtEpochMs>0 && it.hasRequiredValues() }
                        Row(Modifier.fillMaxWidth().heightIn(min=55.dp).tap({ selectedExerciseId=entry.id }).padding(vertical=12.dp),
                            verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(entry.exerciseNameSnapshot,style=typeScale.labelLarge,color=Action)
                                val label = categories.find { it.id == entry.categoryIdSnapshot }?.displayLabel(categories) ?: entry.categoryNameSnapshot
                                Small("$label · $saved sets")
                            }
                            if(entry.completedAtEpochMs>0) Text("✓ Done",style=typeScale.labelLarge,color=Action)
                            else Glyph(5)
                        }
                        Line()
                    }
                    item(key="add_${group.id}") {
                        Link("Exercise",Modifier.padding(bottom=16.dp),icon=13) { addForGroup=group.id }
                        Line()
                    }
                }
            }
            Footer(if(editingCompleted) "Done" else "Finish workout") {
                if(editingCompleted) onFinished(workout.id) else confirmFinish=true
            }
        }
    }
    if (addForGroup != null) {
        val groupId = addForGroup!!
        var query by rememberSaveable(groupId) { mutableStateOf("") }
        val options = remember(exercises, categories, groupId, query) {
            val targets = categories.filter { it.muscleGroupId == groupId }.associateBy { it.id }
            val term = query.trim()
            exercises.filter { exercise ->
                val target = targets[exercise.categoryId]
                target != null && (exercise.name.contains(term, true) || target.displayLabel(categories).contains(term, true) || target.name.contains(term, true))
            }.groupBy { it.categoryId }
        }
        Overlay({ addForGroup=null }) { close ->
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text(groups.firstOrNull { it.id==groupId }?.name ?: "Exercise",
                    Modifier.weight(1f).padding(top=21.dp,bottom=12.dp),style=typeScale.headlineMedium)
                GlyphButton(12,"Close",action=close)
            }
            Field("Exercise or target",query,search=true) { query=it }
            if (options.isEmpty()) Copy(if(query.isBlank()) "Add exercises in Library." else "No matches. Clear search to try again.")
            else Panel {
                categories.filter { it.id in options }.forEach { target ->
                    Column(Modifier.padding(vertical=10.dp)) {
                        val choices = exercises.filter { it.categoryId == target.id }
                        TargetReadout(target.displayLabel(categories),weeklyCounts[target.id] ?: 0,target.weeklyMinimum,false)
                        val previous = choices.find { it.id == lastPickedByCategory[target.id] }
                        if (previous != null) Small(
                            if (choices.size == 1) "Picked last time" else "Picked last time · ${previous.name}",
                            Modifier.padding(top=5.dp), Action)
                        options[target.id].orEmpty().forEach { exercise ->
                            val interaction=remember { MutableInteractionSource() }
                            Row(Modifier.fillMaxWidth().heightIn(min=55.dp).tap({
                                addForGroup=null
                                scope.launch { selectedExerciseId=repository.addExercise(workout.id,exercise.id) }
                            },source=interaction).padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically) {
                                Text(exercise.name,Modifier.weight(1f),color=Action,style=typeScale.labelLarge)
                                Glyph(13,modifier=rowShift(interaction))
                            }
                            Line()
                        }
                    }
                }
            }
        }
    }
    if (confirmFinish) {
        val drafts=loggedSets.count { !it.hasRequiredValues() }
        Confirm("Finish workout?",when {
            drafts>0 -> "$drafts incomplete sets will stay in History as drafts."
            loggedSets.isEmpty() -> "This will save an empty workout."
            else -> "${loggedSets.size} sets will count toward your training week."
        },"Finish","Keep training",{confirmFinish=false}) {
            confirmFinish=false
            onFinished(workout.id)
        }
    }
}

@Composable
private fun ExerciseEntryScreen(
    item: WorkoutExercise,
    categories: List<TargetCategory>,
    sets: List<LoggedSet>,
    defaultMeasurement: String,
    workout: Workout,
    workoutStartEpochMs: Long,
    database: AppDatabase,
    repository: WorkoutRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var setNotice by remember(item.id) { mutableStateOf("") }
    var adding by remember(item.id) { mutableStateOf(false) }
    var confirmRemove by remember(item.id) { mutableStateOf(false) }
    var showStats by rememberSaveable(item.id) { mutableStateOf(false) }
    var editingSet by rememberSaveable(item.id) { mutableStateOf<String?>(null) }
    val priorPerformance by remember(item.exerciseIdSnapshot, workoutStartEpochMs) {
        database.dao().observePriorExercisePerformance(item.exerciseIdSnapshot, workoutStartEpochMs)
    }.collectAsState(initial = emptyList())
    Column(modifier.fillMaxSize()) {
        Top(onBack,"Exercises") { SessionClock(workout,true) }
        LazyColumn(Modifier.weight(1f).arrival(340,1),contentPadding=pagePadding) {
            item {
                val label = categories.find { it.id == item.categoryIdSnapshot }?.displayLabel(categories) ?: item.categoryNameSnapshot
                Heading(item.exerciseNameSnapshot, "${item.muscleGroupNameSnapshot} / $label")
                Panel {
                    val recent = remember(priorPerformance) {
                        priorPerformance.takeWhile { it.workoutId == priorPerformance.first().workoutId }
                    }
                    SessionStrip(recent)
                    if(recent.isNotEmpty()) {
                        Row(Modifier.heightIn(min=48.dp).tap({showStats=!showStats}),verticalAlignment=Alignment.CenterVertically) {
                            Text(if(showStats) "Hide comparison" else "Compare sessions",style=typeScale.labelLarge,color=Action)
                            Chevron(showStats)
                        }
                        Reveal(showStats) {
                            Column {
                                Text("Best · "+bestSets(priorPerformance.map { it.set }).take(3).joinToString(" · ") { it.description() })
                                priorPerformance.groupBy { it.workoutId }.values.take(3).forEach { session ->
                                    Copy(dateLabel(session.first().workoutStartedAtEpochMs)+"　"+session.joinToString(", ") { it.set.description() })
                                }
                            }
                        }
                    }
                }
                Section("${sets.count { it.completedAtEpochMs>0 && it.hasRequiredValues() }} saved sets")
            }
            itemsIndexed(sets,key={ _,set -> set.id }) { index,set ->
                if(set.completedAtEpochMs>0 && index!=sets.lastIndex && editingSet!=set.id) {
                    ActionText("✓　${index+1}　${set.description()}","Edit") { editingSet=set.id }
                } else {
                    Column(Modifier.arrival().padding(top=8.dp,bottom=16.dp)) {
                        SetEditor(index+1,set,repository)
                        if(editingSet==set.id && index!=sets.lastIndex && set.completedAtEpochMs>0)
                            Link("Done editing") { editingSet=null }
                    }
                    Line()
                }
            }
            item {
                val last = sets.lastOrNull()
                fun append(source: LoggedSet?) {
                    if (adding) return
                    adding = true
                    setNotice = ""
                    editingSet = null
                    scope.launch {
                        try {
                            if (source == null) repository.addSet(item.id, defaultMeasurement)
                            else if (!repository.repeatSet(item.id, source)) {
                                setNotice = "The set changed. Check the latest values before repeating."
                            }
                        } finally { adding = false }
                    }
                }
                if(setNotice.isNotEmpty()) Panel { Text(setNotice) }
                Actions {
                    Link(if(last==null) "+ Add first set" else "+ Add set",Modifier.weight(1f),enabled=!adding) { append(null) }
                    if(last!=null && last.completedAtEpochMs>0 && last.hasRequiredValues()) {
                        VerticalDivider(color=Rule)
                        Link("Repeat last set",Modifier.weight(1f),enabled=!adding) { append(last) }
                    }
                }
                if(sets.any { !it.hasRequiredValues() }) Small("Fill in each draft to complete this exercise.")
                Link("Remove exercise",color=Danger) {
                    if(sets.isEmpty()) scope.launch { repository.removeExercise(item); onBack() }
                    else confirmRemove=true
                }
            }
        }
        Footer("Complete exercise",!adding && canCompleteExercise(sets)) {
            scope.launch { if(repository.setExerciseCompleted(item.id,true)) onBack() }
        }
    }
    if(confirmRemove) Confirm("Remove exercise and sets?","${sets.size} sets will be removed.","Remove",dismiss={confirmRemove=false}) {
        confirmRemove=false
        scope.launch { repository.removeExercise(item); onBack() }
    }
}

@Composable
internal fun SessionClock(workout: Workout, compact: Boolean) {
    var now by remember(workout.id, workout.timerRunning) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(workout.id, workout.timerRunning) {
        while (workout.timerRunning && workout.finishedAtEpochMs == null) {
            now = System.currentTimeMillis()
            delay(1000L - workout.elapsedAt(now).coerceAtLeast(0L) % 1000L)
        }
    }
    val size = if (compact) { if (LocalConfiguration.current.screenWidthDp<366) 15 else 20 } else 30
    Text(formatDuration(workout.elapsedAt(now)), color=Action, style=type(size,size+6,FontWeight.Bold,0f,true))
}

fun formatDuration(elapsedMs: Long): String {
    val seconds = elapsedMs / 1000
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val remainingSeconds = seconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, remainingSeconds)
    else "%02d:%02d".format(minutes, remainingSeconds)
}

@Composable
private fun SessionStrip(recent: List<PerformanceEntry>) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Last session", Modifier.weight(1f), fontWeight = FontWeight.Bold)
        recent.firstOrNull()?.let { Small(dateLabel(it.workoutStartedAtEpochMs).substringBefore(" ·")) }
    }
    if (recent.isEmpty()) {
        Copy("No previous sets")
        return
    }
    SetTiles(recent, remember(recent) { setPeaks(recent) })
}

private fun LoggedSet.isTimed() = measurementType.endsWith("_TIME") || measurementType == "TIME_ONLY"
private fun LoggedSet.outputValue() = ((if (isTimed()) durationSeconds else reps) ?: 0).coerceAtLeast(0)

internal fun setPeaks(rows:List<PerformanceEntry>): Map<Boolean,Int> =
    rows.groupingBy { it.set.isTimed() }.fold(1) { peak, entry -> maxOf(peak, entry.set.outputValue()) }

@Composable internal fun SetTiles(rows:List<PerformanceEntry>, peaks:Map<Boolean,Int>, timeline:Boolean=false) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top=10.dp,bottom=4.dp)) {
        val minWidth = (if(timeline) 98 else 90) * LocalDensity.current.fontScale
        val columns = ((maxWidth.value+6)/(minWidth+6)).toInt()
            .coerceIn(1, if(timeline) rows.size.coerceAtLeast(1) else rows.size.coerceIn(1,3))
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            for(start in rows.indices step columns) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    repeat(columns) { index ->
                        val row=rows.getOrNull(start+index)
                        if(row==null) Spacer(Modifier.weight(1f))
                        else {
                            val set=row.set
                            val level=set.outputValue().toFloat()/peaks.getValue(set.isTimed())
                            Column(Modifier.weight(1f).background(if(timeline) Color(0xff22272b) else SurfaceTone,
                                RoundedCornerShape(12.dp)).padding(horizontal=8.dp,vertical=10.dp),
                                verticalArrangement=Arrangement.spacedBy(4.dp)) {
                                Text("SET "+(start+index+1).toString().padStart(2,'0'),color=Color(0xffa6bfd3),
                                    style=type(11,14,FontWeight.SemiBold,0f,true))
                                Text(set.description(), style=type(13,18,FontWeight.SemiBold))
                                Box(Modifier.fillMaxWidth().height(4.dp).background(Color(0xff393f44),CircleShape)) {
                                    Spacer(Modifier.fillMaxWidth(level).fillMaxHeight().background(Blue,CircleShape))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

