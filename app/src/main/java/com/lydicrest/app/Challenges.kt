package com.lydicrest.app

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.app.NotificationManager
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.room.withTransaction
import com.lydicrest.app.data.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.time.*
import java.time.format.DateTimeFormatter

private val shortDate=DateTimeFormatter.ofPattern("d MMM yyyy")
private fun LocalDate.label()=format(shortDate)
private fun Long.clock()=Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))
internal val LocalChallenges=compositionLocalOf<ChallengeBook?> { null }

internal class ChallengeBook(val db:AppDatabase,val scope:CoroutineScope, observation:CoroutineScope) {
    val plans=db.challenges().watch().map { rows -> rows.map { it.read() } }.flowOn(Dispatchers.Default)
        .stateIn(observation,SharingStarted.WhileSubscribed(5000), emptyList())
    var error by mutableStateOf(false)
    fun change(id:String, edit:(Challenge?)->Challenge?) {
        scope.launch(Dispatchers.IO) {
            try {
                db.withTransaction {
                    val dao=db.challenges()
                    val updated=edit(dao.get(id)?.read())
                    if(updated==null) dao.remove(id) else dao.save(updated.row())
                }
            } catch(e:Exception) {
                if(e is CancellationException) throw e
                withContext(Dispatchers.Main) { error=true }
            }
        }
    }
    fun log(id:String,day:LocalDate,value:Int) = change(id) { c ->
        if(c==null || !c.scheduled(day) || day>LocalDate.now()) c
        else c.copy(logs=c.logs+CheckIn(day,value))
    }
}

@Composable internal fun ChallengeHost(db:AppDatabase,content:@Composable ()->Unit) {
    val scope=LocalWriteScope.current
    val observation=rememberCoroutineScope()
    val book=remember(db) { ChallengeBook(db,scope,observation) }
    val context=LocalContext.current.applicationContext
    LaunchedEffect(book) {
        if(db === AppDatabase.get(context)) db.challenges().watch().collect { scheduleChallenges(context) }
    }
    CompositionLocalProvider(LocalChallenges provides book) { content() }
    if(book.error) Overlay({book.error=false}) { close ->
        Copy("Couldn’t save that challenge change. Please try again.",true)
        Link("Close",action=close)
    }
}

@Composable private fun todayDate():LocalDate {
    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) { while(true) {
        today=LocalDate.now()
        delay(Duration.between(Instant.now(),today.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant())
            .toMillis().coerceIn(1000L,60000L))
    } }
    return today
}

@Composable private fun Checkpoint(fraction:Float, done:Boolean, first:Boolean, last:Boolean) {
    val progress=androidx.compose.animation.core.animateFloatAsState(fraction.coerceIn(0f,1f),
        androidx.compose.animation.core.tween(if(MotionOn.current) 360 else 0,easing=glide),label="Goal")
    Box(Modifier.width(32.dp).fillMaxHeight(),contentAlignment=Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r=13.dp.toPx()
            val gap=Offset(0f,r+4.dp.toPx())
            if(!first) drawLine(Slate,Offset(center.x,0f),center-gap,1.dp.toPx())
            if(!last) drawLine(Slate,center+gap,Offset(center.x,size.height),1.dp.toPx())
            drawCircle(Slate,r,style=Stroke(2.dp.toPx()))
            if(done) drawCircle(WeeklyFill,r)
            else {
                drawArc(WeeklyFill,-90f,360*progress.value,false,center-Offset(r,r),
                    androidx.compose.ui.geometry.Size(2*r,2*r),style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))
                drawCircle(Blue,2.dp.toPx())
            }
        }
        if(done) Glyph(11,SurfaceTone,Modifier.size(18.dp))
    }
}

