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

private data class CategoryDraft(val existing: TargetCategory?, val groupId: String)
private data class ExerciseDraft(val existing: Exercise?, val categoryId: String)

@Composable
fun LibraryManagerScreen(
    database: AppDatabase,
    groups: List<MuscleGroup>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val categories by LocalTabData.current.categories.collectAsState()
    val exercises by LocalTabData.current.exercises.collectAsState()
    val repository = remember(database) { LibraryRepository(database) }
    val scope = LocalWriteScope.current
    var filter by rememberSaveable { mutableStateOf<String?>(null) }
    var search by rememberSaveable { mutableStateOf("") }
    var categoryDraft by remember { mutableStateOf<CategoryDraft?>(null) }
    var exerciseDraft by remember { mutableStateOf<ExerciseDraft?>(null) }

    val byTarget = remember(exercises) { exercises.groupBy { it.categoryId } }
    val visible = categories.filter { target ->
        (filter == null || filter == target.muscleGroupId) &&
            (target.displayLabel(categories).contains(search.trim(), true) || target.name.contains(search.trim(), true) || byTarget[target.id].orEmpty().any {
                it.categoryId == target.id && it.name.contains(search.trim(), true)
            })
    }
    LazyColumn(modifier.fillMaxSize(),contentPadding=pagePadding) {
        item {
            Heading("Library","Exercises & targets")
            Field("Find an exercise or target",search,search=true) { search=it }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical=10.dp).selectableGroup(),
                horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                (listOf<String?>(null)+groups.map { it.id }).forEach { id ->
                    val current = filter==id
                    Box(Modifier.heightIn(min=48.dp).tap({ filter=id },radius=24,
                        fill=if(current) Slate else Wash,checked=current,tab=true).padding(17.dp,8.dp),
                        contentAlignment=Alignment.Center) {
                        Text(groups.find { it.id==id }?.name ?: "All",style=typeScale.labelLarge,color=if(current) Ink else Action)
                    }
                }
            }
            if (visible.isEmpty() && search.isNotBlank()) Copy("No matches. Clear the search or change group.")
        }
        itemsIndexed(groups.filter { group -> (filter==null || group.id==filter) &&
            (search.isBlank() || visible.any { it.muscleGroupId==group.id }) },key={ _,g -> g.id }) { i,group ->
            val targets = visible.filter { it.muscleGroupId==group.id }
            val reveal = search.isNotBlank() || filter==group.id
            var open by rememberSaveable(group.id,reveal) { mutableStateOf(reveal) }
            val count = targets.sumOf { byTarget[it.id].orEmpty().size }
            Column(Modifier.arrival(wait=if(i%2==0)40 else 0)) {
                GroupHeader(group,0,0,open,library="$count exercises · ${targets.size} targets") { open=!open }
                Reveal(open) {
                    Panel {
                        targets.forEach { target ->
                            Column(Modifier.padding(vertical=10.dp)) {
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    Text(target.displayLabel(categories), Modifier.weight(1f),fontWeight=FontWeight.Bold)
                                    Link("Edit target") { categoryDraft=CategoryDraft(target,group.id) }
                                }
                                Small("${target.weeklyMinimum} sets per week")
                                byTarget[target.id].orEmpty().forEach { exercise ->
                                    Text(exercise.name, Modifier.padding(vertical=9.dp), color=Action)
                                }
                            }
                        }
                        Link("+ Weekly target") { categoryDraft=CategoryDraft(null,group.id) }
                    }
                }
                Line()
            }
        }
        item {
            Link("+ Add weekly target",enabled=groups.isNotEmpty()) {
                categoryDraft=CategoryDraft(null,filter ?: groups.first().id)
            }
        }
    }
    categoryDraft?.let { draft ->
        CategoryEditorDialog(
            draft = draft,
            members = byTarget[draft.existing?.id].orEmpty(),
            edit = { exerciseDraft = ExerciseDraft(it, requireNotNull(draft.existing).id) },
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
            categories = categories,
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
    members: List<Exercise>,
    edit: (Exercise?) -> Unit,
    groups: List<MuscleGroup>,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Boolean, Boolean) -> Unit,
) {
    var name by remember(draft) { mutableStateOf(draft.existing?.name ?: "") }
    var minimumText by remember(draft) { mutableStateOf(draft.existing?.weeklyMinimum?.toString() ?: "0") }
    var groupId by remember(draft) { mutableStateOf(draft.groupId) }
    var anchor by remember(draft) { mutableStateOf(draft.existing?.isAnchor ?: false) }
    var skill by remember(draft) { mutableStateOf(draft.existing?.isSkill ?: false) }
    val minimum = minimumText.toIntOrNull()
    Overlay(onDismiss) { close ->
        Section(if (draft.existing==null) "Add weekly target" else "Edit weekly target")
        Field("Category name",name,next=true) { name=it }
        Field("Weekly minimum",minimumText,keyboard=KeyboardType.Number,
            error=if (minimum==null || minimum<0) "Use a whole number from zero." else null) { minimumText=it }
        Small("Muscle group")
        Selector(groups.map { it.name },groups.indexOfFirst { it.id==groupId }) { groupId=groups[it].id }
        Flag("Anchor",anchor) { anchor=!anchor }
        Flag("Skill work",skill) { skill=!skill }
        if (draft.existing != null) {
            Section("Exercises")
            members.forEach { exercise -> ActionRow(exercise.name) { edit(exercise) } }
            Link("+ Exercise") { edit(null) }
        }
        Primary("Save",name.isNotBlank() && minimum!=null && minimum>=0,Modifier.padding(vertical=10.dp)) {
            onSave(groupId,name.trim(),minimum ?: 0,anchor,skill)
        }
        Link("Cancel",action=close)
    }
}
@Composable private fun Flag(label:String, value:Boolean, toggle:()->Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).tap(toggle,checked=value),verticalAlignment=Alignment.CenterVertically) {
        Checkbox(value,null,colors=CheckboxDefaults.colors(checkedColor=Action,checkmarkColor=Ground))
        Text(label,Modifier.padding(start=12.dp),style=type(14,20,FontWeight.SemiBold))
    }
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
    Overlay(onDismiss) { close ->
        Section(if(draft.existing==null) "Add exercise" else "Edit exercise")
        Field("Exercise name",name) { name=it }
        Small("Weekly target")
        Selector(categories.map { target ->
            val group = groups.firstOrNull { it.id==target.muscleGroupId }?.name.orEmpty()
            "$group · ${target.displayLabel(categories)}"
        },categories.indexOfFirst { it.id==categoryId }) { categoryId=categories[it].id }
        Small("Default format")
        Selector(measurementTypes.map { it.second },measurementTypes.indexOfFirst { it.first==measurement }) {
            measurement=measurementTypes[it].first
        }
        Primary("Save",name.isNotBlank() && categories.any { it.id==categoryId },Modifier.padding(vertical=10.dp)) {
            onSave(categoryId,name.trim(),measurement)
        }
        Link("Cancel",action=close)
    }
}
