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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.distinctUntilChanged
import java.time.*
import java.time.format.DateTimeFormatter

@Composable
fun GroupSelectionScreen(
    groups: List<MuscleGroup>,
    categories: List<TargetCategory>,
    weeklyCounts: Map<String, Int>,
    onBack: () -> Unit,
    onStart: (List<String>, Map<String, List<String>>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var excluded by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var selected by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    Column(modifier.fillMaxSize()) {
        Top(onBack,"Home")
        LazyColumn(Modifier.weight(1f),contentPadding=pagePadding) {
            item {
                Heading("New workout","01 / Choose groups")
                Copy("Tap in training order. Tap again to remove.")
            }
            if (groups.isEmpty()) item {
                EmptyNote("No active muscles", "Choose weekly sets in Library before starting a workout.")
            }
            itemsIndexed(groups,key={ _,g -> g.id }) { i,group ->
                val targets=categories.filter { it.muscleGroupId==group.id }
                Column(Modifier.arrival(wait=if(i%2==0)40 else 0)) {
                    GroupHeader(group,targets.credit(weeklyCounts),targets.sumOf { it.goal },
                        order=selected.indexOf(group.id)+1) {
                        selected=ArrayList(if(group.id in selected) selected-group.id else selected+group.id)
                        excluded = ArrayList(excluded - targets.map { it.id }.toSet())
                    }
                    Reveal(group.id in selected && targets.size > 1) {
                        MuscleDeck {
                            targets.forEach { muscle ->
                                val detail=if(muscle.goal>0) "${weeklyCounts[muscle.id] ?: 0} / ${muscle.goal} sets" else "Optional"
                                MuscleCheck(muscle.name, muscle.id !in excluded,detail) {
                                    excluded = ArrayList(if (muscle.id in excluded) excluded-muscle.id else excluded+muscle.id)
                                }
                            }
                        }
                    }
                    Line()
                }
            }
        }
        val ready = selected.isNotEmpty() && selected.all { id ->
            categories.any { it.muscleGroupId == id && it.id !in excluded }
        }
        Footer(when {
            selected.isEmpty() -> "Start"
            !ready -> "Choose a muscle in each region"
            else -> "Start · ${selected.size} selected"
        },ready) {
            onStart(selected.toList(),selected.associateWith { id ->
                val all = categories.filter { it.muscleGroupId == id }.map { it.id }
                if (all.none { it in excluded }) emptyList() else all.filterNot { it in excluded }
            })
        }
    }
}

@Composable
internal fun ActiveWorkoutScreen(
    workout: Workout,
    database: AppDatabase,
    repository: WorkoutRepository,
    groups: List<MuscleGroup>,
    categories: List<TargetCategory>,
    exercises: List<Exercise>,
    weeklyCounts: Map<String, Int>,
    onFinished: (String) -> Unit,
    editingCompleted: Boolean = false,
    onBrowse: ((Page) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val dao = database.dao()
    val workoutGroups by remember(workout.id) { dao.observeWorkoutGroups(workout.id) }
        .collectAsState(initial = emptyList())
    val workoutExercises by remember(workout.id) { dao.observeWorkoutExercises(workout.id) }
        .collectAsState(initial = emptyList())
    val loggedSets by remember(workout.id) { dao.observeLoggedSets(workout.id) }
        .collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var addForGroup by remember { mutableStateOf<String?>(null) }
    var confirmFinish by remember { mutableStateOf(false) }
    var selectedExerciseId by rememberSaveable(workout.id) { mutableStateOf<String?>(null) }
    var showPrevious by rememberSaveable(workout.id) { mutableStateOf(false) }
    val tabPosition = androidx.compose.animation.core.animateFloatAsState(
        if (showPrevious) 1f else 0f, androidx.compose.animation.core.tween(260, easing = glide), label = "Session tab"
    )
    var previousWorkoutId by rememberSaveable(workout.id) { mutableStateOf<String?>(null) }
    BackHandler(enabled = onBrowse != null && !showPrevious && selectedExerciseId == null && previousWorkoutId == null) {
        onBrowse?.invoke(Page.Home)
    }
    BackHandler(enabled = selectedExerciseId != null) { selectedExerciseId = null }
    BackHandler(enabled = showPrevious && previousWorkoutId == null) { showPrevious = false }
    BackHandler(enabled = previousWorkoutId != null) { previousWorkoutId = null }


    val setsByExercise = remember(loggedSets) { loggedSets.groupBy { it.workoutExerciseId } }
    val scopeByGroup = remember(workoutGroups, categories, editingCompleted) {
        workoutGroups.associate { row ->
            val all = categories.filter { it.muscleGroupId == row.muscleGroupId }
            val ids = row.muscles.split(',').toSet()
            // Resolve explicit picks before filtering so disabling the only pick never selects its siblings.
            val picked = if (row.muscles.isEmpty()) all else all.filter { it.id in ids }
            row.muscleGroupId to if (editingCompleted) picked else picked.filter { it.goal > 0 }
        }
    }
    val orderedGroups = remember(groups,workoutGroups) {
        val byId=groups.associateBy { it.id }
        workoutGroups.mapNotNull { byId[it.muscleGroupId] }
    }
    val entriesByGroup=remember(workoutExercises) { workoutExercises.groupBy { it.muscleGroupIdSnapshot } }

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
            workout = workout,
            workoutStartEpochMs = workout.startedAtEpochMs,
            onBrowse = onBrowse,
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
                        if (onBrowse != null) {
                            Line()
                            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                Link("Home",Modifier.weight(1f),icon=0) { onBrowse(Page.Home) }
                                Link("Library",Modifier.weight(1f),icon=3) { onBrowse(Page.Library) }
                            }
                        }
                    }
                    Copy("${loggedSets.count { it.hasRequiredValues() }} saved sets · ${workoutExercises.count { it.completedAtEpochMs > 0 }} / ${workoutExercises.size} exercises done")
                }
                orderedGroups.forEachIndexed { i,group ->
                    val groupItems=entriesByGroup[group.id].orEmpty()
                    item(key="group_${group.id}") {
                        val targets=scopeByGroup[group.id].orEmpty()
                        val goal=targets.sumOf { it.goal }
                        val done=if (goal > 0) targets.credit(weeklyCounts) else targets.sumOf { weeklyCounts[it.id] ?: 0 }
                        Column(Modifier.arrival(wait=if (i==1) 40 else 0).padding(top=8.dp)) {
                            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                MuscleFigure(group.id,true)
                                Text("${i+1}. ${group.name}",Modifier.weight(1f).padding(top=21.dp,bottom=12.dp),style=typeScale.headlineMedium)
                                Small(qty(done,goal))
                            }
                            ProgressIndicator(done,goal)
                            if (targets.isEmpty()) Small("Enable a selected muscle in Library to add exercises.",Modifier.padding(top=14.dp))
                            else if (groupItems.isEmpty()) Small("Choose your first exercise",Modifier.padding(top=14.dp))
                        }
                    }
                    items(groupItems,key={ it.id }) { entry ->
                        val saved=setsByExercise[entry.id].orEmpty().count { it.completedAtEpochMs>0 && it.hasRequiredValues() }
                        Row(Modifier.fillMaxWidth().heightIn(min=55.dp).tap({ selectedExerciseId=entry.id }).padding(vertical=12.dp),
                            verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(entry.exerciseNameSnapshot,style=typeScale.labelLarge,color=Action)
                                val label = categories.find { it.id == entry.categoryIdSnapshot }?.displayLabel() ?: entry.categoryNameSnapshot
                                Small("$label · $saved sets")
                            }
                            if(entry.completedAtEpochMs>0) Text("✓ Done",style=typeScale.labelLarge,color=Action)
                            else Glyph(5)
                        }
                        Line()
                    }
                    item(key="add_${group.id}") {
                        Link("Exercise",Modifier.padding(bottom=16.dp),icon=13,enabled=!scopeByGroup[group.id].isNullOrEmpty()) { addForGroup=group.id }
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
        val lastPickedByCategory by remember(dao,workout.startedAtEpochMs) {
            dao.observePriorChoices(workout.startedAtEpochMs).map { choices ->
                choices.distinctBy { it.categoryId }.associate { it.categoryId to it.exerciseId }
            }.flowOn(Dispatchers.Default)
        }.collectAsState(initial=emptyMap())
        var query by rememberSaveable(groupId) { mutableStateOf("") }
        val options = remember(exercises, scopeByGroup, groupId, query, editingCompleted) {
            val targets = scopeByGroup[groupId].orEmpty().associateBy { it.id }
            val term = query.trim()
            exercises.filter { exercise ->
                val target = targets[exercise.categoryId]
                target != null && (editingCompleted || !exercise.archived) && (exercise.name.contains(term, true) || target.displayLabel().contains(term, true) || target.name.contains(term, true))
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
            else MuscleDeck {
                categories.filter { it.id in options }.forEach { target ->
                    MuscleCard {
                        MuscleProgress(target,weeklyCounts[target.id] ?: 0)
                        options[target.id].orEmpty().forEachIndexed { index,exercise ->
                            if(index>0) Line()
                            val interaction=remember { MutableInteractionSource() }
                            Row(Modifier.fillMaxWidth().heightIn(min=52.dp).tap({
                                addForGroup=null
                                scope.launch { selectedExerciseId=repository.addExercise(workout.id,exercise.id) }
                            },source=interaction).padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
                                Column(Modifier.weight(1f).padding(end=10.dp)) {
                                    Text(exercise.name,color=Color(0xffdae8f4),style=type(15,21,FontWeight.SemiBold))
                                    if(exercise.id==lastPickedByCategory[target.id]) Text("Picked last time",
                                        Modifier.padding(top=4.dp),style=type(12,17,FontWeight.Medium),color=Color(0xffabc5d8))
                                }
                                Box(Modifier.size(32.dp).background(Color(0xff354654),CircleShape),contentAlignment=Alignment.Center) {
                                    Glyph(13,Color(0xffcce2f4),rowShift(interaction).size(20.dp))
                                }
                            }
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
    workout: Workout,
    workoutStartEpochMs: Long,
    onBrowse: ((Page) -> Unit)?,
    database: AppDatabase,
    repository: WorkoutRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var setNotice by remember(item.id) { mutableStateOf("") }
    var adding by remember(item.id) { mutableStateOf(false) }
    var confirmRemove by remember(item.id) { mutableStateOf(false) }
    var editingSet by rememberSaveable(item.id) { mutableStateOf<String?>(null) }
    val previous by remember(database,item.exerciseIdSnapshot,workoutStartEpochMs) {
        database.dao().observePriorExercisePerformance(item.exerciseIdSnapshot,workoutStartEpochMs)
            .distinctUntilChanged().map { rows ->
                val sessions=rows.groupBy { it.workoutId }
                val last=sessions.values.firstOrNull().orEmpty()
                val key=last.lastOrNull()?.set?.recordKey()
                val record=bestSets(rows.map { it.set }).firstOrNull { it.recordKey()==key }
                val winner=rows.firstOrNull { it.set.id==record?.id }?.workoutId
                last to sessions[winner].orEmpty()
            }.flowOn(Dispatchers.Default)
    }.collectAsState(initial=emptyList<PerformanceEntry>() to emptyList<PerformanceEntry>())
    Column(modifier.fillMaxSize()) {
        Top(onBack,"Exercises") {
            SessionClock(workout,true)
            if (onBrowse != null) GlyphButton(7,"Minimize workout") { onBrowse(Page.Home) }
        }
        LazyColumn(Modifier.weight(1f).arrival(340,1),contentPadding=pagePadding) {
            item {
                val label = categories.find { it.id == item.categoryIdSnapshot }?.displayLabel() ?: item.categoryNameSnapshot
                Heading(item.exerciseNameSnapshot, listOf(item.muscleGroupNameSnapshot,label).distinct().joinToString(" / "))
                Section("${sets.count { it.completedAtEpochMs>0 && it.hasRequiredValues() }} saved sets")
            }
            itemsIndexed(sets,key={ _,set -> set.id }) { index,set ->
                if(set.completedAtEpochMs>0 && index!=sets.lastIndex && editingSet!=set.id) {
                    Row(Modifier.fillMaxWidth().heightIn(min=55.dp).tap({ editingSet=set.id })
                        .padding(vertical=12.dp), verticalAlignment=Alignment.CenterVertically,
                        horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        Glyph(11)
                        Text("Set ${index+1}",style=typeScale.labelLarge,color=Action)
                        Text(set.description(),Modifier.weight(1f),style=typeScale.labelLarge,color=Action)
                        Small("Edit")
                    }
                    Line()
                } else {
                    Column(Modifier.arrival().padding(vertical=8.dp)) {
                        MuscleCard {
                            SetEditor(index+1,set,repository)
                            if(editingSet==set.id && index!=sets.lastIndex && set.completedAtEpochMs>0)
                                Link("Done editing") { editingSet=null }
                        }
                    }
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
                            if (source == null) repository.addSet(item.id)
                            else if (!repository.repeatSet(item.id, source)) {
                                setNotice = "The set changed. Check the latest values before repeating."
                            }
                        } finally { adding = false }
                    }
                }
                if(setNotice.isNotEmpty()) Panel { Text(setNotice) }
                Actions {
                    Link(if(last==null) "Add first set" else "Add set",Modifier.weight(1f),icon=13,soft=true,enabled=!adding) { append(null) }
                    if(last!=null && last.completedAtEpochMs>0 && last.hasRequiredValues()) {
                        VerticalDivider(color=Rule)
                        Link("Repeat last set",Modifier.weight(1f),enabled=!adding) { append(last) }
                    }
                }
                if(sets.any { !it.hasRequiredValues() }) Small("Fill in each draft to complete this exercise.")
            }
            item {
                Panel {
                    val (last,best)=previous
                    val shared = last.isNotEmpty() && last === best
                    SessionStrip(last, if (shared) "Last & best session" else "Last session")
                    if (!shared && best.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        SessionStrip(best, "Best session")
                    }
                }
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
private fun SessionStrip(recent: List<PerformanceEntry>, title: String = "Last session") {
    val stamp = recent.firstOrNull()?.let { dateLabel(it.workoutStartedAtEpochMs) }
    if (compact || largeType) {
        Text(title, fontWeight = FontWeight.Bold)
        if (stamp != null) Small(stamp, Modifier.padding(top = 4.dp))
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), fontWeight = FontWeight.Bold)
            if (stamp != null) Small(stamp)
        }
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

@Composable internal fun SetTiles(rows:List<PerformanceEntry>, peaks:Map<Boolean,Int>, timeline:Boolean=false, bestResults:Boolean=false) {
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
                                Text(if (bestResults) dateLabel(row.workoutStartedAtEpochMs).substringBefore(" ·")
                                    else "SET "+(start+index+1).toString().padStart(2,'0'),color=Color(0xffa6bfd3),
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
