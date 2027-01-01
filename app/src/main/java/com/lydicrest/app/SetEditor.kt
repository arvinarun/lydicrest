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

internal val measurementTypes = listOf(
    "WEIGHT_REPS" to "Weight + reps",
    "ADDED_WEIGHT_REPS" to "Added weight + reps",
    "WEIGHT_TIME" to "Weight + time",
    "PIN_REPS" to "Pin / level + reps",
    "PIN_TIME" to "Pin / level + time",
    "REPS_ONLY" to "Reps only",
    "TIME_ONLY" to "Time only",
)

@Composable
fun SetEditor(number: Int, set: LoggedSet, repository: WorkoutRepository) {
    val scope = LocalWriteScope.current
    val defaultUnit = LocalDefaultWeightUnit.current
    var type by remember(set.id) { mutableStateOf(set.measurementType) }
    var weightText by remember(set.id) { mutableStateOf(set.weightValue?.toString() ?: "") }
    var weightUnit by remember(set.id, defaultUnit) { mutableStateOf(set.weightUnit ?: defaultUnit) }
    var repsText by remember(set.id) { mutableStateOf(set.reps?.toString() ?: "") }
    var durationText by remember(set.id) { mutableStateOf(set.durationSeconds?.toString() ?: "") }
    var machineLabel by remember(set.id) { mutableStateOf(set.machineLabel ?: "Pin") }
    var machineValue by remember(set.id) { mutableStateOf(set.machineValue ?: "") }

    var pending by remember(set.id) { mutableStateOf<String?>(null) }
    fun switchFormat(code: String) {
        type = code
        weightText = ""
        weightUnit = defaultUnit
        repsText = ""
        durationText = ""
        machineLabel = "Pin"
        machineValue = ""
        scope.launch { repository.changeSetType(set.id, code) }
    }
    pending?.let { action ->
        val remove = action == "remove"
        Confirm(if (remove) "Remove set $number?" else "Change set format?",
            if (remove && set.hasRequiredValues()) set.description() else "Values in this set will be cleared.",
            if (remove) "Remove" else "Change format",dismiss={ pending=null }) {
            pending=null
            if (remove) scope.launch { repository.removeSet(set) } else switchFormat(action)
        }
    }
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        key(set.completedAtEpochMs > 0) {
            Row(Modifier.weight(1f).arrival(250).semantics(mergeDescendants=true) { liveRegion=LiveRegionMode.Polite },
                horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically) {
                Text("Set $number",style=type(17,23,FontWeight.Bold),color=Ink)
                if (set.completedAtEpochMs>0) {
                    Row(horizontalArrangement=Arrangement.spacedBy(5.dp),verticalAlignment=Alignment.CenterVertically) {
                        Glyph(11,Action,Modifier.size(17.dp))
                        Text("Saved",style=typeScale.labelLarge,color=Action)
                    }
                } else Small("Draft")
            }
        }
        GlyphButton(8,"Remove set $number") { pending="remove" }
    }
    Line()
    Spacer(Modifier.height(8.dp))
    Selector(measurementTypes.map { it.second },measurementTypes.indexOfFirst { it.first==type }) {
        val code=measurementTypes[it].first
        if (type!=code) {
            if (listOf(weightText,repsText,durationText,machineValue).any { v -> v.isNotBlank() }) pending=code
            else switchFormat(code)
        }
    }
    val pin=type.startsWith("PIN_")
    val weighted=type in listOf("WEIGHT_REPS","ADDED_WEIGHT_REPS","WEIGHT_TIME")
    val timed=type in listOf("TIME_ONLY","WEIGHT_TIME","PIN_TIME")
    if (pin) Field("Machine label",machineLabel,next=true) { text ->
        machineLabel=text
        val value=machineValue.takeIf { it.isNotBlank() }
        scope.launch { repository.updateSetMachine(set.id,text.takeIf { it.isNotBlank() },value) }
    }
    val load: @Composable (Modifier) -> Unit = { mod ->
        if (pin) Field("Pin / level",machineValue,mod,next=true) { text ->
            machineValue=text
            val label=machineLabel.takeIf { it.isNotBlank() }
            scope.launch { repository.updateSetMachine(set.id,label,text.takeIf { it.isNotBlank() }) }
        } else if (weighted) Row(mod,verticalAlignment=Alignment.Bottom,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            Field(if (type=="ADDED_WEIGHT_REPS") "Added weight" else "Weight",weightText,
                Modifier.weight(1f),KeyboardType.Decimal,next=true) { text ->
                    val parsed = text.replace(',', '.').toDoubleOrNull()
                    if (text.isBlank() || (parsed != null && parsed.isFinite() && parsed >= 0)) {
                        weightText = text.replace(',', '.')
                        val selectedUnit = weightUnit
                        scope.launch { repository.updateSetWeight(set.id, parsed, selectedUnit) }
                    }
            }
            Link(weightUnit,Modifier.padding(bottom=15.dp),soft=true) {
                val nextUnit = if (weightUnit == "kg") "lb" else "kg"
                weightText.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }
                    ?.let { weightText = convertWeight(it, weightUnit, nextUnit).toString() }
                weightUnit = nextUnit
                val validWeight = weightText.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }
                scope.launch { repository.updateSetWeight(set.id, validWeight, nextUnit) }
            }
        }
    }
    val quantity=if (timed) durationText else repsText
    val amount: @Composable (Modifier) -> Unit = { mod ->
        Field(if (timed) "Seconds" else "Reps",quantity,mod,KeyboardType.Number) { text ->
            val parsed=text.toIntOrNull()
            if (text.isEmpty() || (parsed!=null && parsed>=0)) {
                if (timed) {
                    durationText=text
                    scope.launch { repository.updateSetDuration(set.id,parsed) }
                } else {
                    repsText=text
                    scope.launch { repository.updateSetReps(set.id,parsed) }
                }
            }
        }
    }
    if (compact || largeType || (!weighted && !pin)) {
        load(Modifier.fillMaxWidth())
        amount(Modifier.fillMaxWidth())
    } else Row(verticalAlignment=Alignment.Bottom,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        load(Modifier.weight(if(weighted) 1.38f else 1f))
        amount(Modifier.weight(1f))
    }
    if (quantity.toIntOrNull()==0) Copy(if(timed) "Enter at least one second." else "Enter at least one rep.",true)
}
