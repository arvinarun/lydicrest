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

@Composable internal fun SettingsScreen(database: AppDatabase, defaultWeightUnit: String,
    back: () -> Unit, go: (Page) -> Unit) {
    val repository = remember(database) { SettingsRepository(database.dao()) }
    val scope = LocalWriteScope.current
    Column {
        Top(back)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(pagePadding)) {
            Heading("Settings","Preferences")
            Section("Default weight unit")
            val units = listOf("kg","lb")
            Rail(units,units.indexOf(defaultWeightUnit).coerceAtLeast(0)) {
                scope.launch { repository.setDefaultWeightUnit(units[it]) }
            }
            Copy("New entries use this unit. Your previous measurements keep their original units.")
            Copy("Your preference is included in a full local backup.")
            NotificationPreferences()
            ActionRow("Bodyweight") { go(Page.Weight) }
            ActionRow("Data & backup") { go(Page.Backup) }
        }
    }
}
