package com.aionfy.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Root-level overlay host. Every [FastBottomSheet] is rendered here, on top of the whole app
 * (including the floating dock), inside the Activity window — so keyboard (IME) insets work
 * reliably and no extra Dialog window / system animation is involved.
 */
class FastSheetHostState internal constructor() {
    internal val entries = mutableStateListOf<FastSheetEntry>()
    private var nextId = 0L
    internal fun newId(): Long = nextId++
}

internal class FastSheetEntry(
    val id: Long,
    val content: MutableState<@Composable () -> Unit>
)

val LocalFastSheetHost = staticCompositionLocalOf<FastSheetHostState?> { null }

@Composable
fun FastSheetHost(content: @Composable () -> Unit) {
    val state = remember { FastSheetHostState() }
    CompositionLocalProvider(LocalFastSheetHost provides state) {
        Box(modifier = Modifier.fillMaxSize()) {
            content()
            state.entries.forEach { entry ->
                key(entry.id) { entry.content.value() }
            }
        }
    }
}

/**
 * Unified Tazk modal bottom sheet: AMOLED surface, Liquid Glass top highlight,
 * fast slide-in (165 ms), smooth dismiss, drag-to-close and keyboard-aware.
 */
@Composable
fun FastBottomSheet(
    onDismissRequest: () -> Unit,
    containerColor: Color = Color(0xFF0B0B0D),
    content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit
) {
    val host = LocalFastSheetHost.current
        ?: error("FastBottomSheet requires a FastSheetHost at the root of the composition")
    val currentOnDismiss by rememberUpdatedState(onDismissRequest)
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
    var isDismissing by remember { mutableStateOf(false) }
    val dragOffsetY = remember { Animatable(0f) }

    val requestDismiss: () -> Unit = remember {
        {
            if (!isDismissing) {
                isDismissing = true
                keyboardController?.hide()
                visibleState.targetState = false
                scope.launch {
                    delay(130)
                    currentOnDismiss()
                }
            }
        }
    }

    val entry = remember { FastSheetEntry(host.newId(), mutableStateOf({})) }
    val sheetContent: @Composable () -> Unit = {
        FastSheetSurface(
            visibleState = visibleState,
            containerColor = containerColor,
            dragOffsetY = dragOffsetY,
            onDragDelta = { delta ->
                scope.launch { dragOffsetY.snapTo((dragOffsetY.value + delta).coerceAtLeast(0f)) }
            },
            onDragStopped = { velocity ->
                if (dragOffsetY.value > 140f || velocity > 900f) {
                    requestDismiss()
                } else {
                    scope.launch {
                        dragOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                    }
                }
            },
            requestDismiss = requestDismiss,
            content = content
        )
    }
    SideEffect { entry.content.value = sheetContent }

    DisposableEffect(host, entry) {
        entry.content.value = sheetContent
        host.entries.add(entry)
        onDispose { host.entries.remove(entry) }
    }
}

@Composable
private fun FastSheetSurface(
    visibleState: MutableTransitionState<Boolean>,
    containerColor: Color,
    dragOffsetY: Animatable<Float, *>,
    onDragDelta: (Float) -> Unit,
    onDragStopped: (Float) -> Unit,
    requestDismiss: () -> Unit,
    content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit
) {
    BackHandler(onBack = requestDismiss)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visibleState = visibleState,
            enter = fadeIn(animationSpec = tween(durationMillis = 140)),
            exit = fadeOut(animationSpec = tween(durationMillis = 120))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = requestDismiss
                    )
            )
        }

        AnimatedVisibility(
            visibleState = visibleState,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = tween(durationMillis = 165, easing = FastOutSlowInEasing)
            ),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(durationMillis = 120)
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .statusBarsPadding()
        ) {
            val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, dragOffsetY.value.roundToInt().coerceAtLeast(0)) }
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta -> onDragDelta(delta) },
                        onDragStopped = { velocity -> onDragStopped(velocity) }
                    )
                    .clip(sheetShape)
                    .background(containerColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Liquid Glass top hairline highlight + discreet drag handle
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, Color(0x30FFFFFF), Color.Transparent)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 9.dp, bottom = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 36.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF34343C))
                    )
                }
                content(requestDismiss)
            }
        }
    }
}
