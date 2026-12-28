package com.lydicrest.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.lydicrest.app.data.*
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn

@Composable
fun ProgressScreen(database: AppDatabase, groups: List<MuscleGroup>, nowEpochMs: Long) {
    val dao = database.dao()
    val exercises by LocalTabData.current.exercises.collectAsState()
    var selectedExerciseId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = exercises.firstOrNull { it.id == selectedExerciseId }
    val overview = rememberLazyListState()
    var monthOffset by rememberSaveable { mutableStateOf(0) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var search by rememberSaveable { mutableStateOf("") }
    var showAll by rememberSaveable { mutableStateOf(false) }
    val period = remember(nowEpochMs, monthOffset) {
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(nowEpochMs).atZone(zone).toLocalDate()
        ReviewPeriod(YearMonth.from(today).plusMonths(monthOffset.toLong()), today, zone)
    }
    BackHandler(selected != null) { selectedExerciseId = null }
    if (selected != null) {
        val detail = rememberLazyListState()
        val history by remember(dao, selected.id) { dao.observeExercisePerformance(selected.id) }
            .collectAsState(initial = emptyList())
        LazyColumn(state = detail, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Column {
                    Heading(selected.name, "All sessions", { selectedExerciseId = null })
                    Text("${history.size} completed sets")
                }
            }
            if (history.isEmpty()) item { EmptyNote("No recorded sets", "Completed sets for this exercise will appear here.") }
            if (history.isNotEmpty()) item {
                val months = remember(history, period) { exerciseMonths(history.map { it.set }, period) }
                ExerciseTrend(months)
            }
            if (history.isNotEmpty()) item {
                LedgerRow(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Best logged", style = MaterialTheme.typography.titleMedium)
                        bestSets(history.map { it.set }).forEach { Text(it.description()) }
                    }
                }
            }
            items(history, key = { it.set.id }) { entry ->
                LedgerRow(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(vertical = 12.dp)) {
                        Text(entry.set.description(), style = MaterialTheme.typography.titleMedium)
                        Text(DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm").format(
                            Instant.ofEpochMilli(entry.workoutStartedAtEpochMs).atZone(ZoneId.systemDefault()),
                        ))
                    }
                }
            }
        }
        return
    }

    val report = key(period) {
        remember(dao, period) {
            combine(dao.reviewWorkouts(period.priorStart, period.end),
                dao.reviewSets(period.priorStart, period.end)) { sessions, rows ->
                monthlyReview(period, sessions, rows.map { ReviewSet(it.exerciseId, it.groupId, it.set) })
            }.flowOn(Dispatchers.Default)
        }.collectAsState(initial = null).value
    }
    val names = remember(exercises) { exercises.associate { it.id to it.name } }
    val choices = remember(exercises, search, report) {
        exercises.filter { it.name.contains(search.trim(), ignoreCase = true) }
            .sortedByDescending { report?.exerciseCounts?.get(it.id) ?: 0 }
    }
    LazyColumn(state = overview, modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Caption("Monthly totals")
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                MonthArrow("Previous", true) { monthOffset-- }
                Text(period.month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                    Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                MonthArrow("Next", monthOffset < 0) { monthOffset++ }
            }
            if (monthOffset < 0) FluidTextButton({ monthOffset = 0 }) { Text("This month") }
        }
        if (report == null) {
            item { Box(Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(26.dp))
            } }
        } else {
            item {
                Panel {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        val previous = period.previous.format(DateTimeFormatter.ofPattern("MMM yyyy"))
                        Caption(if (monthOffset == 0) "Compared with $previous · days 1–${period.previousDays}"
                            else "Compared with $previous")
                        Row(Modifier.fillMaxWidth()) {
                            Total("Sets", report.setCount, report.priorCount)
                            Total("Workouts", report.sessions, report.priorSessions)
                            Total("Minutes", (report.timeMs / 60000).toInt(), (report.priorTimeMs / 60000).toInt())
                        }
                        HorizontalDivider()
                        Row(Modifier.fillMaxWidth().selectableGroup()) {
                            Ring("Days", report.days.size, period.days, Amber, tab == 0) { tab = 0 }
                            Ring("Groups", groups.count { it.id in report.groups }, groups.size, Latte, tab == 1) { tab = 1 }
                            Ring("Improved", report.gains.size, report.comparable, Color(0xFFC9A298), tab == 2) { tab = 2 }
                        }
                    }
                }
            }
            item {
                when (tab) {
                    0 -> TrainingDays(report, period)
                    1 -> Distribution(report, groups)
                    else -> Improvements(report, names) { selectedExerciseId = it }
                }
            }
        }
        item {
            HorizontalDivider()
            Spacer(Modifier.height(16.dp))
            Caption("Exercise trends")
            OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Find an exercise") },
                trailingIcon = { if (search.isNotEmpty()) FluidTextButton({ search = "" }) { Text("Clear") } })
        }
        items(if (showAll || search.isNotBlank()) choices else choices.take(4), key = { it.id }) { exercise ->
            val count = report?.exerciseCounts?.get(exercise.id) ?: 0
            ExerciseRow(exercise.name, if (count == 0) "All time  →" else "$count sets  →") {
                selectedExerciseId = exercise.id
            }
        }
        if (choices.isEmpty() && search.isNotBlank()) item { Text("No matching exercises", color = Mist) }
        if (choices.size > 4 && search.isBlank()) item {
            FluidTextButton({ showAll = !showAll }) { Text(if (showAll) "Show fewer" else "All exercises"); Chevron(showAll) }
        }
    }
}

