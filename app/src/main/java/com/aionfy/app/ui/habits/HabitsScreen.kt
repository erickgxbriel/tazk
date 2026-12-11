package com.aionfy.app.ui.habits

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aionfy.app.R
import com.aionfy.app.data.local.HabitEntity
import com.aionfy.app.data.local.HabitFrequencyType
import com.aionfy.app.ui.components.FastBottomSheet
import com.aionfy.app.ui.components.TopHeaderBar
import com.aionfy.app.ui.components.obsidianCard
import com.aionfy.app.ui.theme.AionfyColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

@Composable
fun HabitsScreen(
    viewModel: HabitsViewModel,
    hazeState: HazeState,
    onOpenSearch: () -> Unit = {},
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .hazeSource(hazeState)
            .statusBarsPadding()
    ) {
        val subtitle = if (state.habits.isNotEmpty()) {
            stringResource(R.string.habits_done_today_fmt, state.completedTodayCount, state.habits.size)
        } else {
            null
        }
        TopHeaderBar(
            title = stringResource(R.string.habits_title),
            subtitle = subtitle,
            onOpenSearch = onOpenSearch,
            onOpenStats = onOpenStats,
            onOpenSettings = onOpenSettings
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.habits.isEmpty()) {
                item("empty_habits") {
                    HabitsEmptyState()
                }
            } else {
                items(state.habits, key = { it.habit.id }) { item ->
                    HabitCard(
                        model = item,
                        modifier = Modifier.animateItem(),
                        onCardClick = { viewModel.openEditHabit(item.habit) },
                        onToggleToday = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.toggleCheckIn(
                                habitId = item.habit.id,
                                currentlyCompleted = item.isCompletedToday
                            )
                        },
                        onToggleDay = { day ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.toggleCheckIn(
                                habitId = item.habit.id,
                                epochDay = day.epochDay,
                                currentlyCompleted = day.isCompleted
                            )
                        }
                    )
                }
            }
        }
    }

    if (state.isSheetOpen) {
        HabitEditorBottomSheet(
            editingHabit = state.editingHabit,
            onDismiss = viewModel::dismissSheet,
            onSave = viewModel::saveHabit,
            onDelete = viewModel::deleteHabit
        )
    }
}

