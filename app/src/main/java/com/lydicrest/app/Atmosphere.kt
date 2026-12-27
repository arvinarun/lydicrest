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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun Atmosphere(page: Page, training: Boolean) {
    // One slow drift on arrival, then settle. No repeating work while reading or logging.
    val light = remember { Animatable(0f) }
    LaunchedEffect(page, training) {
        light.animateTo(when {
            training -> .32f
            page == Page.Home -> 1f
            page == Page.Progress -> .7f
            page == Page.History -> .18f
            else -> .48f
        }, tween(6800, easing = FastOutSlowInEasing))
    }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
        listOf(Color(0xFF32231D), Color(0xFF171516), Ink, Color(0xFF1D1918))
    ))) {
        Box(Modifier.align(Alignment.TopEnd).size(310.dp).graphicsLayer {
            translationX = -size.width * .24f * light.value
            translationY = size.height * .12f * light.value
            alpha = .7f + .3f * light.value
        }
            .background(Brush.radialGradient(listOf(Color(0x33C88048), Color.Transparent))))
        Box(Modifier.align(Alignment.BottomStart).size(250.dp).graphicsLayer {
            translationX = size.width * .3f * (1f - light.value)
        }
            .background(Brush.radialGradient(listOf(Color(0x24BB6A3E), Color.Transparent))))
    }
}

@Composable
internal fun Wordmark() {
    Row(verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Crest(Modifier.size(30.dp))
        Text("Lydicrest", style = MaterialTheme.typography.headlineLarge,
            fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, letterSpacing = (-1.35).sp)
    }
}

// Distant ridges fade behind the weekly dial. Build paths once per measured size.
internal fun Modifier.ridgeline() = drawWithCache {
    val w = size.width
    val h = size.height
    val horizon = Offset(w * .68f, h * .38f)
    val bloom = Brush.radialGradient(
        listOf(Color(0xA4F9B26C), Color(0x5589502C), Color.Transparent), horizon, w * .53f
    )
    val shade = Brush.horizontalGradient(listOf(Color(0xEE1C1817), Color(0x75201814), Color(0x30211C1C)))
    val layers = listOf(
        Path().apply {
            moveTo(0f, h * .45f)
            cubicTo(.23f*w, .55f*h, .32f*w, .21f*h, .45f*w, .31f*h)
            lineTo(.54f*w, .4f*h)
            cubicTo(.7f*w, .44f*h, .83f*w, .17f*h, w, .16f*h)
            lineTo(w,h); lineTo(0f,h); close()
        },
        Path().apply {
            moveTo(0f, h * .26f)
            cubicTo(.25f*w, .3f*h, .35f*w, .6f*h, .6f*w, .51f*h)
            cubicTo(.83f*w, .42f*h, .85f*w, .29f*h, w, .36f*h)
            lineTo(w,h); lineTo(0f,h); close()
        },
        Path().apply {
            moveTo(0f, h * .55f)
            cubicTo(.32f*w, .42f*h, .4f*w, .74f*h, .68f*w, .61f*h)
            cubicTo(.82f*w, .56f*h, .9f*w, .44f*h, w, .47f*h)
            lineTo(w,h); lineTo(0f,h); close()
        }
    )
    onDrawBehind {
        drawRect(bloom)
        drawPath(layers[0], Color(0x8A583B2E))
        drawPath(layers[1], Color(0xC8312523))
        drawPath(layers[2], Color(0xE51A191B))
        drawRect(shade)
    }
}
