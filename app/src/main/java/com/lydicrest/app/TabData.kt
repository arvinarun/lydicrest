package com.lydicrest.app

import androidx.compose.runtime.staticCompositionLocalOf
import com.lydicrest.app.data.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

// Keep queries warm for quick tab switches. Discard snapshots once observation stops.
internal class TabData(database: AppDatabase, scope: CoroutineScope) {
    private val dao = database.dao()
    private val policy = SharingStarted.WhileSubscribed(stopTimeoutMillis = 15_000, replayExpirationMillis = 0)
    val categories = dao.observeAllCategories().stateIn(scope, policy, emptyList())
    val exercises = dao.observeAllExercises().stateIn(scope, policy, emptyList())
    val totals = dao.observeSessionTotals().map { rows -> rows.groupBy { it.workoutId } }
        .flowOn(Dispatchers.Default).stateIn(scope, policy, emptyMap())
    val history = dao.observeFinishedWorkouts().stateIn(scope, policy, emptyList())
    // One bounded report per app session. Switching months cancels the old
    // subscription. A short tab visit reuses the live report and scroll anchor.
    private val requested = MutableStateFlow<ReviewPeriod?>(null)
    fun showPeriod(period:ReviewPeriod) { requested.value=period }

    @OptIn(ExperimentalCoroutinesApi::class)
    val review = requested.filterNotNull().flatMapLatest { period ->
        val start=period.month.minusMonths(5)
        val boundaries=LongArray(6) { i ->
            start.plusMonths(i.toLong()).atDay(1).atStartOfDay(period.zone).toInstant().toEpochMilli()
        }
        combine(dao.reviewWorkouts(period.priorStart,period.end).distinctUntilChanged(),
            dao.reviewSets(boundaries[0],period.end).distinctUntilChanged()) { sessions,rows ->
            val counts=mutableMapOf<String,IntArray>()
            val window=ArrayList<ReviewSet>()
            for(row in rows) {
                val time=row.set.completedAtEpochMs
                if(row.set.hasRequiredValues()) {
                    // The DAO bounds the query to these six local calendar months.
                    var i=5
                    while(i>0 && time<boundaries[i]) i--
                    counts.getOrPut(row.exerciseId) { IntArray(6) }[i]++
                }
                if(time>=period.priorStart) window.add(ReviewSet(row.exerciseId,row.groupId,row.set))
            }
            ReviewSnapshot(period,monthlyReview(period,sessions,window),counts)
        }
    }.flowOn(Dispatchers.Default).stateIn(scope,SharingStarted.WhileSubscribed(5000,0),null)
}

internal class ReviewSnapshot(val period:ReviewPeriod,val report:MonthlyReview,val counts:Map<String,IntArray>)

internal val LocalTabData = staticCompositionLocalOf<TabData> { error("Missing tab data") }
