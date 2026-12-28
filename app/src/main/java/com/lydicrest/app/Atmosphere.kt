package com.lydicrest.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.animation.core.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import android.graphics.BitmapFactory
import android.animation.ValueAnimator
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun motionEnabled(): Boolean {
    val resolver = LocalContext.current.contentResolver
    var enabled by remember { mutableStateOf(ValueAnimator.areAnimatorsEnabled()) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                enabled = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
            }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return enabled
}

@Composable
internal fun Atmosphere(page: Page, training: Boolean, list: LazyListState) {
    val resources = LocalContext.current.resources
    val photo by produceState<ImageBitmap?>(null, resources) {
        value = withContext(Dispatchers.IO) {
            BitmapFactory.decodeResource(resources, R.drawable.summit)?.asImageBitmap()
        }
    }
    val home = page == Page.Home && !training
    val visibility = animateFloatAsState(if (photo == null) 0f else if (home) 1f else .32f, tween(175, easing = glide), label = "Landscape")
    val drift = remember { Animatable(0f) }
    val motion = motionEnabled()
    val owner = LocalView.current.findViewTreeLifecycleOwner()
    val fadeDistance = with(LocalDensity.current) { 110.dp.toPx() }
    val inView by remember(list, fadeDistance) {
        derivedStateOf { list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset < fadeDistance }
    }
    val run = home && motion && photo != null && inView
    LaunchedEffect(run, owner) {
        if (run && owner != null) {
            owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                // One clock for the image and light. Resume from the interrupted phase.
                if (drift.value < 1f) {
                    val remaining = ((1f - drift.value) * 8500).toInt().coerceAtLeast(1)
                    drift.animateTo(1f, tween(remaining, easing = LinearEasing))
                }
            }
        }
    }
    Box(Modifier.fillMaxSize().background(Ink)) {
        photo?.let { image ->
            Box(Modifier.fillMaxWidth().height(310.dp).graphicsLayer {
                val offset = when {
                    !home -> 0f
                    list.firstVisibleItemIndex > 0 -> 1f
                    else -> (list.firstVisibleItemScrollOffset / fadeDistance).coerceIn(0f, 1f)
                }
                alpha = visibility.value * (1f - .76f * offset)
                translationY = if (motion) -offset * 32.dp.toPx() else 0f
                // Keep the scaled photograph inside the bounds of its gradient mask.
                clip = true
            }) {
                Image(image, null, Modifier.fillMaxSize().graphicsLayer {
                    scaleX = 1.055f
                    scaleY = 1.055f
                    translationX = if (motion) size.width * .024f * (glide.transform(drift.value) - .5f) else 0f
                }, contentScale = ContentScale.Crop)
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                    0f to Ink.copy(alpha = .69f), .25f to Ink.copy(alpha = .12f),
                    .52f to Ink.copy(alpha = .79f), .95f to Ink
                )))
                SummitLight(Modifier.align(AbsoluteAlignment.TopLeft)) {
                    if (motion) glide.transform(drift.value) else .5f
                }
            }
        }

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


