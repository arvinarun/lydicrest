package com.lydicrest.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.animation.core.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun Atmosphere(page: Page, training: Boolean, list: LazyListState) {
    val resources = LocalContext.current.resources
    val photo by produceState<ImageBitmap?>(null, resources) {
        value = withContext(Dispatchers.IO) {
            BitmapFactory.decodeResource(resources, R.drawable.summit)?.asImageBitmap()
        }
    }
    val home = page == Page.Home && !training
    val visibility = animateFloatAsState(if (photo == null) 0f else if (home) 1f else .27f, tween(175), label = "Landscape")
    val drift = remember { Animatable(0f) }
    LaunchedEffect(home, photo) {
        if (home && photo != null && drift.value < 1f) {
            drift.animateTo(1f, tween(8500, easing = glide))
        }
    }
    Box(Modifier.fillMaxSize().background(Ink)) {
        photo?.let { image ->
            Box(Modifier.fillMaxWidth().height(310.dp).graphicsLayer {
                val offset = if (list.firstVisibleItemIndex == 0)
                    (list.firstVisibleItemScrollOffset / 110.dp.toPx()).coerceIn(0f, 1f) else 1f
                alpha = visibility.value * (1f - .76f * offset)
                translationY = -offset * 32.dp.toPx()
                // Keep the scaled photograph inside the bounds of its gradient mask.
                clip = true
            }) {
                Image(image, null, Modifier.fillMaxSize().graphicsLayer {
                    scaleX = 1.055f
                    scaleY = 1.055f
                    translationX = size.width * .024f * (drift.value - .5f)
                }, contentScale = ContentScale.Crop)
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                    0f to Ink.copy(alpha = .68f), .25f to Ink.copy(alpha = .09f),
                    .52f to Ink.copy(alpha = .75f), .95f to Ink
                )))
            }
        }
        Box(Modifier.align(Alignment.BottomEnd).size(270.dp)
            .background(Brush.radialGradient(listOf(Color(0x20AC683B), Color.Transparent))))
    }
}

@Composable
internal fun Wordmark() {
    Row(verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Lydicrest", style = MaterialTheme.typography.headlineLarge,
            fontFamily = FontFamily.Serif, fontSize = 39.sp, lineHeight = 46.sp, fontStyle = FontStyle.Italic, letterSpacing = (-1.35).sp)
    }
}


