package com.lydicrest.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun ProgressIndicator(completed: Int, minimum: Int, modifier: Modifier = Modifier) {
    val ratio = if (minimum > 0) completed.toFloat() / minimum else 0f
    val percentage = if (minimum > 0) (completed * 100) / minimum else 0
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            if (minimum > 0) "$completed/$minimum sets · $percentage%" else "$completed sets",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Canvas(modifier = Modifier.fillMaxWidth().height(5.dp)) {
            val targetX = if (ratio > 1f) size.width / ratio else size.width
            drawRect(Color(0xFF36443E), size = size)
            drawRect(Color(0xFF90C7B4), size = Size(targetX * ratio.coerceAtMost(1f), size.height))
            if (ratio > 1f) {
                drawRect(
                    color = Color(0xFF5D8D83),
                    topLeft = androidx.compose.ui.geometry.Offset(targetX, 0f),
                    size = Size(size.width - targetX, size.height),
                )
            }
        }
    }
}
