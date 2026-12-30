package com.lydicrest.app.data

import android.content.ContentResolver
import android.net.Uri
import androidx.room.withTransaction
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Writes a basic Excel OpenXML workbook without external services or a heavy spreadsheet library. */
class XlsxExporter(private val database: AppDatabase, private val resolver: ContentResolver) {
    suspend fun write(uri: Uri) = withContext(Dispatchers.IO) {
        val dao = database.dao()
        val data = database.withTransaction {
            WorkbookData(
                workouts = dao.allFinishedWorkouts(),
                selectedGroups = dao.allWorkoutGroups(),
                workoutExercises = dao.allWorkoutExercises(),
                sets = dao.allLoggedSets(),
                groups = dao.allMuscleGroups(),
                categories = dao.allCategories(),
                exercises = dao.allExercises(),
                bodyweight = dao.allBodyweightEntries(),
            )
        }
        val stream = resolver.openOutputStream(uri, "wt") ?: throw IOException("Could not open workbook destination")
        ZipOutputStream(stream).use { zip ->
            zip.xmlEntry("[Content_Types].xml", contentTypes())
            zip.xmlEntry("_rels/.rels", packageRelationships())
            zip.xmlEntry("xl/workbook.xml", workbookXml())
            zip.xmlEntry("xl/_rels/workbook.xml.rels", workbookRelationships())
            zip.sheet("xl/worksheets/sheet1.xml", listOf("Workout ID", "Started (local)", "Finished (local)", "Duration (seconds)", "Selected groups")) {
                val groupsById = data.groups.associateBy { it.id }
                val selections = data.selectedGroups.groupBy { it.workoutId }
                data.workouts.forEach { workout ->
                    row(
                        workout.id, localDateTime(workout.startedAtEpochMs), workout.finishedAtEpochMs?.let(::localDateTime),
                        workout.elapsedBeforeRunMs / 1000,
                        selections[workout.id].orEmpty().joinToString(" | ") { groupsById[it.muscleGroupId]?.name ?: it.muscleGroupId },
                    )
                }
            }
            zip.sheet("xl/worksheets/sheet2.xml", listOf(
                "Workout ID", "Workout started (local)", "Muscle group", "Category", "Exercise", "Exercise source ID", "Exercise completed (local)",
                "Set order", "Measurement type", "Weight", "Weight unit", "Reps", "Set duration (seconds)",
                "Machine label", "Machine value", "Completed (local)", "Complete",
            )) {
                val workoutsById = data.workouts.associateBy { it.id }
                val workoutExercisesById = data.workoutExercises.associateBy { it.id }
                data.sets.forEach { set ->
                    val exercise = workoutExercisesById[set.workoutExerciseId] ?: return@forEach
                    val workout = workoutsById[exercise.workoutId] ?: return@forEach
                    row(
                        workout.id, localDateTime(workout.startedAtEpochMs), exercise.muscleGroupNameSnapshot,
                        exercise.categoryNameSnapshot, exercise.exerciseNameSnapshot, exercise.exerciseIdSnapshot,
                        exercise.completedAtEpochMs.takeIf { it > 0 }?.let(::localDateTime),
                        set.sortOrder + 1, set.measurementType, set.weightValue, set.weightUnit, set.reps,
                        set.durationSeconds, set.machineLabel, set.machineValue,
                        set.completedAtEpochMs.takeIf { it > 0 }?.let(::localDateTime), set.hasRequiredValues().toString(),
                    )
                }
            }
            zip.sheet("xl/worksheets/sheet3.xml", listOf("Recorded (local)", "Bodyweight", "Unit")) {
                data.bodyweight.forEach { row(localDateTime(it.recordedAtEpochMs), it.weightValue, it.weightUnit) }
            }
            zip.sheet("xl/worksheets/sheet4.xml", listOf("Muscle group", "Category", "Weekly minimum", "Anchor", "Skill", "Alternatives", "Weekly allocations")) {
                val groupsById = data.groups.associateBy { it.id }
                val exercisesByCategory = data.exercises.groupBy { it.categoryId }
                data.categories.forEach { category ->
                    row(
                        groupsById[category.muscleGroupId]?.name ?: category.muscleGroupId,
                        category.name, category.goal, category.isAnchor.toString(), category.isSkill.toString(),
                        exercisesByCategory[category.id].orEmpty().joinToString(" | ") { it.name },
                        exercisesByCategory[category.id].orEmpty().joinToString(" | ") { "${it.name} (${it.weeklySets})" },
                    )
                }
            }
        }
    }
}

