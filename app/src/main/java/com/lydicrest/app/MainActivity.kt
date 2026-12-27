package com.lydicrest.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lydicrest.app.data.AppDatabase
import com.lydicrest.app.data.Exercise
import com.lydicrest.app.data.MuscleGroup
import com.lydicrest.app.data.TargetCategory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = AppDatabase.get(this)
        setContent { LydicrestScreen(database) }
    }
}

private val LydicrestColors = darkColorScheme(
    primary = Color(0xFF90C7B4),
    background = Color(0xFF111714),
    surface = Color(0xFF1B2420),
)

@Composable
private fun LydicrestScreen(database: AppDatabase) {
    LaunchedEffect(database) { database.seedIfEmpty() }
    val groups by database.dao().observeMuscleGroups().collectAsState(initial = emptyList())
    val categories by database.dao().observeCategories().collectAsState(initial = emptyList())
    val exercises by database.dao().observeExercises().collectAsState(initial = emptyList())

    MaterialTheme(colorScheme = LydicrestColors) {
        Scaffold { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(modifier = Modifier.padding(bottom = 12.dp)) {
                        Text("Lydicrest", style = MaterialTheme.typography.headlineLarge)
                        Text("Exercise library", color = MaterialTheme.colorScheme.primary)
                    }
                }
                items(groups, key = { it.id }) { group ->
                    GroupCard(
                        group = group,
                        categories = categories.filter { it.muscleGroupId == group.id },
                        exercises = exercises,
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupCard(group: MuscleGroup, categories: List<TargetCategory>, exercises: List<Exercise>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(group.name, style = MaterialTheme.typography.titleLarge)
                Text("${categories.sumOf { it.weeklyMinimum }} sets / week", color = MaterialTheme.colorScheme.primary)
            }
            categories.forEach { category ->
                Column {
                    val qualifier = when {
                        category.isSkill -> " · skill"
                        category.isAnchor -> " · anchor"
                        else -> ""
                    }
                    Text("${category.name} · ${category.weeklyMinimum}$qualifier", style = MaterialTheme.typography.titleSmall)
                    Text(
                        exercises.filter { it.categoryId == category.id }.joinToString(" / ") { it.name },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

