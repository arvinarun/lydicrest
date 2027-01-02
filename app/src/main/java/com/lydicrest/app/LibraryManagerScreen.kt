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
private data class ExerciseDraft(val existing: Exercise?, val categoryId: String, val activate: Boolean = false)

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
    var newMuscle by remember { mutableStateOf<CategoryDraft?>(null) }
    var categoryDraft by remember { mutableStateOf<CategoryDraft?>(null) }
    var exerciseDraft by remember { mutableStateOf<ExerciseDraft?>(null) }

    val byTarget = remember(exercises) { exercises.groupBy { it.categoryId } }
    val visible = remember(categories,byTarget,filter,search) {
        val query=search.trim()
        categories.filter { target ->
            (filter==null || filter==target.muscleGroupId) && (query.isEmpty() ||
                target.displayLabel().contains(query,true) ||
                byTarget[target.id].orEmpty().any { it.name.contains(query,true) })
        }.groupBy { it.muscleGroupId }
    }
    val sections=remember(groups,filter,search,visible) {
        groups.filter { group -> (filter==null || filter==group.id) &&
            (search.isBlank() || group.id in visible) }
    }
    LazyColumn(modifier.fillMaxSize(),contentPadding=pagePadding) {
        item {
            Heading("Library","Exercises & targets")
            ChallengeLibrary()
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
        itemsIndexed(sections,key={ _,g -> g.id }) { i,group ->
            val targets = visible[group.id].orEmpty()
            val reveal = search.isNotBlank() || filter==group.id
            var open by rememberSaveable(group.id,reveal) { mutableStateOf(reveal) }
            val count = targets.sumOf { byTarget[it.id].orEmpty().size }
            Column(Modifier.arrival(wait=if(i%2==0)40 else 0)) {
                GroupHeader(group,0,0,open,library="$count exercises · ${targets.size} ${if(targets.size==1) "muscle" else "muscles"}") { open=!open }
                Reveal(open) {
                    MuscleDeck {
                        targets.forEach { target ->
                            MuscleCard {
                                MuscleTitle(target.displayLabel()) {
                                    Text("Edit target",Modifier.heightIn(min=36.dp).tap({ categoryDraft=CategoryDraft(target,group.id) },
                                        radius=11,fill=Color(0xff394754)).padding(12.dp,9.dp),
                                        style=type(13,18,FontWeight.SemiBold),color=Color(0xffdbebf7))
                                }
                                val minimum = target.weeklyMinimum
                                MuscleCheck(if (minimum == 1) "1 set per week" else if (minimum > 0) "$minimum sets per week" else "Set weekly minimum", target.goal > 0) {
                                    if (minimum > 0) scope.launch { repository.setEnabled(target.id, !target.enabled) }
                                    else exerciseDraft = ExerciseDraft(byTarget[target.id]?.firstOrNull(), target.id, activate = true)
                                }
                                Line()
                                byTarget[target.id].orEmpty().forEach { exercise ->
                                    Row(Modifier.fillMaxWidth().padding(top=9.dp,bottom=5.dp),verticalAlignment=Alignment.CenterVertically) {
                                        Text(exercise.name,Modifier.weight(1f).padding(end=10.dp),style=type(14,20),color=Color(0xffe2eaf0))
                                        if(exercise.weeklySets==0) Text("Alternative",style=type(12,17),color=Color(0xffa5b0b9))
                                        else Text("${exercise.weeklySets} sets",style=type(12,17,FontWeight.SemiBold),color=Color(0xffc5def0))
                                    }
                                }
                            }
                        }
                    }
                }
                Line()
            }
        }

    }
    categoryDraft?.let { draft ->
        CategoryEditorDialog(
            draft = draft,
            addMuscle = { newMuscle = CategoryDraft(null,it) },
            members = byTarget[draft.existing?.id].orEmpty(),
            edit = { exerciseDraft = ExerciseDraft(it, requireNotNull(draft.existing).id) },
            groups = groups,
            onDismiss = { categoryDraft = null },
            onSave = { groupId, name, enabled, anchor, skill ->
                categoryDraft = null
                scope.launch { repository.saveCategory(draft.existing, groupId, name, enabled, anchor, skill) }
            },
        )
    }
    newMuscle?.let { draft ->
        CategoryEditorDialog(draft, emptyList(), {}, {}, groups, { newMuscle = null }) { region, name, enabled, anchor, skill ->
            newMuscle = null
            categoryDraft = null
            scope.launch { repository.saveCategory(null, region, name, enabled, anchor, skill) }
        }
    }
    exerciseDraft?.let { draft ->
        ExerciseEditorDialog(
            draft = draft,
            categories = categories,
            groups = groups,
            onDismiss = { exerciseDraft = null },
            onSave = { categoryId, name, measurement, sets ->
                exerciseDraft = null
                scope.launch { repository.saveExercise(draft.existing, categoryId, name, measurement, sets) }
            },
        )
    }
}