private data class WorkbookData(
    val workouts: List<Workout>,
    val selectedGroups: List<WorkoutGroup>,
    val workoutExercises: List<WorkoutExercise>,
    val sets: List<LoggedSet>,
    val groups: List<MuscleGroup>,
    val categories: List<TargetCategory>,
    val exercises: List<Exercise>,
    val bodyweight: List<BodyweightEntry>,
)

private fun ZipOutputStream.xmlEntry(path: String, content: String) {
    putNextEntry(ZipEntry(path))
    xml(content)
    closeEntry()
}

private fun ZipOutputStream.xml(content: String) {
    write(content.toByteArray(StandardCharsets.UTF_8))
}

private fun ZipOutputStream.sheet(path: String, headers: List<String>, content: SheetWriter.() -> Unit) {
    putNextEntry(ZipEntry(path))
    xml("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
    xml("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>")
    val writer = SheetWriter(this)
    writer.row(*headers.toTypedArray())
    writer.content()
    xml("</sheetData></worksheet>")
    closeEntry()
}

private class SheetWriter(private val zip: ZipOutputStream) {
    private var nextRow = 1

    fun row(vararg cells: Any?) {
        val number = nextRow++
        zip.xml("<row r=\"$number\">")
        cells.forEachIndexed { index, value ->
            val reference = "${excelColumn(index + 1)}$number"
            when (value) {
                is Number -> zip.xml("<c r=\"$reference\"><v>$value</v></c>")
                else -> zip.xml("<c r=\"$reference\" t=\"inlineStr\"><is><t xml:space=\"preserve\">${xmlEscape(value?.toString().orEmpty())}</t></is></c>")
            }
        }
        zip.xml("</row>")
    }
}

internal fun excelColumn(oneBasedIndex: Int): String {
    require(oneBasedIndex > 0)
    var index = oneBasedIndex
    val name = StringBuilder()
    while (index > 0) {
        index--
        name.append(('A'.code + index % 26).toChar())
        index /= 26
    }
    return name.reverse().toString()
}

internal fun xmlEscape(value: String): String = buildString {
    value.forEach { char ->
        append(when (char) {
            '&' -> "&amp;"
            '<' -> "&lt;"
            '>' -> "&gt;"
            '"' -> "&quot;"
            '\'' -> "&apos;"
            else -> if (char.code < 32 && char != '\t' && char != '\n' && char != '\r') "" else char.toString()
        })
    }
}

private fun localDateTime(epochMs: Long): String = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(
    Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()),
)

private fun contentTypes(): String = """
    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
    <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
      <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
      <Default Extension="xml" ContentType="application/xml"/>
      <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
      <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
      <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
      <Override PartName="/xl/worksheets/sheet3.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
      <Override PartName="/xl/worksheets/sheet4.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
    </Types>
""".trimIndent()

private fun packageRelationships(): String = """
    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
      <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
    </Relationships>
""".trimIndent()

private fun workbookXml(): String = """
    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
    <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
      <sheets>
        <sheet name="Workouts" sheetId="1" r:id="rId1"/>
        <sheet name="Sets" sheetId="2" r:id="rId2"/>
        <sheet name="Bodyweight" sheetId="3" r:id="rId3"/>
        <sheet name="Targets" sheetId="4" r:id="rId4"/>
      </sheets>
    </workbook>
""".trimIndent()

private fun workbookRelationships(): String = """
    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
      <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
      <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
      <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet3.xml"/>
      <Relationship Id="rId4" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet4.xml"/>
    </Relationships>
""".trimIndent()
