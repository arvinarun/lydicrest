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

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn

private val monthName=DateTimeFormatter.ofPattern("MMMM yyyy")
@Composable fun ProgressScreen(database: AppDatabase, groups: List<MuscleGroup>, nowEpochMs: Long,
    selectedExerciseId: String?, select:(String?)->Unit) {
    val dao = database.dao()
    val exercises by LocalTabData.current.exercises.collectAsState()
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
    // Keep the report subscribed while viewing a detail so Back retains its scroll anchor.
    val overviewData = key(period) {
        remember(dao, period) {
            combine(dao.reviewWorkouts(period.priorStart, period.end),
                dao.reviewSets(period.month.minusMonths(5).atDay(1).atStartOfDay(period.zone).toInstant().toEpochMilli(),period.end)) { sessions, rows ->
                val counts=mutableMapOf<String,IntArray>()
                val window=rows.mapNotNull { row ->
                    val time=row.set.completedAtEpochMs
                    if(row.set.hasRequiredValues()) {
                        val date=YearMonth.from(Instant.ofEpochMilli(time).atZone(period.zone))
                        val i=5-java.time.temporal.ChronoUnit.MONTHS.between(date,period.month).toInt()
                        if(i in 0..5) counts.getOrPut(row.exerciseId) { IntArray(6) }[i]++
                    }
                    if(time>=period.priorStart) ReviewSet(row.exerciseId,row.groupId,row.set) else null
                }
                monthlyReview(period,sessions,window) to counts
            }.flowOn(Dispatchers.Default)
        }.collectAsState(initial = null).value
    }
    val report=overviewData?.first
    val categories by LocalTabData.current.categories.collectAsState()
    val muscleSets = remember(overviewData, exercises) {
        exercises.groupBy { it.categoryId }.mapValues { (_, options) ->
            options.sumOf { overviewData?.second?.get(it.id)?.last() ?: 0 }
        }
    }
    val groupNames=remember(categories,groups) {
        categories.associate { target -> target.id to groups.find { it.id==target.muscleGroupId }?.name.orEmpty() }
    }
    BackHandler(selectedExerciseId!=null) { select(null) }
    if (selectedExerciseId!=null) {
        Column {
            Top({ select(null) })
            if (selected==null) return@Column
            val detail = key(selected.id,period) {
                remember(dao,selected.id,period) {
                    dao.observeExercisePerformance(selected.id).map { history ->
                        buildExerciseReport(history,period)
                    }.flowOn(Dispatchers.Default)
                }.collectAsState(initial=null).value
            }
            if(detail==null) { Loading("Preparing report…"); return@Column }
            LazyColumn(Modifier.fillMaxSize().arrival(340,1),contentPadding=pagePadding) {
                item {
                    Heading(selected.name,"${detail.count} completed sets")
                    if(detail.count==0) Copy("No records yet. Complete a set in a workout to see it here.")
                    else {
                        ExerciseTrend(detail.months)
                        SummitBest(detail.bests)
                        Section("All sessions")
                    }
                }
                itemsIndexed(detail.sessions,key={ _,rows -> rows.first().workoutId }) { index,rows ->
                    SessionMilestone(rows,detail.peaks,index==0,index==detail.sessions.lastIndex)
                }
            }
        }
        return
    }

    val names = remember(exercises) { exercises.associate { it.id to it.name } }
    val choices = remember(exercises, search, report) {
        exercises.filter { it.name.contains(search.trim(), ignoreCase = true) }
            .sortedByDescending { report?.exerciseCounts?.get(it.id) ?: 0 }
    }
    LazyColumn(state=overview,modifier=Modifier.fillMaxSize(),contentPadding=pagePadding) {
        item {
            Heading("Progress","Monthly totals")
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                GlyphButton(6,"Previous month") { monthOffset-- }
                Text(period.month.format(monthName),Modifier.weight(1f),style=typeScale.titleLarge,textAlign=TextAlign.Center)
                GlyphButton(5,"Next month",monthOffset<0) { monthOffset++ }
            }
            if (monthOffset<0) Link("This month") { monthOffset=0 }
        }
        if(report==null) item { Loading("Preparing report…") }
        else {
            item(key="month_${period.month}") {
                MonthPanel(report,period)
                Rail(listOf("Days","Groups","Improved"),tab,counts=listOf(
                    "${report.days.size} / ${period.days}",
                    "${groups.count { it.id in report.groups }} / ${groups.size}",
                    if(report.comparable==0) "—" else "${report.gains.size} / ${report.comparable}"
                )) { tab=it }
            }
            item(key="analysis_$tab") {
                Column(Modifier.arrival(250)) {
                    when(tab) {
                        0 -> Calendar(report,period)
                        1 -> {
                            Section("Muscle coverage")
                            if(report.setCount==0) Copy("No completed sets this month.")
                            groups.filter { it.id in report.groups || it.id in report.priorGroups }
                                .sortedByDescending { report.groups[it.id] ?: 0 }.forEach { group ->
                                    val n=report.groups[group.id] ?: 0
                                    Column(Modifier.arrival().padding(top=8.dp,bottom=16.dp)) {
                                        Text("${group.name} · $n sets · ${n*100L/report.setCount.coerceAtLeast(1)}%")
                                        ProgressIndicator(n,report.setCount)
                                        Small("Previously ${report.priorGroups[group.id] ?: 0}")
                                        val breakdown = categories.filter { it.muscleGroupId == group.id &&
                                            it.name != group.name && (muscleSets[it.id] ?: 0) > 0 }
                                        if (breakdown.isNotEmpty()) Small(
                                            breakdown.joinToString("  ·  ") { "${it.name} ${muscleSets[it.id]}" },
                                            Modifier.padding(top=6.dp), Action
                                        )
                                    }
                                    Line()
                                }
                        }
                        else -> {
                            Section("Improved bests")
                            if(report.gains.isEmpty()) Copy(if(report.comparable>0) "No higher results yet." else "No comparable measurements yet.")
                            report.gains.forEach { gain ->
                                val label="${names[gain.exerciseId] ?: "Exercise"} · ${gain.before.description()} → ${gain.after.description()}"
                                if (gain.exerciseId in names) ActionText(label) { select(gain.exerciseId) } else Copy(label)
                            }
                        }
                    }
                }
            }
        }
        item {
            Section("Exercise trends")
            Field("Search exercises",search,search=true) { search=it }
            if (choices.isEmpty() && search.isNotBlank()) Copy("No matching exercises")
        }
        items(if(showAll || search.isNotBlank()) choices else choices.take(4), key={ it.id }) { exercise ->
            val count=report?.exerciseCounts?.get(exercise.id) ?: 0
            TrendRow(exercise.name,groupNames[exercise.categoryId].orEmpty(),count,
                overviewData?.second?.get(exercise.id) ?: emptyVolume) { select(exercise.id) }
            Line()
        }
        if(choices.size>4 && search.isBlank()) item { Link(if(showAll) "Show fewer" else "All exercises") { showAll=!showAll } }
    }
}
@Composable private fun MonthPanel(report:MonthlyReview,period:ReviewPeriod) {
    val shape=RoundedCornerShape(17.dp)
    val series=List(period.days) { report.setsByDay[it+1] ?: 0 }
    val peak=series.maxOrNull()?.coerceAtLeast(1) ?: 1
    Column(Modifier.fillMaxWidth().padding(top=8.dp,bottom=16.dp).arrival(390)
        .clip(shape).highGradient(125,0f to Wash,.58f to SurfaceTone,1f to Wash)
        .border(1.dp,Color(0x1fc4d6e4),shape).padding(19.dp,18.dp,19.dp,14.dp)) {
        Small("Training overview · ${period.month.format(monthName)}")
        Row(Modifier.fillMaxWidth().padding(top=12.dp),horizontalArrangement=Arrangement.SpaceBetween) {
            val average = if (report.sessions > 0) "${kotlin.math.floor(report.timeMs / 60000.0 / report.sessions + .5).toLong()} avg" else "— avg"
            Total("Sets",report.setCount,"${series.maxOrNull() ?: 0} peak/day",Action)
            Total("Workouts",report.sessions,"${report.days.size} ${if (report.days.size == 1) "day" else "days"}",Sage)
            Total("Minutes",(report.timeMs/60000).toInt(),average,Plum)
        }
        val anim=remember { Animatable(0f) }
        val duration=520+8*(series.size-1)
        LaunchedEffect(series) { anim.snapTo(0f); anim.animateTo(1f,tween(duration,easing=LinearEasing)) }
        Canvas(Modifier.padding(top=12.dp).fillMaxWidth().height(36.dp).semantics {
            contentDescription="Daily sets: "+series.joinToString()
        }) {
            val gap=4.dp.toPx()
            val width=(size.width-gap*(series.size-1))/series.size
            series.forEachIndexed { i,n ->
                val f=glide.transform(((anim.value*duration-8*i)/520).coerceIn(0f,1f))
                val height=(if(n==0) 3f else 5f+31f*n/peak)*density*(.05f+.95f*f)
                drawRoundRect(if(n==0) Color(0x35ffffff) else Blue,Offset(i*(width+gap),size.height-height),
                    Size(width,height),CornerRadius(3.dp.toPx()))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top=5.dp),horizontalArrangement=Arrangement.SpaceBetween) {
            Text("Daily sets",style=type(11,16),color=Muted)
            Text(if(period.days==1) "Day 1" else "Days 1–${period.days}",style=type(11,16),color=Muted)
        }
    }
}
@Composable private fun Total(label:String,value:Int,detail:String,tint:Color) {
    Column {
        Text(label,style=type(14,20,FontWeight.SemiBold),color=tint)
        Text(value.toString(),Modifier.padding(vertical=3.dp),style=typeScale.headlineLarge,color=Ink)
        Text(detail,color=tint,style=typeScale.bodySmall)
    }
}
@Composable private fun Calendar(report:MonthlyReview,period:ReviewPeriod) {
    Section("Training rhythm")
    Copy(if(report.days.isEmpty()) "Finish a workout to mark your first day." else "${report.days.size} days · ${formatDuration(report.timeMs)}")
    val start=period.month.atDay(1).dayOfWeek.value-1
    Column(Modifier.arrival(390).clearAndSetSemantics { contentDescription="Training days: "+report.days.keys.sorted().joinToString() },
        verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            "MTWTFSS".forEach { day -> Box(Modifier.weight(1f),contentAlignment=Alignment.Center) { Small(day.toString()) } }
        }
        repeat((start+period.month.lengthOfMonth()+6)/7) { week ->
            Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                repeat(7) { i ->
                    val day=week*7+i-start+1
                    Box(Modifier.weight(1f).alpha(if(day>period.days) .35f else 1f)
                        .background(if(day in report.days) Slate else Color.Transparent,RoundedCornerShape(12.dp))
                        .padding(vertical=9.dp),contentAlignment=Alignment.Center) {
                        if(day in 1..period.month.lengthOfMonth()) Text(day.toString())
                    }
                }
            }
        }
    }
}
@Composable private fun ExerciseTrend(months:Map<YearMonth,List<LoggedSet>>) {
    var focus by rememberSaveable(months.keys.last()) { mutableIntStateOf(5) }
    val peak=months.values.maxOf { it.size }.coerceAtLeast(1)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width=((maxWidth-30.dp)/6).coerceAtLeast(48.dp)
        Row(Modifier.horizontalScroll(rememberScrollState(),reverseScrolling=true).selectableGroup().padding(vertical=10.dp),
            verticalAlignment=Alignment.Bottom,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            months.entries.forEachIndexed { i,(month,sets) ->
                val active=focus==i
                val growth=remember { Animatable(.1f) }
                LaunchedEffect(Unit) { growth.animateTo(1f,tween(400)) }
                Column(Modifier.width(width).tap({focus=i},checked=active,tab=true).padding(4.dp),
                    verticalArrangement=Arrangement.spacedBy(8.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                    Text(sets.size.toString(),color=Action,style=typeScale.labelLarge)
                    Spacer(Modifier.fillMaxWidth(.65f).height((4+90f*sets.size/peak).dp)
                        .graphicsLayer { scaleY=growth.value;transformOrigin=TransformOrigin(.5f,1f) }
                        .background(if(active) Blue else Color(0xff82988f),RoundedCornerShape(8.dp)))
                    Text(month.format(DateTimeFormatter.ofPattern("MMM")),style=typeScale.labelLarge,color=Action)
                }
            }
        }
    }
    val month=months.entries.elementAt(focus)
    Panel {
        Text(month.key.format(monthName),fontWeight=FontWeight.Bold)
        Copy(bestSets(month.value).joinToString(" · ") { it.description() }.ifBlank { "No sets this month" })
    }
}

