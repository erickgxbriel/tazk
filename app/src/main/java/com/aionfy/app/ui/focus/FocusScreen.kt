package com.aionfy.app.ui.focus

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aionfy.app.R
import com.aionfy.app.data.local.FocusMode
import com.aionfy.app.data.local.TaskEntity
import com.aionfy.app.ui.components.LiquidGlassSegmentedControl
import com.aionfy.app.ui.components.TopHeaderBar
import com.aionfy.app.ui.components.obsidianCard
import com.aionfy.app.ui.theme.AionfyColors
import com.aionfy.app.ui.theme.AionfyTypography
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FocusScreen(
    viewModel: FocusViewModel,
    hazeState: HazeState,
    onOpenSearch: () -> Unit = {},
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var showTaskPicker by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.startOrResume(context)
    }

    fun handleStartOrResume() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            viewModel.startOrResume(context)
        } else {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val timer = state.timer
    val isRunning = timer.phase == FocusPhase.RUNNING || timer.phase == FocusPhase.BREAK_RUNNING
    val isBreak = timer.phase == FocusPhase.BREAK_RUNNING || timer.phase == FocusPhase.BREAK_PAUSED

    Column(
        modifier = modifier
            .fillMaxSize()
            .hazeSource(hazeState)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(bottom = 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopHeaderBar(
            title = stringResource(R.string.tab_focus),
            onOpenSearch = onOpenSearch,
            onOpenStats = onOpenStats,
            onOpenSettings = onOpenSettings
        )

        LiquidGlassSegmentedControl(
            options = listOf(
                stringResource(R.string.focus_mode_pomodoro),
                stringResource(R.string.focus_mode_stopwatch)
            ),
            selectedIndex = if (timer.mode == FocusMode.POMODORO) 0 else 1,
            onSelect = { idx ->
                viewModel.setMode(if (idx == 0) FocusMode.POMODORO else FocusMode.STOPWATCH)
            },
            hazeState = null,
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .obsidianCard(shape = RoundedCornerShape(20.dp))
                .clickable(enabled = timer.phase == FocusPhase.IDLE) { showTaskPicker = true }
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Link,
                contentDescription = null,
                tint = AionfyColors.SilverSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = timer.linkedTaskTitle ?: stringResource(R.string.focus_link_task_placeholder),
                color = if (timer.linkedTaskTitle != null) {
                    AionfyColors.SilverPrimary
                } else {
                    AionfyColors.SilverSecondary
                },
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (timer.linkedTaskId != null && timer.phase == FocusPhase.IDLE) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.focus_unlink_task),
                    tint = AionfyColors.SilverSecondary,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { viewModel.linkTask(null) }
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        FocusOrb(
            timer = timer,
            isRunning = isRunning,
            isBreak = isBreak
        )

        Spacer(modifier = Modifier.height(22.dp))

        AnimatedVisibility(
            visible = timer.mode == FocusMode.POMODORO && timer.phase == FocusPhase.IDLE,
            enter = expandVertically() + fadeIn(animationSpec = tween(180)),
            exit = shrinkVertically() + fadeOut(animationSpec = tween(140))
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(15 to 3, 25 to 5, 50 to 10).forEach { (focusMin, breakMin) ->
                        val selected = timer.focusDurationMinutes == focusMin
                        Box(
                            modifier = Modifier
                                .obsidianCard(
                                    shape = RoundedCornerShape(16.dp),
                                    active = selected,
                                    elevated = selected
                                )
                                .clickable { viewModel.selectPreset(focusMin, breakMin) }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "$focusMin/$breakMin",
                                color = if (selected) AionfyColors.SilverPrimary else AionfyColors.SilverSecondary,
                                fontSize = 12.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
        if (!(timer.mode == FocusMode.POMODORO && timer.phase == FocusPhase.IDLE)) {
            Spacer(modifier = Modifier.height(6.dp))
        }

        val startInteraction = remember { MutableInteractionSource() }
        val isStartPressed by startInteraction.collectIsPressedAsState()
        val startScale by animateFloatAsState(
            targetValue = if (isStartPressed) 0.94f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "focusStartScale"
        )
        val isPausedPhase = timer.phase == FocusPhase.PAUSED || timer.phase == FocusPhase.BREAK_PAUSED

        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(
                visible = timer.phase != FocusPhase.IDLE,
                enter = scaleIn(
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                ) + fadeIn(animationSpec = tween(150)),
                exit = scaleOut(animationSpec = tween(120)) + fadeOut(animationSpec = tween(110))
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .obsidianCard(shape = CircleShape, active = true)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (isBreak) viewModel.skipBreak() else viewModel.stopAndSave()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isBreak) Icons.Rounded.SkipNext else Icons.Rounded.Stop,
                        contentDescription = stringResource(
                            if (isBreak) R.string.focus_skip_break else R.string.focus_finish
                        ),
                        tint = AionfyColors.SilverPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .height(54.dp)
                    .scale(startScale)
                    .clip(RoundedCornerShape(27.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFF5F5F7), Color(0xFFDADADE))
                        )
                    )
                    .clickable(
                        interactionSource = startInteraction,
                        indication = null
                    ) {
                        if (isRunning) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.pause()
                        } else {
                            handleStartOrResume()
                        }
                    }
                    .padding(horizontal = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedContent(
                    targetState = isRunning to isPausedPhase,
                    transitionSpec = {
                        (fadeIn(tween(140)) + scaleIn(initialScale = 0.92f)) togetherWith
                            fadeOut(tween(100))
                    },
                    label = "focusActionContent"
                ) { (running, paused) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = AionfyColors.AmoledBlack,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = stringResource(
                                when {
                                    running -> R.string.focus_pause
                                    paused -> R.string.focus_resume
                                    else -> R.string.focus_start
                                }
                            ),
                            color = AionfyColors.AmoledBlack,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .obsidianCard(shape = RoundedCornerShape(20.dp))
                .padding(vertical = 14.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            FocusStatColumn(
                label = stringResource(R.string.focus_stats_today),
                value = "${state.todayFocusMinutes} ${stringResource(R.string.focus_minutes_unit)}"
            )
            FocusStatColumn(
                label = stringResource(R.string.focus_stats_week),
                value = "${state.weekFocusMinutes} ${stringResource(R.string.focus_minutes_unit)}"
            )
            FocusStatColumn(
                label = stringResource(R.string.focus_stats_sessions),
                value = "${state.weekCompletedSessions}"
            )
        }
    }

    if (showTaskPicker) {
        FocusTaskPickerSheet(
            tasks = state.activeTasks,
            selectedTaskId = timer.linkedTaskId,
            onSelect = { task ->
                viewModel.linkTask(task)
                showTaskPicker = false
            },
            onDismiss = { showTaskPicker = false }
        )
    }
}

@Composable
private fun FocusOrb(
    timer: FocusTimerState,
    isRunning: Boolean,
    isBreak: Boolean
) {
    val animatedProgress by animateFloatAsState(
        targetValue = timer.progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 360),
        label = "orbProgress"
    )
    val accentColor = if (isBreak) AionfyColors.PriorityLow else AionfyColors.SilverPrimary

    val phaseLabel = stringResource(
        when (timer.phase) {
            FocusPhase.IDLE -> R.string.focus_phase_ready
            FocusPhase.RUNNING -> R.string.focus_phase_focus
            FocusPhase.PAUSED, FocusPhase.BREAK_PAUSED -> R.string.focus_phase_paused
            FocusPhase.BREAK_RUNNING -> R.string.focus_phase_break
            FocusPhase.FOCUS_COMPLETED -> R.string.focus_done_title
            FocusPhase.BREAK_COMPLETED -> R.string.break_done_title
        }
    )

    Box(
        modifier = Modifier.size(264.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val arcInset = 18.dp.toPx()
            val arcRadius = (size.minDimension / 2f) - arcInset
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
            val topLeft = Offset(center.x - arcRadius, center.y - arcRadius)

            // 60 radial precision chronometer ticks inside the ring over pure #000000
            val tickOuter = arcRadius - 10.dp.toPx()
            for (i in 0 until 60) {
                val isMajor = i % 5 == 0
                val tickLength = if (isMajor) 7.dp.toPx() else 3.5.dp.toPx()
                val tickInner = tickOuter - tickLength
                val angleRad = Math.toRadians(-90.0 + i * 6.0)
                val cosA = cos(angleRad).toFloat()
                val sinA = sin(angleRad).toFloat()

                val tickFraction = i / 60f
                val swept = animatedProgress > 0f && animatedProgress >= tickFraction
                val tickColor = when {
                    swept && isBreak -> AionfyColors.PriorityLow.copy(alpha = if (isMajor) 0.90f else 0.55f)
                    swept -> Color.White.copy(alpha = if (isMajor) 0.85f else 0.50f)
                    isMajor -> Color(0xFF3A3A3E)
                    else -> Color(0xFF1C1C1F)
                }

                drawLine(
                    color = tickColor,
                    start = Offset(center.x + tickInner * cosA, center.y + tickInner * sinA),
                    end = Offset(center.x + tickOuter * cosA, center.y + tickOuter * sinA),
                    strokeWidth = if (isMajor) 1.5.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Crisp hairline outer track
            drawArc(
                color = Color(0xFF1E1E22),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Swept metallic gradient progress arc + crisp leading-edge dot
            if (animatedProgress > 0f) {
                val sweepBrush = if (isBreak) {
                    Brush.sweepGradient(
                        0.0f to Color(0xFF0284C7),
                        0.75f to AionfyColors.PriorityLow,
                        1.0f to Color(0xFFE0F2FE),
                        center = center
                    )
                } else {
                    Brush.sweepGradient(
                        0.0f to Color(0xFF52525B),
                        0.65f to AionfyColors.SilverPrimary,
                        1.0f to Color.White,
                        center = center
                    )
                }

                rotate(degrees = -90f, pivot = center) {
                    drawArc(
                        brush = sweepBrush,
                        startAngle = 0f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                val tipAngleRad = Math.toRadians(-90.0 + 360.0 * animatedProgress)
                val tipCenter = Offset(
                    center.x + arcRadius * cos(tipAngleRad).toFloat(),
                    center.y + arcRadius * sin(tipAngleRad).toFloat()
                )
                drawCircle(
                    color = accentColor.copy(alpha = if (isRunning) 0.28f else 0.16f),
                    radius = 8.dp.toPx(),
                    center = tipCenter
                )
                drawCircle(
                    color = Color.White,
                    radius = 3.5.dp.toPx(),
                    center = tipCenter
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = phaseLabel.uppercase(),
                color = if (isBreak) AionfyColors.PriorityLow else AionfyColors.SilverSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.8.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = formatTimerSeconds(timer.displaySeconds),
                style = AionfyTypography.displayLarge,
                color = AionfyColors.SilverPrimary
            )
        }
    }
}

@Composable
private fun FocusStatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = AionfyColors.SilverPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = AionfyColors.SilverSecondary,
            fontSize = 12.sp
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FocusTaskPickerSheet(
    tasks: List<TaskEntity>,
    selectedTaskId: Long?,
    onSelect: (TaskEntity?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0C0C0E),
        contentColor = AionfyColors.SilverPrimary,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Text(
                text = stringResource(R.string.focus_link_task_placeholder),
                color = AionfyColors.SilverSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selectedTaskId != null) {
                    item("unlink") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .obsidianCard(shape = RoundedCornerShape(14.dp))
                                .clickable { onSelect(null) }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.focus_unlink_task),
                                color = AionfyColors.SilverSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
                items(tasks, key = { it.id }) { task ->
                    val isSelected = task.id == selectedTaskId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .obsidianCard(
                                shape = RoundedCornerShape(14.dp),
                                active = isSelected,
                                elevated = isSelected
                            )
                            .clickable { onSelect(task) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = task.title,
                            color = AionfyColors.SilverPrimary,
                            fontSize = 14.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