@Composable internal fun DailyChecklist() {
    val book=LocalChallenges.current ?: return
    val plans by book.plans.collectAsState()
    val today=todayDate()
    var folded by rememberSaveable { mutableStateOf(false) }
    var logId by rememberSaveable { mutableStateOf<String?>(null) }
    var create by rememberSaveable { mutableStateOf(false) }
    val rows by produceState(initialValue=emptyList<Pair<Challenge,GoalDay>>(),plans,today) {
        value=withContext(Dispatchers.Default) { plans.filter { it.scheduled(today) }.mapNotNull { c ->
            c.stats(today).on(today)?.let { c to it }
        } }
    }
    Column(Modifier.padding(horizontal=gutter,vertical=12.dp)) {
        MuscleCard {
            val finished=rows.count { it.second.done }
            Row(Modifier.fillMaxWidth().tap({ folded=!folded }),verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Section("Daily challenges") }
                Small("$finished / ${rows.size}",Modifier.padding(end=8.dp))
                Chevron(!folded)
            }
            if(rows.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().padding(bottom=8.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                    rows.forEach { (_,day) ->
                        Spacer(Modifier.weight(1f).height(4.dp).background(if(day.done) WeeklyFill else Slate,RoundedCornerShape(4.dp)))
                    }
                }
            }
            Reveal(!folded) {
                Column {
                    if(rows.isEmpty() && plans.isNotEmpty()) Copy("Nothing scheduled today.")
                    rows.forEachIndexed { index,(c,d) -> key(c.id) {
                        val habit=c.kind==GoalKind.HABIT
                        val complete=if(c.kind==GoalKind.TOTAL) d.value>=d.target else d.done
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).heightIn(min=64.dp).tap({
                            if(habit && !d.done) book.change(c.id) { current ->
                                if(current==null || current.logs.any { it.day==today }) current
                                else current.copy(logs=current.logs+CheckIn(today,1))
                            } else logId=c.id
                        }),verticalAlignment=Alignment.CenterVertically) {
                            Checkpoint(d.value.toFloat()/d.target,d.done,index==0,index==rows.lastIndex)
                            Column(Modifier.weight(1f).padding(12.dp)) {
                                Text(c.name,style=typeScale.titleLarge,color=if(d.done) Action else Ink)
                                if(!habit) {
                                    Small(if(c.kind==GoalKind.TOTAL) "${d.value} today · ${(d.target-d.value).coerceAtLeast(0)} ${c.unit} left"
                                        else "${d.value} / ${d.target} ${c.unit}"+if(c.kind==GoalKind.WEEK) " this week" else "")

                                }
                            }
                            if(complete) Small("Done") else Glyph(13)
                        }
                    } }
                    Link("Create challenge",icon=13) { create=true }
                }
            }
        }
    }
    if(create) ChallengeEditor(book,null,today,false) { create=false }
    plans.find { it.id==logId }?.let { c -> LogSheet(book,c,today) { logId=null } }
}

@Composable private fun LogSheet(book:ChallengeBook,c:Challenge,date:LocalDate,close:()->Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val rows=c.logs.filter { it.day==date }
    val day=remember(c,date) { c.stats(date).on(date) }
    Overlay(close) { exit ->
        Section(c.name)
        Small(date.label())
        if(day!=null) Copy("${day.value} / ${day.target} ${c.unit}"+if(c.kind==GoalKind.WEEK) " this week" else "")
        if(day?.done==true && day.streak in listOf(1,7,30,100)) Small(if(day.streak==1) "✓ Complete" else "✓ ${day.streak} in a row",color=Action)
        if(selected==null && day!=null && (c.kind!=GoalKind.HABIT || rows.isEmpty())) {
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                val options=if(c.kind==GoalKind.HABIT || c.kind==GoalKind.WEEK) listOf(1)
                    else listOf(1,c.quick,(day.target-day.value).toInt()).filter { it>0 }.distinct()
                options.forEach { n -> Link("+$n",Modifier.weight(1f),soft=true) { book.log(c.id,date,n) } }
            }
        }
        if(c.kind!=GoalKind.HABIT && (day!=null || selected!=null)) {
            Field(if(selected==null) "Add ${c.unit}" else "Edit amount",text,keyboard=KeyboardType.Number) { text=it }
            val n=text.toIntOrNull()
            Primary(if(selected==null) "Log entry" else "Save entry",n!=null && n in 1..100000000) {
                val id=selected
                if(id==null) book.log(c.id,date,n!!)
                else book.change(c.id) { old -> old?.copy(logs=old.logs.map { if(it.id==id) it.copy(amount=n!!) else it }) }
                selected=null; text=""
            }
        }
        rows.asReversed().forEachIndexed { i,row ->
            Row(verticalAlignment=Alignment.CenterVertically) {
                Small("${row.stamp.clock()} · ${row.amount} ${c.unit}",Modifier.weight(1f))
                if(c.kind!=GoalKind.HABIT) Link("Edit") { selected=row.id; text=row.amount.toString() }
                Link(if(i==0) "Undo" else "Remove",color=Danger) {
                    book.change(c.id) { old -> old?.copy(logs=old.logs.filterNot { it.id==row.id }) }
                    selected=null; text=""
                }
            }
        }
        Link("Close",action=exit)
    }
}

