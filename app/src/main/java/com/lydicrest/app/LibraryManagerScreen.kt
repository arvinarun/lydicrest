package com.lydicrest.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.lydicrest.app.data.AppDatabase
import com.lydicrest.app.data.Exercise
import com.lydicrest.app.data.LibraryRepository
import com.lydicrest.app.data.MuscleGroup
import com.lydicrest.app.data.TargetCategory
import kotlinx.coroutines.launch

private data class CategoryDraft(val existing: TargetCategory?, val groupId: String)
private data class ExerciseDraft(val existing: Exercise?, val categoryId: String)

@Composable
fun LibraryManagerScreen(
    database: AppDatabase,
    groups: List<MuscleGroup>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val categories by remember(database) { database.dao().observeAllCategories() }
        .collectAsState(initial = emptyList())
    val exercises by remember(database) { database.dao().observeAllExercises() }
        .collectAsState(initial = emptyList())
    val repository = remember(database) { LibraryRepository(database) }
    val scope = rememberCoroutineScope()
    var showArchived by remember { mutableStateOf(false) }
    var categoryDraft by remember { mutableStateOf<CategoryDraft?>(null) }
    var exerciseDraft by remember { mutableStateOf<ExerciseDraft?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text("Exercise library", style = MaterialTheme.typography.headlineMedium)
                TextButton(onClick = onBack) { Text("Back") }
                Row {
                    Checkbox(checked = showArchived, onCheckedChange = { showArchived = it })
                    Text("Show archived", modifier = Modifier.padding(top = 12.dp))
                }
            }
        }
        groups.forEach { group ->
            item(key = "group_${group.id}") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(group.name, style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = { categoryDraft = CategoryDraft(null, group.id) }) { Text("Add target") }
                }
            }
            items(categories.filter { it.muscleGroupId == group.id && (showArchived || !it.archived) }, key = { it.id }) { category ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "${category.name} · ${category.weeklyMinimum} sets${if (category.archived) " · archived" else ""}",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Row {
                            TextButton(onClick = { categoryDraft = CategoryDraft(category, group.id) }) { Text("Edit") }
                            TextButton(onClick = { scope.launch { repository.setCategoryArchived(category, !category.archived) } }) {
                                Text(if (category.archived) "Restore" else "Archive")
                            }
                            if (!category.archived) {
                                TextButton(onClick = { exerciseDraft = ExerciseDraft(null, category.id) }) { Text("Add exercise") }
                            }
                        }
                        exercises.filter { it.categoryId == category.id && (showArchived || !it.archived) }.forEach { exercise ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(exercise.name, modifier = Modifier.weight(1f).padding(top = 10.dp))
                                TextButton(onClick = { exerciseDraft = ExerciseDraft(exercise, category.id) }) { Text("Edit") }
                                TextButton(onClick = { scope.launch { repository.setExerciseArchived(exercise, !exercise.archived) } }) {
                                    Text(if (exercise.archived) "Restore" else "Archive")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    categoryDraft?.let { draft ->
        CategoryEditorDialog(
            draft = draft,
            groups = groups,
            onDismiss = { categoryDraft = null },
            onSave = { groupId, name, minimum, anchor, skill ->
                categoryDraft = null
                scope.launch { repository.saveCategory(draft.existing, groupId, name, minimum, anchor, skill) }
            },
        )
    }
    exerciseDraft?.let { draft ->
        ExerciseEditorDialog(
            draft = draft,
            categories = categories.filter { !it.archived },
            groups = groups,
            onDismiss = { exerciseDraft = null },
            onSave = { categoryId, name, measurement ->
                exerciseDraft = null
                scope.launch { repository.saveExercise(draft.existing, categoryId, name, measurement) }
            },
        )
    }
}

@Composable
private fun CategoryEditorDialog(
    draft: CategoryDraft,
    groups: List<MuscleGroup>,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Boolean, Boolean) -> Unit,
) {
    var name by remember(draft) { mutableStateOf(draft.existing?.name ?: "") }
    var minimumText by remember(draft) { mutableStateOf(draft.existing?.weeklyMinimum?.toString() ?: "0") }
    var groupId by remember(draft) { mutableStateOf(draft.groupId) }
    var anchor by remember(draft) { mutableStateOf(draft.existing?.isAnchor ?: false) }
    var skill by remember(draft) { mutableStateOf(draft.existing?.isSkill ?: false) }
    var groupMenu by remember(draft) { mutableStateOf(false) }
    val minimum = minimumText.toIntOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (draft.existing == null) "Add weekly target" else "Edit weekly target") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category name") }, singleLine = true)
                OutlinedTextField(
                    value = minimumText,
                    onValueChange = { minimumText = it },
                    label = { Text("Weekly minimum sets") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
                Box {
                    TextButton(onClick = { groupMenu = true }) {
                        Text("Group: ${groups.firstOrNull { it.id == groupId }?.name ?: groupId}")
                    }
                    DropdownMenu(expanded = groupMenu, onDismissRequest = { groupMenu = false }) {
                        groups.forEach { group ->
                            DropdownMenuItem(text = { Text(group.name) }, onClick = {
                                groupId = group.id
                                groupMenu = false
                            })
                        }
                    }
                }
                Row { Checkbox(checked = anchor, onCheckedChange = { anchor = it }); Text("Anchor", modifier = Modifier.padding(top = 12.dp)) }
                Row { Checkbox(checked = skill, onCheckedChange = { skill = it }); Text("Skill work", modifier = Modifier.padding(top = 12.dp)) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(groupId, name.trim(), minimum ?: 0, anchor, skill) },
                enabled = name.isNotBlank() && minimum != null && minimum >= 0,
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ExerciseEditorDialog(
    draft: ExerciseDraft,
    categories: List<TargetCategory>,
    groups: List<MuscleGroup>,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
) {
    var name by remember(draft) { mutableStateOf(draft.existing?.name ?: "") }
    var categoryId by remember(draft) { mutableStateOf(draft.categoryId) }
    var measurement by remember(draft) { mutableStateOf(draft.existing?.defaultMeasurement ?: "WEIGHT_REPS") }
    var categoryMenu by remember(draft) { mutableStateOf(false) }
    var measurementMenu by remember(draft) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (draft.existing == null) "Add exercise" else "Edit exercise") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Exercise name") }, singleLine = true)
                Box {
                    TextButton(onClick = { categoryMenu = true }) {
                        Text("Target: ${categories.firstOrNull { it.id == categoryId }?.name ?: "Choose"}")
                    }
                    DropdownMenu(expanded = categoryMenu, onDismissRequest = { categoryMenu = false }) {
                        categories.forEach { category ->
                            val groupName = groups.firstOrNull { it.id == category.muscleGroupId }?.name ?: category.muscleGroupId
                            DropdownMenuItem(text = { Text("$groupName · ${category.name}") }, onClick = {
                                categoryId = category.id
                                categoryMenu = false
                            })
                        }
                    }
                }
                Box {
                    TextButton(onClick = { measurementMenu = true }) {
                        Text("Set format: ${measurementTypes.firstOrNull { it.first == measurement }?.second ?: measurement}")
                    }
                    DropdownMenu(expanded = measurementMenu, onDismissRequest = { measurementMenu = false }) {
                        measurementTypes.forEach { (code, label) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = {
                                measurement = code
                                measurementMenu = false
                            })
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(categoryId, name.trim(), measurement) }, enabled = name.isNotBlank() && categories.any { it.id == categoryId }) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
