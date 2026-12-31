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

@Composable
fun BodyweightScreen(database: AppDatabase, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val defaultUnit = LocalDefaultWeightUnit.current
    val entries by remember(database) { database.dao().observeBodyweightEntries() }
        .collectAsState(initial = emptyList())
    val repository = remember(database) { BodyweightRepository(database.dao()) }
    val scope = LocalWriteScope.current
    var saving by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf("") }
    var input by rememberSaveable { mutableStateOf("") }
    var unit by rememberSaveable(defaultUnit) { mutableStateOf(defaultUnit) }
    var dateText by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val weight = input.toDoubleOrNull()
    val date = runCatching { LocalDate.parse(dateText) }.getOrNull()
        ?.takeIf { it.year >= 1971 && !it.isAfter(LocalDate.now()) }
    val list = rememberLazyListState()
    LaunchedEffect(feedback) { if (feedback.isNotEmpty()) list.scrollToItem(0) }
    Column(modifier.fillMaxSize()) {
        Top(onBack)
        LazyColumn(state=list,contentPadding=pagePadding) {
            item {
                if (feedback.isNotEmpty()) Panel(Modifier.semantics { liveRegion=LiveRegionMode.Polite }) { Text(feedback) }
                Heading("Bodyweight","Measurements")
                entries.firstOrNull()?.let { latest ->
                    Panel(banner=true) {
                        Text("${latest.weightValue} ${latest.weightUnit}",style=typeScale.headlineMedium,modifier=Modifier.padding(vertical=6.dp))
                        Text(localDay(latest.recordedAtEpochMs))
                    }
                }
                Section("New measurement")
                WeightForm(input,unit,dateText,date!=null,{ input=it },{ unit=it },{ dateText=it })
                Primary(if (saving) "Saving…" else "Log bodyweight",!saving && weight!=null && weight.isFinite() && weight>0 && date!=null,
                    Modifier.padding(vertical=10.dp)) {
                        if (saving) return@Primary
                        val value = weight ?: return@Primary
                        val selectedDate = date ?: return@Primary
                        val selectedUnit = unit
                        val epochMs = selectedDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        saving = true
                        scope.launch {
                            try {
                                repository.record(value, selectedUnit, epochMs)
                                if (input.toDoubleOrNull() == value && unit == selectedUnit) input = ""
                                feedback = "Saved $value $selectedUnit"
                            } finally { saving = false }
                    }
                }
                Section("Measurements")
                if (entries.isEmpty()) Copy("Your first measurement will appear here.")
            }
        items(entries, key = { it.id }) { entry ->
            var editing by remember(entry.id) { mutableStateOf(false) }
            var editText by remember(entry.id) { mutableStateOf(entry.weightValue.toString()) }
            var editUnit by remember(entry.id) { mutableStateOf(entry.weightUnit) }
            var editDateText by remember(entry.id) {
                mutableStateOf(Instant.ofEpochMilli(entry.recordedAtEpochMs).atZone(ZoneId.systemDefault()).toLocalDate().toString())
            }
            var confirmDelete by remember(entry.id) { mutableStateOf(false) }
            val editWeight = editText.toDoubleOrNull()
            val editDate = runCatching { LocalDate.parse(editDateText) }.getOrNull()
                ?.takeIf { it.year >= 1971 && !it.isAfter(LocalDate.now()) }
            Column(Modifier.arrival().padding(top=8.dp,bottom=16.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min=55.dp).tap({
                        editing = !editing
                        confirmDelete = false
                        editText = entry.weightValue.toString()
                        editUnit = entry.weightUnit
                        editDateText = Instant.ofEpochMilli(entry.recordedAtEpochMs).atZone(ZoneId.systemDefault()).toLocalDate().toString()
                }),verticalAlignment=Alignment.CenterVertically) {
                    Text("${localDay(entry.recordedAtEpochMs)} · ${entry.weightValue} ${entry.weightUnit}",
                        Modifier.weight(1f),color=Action,style=typeScale.labelLarge)
                    Chevron(editing)
                }
                Line()
                Reveal(editing) {
                    Column {
                        WeightForm(editText,editUnit,editDateText,editDate!=null,{editText=it},{editUnit=it},{editDateText=it})
                        Primary("Save entry",editWeight!=null && editWeight.isFinite() && editWeight>0 && editDate!=null) {
                                val value = editWeight ?: return@Primary
                                val selectedDate = editDate ?: return@Primary
                                val selectedUnit = editUnit
                                val oldDate = Instant.ofEpochMilli(entry.recordedAtEpochMs).atZone(ZoneId.systemDefault()).toLocalDate()
                                val epochMs = if (selectedDate == oldDate) entry.recordedAtEpochMs else
                                    selectedDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                scope.launch { repository.update(entry, value, selectedUnit, epochMs); feedback = "Measurement updated" }
                                editing = false
                        }
                        Link("Cancel") { editing=false }
                        if (confirmDelete) Panel {
                            Text("Delete this bodyweight entry?")
                            Link("Keep entry") { confirmDelete=false }
                            Link("Confirm delete",color=Danger) {
                                scope.launch { repository.delete(entry); feedback="Entry removed" }
                            }
                        } else Link("Delete entry",color=Danger) { confirmDelete=true }
                    }
                }
            }
            Line()
        }
        }
    }
}
private fun localDay(epoch: Long) = Instant.ofEpochMilli(epoch).atZone(ZoneId.systemDefault()).toLocalDate().toString()

@Composable private fun WeightForm(value: String, unit: String, date: String, valid: Boolean,
    change: (String)->Unit, setUnit: (String)->Unit, setDate: (String)->Unit) {
    val number=value.toDoubleOrNull()
    Row(verticalAlignment=Alignment.Bottom,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        Field("Weight",value,Modifier.weight(1f),KeyboardType.Decimal,next=true) { change(it.replace(',','.')) }
        Link(unit,Modifier.padding(bottom=15.dp),soft=true) {
            val next=if(unit=="kg") "lb" else "kg"
            if(number!=null && number.isFinite() && number>0) change(convertWeight(number,unit,next).toString())
            setUnit(next)
        }
    }
    if(value.isNotBlank() && (number==null || !number.isFinite() || number<=0)) Small("Enter a weight above zero.",color=Danger)
    Field("Date",date,error=if(valid) null else "Use YYYY-MM-DD, from 1971 through today.",change=setDate)
}
