package com.lydicrest.app.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

enum class GoalKind(val title:String) {
    HABIT("Habit"), FIXED("Fixed amount"), GROW("Progressive"), TOTAL("Cumulative goal"),
    TIME("Duration"), WEEK("Times per week")
}

data class CheckIn(val day: LocalDate, val amount:Int, val stamp:Long = System.currentTimeMillis(),
    val id:String = UUID.randomUUID().toString())

data class Challenge(
    val id:String = UUID.randomUUID().toString(), val name:String, val kind:GoalKind,
    val start:LocalDate, val end:LocalDate?, val unit:String, val amount:Int,
    val interval:Int = 1, val weekdays:Int = 127, val increment:Int = 1, val every:Int = 1,
    val cap:Int = 0, val byCompletion:Boolean = false, val reminder:Int = -1,
    val quick:Int = 5,
    val pauses:List<Pair<LocalDate,LocalDate?>> = emptyList(), val logs:List<CheckIn> = emptyList()
) {
    init {
        require(id.isNotBlank() && name.isNotBlank() && unit.isNotBlank())
        require(start.year in 1900..9998 && (end == null || end >= start && end.year <= 9998))
        require(amount in 1..100000000 && interval in 1..365 && weekdays in 1..127)
        require(increment in 1..100000 && every in 1..365 && (cap == 0 || cap in amount..100000000))
        require(quick in 1..100000000 && (interval==1 || weekdays==127))
        require(reminder in -1..1439 && (kind != GoalKind.WEEK || amount <= 7))
        require(pauses.all { (a,b) -> b == null || a <= b })
        require(logs.all { scheduled(it.day) && it.amount in 1..100000000 && it.day >= start && (end == null || it.day <= end) })
        require(logs.distinctBy { it.id }.size == logs.size)
    }
    fun paused(day:LocalDate) = pauses.any { (a,b) -> day >= a && (b == null || day <= b) }
    fun scheduled(day:LocalDate):Boolean {
        if(day < start || (end != null && day > end) || paused(day)) return false
        if(kind == GoalKind.WEEK) return true
        return ChronoUnit.DAYS.between(start,day) % interval == 0L &&
            weekdays and (1 shl (day.dayOfWeek.value-1)) != 0
    }
    fun stats(today:LocalDate):ChallengeStats {
        val days = mutableListOf<GoalDay>()
        val amounts = logs.groupBy { it.day }.mapValues { it.value.sumOf { row -> row.amount.toLong() } }
        var successes = 0
        var total = 0L
        var streak = 0
        var longest = 0
        var next = start
        val last = minOf(end ?: today,today)
        while(next <= last) {
            val first = next
            val weekly = kind == GoalKind.WEEK
            next = next.plusDays(if(weekly) 7 else 1)
            val until = minOf(next.minusDays(1),end ?: LocalDate.MAX)
            val dates = if(weekly) (0L..6L).map { first.plusDays(it) }.filter { it <= last && scheduled(it) }
                else if(scheduled(first)) listOf(first) else emptyList()
            if(dates.isEmpty()) continue
            val logged = dates.sumOf { amounts[it] ?: 0L }
            val target = when(kind) {
                GoalKind.GROW -> (amount.toLong() + (if(byCompletion) successes else days.size)/every*increment.toLong())
                    .coerceAtMost(if(cap>0) cap.toLong() else 100000000L)
                GoalKind.TOTAL -> (amount-total).coerceAtLeast(1)
                GoalKind.WEEK -> minOf(amount.toLong(), (0L..6L).count { scheduled(first.plusDays(it)) }.toLong())
                else -> amount.toLong()
            }
            total += logged
            // A cumulative plan tracks participation on scheduled days and volume separately.
            val done = if(kind == GoalKind.TOTAL) logged > 0 else logged >= target
            if(done) { successes++; streak++; longest=maxOf(longest,streak) }
            else if(until < today) streak=0
            days += GoalDay(first,until,logged,target,done,streak)
            if(kind == GoalKind.TOTAL && total >= amount) break
        }
        return ChallengeStats(days,total,streak,longest)
    }
}

data class GoalDay(val date:LocalDate,val until:LocalDate,val value:Long,val target:Long,val done:Boolean,val streak:Int)
data class ChallengeStats(val days:List<GoalDay>,val total:Long,val streak:Int,val best:Int) {
    fun on(date:LocalDate) = days.lastOrNull { date in it.date..it.until }
    val completed get() = days.count { it.done }
}