@Composable
private fun HabitCard(
    model: HabitUiModel,
    modifier: Modifier = Modifier,
    onCardClick: () -> Unit,
    onToggleToday: () -> Unit,
    onToggleDay: (HabitDayStatus) -> Unit
) {
    val habit = model.habit
    var wasCompleted by remember(habit.id) { mutableStateOf(model.isCompletedToday) }
    val burstProgress = remember(habit.id) { Animatable(1f) }
    val checkBounce = remember(habit.id) { Animatable(1f) }

    LaunchedEffect(model.isCompletedToday) {
        if (model.isCompletedToday && !wasCompleted) {
            launch {
                burstProgress.snapTo(0f)
                burstProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                )
            }
            launch {
                checkBounce.snapTo(0.76f)
                checkBounce.animateTo(1.16f, animationSpec = tween(130))
                checkBounce.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
        }
        wasCompleted = model.isCompletedToday
    }

    val checkBg by animateColorAsState(
        targetValue = if (model.isCompletedToday) {
            AionfyColors.SilverPrimary
        } else {
            AionfyColors.ObsidianElevated
        },
        label = "habitCheckBg"
    )
    val locale = Locale.getDefault()
    val weekInitials = remember(locale) {
        DayOfWeek.entries.map {
            it.getDisplayName(TextStyle.NARROW, locale).uppercase(locale)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .obsidianCard(shape = RoundedCornerShape(20.dp))
            .clickable(onClick = onCardClick)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = habit.name,
                    color = AionfyColors.SilverPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.height(22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formatHabitSubtitle(habit, locale),
                        color = AionfyColors.SilverSecondary,
                        fontSize = 12.sp
                    )
                    if (model.currentStreak > 0) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(AionfyColors.ObsidianElevated)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = AionfyColors.PriorityMedium,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (habit.frequencyType == HabitFrequencyType.X_PER_WEEK) {
                                    "${model.currentStreak}w"
                                } else {
                                    "${model.currentStreak}d"
                                },
                                color = AionfyColors.SilverPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Box(
                modifier = Modifier.size(54.dp),
                contentAlignment = Alignment.Center
            ) {
                val burst = burstProgress.value
                if (burst in 0.01f..0.99f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val rayAlpha = (1f - burst) * 0.9f
                        val startR = 16.dp.toPx() + 6.dp.toPx() * burst
                        val endR = 20.dp.toPx() + 8.dp.toPx() * burst
                        for (i in 0 until 8) {
                            val angleRad = Math.toRadians(i * 45.0)
                            val cosA = cos(angleRad).toFloat()
                            val sinA = sin(angleRad).toFloat()
                            val rayColor = if (i % 2 == 0) AionfyColors.SuccessGreen else AionfyColors.SilverPrimary
                            drawLine(
                                color = rayColor.copy(alpha = rayAlpha),
                                start = Offset(center.x + startR * cosA, center.y + startR * sinA),
                                end = Offset(center.x + endR * cosA, center.y + endR * sinA),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .scale(checkBounce.value)
                        .clip(CircleShape)
                        .background(checkBg)
                        .border(
                            width = 1.dp,
                            color = if (model.isCompletedToday) {
                                AionfyColors.SilverPrimary
                            } else {
                                AionfyColors.ObsidianBorderActive
                            },
                            shape = CircleShape
                        )
                        .clickable(onClick = onToggleToday),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (model.isCompletedToday) {
                            AionfyColors.AmoledBlack
                        } else {
                            AionfyColors.SilverSecondary
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            model.weekStatuses.forEachIndexed { index, status ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onToggleDay(status) }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = weekInitials[index],
                        color = if (status.isToday) {
                            AionfyColors.SilverPrimary
                        } else {
                            AionfyColors.SilverSecondary
                        },
                        fontSize = 11.sp,
                        fontWeight = if (status.isToday) FontWeight.SemiBold else FontWeight.Normal
                    )
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    status.isCompleted -> AionfyColors.SilverPrimary.copy(alpha = 0.92f)
                                    status.isScheduled -> AionfyColors.ObsidianElevated
                                    else -> Color.Transparent
                                }
                            )
                            .border(
                                width = if (status.isToday) 1.2.dp else 0.7.dp,
                                color = when {
                                    status.isCompleted -> AionfyColors.SilverPrimary
                                    status.isToday -> AionfyColors.SilverSecondary
                                    status.isScheduled -> AionfyColors.ObsidianBorder
                                    else -> Color.White.copy(alpha = 0.05f)
                                },
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (status.isCompleted) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = AionfyColors.AmoledBlack,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitsEmptyState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 84.dp, start = 32.dp, end = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .obsidianCard(shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Loop,
                contentDescription = null,
                tint = AionfyColors.SilverSecondary,
                modifier = Modifier.size(25.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.habits_empty_title),
            color = AionfyColors.SilverPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.habits_empty_subtitle),
            color = AionfyColors.SilverSecondary,
            fontSize = 13.sp
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitEditorBottomSheet(
    editingHabit: HabitEntity?,
    onDismiss: () -> Unit,
    onSave: (String, HabitFrequencyType, Int, Int, Int?, Int?) -> Unit,
    onDelete: (HabitEntity) -> Unit
) {
    val context = LocalContext.current
    val locale = Locale.getDefault()
    val weekInitials = remember(locale) {
        DayOfWeek.entries.map {
            it.getDisplayName(TextStyle.NARROW, locale).uppercase(locale)
        }
    }

    var name by remember(editingHabit) { mutableStateOf(editingHabit?.name ?: "") }
    var freqType by remember(editingHabit) {
        mutableStateOf(editingHabit?.frequencyType ?: HabitFrequencyType.DAILY)
    }
    var daysMask by remember(editingHabit) {
        mutableIntStateOf(editingHabit?.daysMask ?: 0b1111111)
    }
    var targetPerWeek by remember(editingHabit) {
        mutableIntStateOf(editingHabit?.targetPerWeek ?: 3)
    }
    var reminderEnabled by remember(editingHabit) {
        mutableStateOf(editingHabit?.reminderHour != null)
    }
    var reminderHour by remember(editingHabit) {
        mutableIntStateOf(editingHabit?.reminderHour ?: 8)
    }
    var reminderMinute by remember(editingHabit) {
        mutableIntStateOf(editingHabit?.reminderMinute ?: 0)
    }
    var showTimePicker by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        reminderEnabled = granted
    }

    val focusRequester = remember { FocusRequester() }

    FastBottomSheet(onDismissRequest = onDismiss) { dismiss ->
        LaunchedEffect(editingHabit) {
            if (editingHabit == null) {
                withFrameNanos {}
                runCatching { focusRequester.requestFocus() }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        if (editingHabit == null) R.string.habit_new_title else R.string.habit_edit_title
                    ),
                    color = AionfyColors.SilverSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                IconButton(onClick = dismiss, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = AionfyColors.SilverSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.habit_name_placeholder),
                        color = AionfyColors.SilverMuted
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (name.isNotBlank()) {
                            onSave(
                                name,
                                freqType,
                                daysMask,
                                targetPerWeek,
                                if (reminderEnabled) reminderHour else null,
                                if (reminderEnabled) reminderMinute else null
                            )
                        }
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = AionfyColors.SilverPrimary,
                    unfocusedTextColor = AionfyColors.SilverPrimary,
                    cursorColor = AionfyColors.SilverPrimary,
                    focusedBorderColor = AionfyColors.ObsidianBorderActive,
                    unfocusedBorderColor = AionfyColors.ObsidianBorder
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val options = listOf(
                    HabitFrequencyType.DAILY to stringResource(R.string.habit_freq_daily),
                    HabitFrequencyType.SPECIFIC_DAYS to stringResource(R.string.habit_freq_specific_days),
                    HabitFrequencyType.X_PER_WEEK to stringResource(R.string.habit_freq_x_per_week)
                )
                options.forEach { (type, label) ->
                    val selected = freqType == type
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .obsidianCard(
                                shape = RoundedCornerShape(14.dp),
                                active = selected,
                                elevated = selected
                            )
                            .clickable { freqType = type },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) AionfyColors.SilverPrimary else AionfyColors.SilverSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (freqType == HabitFrequencyType.SPECIFIC_DAYS) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    weekInitials.forEachIndexed { idx, label ->
                        val bit = 1 shl idx
                        val selected = (daysMask and bit) != 0
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) AionfyColors.SilverPrimary
                                    else AionfyColors.ObsidianElevated
                                )
                                .border(
                                    0.7.dp,
                                    if (selected) AionfyColors.SilverPrimary else AionfyColors.ObsidianBorder,
                                    CircleShape
                                )
                                .clickable {
                                    val updated = daysMask xor bit
                                    if (updated != 0) daysMask = updated
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (selected) AionfyColors.AmoledBlack else AionfyColors.SilverSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else if (freqType == HabitFrequencyType.X_PER_WEEK) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { if (targetPerWeek > 1) targetPerWeek-- }) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = null,
                            tint = AionfyColors.SilverPrimary
                        )
                    }
                    Text(
                        text = stringResource(R.string.habit_per_week_fmt, targetPerWeek),
                        color = AionfyColors.SilverPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    IconButton(onClick = { if (targetPerWeek < 6) targetPerWeek++ }) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = AionfyColors.SilverPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .obsidianCard(shape = RoundedCornerShape(16.dp))
                    .clickable(enabled = reminderEnabled) { showTimePicker = true }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsNone,
                        contentDescription = null,
                        tint = AionfyColors.SilverSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.habit_reminder_toggle),
                            color = AionfyColors.SilverPrimary,
                            fontSize = 14.sp
                        )
                        if (reminderEnabled) {
                            Text(
                                text = String.format(
                                    Locale.getDefault(),
                                    "%02d:%02d",
                                    reminderHour,
                                    reminderMinute
                                ),
                                color = AionfyColors.SilverSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                Switch(
                    checked = reminderEnabled,
                    onCheckedChange = { checked ->
                        if (checked) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                reminderEnabled = true
                            } else {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        } else {
                            reminderEnabled = false
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AionfyColors.AmoledBlack,
                        checkedTrackColor = AionfyColors.SilverPrimary,
                        uncheckedThumbColor = AionfyColors.SilverSecondary,
                        uncheckedTrackColor = AionfyColors.ObsidianElevated
                    )
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (editingHabit != null) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(AionfyColors.PriorityHigh.copy(alpha = 0.14f))
                            .clickable { onDelete(editingHabit) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = AionfyColors.PriorityHigh,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                val canSave = name.isNotBlank()
                Box(
                    modifier = Modifier
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            if (canSave) AionfyColors.SilverPrimary
                            else AionfyColors.ObsidianElevated
                        )
                        .clickable(enabled = canSave) {
                            onSave(
                                name,
                                freqType,
                                daysMask,
                                targetPerWeek,
                                if (reminderEnabled) reminderHour else null,
                                if (reminderEnabled) reminderMinute else null
                            )
                        }
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.action_save),
                        color = if (canSave) AionfyColors.AmoledBlack else AionfyColors.SilverSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = reminderHour,
            initialMinute = reminderMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = AionfyColors.ObsidianCard,
            titleContentColor = AionfyColors.SilverPrimary,
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(onClick = {
                    reminderHour = timePickerState.hour
                    reminderMinute = timePickerState.minute
                    showTimePicker = false
                }) {
                    Text(stringResource(R.string.action_save), color = AionfyColors.SilverPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.action_delete), color = AionfyColors.SilverSecondary)
                }
            }
        )
    }
}

@Composable
private fun formatHabitSubtitle(habit: HabitEntity, locale: Locale): String {
    val freq = when (habit.frequencyType) {
        HabitFrequencyType.DAILY -> stringResource(R.string.habit_freq_daily)
        HabitFrequencyType.SPECIFIC_DAYS -> {
            DayOfWeek.entries
                .filterIndexed { idx, _ -> (habit.daysMask and (1 shl idx)) != 0 }
                .joinToString(" • ") {
                    it.getDisplayName(TextStyle.SHORT, locale).replace(".", "")
                }
        }
        HabitFrequencyType.X_PER_WEEK -> stringResource(R.string.habit_per_week_fmt, habit.targetPerWeek)
    }
    return if (habit.reminderHour != null && habit.reminderMinute != null) {
        val time = String.format(locale, "%02d:%02d", habit.reminderHour, habit.reminderMinute)
        "$freq • $time"
    } else {
        freq
    }
}