@Composable private fun dateChooser(): (LocalDate,(LocalDate)->Unit)->Unit {
    val context=LocalContext.current
    return { day,select ->
        DatePickerDialog(context,{ _,y,m,d -> select(LocalDate.of(y,m+1,d)) },
            day.year,day.monthValue-1,day.dayOfMonth).show()
    }
}

@Composable private fun ChallengeEditor(book:ChallengeBook,original:Challenge?,today:LocalDate,renew:Boolean,close:()->Unit) {
    val context=LocalContext.current
    val choose=dateChooser()
    val ask=reminderPermission()
    var name by rememberSaveable { mutableStateOf(original?.name ?: "") }
    var kind by rememberSaveable { mutableStateOf(original?.kind ?: GoalKind.HABIT) }
    var amount by rememberSaveable { mutableStateOf((original?.amount ?: 1).toString()) }
    var unit by rememberSaveable { mutableStateOf(original?.unit ?: "reps") }
    var start by rememberSaveable { mutableStateOf(if(renew) today else original?.start ?: today) }
    var end by rememberSaveable { mutableStateOf(if(original==null || renew) start.withMonth(12).withDayOfMonth(31) else original.end) }
    var interval by rememberSaveable { mutableIntStateOf(original?.interval ?: 1) }
    var mask by rememberSaveable { mutableIntStateOf(original?.weekdays ?: 127) }
    var quick by rememberSaveable { mutableStateOf((original?.quick ?: 5).toString()) }
    var step by rememberSaveable { mutableStateOf((original?.increment ?: 1).toString()) }
    var every by rememberSaveable { mutableStateOf((original?.every ?: 1).toString()) }
    var cap by rememberSaveable { mutableStateOf(original?.cap?.takeIf { it>0 }?.toString() ?: "") }
    var completion by rememberSaveable { mutableStateOf(original?.byCompletion ?: false) }
    var alarm by rememberSaveable { mutableIntStateOf(original?.reminder ?: -1) }
    val editing=original!=null && !renew
    val locked=editing && original!!.logs.isNotEmpty()
    val grow=kind==GoalKind.GROW
    val weekly=kind==GoalKind.WEEK
    val habit=kind==GoalKind.HABIT
    var stage by rememberSaveable { mutableIntStateOf(0) }
    var advanced by rememberSaveable { mutableStateOf(false) }
    val hints=listOf("Check it off · Stretch", "Same goal · 20 pages", "Build up · Add 2 reps",
        "One total · 500 km", "Track time · 15 min", "Flexible · 3 days in 7")
    val valid=habit || (amount.toIntOrNull() in 1..100000000 &&
        (if(weekly) amount.toInt()<=7 else quick.toIntOrNull() in 1..100000000 && (kind==GoalKind.TIME || unit.isNotBlank())) &&
        (!grow || step.toIntOrNull() in 1..100000 && every.toIntOrNull() in 1..365 &&
            (cap.isBlank() || cap.toIntOrNull() in amount.toInt()..100000000)))
    val summary=when(kind) {
        GoalKind.HABIT -> "Check in once on each scheduled day"
        GoalKind.FIXED -> "$amount $unit each scheduled day"
        GoalKind.GROW -> "Start at $amount $unit · +$step every $every "+(if(completion) "completion" else "scheduled day")+
            (if(every=="1") "" else "s")+(if(cap.isBlank()) "" else " · Max $cap")
        GoalKind.TIME -> "$amount minutes each scheduled day"
        GoalKind.TOTAL -> "$amount $unit across the whole challenge"
        GoalKind.WEEK -> "$amount days in each 7-day period"
    }
    Overlay(close) { exit ->
        val focus=LocalFocusManager.current
        fun move(to:Int) { focus.clearFocus(); stage=to }
        Section(if(editing) "Edit challenge" else if(renew) "Renew challenge" else "Create challenge")
        val stages=if(habit) listOf("Goal","Schedule") else listOf("Goal","Amount","Schedule")
        val current=if(habit && stage==2) 1 else stage
        Small("Step "+(current+1)+" of "+stages.size+" · "+stages[current])
        ProgressIndicator(current+1,stages.size)
        Spacer(Modifier.height(12.dp))
        if(stage==0) {
            Field("Challenge name",name) { name=it.take(80) }
            if(locked) Copy(kind.title+" · Started "+start.label()+". Edits recalculate progress. Renew for a fresh start.")
            else {
                Small("How do you want to track it?",Modifier.padding(vertical=10.dp))
                GoalKind.entries.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth().padding(bottom=8.dp).height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        pair.forEach { option ->
                            val active=kind==option
                            val shape=RoundedCornerShape(14.dp)
                            Column(Modifier.weight(1f).fillMaxHeight().background(if(active) Color(0xff293946) else Wash,shape)
                                .border(1.dp,if(active) WeeklyFill else Rule,shape).semantics { selected=active }
                                .tap({
                                    if(kind!=option) {
                                        kind=option
                                        if(unit in listOf("check","min","times")) unit="reps"
                                    }
                                }).padding(12.dp)) {
                                Text(option.title,color=if(active) Action else Ink,style=typeScale.titleMedium)
                                Small(hints[option.ordinal])
                            }
                        }
                    }
                }
            }
            Primary("Continue",name.isNotBlank()) { move(if(habit) 2 else 1) }
        } else if(stage==1) {
            if(!habit) {
                Field(when(kind) {
                    GoalKind.TIME -> "Minutes"
                    GoalKind.TOTAL -> "Overall goal"
                    GoalKind.WEEK -> "Times per 7 days (1–7)"
                    GoalKind.GROW -> "Starting amount"
                    else -> "Daily goal"
                },amount,keyboard=KeyboardType.Number) { amount=it }
                if(!weekly && kind!=GoalKind.TIME) Field("Unit",unit) { unit=it.take(24) }
            }
            if(grow) {
                Field("Increase by",step,keyboard=KeyboardType.Number) { step=it }
                Field(if(completion) "Every N completions" else "Every N scheduled days",every,keyboard=KeyboardType.Number) { every=it }
            }
            if(!weekly) {
                Link(if(advanced) "Fewer options" else "More options",endIcon=7) { advanced=!advanced }
                Reveal(advanced) {
                    Column {
                        Field("Quick-add amount",quick,keyboard=KeyboardType.Number) { quick=it }
                        if(grow) {
                            MuscleCheck("Increase only after completions",completion) { completion=!completion }
                            Field("Maximum (optional)",cap,keyboard=KeyboardType.Number) { cap=it }
                        }
                    }
                }
            }
            if(valid) MuscleCard { Small(summary) }
            else Copy(if(weekly) "Choose 1 to 7 days." else "Enter positive whole numbers and a unit. Check More options for limits.",true)
            Primary("Continue",valid) { move(2) }
        } else {
            MuscleCard { Text(name,color=Ink,style=typeScale.titleLarge); Small(summary) }
            Small("Start and duration",Modifier.padding(top=12.dp))
            if(!locked) Link("Start · ${start.label()}") {
                choose(start) { start=it; if(end!=null && end!!<start) end=start.withMonth(12).withDayOfMonth(31) }
            }
            val lengths=listOf(7,30,75,90,365)
            val ends=listOf(start.withMonth(12).withDayOfMonth(31))+lengths.map { start.plusDays(it-1L) }+listOf<LocalDate?>(null)
            Selector(listOf("End of year")+lengths.map { "$it days" }+listOf("No end date","Custom date"),
                ends.indexOf(end).let { if(it<0) ends.size else it }) { i ->
                if(i==ends.size) choose(end ?: start) { end=it } else end=ends[i]
            }
            end?.let { Small("Through ${it.label()}") }
            if(!weekly) {
                Small("Repeat",Modifier.padding(top=12.dp))
                val gaps=listOf(1,2,7,0)
                Selector(listOf("Daily","Every two days","Once a week","Choose weekdays"),gaps.indexOf(if(mask!=127) 0 else interval)) {
                    interval=maxOf(1,gaps[it]); mask=if(it==3) 31 else 127
                }
                if(mask!=127) {
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        DayOfWeek.values().forEach { d ->
                            val bit=1 shl d.ordinal
                            Link(d.name.take(3),soft=mask and bit!=0) { mask=mask xor bit }
                        }
                    }
                }
            } else Copy("Each week starts on the chosen start day. Short weeks are capped at available days.")
            if(kind==GoalKind.TOTAL) Copy("Any entry counts for that day’s streak. Logging stops once the overall goal is reached.")
            Section("Reminder")
            MuscleCheck("Remind me on scheduled days",alarm>=0) { alarm=if(alarm>=0) -1 else 1080 }
            if(alarm>=0) {
                Link("Time · "+LocalTime.ofSecondOfDay(alarm*60L)) {
                    TimePickerDialog(context,{ _,h,m -> alarm=h*60+m },alarm/60,alarm%60,true).show()
                }
                if(!context.getSharedPreferences("daily_challenges",0).getBoolean("enabled",true) ||
                    !context.getSystemService(NotificationManager::class.java).areNotificationsEnabled())
                    Small("Check notification permissions and the master switch in Settings.")
            }
            val config=runCatching {
                val c=Challenge(id=if(editing) original!!.id else java.util.UUID.randomUUID().toString(),
                    name=name.trim(),kind=kind,start=start,end=end,unit=when(kind) {
                        GoalKind.TIME -> "min"; GoalKind.HABIT -> "check"; GoalKind.WEEK -> "times"; else -> unit.trim()
                    },amount=if(habit) 1 else amount.toInt(),interval=if(weekly) 1 else interval,
                    weekdays=if(weekly) 127 else mask,increment=if(grow) step.toInt() else 1,
                    every=if(grow) every.toInt() else 1,cap=if(grow && cap.isNotBlank()) cap.toInt() else 0,
                    byCompletion=grow && completion,reminder=alarm,quick=if(weekly || habit) 1 else quick.toInt())
                if(editing) require(original!!.logs.all { c.scheduled(it.day) })
                c
            }.getOrNull()
            if(config==null && name.isNotBlank()) Copy("Check positive amounts, dates and scheduled days. Keep logged days in the schedule.",true)
            Primary("Save challenge",config!=null) {
                val c=requireNotNull(config)
                book.change(c.id) { old -> if(editing) old?.let { c.copy(logs=it.logs,pauses=it.pauses) } else c }
                if(c.reminder>=0) ask()
                close()
            }
        }
        if(stage>0) Link("Back") { move(if(habit) 0 else stage-1) }
        Link("Cancel",action=exit)
    }
}

