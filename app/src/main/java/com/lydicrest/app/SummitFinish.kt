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

import androidx.compose.ui.window.*
import androidx.compose.ui.focus.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import android.view.WindowManager

@Composable internal fun Field(label: String, value: String, modifier: Modifier = Modifier,
    keyboard: KeyboardType = KeyboardType.Text, error: String? = null, search: Boolean = false,
    next: Boolean = false, change: (String) -> Unit) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val requester = remember { BringIntoViewRequester() }
    val shape = RoundedCornerShape(13.dp)
    val manager = LocalFocusManager.current
    LaunchedEffect(focused) { if (focused) { delay(200); requester.bringIntoView() } }
    Column(modifier.bringIntoViewRequester(requester).padding(vertical = if (search) 0.dp else 9.dp)) {
        if (!search) Text(label,style = type(14,20,FontWeight.SemiBold))
        BasicTextField(value,change,Modifier.fillMaxWidth().padding(vertical = 5.dp).heightIn(min=51.dp)
            .background(SurfaceTone,shape).border(if (focused) 3.dp else 1.dp,
                if (error!=null) Danger else if (focused) Action else Color(0xff767475),shape)
            .semantics { contentDescription = label }.padding(start=12.dp,end=if (search) 3.dp else 12.dp),
            singleLine = true, textStyle = type(17,23,FontWeight.Medium).copy(color=Ink),
            interactionSource = source, cursorBrush = SolidColor(Action),
            keyboardOptions = KeyboardOptions(keyboardType = keyboard,imeAction = if (next) ImeAction.Next else ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { manager.clearFocus() }),
            decorationBox = { input ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        if (search && value.isEmpty()) Text(label,color=Muted,style=type(17,23,FontWeight.Medium))
                        input()
                    }
                    if (search && value.isNotEmpty()) GlyphButton(12,"Clear") { change("") }
                }
            })
        if (error!=null) Small(error,Modifier.semantics { liveRegion = LiveRegionMode.Polite },Danger)
    }
}

private class Anchor(private val gap: Int) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize,
        layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val below = anchorBounds.bottom + gap
        val above = anchorBounds.top - gap - popupContentSize.height
        val top = if (below+popupContentSize.height <= windowSize.height) below else above
        return IntOffset(anchorBounds.left.coerceIn(0,(windowSize.width-popupContentSize.width).coerceAtLeast(0)),
            top.coerceIn(0,(windowSize.height-popupContentSize.height).coerceAtLeast(0)))
    }
}

@Composable internal fun Selector(options: List<String>, index: Int, select: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val visible = remember { MutableTransitionState(false) }
    visible.targetState = open
    val anchor = remember { FocusRequester() }
    var restoreFocus by remember { mutableStateOf(false) }
    LaunchedEffect(open, visible.isIdle) {
        if (!open && visible.isIdle && restoreFocus) {
            restoreFocus = false
            anchor.requestFocus()
        }
    }
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical=5.dp)) {
        val width = maxWidth
        Row(Modifier.fillMaxWidth().heightIn(min=51.dp).focusRequester(anchor)
            .border(1.dp,Color(0xff767475),RoundedCornerShape(13.dp))
            .tap({ restoreFocus = true; open = true },radius=13,fill=SurfaceTone).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(options.getOrNull(index) ?: "Choose", Modifier.weight(1f),style=type(15,20,FontWeight.Medium))
            Chevron(open)
        }
        if (open || visible.currentState || !visible.isIdle) {
            Popup(popupPositionProvider = Anchor(with(density) { 5.dp.roundToPx() }),
                onDismissRequest = { open = false }, properties = PopupProperties(focusable=true)) {
                AnimatedVisibility(visibleState=visible, enter=fadeIn(tween(180)) +
                    slideInVertically(tween(180,easing=glide)) { with(density) { 9.dp.roundToPx() } },
                    exit=fadeOut(tween(120))) {
                    val list = rememberLazyListState(initialFirstVisibleItemIndex=index.coerceAtLeast(0))
                    val shape = RoundedCornerShape(16.dp)
                    LazyColumn(Modifier.width(width).heightIn(max=minOf(295.dp, LocalConfiguration.current.screenHeightDp.dp*.8f)).shadow(8.dp,shape)
                        .background(SurfaceTone,shape).selectableGroup(), state=list,contentPadding=PaddingValues(6.dp)) {
                        itemsIndexed(options) { i, label ->
                            Row(Modifier.fillMaxWidth().heightIn(min=48.dp)
                                .semantics { selected = i==index }
                                .tap({ if (open) { open=false; select(i) } },radius=10,fill=if (i==index) Wash else Color.Transparent)
                                .padding(9.dp),verticalAlignment=Alignment.CenterVertically) {
                                Text(label,Modifier.weight(1f),color=if (i==index) Action else Ink,style=typeScale.labelLarge)
                                if (i==index) Glyph(11)
                            }
                        }
                    }
                }
            }
        }
    }
}

// A full-window Android dialog keeps modal focus and IME handling while the
// inner sheet follows the specified 60 dp entrance and 28 dp dismissal.
@Composable internal fun Overlay(dismiss: () -> Unit, alert: Boolean = false,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit) {
    var closing by remember { mutableStateOf(false) }
    val close = { closing = true }
    val motion = MotionOn.current
    val opacity = remember { Animatable(if (motion) 0f else 1f) }
    val shade = remember { Animatable(if (motion) 0f else 1f) }
    val offset = remember { Animatable(if (motion) 60f else 0f) }
    LaunchedEffect(closing) {
        if (!closing) {
            launch { shade.animateTo(1f,tween(200)) }
            launch { opacity.animateTo(1f,tween(300,easing=glide)) }
            offset.animateTo(0f,tween(300,easing=glide))
        } else {
            launch { shade.animateTo(0f,tween(150)) }
            launch { opacity.animateTo(0f,tween(150)) }
            offset.animateTo(28f,tween(150))
            dismiss()
        }
    }
    Dialog(onDismissRequest=close, properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND) }
        Box(Modifier.fillMaxSize().drawBehind { drawRect(Color(0x99050506),alpha=shade.value) }
            .systemBarsPadding().imePadding(),contentAlignment=if (alert) Alignment.Center else Alignment.BottomCenter) {
            Spacer(Modifier.matchParentSize().clickable(remember { MutableInteractionSource() },null) { close() }.clearAndSetSemantics {})
            val shape = if (alert) RoundedCornerShape(24.dp) else RoundedCornerShape(topStart=26.dp,topEnd=26.dp)
            Column(Modifier.widthIn(max=if (alert) 380.dp else 600.dp).fillMaxWidth(if (alert) .90f else 1f)
                .heightIn(max=LocalConfiguration.current.screenHeightDp.dp*.87f)
                .graphicsLayer { alpha=opacity.value; translationY=offset.value*density }
                .clip(shape).background(SurfaceTone).pointerInput(Unit) { detectTapGestures {} }
                .verticalScroll(rememberScrollState()).padding(22.dp,12.dp,22.dp,24.dp)) { content(close) }
        }
    }
}
@Composable internal fun Confirm(title: String, message: String, label: String, cancel: String = "Cancel",
    dismiss: () -> Unit, accept: () -> Unit) {
    Overlay(dismiss,true) { close ->
        Section(title)
        Copy(message)
        Actions {
            Link(cancel,Modifier.weight(1f),action=close)
            VerticalDivider(color=Rule)
            val soft = label=="Finish" || label=="Leave"
            Link(label,Modifier.weight(1f),if (soft) Action else Danger,soft=soft,action=accept)
        }
    }
}