@Composable
private fun CategoryEditorDialog(
    draft: CategoryDraft,
    members: List<Exercise>,
    edit: (Exercise?) -> Unit,
    addMuscle: (String) -> Unit,
    groups: List<MuscleGroup>,
    onDismiss: () -> Unit,
    onSave: (String, String, Boolean, Boolean, Boolean) -> Unit,
) {
    var name by remember(draft) { mutableStateOf(draft.existing?.name ?: "") }
    var enabled by remember(draft, members.any { it.weeklySets > 0 }) {
        mutableStateOf(draft.existing?.let { it.enabled || it.weeklyMinimum == 0 } ?: true)
    }
    var groupId by remember(draft) { mutableStateOf(draft.groupId) }
    val anchor = draft.existing?.isAnchor ?: false
    var skill by remember(draft) { mutableStateOf(draft.existing?.isSkill ?: false) }
    Overlay(onDismiss) { close ->
        Section(if (draft.existing==null) "Add muscle type" else "Edit weekly target")
        Field("Muscle name",name) { name=it }
        Small("Region")
        Selector(groups.map { it.name },groups.indexOfFirst { it.id==groupId }) { groupId=groups[it].id }
        if (members.any { it.weeklySets > 0 }) {
            Flag("Include in weekly goal", enabled) { enabled=!enabled }
        }
        Flag("Skill work",skill) { skill=!skill }
        if (draft.existing != null) {
            Section("Exercises", "${members.sumOf { it.weeklySets }} sets per week")
            Small("Tap an exercise to assign sets. All options share the same weekly goal.")
            members.forEach { exercise ->
                ActionRow(exercise.name) { edit(exercise) }
                Small(if (exercise.weeklySets > 0) "${exercise.weeklySets} sets per week" else "Alternative")
            }
            Link("+ Exercise") { edit(null) }
            Link("Add muscle type") { addMuscle(groupId) }
        }
        Primary("Save",name.isNotBlank(),Modifier.padding(vertical=10.dp)) {
            onSave(groupId,name.trim(),enabled,anchor,skill)
        }
        Link("Cancel",action=close)
    }
}
@Composable internal fun Flag(label:String, value:Boolean, toggle:()->Unit) {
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
    onSave: (String, String, String, Int) -> Unit,
) {
    var name by remember(draft) { mutableStateOf(draft.existing?.name ?: "") }
    var categoryId by remember(draft) { mutableStateOf(draft.categoryId) }
    val initial = draft.existing?.weeklySets ?: 0
    var contributes by remember(draft) { mutableStateOf(draft.activate || initial > 0) }
    var allocation by remember(draft) { mutableStateOf(initial.takeIf { it > 0 }?.toString().orEmpty()) }
    val sets = if (contributes) allocation.toIntOrNull() else 0
    val valid = !contributes || (sets != null && sets in 1..999)
    var measurement by remember(draft) { mutableStateOf(draft.existing?.defaultMeasurement ?: "WEIGHT_REPS") }
    Overlay(onDismiss) { close ->
        Section(if(draft.existing==null) "Add exercise" else "Edit exercise")
        Field("Exercise name",name) { name=it }
        Small("Muscle")
        Selector(categories.map { target ->
            val group = groups.firstOrNull { it.id==target.muscleGroupId }?.name.orEmpty()
            "$group · ${target.displayLabel()}"
        },categories.indexOfFirst { it.id==categoryId }) { categoryId=categories[it].id }
        Small("Weekly plan")
        Selector(listOf("Alternative", "Count toward weekly minimum"), if (contributes) 1 else 0) {
            contributes = it == 1
        }
        Reveal(contributes) {
            Field("Weekly sets",allocation,keyboard=KeyboardType.Number,
                error=if (allocation.isNotEmpty() && !valid) "Enter 1 to 999 sets." else null) { allocation=it }
        }
        if (!contributes) Small("Logged sets still count toward this muscle’s goal.")
        Small("Default format")
        Selector(measurementTypes.map { it.second },measurementTypes.indexOfFirst { it.first==measurement }) {
            measurement=measurementTypes[it].first
        }
        Primary("Save",name.isNotBlank() && valid && categories.any { it.id==categoryId },Modifier.padding(vertical=10.dp)) {
            onSave(categoryId,name.trim(),measurement,requireNotNull(sets))
        }
        Link("Cancel",action=close)
    }
}