@Composable
private fun ExerciseTrend(months: Map<YearMonth, List<LoggedSet>>) {
    val last = months.keys.last()
    var focus by rememberSaveable(last) { mutableIntStateOf(5) }
    val peak = months.values.maxOf { it.size }.coerceAtLeast(1)
    val active = months.entries.elementAt(focus)
    Panel {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Caption("Sets · six months")
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val barWidth = (maxWidth / 6).coerceAtLeast(48.dp)
                Row(Modifier.horizontalScroll(rememberScrollState(), reverseScrolling = true).selectableGroup()) {
                    months.entries.forEachIndexed { index, (month, sets) ->
                        val selected = index == focus
                        val tint = if (selected) Amber else Mist
                        Column(Modifier.width(barWidth).selectable(selected, role = Role.Tab, onClick = { focus = index }),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(sets.size.toString(), color = tint, style = MaterialTheme.typography.bodySmall)
                            Box(Modifier.height(64.dp), contentAlignment = Alignment.BottomCenter) {
                                Spacer(Modifier.width(13.dp).height((2 + 58f * sets.size / peak).dp)
                                    .background(if (selected) Amber else Color(0xFF746760),
                                        androidx.compose.foundation.shape.RoundedCornerShape(5.dp)))
                            }
                            Text(month.format(DateTimeFormatter.ofPattern("MMM")), color = tint,
                                style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
            Text(active.key.format(DateTimeFormatter.ofPattern("MMMM yyyy")), style = MaterialTheme.typography.titleMedium)
            if (active.value.isEmpty()) Text("No sets this month", color = Mist)
            else bestSets(active.value).forEach { Text("Best · ${it.description()}", color = Latte) }
        }
    }
}

@Composable
private fun MonthArrow(label: String, enabled: Boolean, go: () -> Unit) {
    IconButton(onClick = go, enabled = enabled, modifier = Modifier.semantics { contentDescription = label }) {
        Text(if (label == "Previous") "‹" else "›", style = MaterialTheme.typography.headlineLarge)
    }
}

@Composable
private fun RowScope.Total(label: String, value: Int, before: Int) {
    val delta = value - before
    Column(Modifier.weight(1f)) {
        Text(label, color = Mist, style = MaterialTheme.typography.bodySmall)
        Text(value.toString(), style = MaterialTheme.typography.headlineMedium)
        Text(if (delta > 0) "+$delta" else if (delta == 0) "Same" else delta.toString(),
            color = if (delta > 0) Latte else Mist, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun RowScope.Ring(label: String, value: Int, total: Int, color: Color, active: Boolean, select: () -> Unit) {
    val ratio = animateFloatAsState(if (total > 0) value.toFloat() / total else 0f,
        tween(320, easing = glide), label = label)
    Column(Modifier.weight(1f).selectable(active, role = Role.Tab, onClick = select).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.widthIn(max = 94.dp).fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 5.dp.toPx()
                val diameter = size.minDimension - stroke
                drawCircle(Color(0xFF484445), diameter / 2, style = Stroke(stroke))
                if (ratio.value > 0f) drawArc(color, -90f, ratio.value * 360f, false,
                    Offset(stroke/2, stroke/2), Size(diameter, diameter), style = Stroke(stroke, cap = StrokeCap.Round))
            }
            Text(if (total == 0) "—" else "$value/$total", style = MaterialTheme.typography.labelLarge)
        }
        Text(label, color = if (active) Cream else Mist, style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.width(22.dp).height(2.dp).background(if (active) color else Color.Transparent))
    }
}

@Composable
private fun TrainingDays(report: MonthlyReview, period: ReviewPeriod) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Training rhythm", style = MaterialTheme.typography.titleLarge)
        Text("${report.days.size} training days · ${formatDuration(report.timeMs)} total", color = Mist)
        if (report.days.isEmpty()) {
            Text("Finish a workout to light up a day. Tap Groups or Improved to explore those rings.", color = Mist)
        } else {
            val start = period.month.atDay(1).dayOfWeek.value - 1
            val weeks = (start + period.month.lengthOfMonth() + 6) / 7
            Column(Modifier.fillMaxWidth().clearAndSetSemantics {
                contentDescription = "Training days: " + report.days.keys.sorted().joinToString()
            }) {
                Row(Modifier.fillMaxWidth()) {
                    "MTWTFSS".forEach { day ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text(day.toString(), color = Mist, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                repeat(weeks) { week ->
                    Row(Modifier.fillMaxWidth()) {
                        repeat(7) { column ->
                            val day = week * 7 + column - start + 1
                            val trained = day in report.days
                            Box(Modifier.weight(1f).padding(vertical = 3.dp), contentAlignment = Alignment.Center) {
                                if (day in 1..period.month.lengthOfMonth()) {
                                    Box(Modifier.sizeIn(minWidth = 30.dp, minHeight = 30.dp)
                                        .background(if (trained) Mocha else Color.Transparent,
                                            androidx.compose.foundation.shape.CircleShape),
                                        contentAlignment = Alignment.Center) {
                                        Text(day.toString(), color = when {
                                            trained -> Cream
                                            day > period.days -> Mist.copy(alpha = .45f)
                                            else -> Mist
                                        }, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Text("Highlighted days include a finished workout. Sets count on the day you logged them.",
                style = MaterialTheme.typography.bodySmall, color = Mist)
        }
    }
}

@Composable
private fun Distribution(report: MonthlyReview, groups: List<MuscleGroup>) {
    val missed = groups.filter { it.id in report.priorGroups && it.id !in report.groups }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Where your sets went", style = MaterialTheme.typography.titleLarge)
        if (missed.isNotEmpty()) {
            Text("Trained last period, no sets yet · " + missed.joinToString { it.name }, color = Latte)
        }
        if (report.setCount == 0) Text("No completed sets this month.", color = Mist)
        groups.filter { it.id in report.groups }.sortedByDescending { report.groups[it.id] }.forEach { group ->
            val count = report.groups.getValue(group.id)
            val share = count.toFloat() / report.setCount
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(group.name, Modifier.weight(1f))
                Text("$count sets · ${(share * 100).toInt()}%", color = Mist)
            }
            LinearProgressIndicator(progress = { share }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun Improvements(report: MonthlyReview, names: Map<String, String>, open: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Improved exercises", style = MaterialTheme.typography.titleLarge)
        Text("Best sets compared across matching formats, units and machine settings.",
            color = Mist, style = MaterialTheme.typography.bodySmall)
        if (report.comparable == 0) Text("No matching exercises in both periods yet. Repeat an exercise to compare its best sets.")
        else if (report.gains.isEmpty()) Text("No higher bests among ${report.comparable} comparable exercises.")
        report.gains.forEach { gain ->
            LedgerRow {
                Column(Modifier.fillMaxWidth().clickable(enabled = gain.exerciseId in names) {
                    open(gain.exerciseId)
                }.padding(vertical = 12.dp)) {
                    Text(names[gain.exerciseId] ?: "Exercise", style = MaterialTheme.typography.titleMedium)
                    Text("${gain.before.description()}  →  ${gain.after.description()}", color = Latte)
                }
            }
        }
    }
}