internal data class ExerciseReport(
    val count:Int,
    val months:Map<YearMonth,List<LoggedSet>>,
    val sessions:List<List<PerformanceEntry>>,
    val bests:List<PerformanceEntry>,
    val peaks:Map<Boolean,Int>
)

internal fun buildExerciseReport(rows:List<PerformanceEntry>,period:ReviewPeriod):ExerciseReport {
    val sessions=rows.groupBy { it.workoutId }.values
        .sortedByDescending { it.first().workoutStartedAtEpochMs }
        .map { session -> session.sortedBy { it.set.sortOrder } }
    val sets=rows.map { it.set }
    val byId=rows.associateBy { it.set.id }
    return ExerciseReport(rows.size,exerciseMonths(sets,period),sessions,
        bestSets(sets).map { byId.getValue(it.id) },setPeaks(rows))
}

private val emptyVolume=IntArray(6)

@Composable private fun TrendRow(name:String,group:String,count:Int,volume:IntArray,open:()->Unit) {
    val source=remember { MutableInteractionSource() }
    val hover by source.collectIsHoveredAsState()
    val motion=MotionOn.current
    val offset=animateFloatAsState(if(hover) 3f else 0f,tween(if(motion) 320 else 0,easing=glide),label="Trend hover")
    val growth=remember(motion) { Animatable(if(motion) .05f else 1f) }
    LaunchedEffect(growth) { if(motion) growth.animateTo(1f,tween(420,easing=glide)) }
    val peak=volume.max().coerceAtLeast(1)
    Row(Modifier.fillMaxWidth().heightIn(min=76.dp).tap(open,source=source).padding(2.dp,12.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(if(compact) 9.dp else 15.dp)) {
        Column(Modifier.weight(1f).graphicsLayer { translationX=offset.value*density },
            verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Text(name,color=Color(0xffe9f0f5),style=type(16,21,FontWeight.Bold))
            val label=when(count) { 0->"All time";1->"1 set";else->"$count sets" }
            Text(if(group.isEmpty()) label else "$group · $label",color=Muted,style=type(13,18))
        }
        Canvas(Modifier.size(56.dp,32.dp).semantics {
            contentDescription="Monthly sets, oldest first: "+volume.joinToString()
        }.graphicsLayer { scaleY=growth.value;transformOrigin=TransformOrigin(.5f,1f) }) {
            volume.forEachIndexed { i,n ->
                val h=(if(n==0) 3f else maxOf(5f,30f*n/peak))*density
                val tone=when { n==0->Color(0xff424c55);i==5->Color(0xffc4e3f8);else->Color(0xff758c9f) }
                drawRoundRect(tone,Offset(i*10f*density,size.height-h),Size(6.dp.toPx(),h),CornerRadius(4.dp.toPx()))
            }
        }
        Glyph(5,modifier=rowShift(source))
    }
}

@Composable private fun SummitBest(records:List<PerformanceEntry>) {
    Box(Modifier.fillMaxWidth().padding(top=16.dp,bottom=24.dp).clip(RoundedCornerShape(18.dp))
        .highGradient(110,0f to Color(0xff24313c),1f to Color(0xff334859))) {
        Canvas(Modifier.align(Alignment.BottomEnd).fillMaxWidth(.44f).aspectRatio(150f/96)) {
            scale(size.width/150f,pivot=Offset.Zero) {
                val contour=Brush.horizontalGradient(0f to Color.Transparent,.6f to Color(0xffadcede),1f to Color(0xffadcede),endX=150f)
                repeat(13) { i ->
                    translate(top=i*5f) {
                        drawPath(path("M0 89L31 66 48 ${70-i} 79 45 89 48 118 ${16+i} 137 35 155 27"),
                            contour,alpha=.72f-i*.046f,style=Stroke(.85f))
                    }
                }
                val flag=path("M118 16V4l11 3-11 3")
                drawPath(flag,Color(0xffbbd9ed))
                drawPath(flag,Color(0xffe3f3ff),style=Stroke(1f))
            }
        }
        Column(Modifier.padding(19.dp,17.dp).fillMaxWidth(.78f)) {
            Text("Best logged",color=Color(0xffc4dbed),style=type(14,18,FontWeight.Bold,0f))
            records.forEachIndexed { i,entry ->
                Spacer(Modifier.height(if(i==0) 7.dp else 14.dp))
                Text(entry.set.description(),style=type(25,31,FontWeight.Bold,-1f))
                Text(dateLabel(entry.workoutStartedAtEpochMs),Modifier.padding(top=4.dp),
                    color=Color(0xffc4d4e1),style=type(12,16))
            }
        }
    }
}

@Composable private fun SessionMilestone(rows:List<PerformanceEntry>,peaks:Map<Boolean,Int>,first:Boolean,last:Boolean) {
    Column(Modifier.fillMaxWidth().drawBehind {
        val center=Offset(5.dp.toPx(),11.5.dp.toPx())
        val line=Color(0xff394853)
        if(!first) drawLine(line,Offset(center.x,0f),center,1.dp.toPx())
        if(!last) drawLine(line,center,Offset(center.x,size.height),1.dp.toPx())
        if(first) drawCircle(Color(0x14a6c1d6),8.5.dp.toPx(),center)
        drawCircle(if(first) Color(0xffbcd6e8) else Color(0xff20272c),4.5.dp.toPx(),center)
        drawCircle(Color(0xff88a5b9),4.5.dp.toPx(),center,style=Stroke(1.5.dp.toPx()))
    }.padding(start=24.dp,bottom=21.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            Text(dateLabel(rows.first().workoutStartedAtEpochMs),Modifier.weight(1f),style=type(15,23,FontWeight.Bold))
            Small(if(rows.size==1) "1 set" else "${rows.size} sets")
        }
        SetTiles(rows,peaks,timeline=true)
    }
}


