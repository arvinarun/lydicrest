package com.lydicrest.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp

@Composable
fun ProgressIndicator(completed: Int, minimum: Int, modifier: Modifier = Modifier) {
    val ratio by animateFloatAsState(if (minimum > 0) completed.toFloat() / minimum else 0f, tween(255, easing = glide), label = "Target")
    val percentage = if (minimum > 0) (completed.toLong() * 100) / minimum else 0
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val fillColor = MaterialTheme.colorScheme.primary
    val extraColor = MaterialTheme.colorScheme.secondary
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            if (minimum > 0) "$completed/$minimum sets · $percentage%" else "$completed sets",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Canvas(modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)) {
            val targetX = if (ratio > 1f) size.width / ratio else size.width
            drawRect(trackColor, size = size)
            drawRect(fillColor, size = Size(targetX * ratio.coerceAtMost(1f), size.height))
            if (ratio > 1f) {
                drawRect(
                    color = extraColor,
                    topLeft = androidx.compose.ui.geometry.Offset(targetX, 0f),
                    size = Size(size.width - targetX, size.height),
                )
            }
        }
    }
}