@Composable internal fun ChallengeLibrary() {
    val book=LocalChallenges.current ?: return
    val plans by book.plans.collectAsState()
    val today=todayDate()
    var open by rememberSaveable { mutableStateOf(false) }
    var action by rememberSaveable { mutableStateOf("") }
    var id by rememberSaveable { mutableStateOf("") }
    val choose=dateChooser()
    Link("Challenges",endIcon=7) { open=!open }
    Reveal(open) {
        Column {
            Link("Create challenge",icon=13) { action="new" }
            plans.forEach { c ->
                MuscleCard {
                    MuscleTitle(c.name) { Link("Edit") { id=c.id;action="edit" } }
                    Small(c.kind.title+" · "+c.start.label()+" – "+(c.end?.label() ?: "Ongoing"))
                    c.pauses.filter { (it.second ?: LocalDate.MAX)>=today }.forEach { pause ->
                        Small("Break · "+pause.first.label()+" – "+(pause.second?.label() ?: "Paused"))
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        if(c.paused(today) || c.pauses.any { it.first>today }) Link("Resume") {
                            book.change(c.id) { old -> old?.copy(pauses=old.pauses.filter { it.first<today }.map {
                                it.first to minOf(it.second ?: LocalDate.MAX,today.minusDays(1)) }) }
                        } else if(c.end==null || today<=c.end) {
                            Link("Pause") { book.change(c.id) { old -> old?.copy(pauses=old.pauses+
                                ((if(old.logs.any { it.day==today }) today.plusDays(1) else today) to null)) } }
                            Link("Plan break") {
                                choose(today) { from -> if(from>=today) choose(from) { to ->
                                    if(to>=from && c.logs.none { it.day in from..to }) book.change(c.id) { old ->
                                        old?.copy(pauses=old.pauses+(from to to)) }
                                    else book.error=true
                                } }
                            }
                        }
                        Link("Renew") { id=c.id;action="renew" }
                        Link("Delete",color=Danger) { id=c.id;action="delete" }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
    val selected=plans.find { it.id==id }
    if(action=="new" || (selected!=null && action in listOf("edit","renew")))
        ChallengeEditor(book,if(action=="new") null else selected,today,action=="renew") { action="" }
    if(action=="delete" && selected!=null) Confirm("Delete ${selected.name}?","This removes the challenge and all its entries.","Delete",dismiss={action=""}) {
        book.change(selected.id) { null };action=""
    }
}

@Composable internal fun ChallengeProgress() {
    val book=LocalChallenges.current ?: return
    val plans by book.plans.collectAsState()
    if(plans.isEmpty()) { Copy("Create a challenge on Home to see your yearly progress here."); return }
    var chosen by rememberSaveable { mutableStateOf("") }
    val today=todayDate()
    var year by rememberSaveable { mutableIntStateOf(today.year) }
    var day by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var log by rememberSaveable { mutableStateOf<String?>(null) }
    val focus=plans.find { it.id==chosen }
    val selected=if(focus==null) plans else listOf(focus)
    val stats by produceState<Map<String,ChallengeStats>>(emptyMap(),plans,today) {
        value=withContext(Dispatchers.Default) { plans.associate { it.id to it.stats(today) } }
    }
    val annual=remember(selected,stats,year) {
        selected.flatMap { c -> stats[c.id]?.days.orEmpty().filter { it.date.year==year } }
    }
    val grouped=remember(annual) { annual.groupBy { it.date } }
    val done=annual.count { it.done }
    val eligible=annual.count { it.done || it.until<today }
    val percent=if(eligible>0) "${100*done/eligible}%" else "—"
    val first=LocalDate.of(year,1,1)
    val start=first.minusDays(first.dayOfWeek.value-1L)
    val last=first.withDayOfYear(first.lengthOfYear())
    val earliest=plans.minOf { it.start.year }.coerceAtMost(today.year)
    val focusDate = if(year==today.year) today else annual.maxOfOrNull { it.date } ?: first
    val weekIndex = ((focusDate.toEpochDay()-start.toEpochDay())/7).toInt()
    val scroll=rememberLazyListState((weekIndex-4).coerceAtLeast(0))
    LaunchedEffect(year,chosen,weekIndex) { scroll.scrollToItem((weekIndex-4).coerceAtLeast(0)) }
    MuscleCard {
        Row(verticalAlignment=Alignment.CenterVertically) {
            GlyphButton(6,"Previous challenge year",year>earliest) { year-- }
            Text("$year · "+if(year<today.year || today==last) "Year in review" else "Challenges",
                Modifier.weight(1f),style=typeScale.titleLarge)
            GlyphButton(5,"Next challenge year",year<today.year) { year++ }
        }
        Selector(listOf("All challenges")+plans.map { it.name+" · "+it.start.label() },plans.indexOf(focus)+1) {
            chosen=plans.getOrNull(it-1)?.id ?: ""
        }
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
            Canvas(Modifier.size(56.dp).padding(4.dp)) {
                val ring=Stroke(5.dp.toPx(),cap=StrokeCap.Round)
                drawCircle(Slate,style=ring)
                drawArc(WeeklyFill,-90f,360f*done/eligible.coerceAtLeast(1),false,style=ring)
            }
            Column(Modifier.weight(1f)) {
                Section("$percent consistency")
                Small("$done of $eligible goals met")
            }
        }
        Small("Unfinished goals count after their deadline.")
        val activeDays=selected.flatMap { it.logs }.map { it.day }.filter { it.year==year }.distinct().size
        Small("$activeDays active "+if(activeDays==1) "day" else "days",Modifier.padding(top=8.dp))
        val weeks=((last.toEpochDay()-start.toEpochDay())/7).toInt()
        Row(Modifier.padding(vertical=12.dp)) {
            Column(Modifier.width(25.dp)) {
                Spacer(Modifier.height(26.dp))
                "MTWTFSS".forEach { letter ->
                    Box(Modifier.height(28.dp),contentAlignment=Alignment.CenterStart) { Small(letter.toString()) }
                }
            }
            LazyRow(state=scroll) {
                items(weeks+1) { w ->
                    Column(Modifier.width(28.dp)) {
                        val monday=start.plusWeeks(w.toLong())
                        val month=monday.plusDays(6)
                        Box(Modifier.height(26.dp),contentAlignment=Alignment.CenterStart) {
                            if(w==0 || month.dayOfMonth<=7 && month.year==year)
                                Text(month.month.name.take(3),style=typeScale.labelSmall,color=Muted,maxLines=1)
                        }
                        for(d in 0..6) {
                            val date=monday.plusDays(d.toLong())
                            val list=grouped[date].orEmpty()
                            val tint=when {
                                date.year!=year -> Color.Transparent
                                date>today -> Color(0xff272e36)
                                list.isEmpty() -> Color(0xff313b44)
                                list.all { it.done } && list.any { it.value>it.target } -> Ink
                                list.all { it.done } -> WeeklyFill
                                list.any { it.value>0 } -> Slate
                                else -> Color(0xff535962)
                            }
                            Box(Modifier.size(28.dp).semantics { contentDescription=date.label()+" · "+list.count { it.done }+" completed" }
                                .clickable(enabled=date.year==year && date<=today) { day=date }.padding(3.dp)
                                .background(tint,RoundedCornerShape(5.dp))
                                .then(if(date==today) Modifier.border(1.dp,Ink,RoundedCornerShape(5.dp)) else Modifier))
                        }
                    }
                }
            }
        }
        Small("Grey missed · Blue partial · Ice done · White extra. Weekly goals appear on their first day.")
        Link("Review or correct a day",icon=2) {
            // Accessible alternative to tapping a small calendar cell.
            day=minOf(last,today)
        }
        selected.forEach { c ->
            val report=stats[c.id] ?: return@forEach
            val periods=report.days.filter { it.date.year==year }
            val volume=c.logs.filter { it.day.year==year }.sumOf { it.amount.toLong() }
            val count=periods.count { it.done }
            val totalGoal=c.kind==GoalKind.TOTAL
            Line()
            Section(c.name)
            Copy("$volume ${c.unit} · $count completed "+if(c.kind==GoalKind.WEEK) "weeks" else "days")
            if(year<today.year || today==last) Small("Best streak ending in $year · ${periods.maxOfOrNull { it.streak } ?: 0}")
            Small("Current streak ${report.streak} · Longest ${report.best} · All time")
            if(totalGoal) {
                Copy("${report.total} / ${c.amount} ${c.unit} overall")
                ProgressIndicator(report.total.coerceAtMost(c.amount.toLong()).toInt(),c.amount)
            }
            val badges=remember(report,c,year,today) { buildList {
                if(report.completed>0) add("First check-in")
                for(n in listOf(7,30,100)) if(report.best>=n) add("$n in a row")
                val finish=c.end
                val portion=if(totalGoal) report.total*100/c.amount else if(finish!=null) {
                    val scheduled=if(c.kind==GoalKind.WEEK) (finish.toEpochDay()-c.start.toEpochDay())/7+1
                        else if(finish.toEpochDay()-c.start.toEpochDay()<=3660)
                            (0L..(finish.toEpochDay()-c.start.toEpochDay())).count { c.scheduled(c.start.plusDays(it)) }.toLong()
                        else 0L
                    if(scheduled==0L) 0L else report.completed*100L/scheduled
                } else 0L
                if(totalGoal || finish!=null) for(n in listOf(25,50,75,100)) if(portion>=n) add("$n%")
                if(periods.groupBy { it.date.month }.any { (m,days) ->
                    val month=YearMonth.of(year,m)
                    c.start<=month.atDay(1) && month.atEndOfMonth()<=minOf(today,c.end ?: today) && days.all { it.done }
                }) add("Perfect month")
                if(today>=last && c.start<=first && (c.end==null || c.end>=last) && count>0 && count==periods.size)
                    add("Perfect year")
            } }
            if(badges.isNotEmpty()) {
                Small("Milestones",Modifier.padding(top=10.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    badges.forEach { Small("✓ $it",Modifier.padding(vertical=8.dp).background(Wash,RoundedCornerShape(12.dp)).padding(10.dp),Action) }
                }
            }
        }
    }
    val choose=dateChooser()
    day?.let { date ->
        val c=plans.find { it.id==log }
        if(c!=null) LogSheet(book,c,date) { log=null }
        else Overlay({day=null}) { exit ->
            Section(date.label())
            Link("Choose date") { choose(date) { if(it<=today && it.year>=earliest) { day=it;year=it.year } } }
            val available=selected.filter { it.scheduled(date) && (stats[it.id]?.on(date)!=null || it.logs.any { row -> row.day==date }) }
            if(available.isEmpty()) Copy("Nothing scheduled for this day.")
            available.forEach { plan ->
                ActionRow(plan.name+" · "+plan.logs.filter { it.day==date }.sumOf { it.amount.toLong() }+" "+plan.unit) { log=plan.id }
            }
            Link("Close",action=exit)
        }
    }
}
