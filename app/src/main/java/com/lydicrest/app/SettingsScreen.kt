package com.lydicrest.app

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lydicrest.app.data.AppDatabase
import com.lydicrest.app.data.SettingsRepository
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(database: AppDatabase, defaultWeightUnit: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val repository = remember(database) { SettingsRepository(database.dao()) }
    val scope = rememberCoroutineScope()
    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Heading("Settings", "Preferences", onBack)
        LedgerRow {
            Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Default weight unit", style = MaterialTheme.typography.titleMedium)
                val units = listOf("kg", "lb")
                TabRail(units, units.indexOf(defaultWeightUnit).coerceAtLeast(0), { index ->
                    scope.launch { repository.setDefaultWeightUnit(units[index]) }
                }, Modifier)
                Text("New weight and bodyweight entries start in this unit. Existing entries keep their recorded unit.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Caption("Saved on this device")
        Text("Your unit preference is also included in full backups.", color = Mist)
    }
}
