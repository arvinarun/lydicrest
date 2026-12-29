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

internal fun qty(count: Int, goal: Int) = if (goal > 0) "$count / $goal" else "$count sets"

@Composable fun ProgressIndicator(completed: Int, minimum: Int, modifier: Modifier = Modifier) {
    val fraction = if (minimum > 0) (completed.toFloat()/minimum).coerceIn(0f,1f) else 0f
    val fill = remember { Animatable(0f) }
    LaunchedEffect(fraction) {
        fill.animateTo(fraction, tween(if (fill.value == 0f) 480 else 360, easing = glide))
    }
    Canvas(modifier.padding(top = 9.dp,bottom = 3.dp).fillMaxWidth().height(6.dp)
        .semantics { contentDescription = qty(completed,minimum) }) {
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(Track, cornerRadius = radius)
        drawRoundRect(WeeklyFill, size = Size(size.width * fill.value, size.height), cornerRadius = radius)
    }
}
