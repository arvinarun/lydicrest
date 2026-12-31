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

internal val glide = CubicBezierEasing(.2f,.8f,.2f,1f)
internal val MotionOn = staticCompositionLocalOf { true }

@Composable internal fun Modifier.tap(action: () -> Unit, enabled: Boolean = true, radius: Int = 0,
    fill: Color = Color.Transparent, hover: Color = Rule, elevation: Int = 0,
    source: MutableInteractionSource = remember { MutableInteractionSource() },
    checked: Boolean? = null, tab: Boolean = false, groupHead: Boolean = false): Modifier {
    val pressed by source.collectIsPressedAsState()
    val over by source.collectIsHoveredAsState()
    val focus by source.collectIsFocusedAsState()
    val moving=MotionOn.current
    val scale = animateFloatAsState(if (pressed && !groupHead) .984f else 1f,
        tween(if (!moving) 0 else if (pressed) 85 else 240, easing = glide), label = "Press")
    val light=animateFloatAsState(if(enabled && !groupHead && (pressed || over)) 1f else 0f,
        tween(if(!moving) 0 else if(pressed) 85 else 200, easing=CubicBezierEasing(.25f,.1f,.25f,1f)),label="Light")
    val shape = RoundedCornerShape(radius.dp)
    val touch = when {
        tab -> Modifier.selectable(checked == true, source, null, enabled, Role.Tab, action)
        checked != null -> Modifier.toggleable(checked, source, null, enabled, Role.Checkbox) { action() }
        else -> Modifier.clickable(source, null, enabled, role = Role.Button, onClick = action)
    }
    return then(touch).graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        colorFilter = if(light.value>0f) brightness(1f+.13f*light.value) else null
        alpha = if (enabled) 1f else .42f
    }.then(if (elevation > 0) Modifier.shadow(elevation.dp, shape) else Modifier)
        .background(if (enabled && over && !groupHead) hover else fill, shape)
        .then(if (focus) Modifier.border(3.dp, Action, shape) else Modifier)
}

// Key the entering layer only. There is never a second live editor or outgoing touch target.
@Composable internal fun Modifier.arrival(ms: Int = 330, horizontal: Int = 0, wait: Int = 0): Modifier {
    val motion = MotionOn.current
    val progress = remember(motion) { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(progress) { progress.animateTo(1f, tween(ms, wait, glide)) }
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -horizontal else horizontal
    return graphicsLayer {
        val left = 1f - progress.value
        alpha = 1f - (if (direction == 0) .75f else .78f) * left
        translationY = if (direction == 0) 8.dp.toPx() * left else 0f
        translationX = 14.dp.toPx() * direction * left
    }
}
@Composable internal fun Reveal(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(visible,
        enter = fadeIn(tween(180)) + expandVertically(tween(260,easing = glide), Alignment.Top),
        exit = fadeOut(tween(180)) + shrinkVertically(tween(260,easing = glide), Alignment.Top)
    ) { content() }
}
@Composable internal fun Loading(message: String) {
    Column(Modifier.fillMaxWidth().heightIn(min = 220.dp).padding(18.dp,48.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        CircularProgressIndicator(Modifier.size(32.dp), color = Action, strokeWidth = 3.dp, trackColor = Wash)
        Spacer(Modifier.height(18.dp))
        Text(message)
    }
}
@Composable internal fun StartupPlaceholder() {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(140); visible = true }
    if (visible) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Loading("Opening training data…") }
}
internal fun brightness(factor:Float) = ColorFilter.colorMatrix(ColorMatrix().apply {
    setToScale(factor,factor,factor,1f)
})
@Composable internal fun rowShift(source:MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val hover by source.collectIsHoveredAsState()
    val shift=animateFloatAsState(if(pressed) 4f else if(hover) 3f else 0f,
        tween(if(MotionOn.current) 320 else 0,easing=glide),label="Row offset")
    return Modifier.graphicsLayer { translationX=shift.value*density }
}

