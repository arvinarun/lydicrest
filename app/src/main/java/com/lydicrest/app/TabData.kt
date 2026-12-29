package com.lydicrest.app

import androidx.compose.runtime.staticCompositionLocalOf
import com.lydicrest.app.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

// Keep queries warm for quick tab switches. Discard snapshots once observation stops.
internal class TabData(database: AppDatabase, scope: CoroutineScope) {
    private val dao = database.dao()
    private val policy = SharingStarted.WhileSubscribed(stopTimeoutMillis = 15_000, replayExpirationMillis = 0)
    val categories = dao.observeAllCategories().stateIn(scope, policy, emptyList())
    val exercises = dao.observeAllExercises().stateIn(scope, policy, emptyList())
    val totals = dao.observeSessionTotals().stateIn(scope, policy, emptyList())
    val history = dao.observeFinishedWorkouts().stateIn(scope, policy, emptyList())
}

internal val LocalTabData = staticCompositionLocalOf<TabData> { error("Missing tab data") }
