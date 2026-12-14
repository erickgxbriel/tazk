package com.tazk.app.ui.habits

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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewHeadline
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tazk.app.R
import com.tazk.app.data.local.HabitEntity
import com.tazk.app.data.local.HabitFrequencyType
import com.tazk.app.data.local.HabitSection
import com.tazk.app.ui.components.FastBottomSheet
import com.tazk.app.ui.components.TopHeaderBar
import com.tazk.app.ui.components.obsidianCard
import com.tazk.app.ui.theme.TazkColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

@Composable
fun HabitsScreen(
    viewModel: HabitsViewModel,
    hazeState: HazeState,
    compactMode: Boolean = false,
    onToggleCompactMode: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    var showOverviewSheet by remember { mutableStateOf(false) }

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

        if (state.habits.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .obsidianCard(shape = RoundedCornerShape(12.dp))
                        .clickable { showOverviewSheet = true }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = TazkColors.SilverPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.habits_overview_btn),
                        color = TazkColors.SilverPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .obsidianCard(shape = RoundedCornerShape(12.dp), active = compactMode)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleCompactMode()
                        }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (compactMode) Icons.Rounded.ViewAgenda else Icons.Rounded.ViewHeadline,
                        contentDescription = null,
                        tint = TazkColors.SilverPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(
                            if (compactMode) R.string.habits_view_detailed else R.string.habits_view_compact
                        ),
                        color = TazkColors.SilverPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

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
                val hasMultipleSections = state.habits.map { it.habit.section }.distinct().size > 1
                val grouped = if (hasMultipleSections) {
                    HabitSection.entries.mapNotNull { sec ->
                        val list = state.habits.filter { it.habit.section == sec }
                        if (list.isEmpty()) null else sec to list
                    }
                } else {
                    listOf(null to state.habits)
                }

                grouped.forEach { (section, list) ->
                    if (section != null) {
                        item(key = "section_${section.name}") {
                            Text(
                                text = sectionLabel(section),
                                color = TazkColors.SilverSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 4.dp)
                            )
                        }
                    }
                    items(list, key = { it.habit.id }) { item ->
                        if (compactMode) {
                            CompactHabitCard(
                                model = item,
                                modifier = Modifier.animateItem(),
                                onCardClick = { viewModel.openEditHabit(item.habit) },
                                onToggleToday = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.incrementOrToggleCheckIn(
                                        habit = item.habit,
                                        currentProgress = item.todayProgressCount
                                    )
                                }
                            )
                        } else {
                            HabitCard(
                                model = item,
                                modifier = Modifier.animateItem(),
                                onCardClick = { viewModel.openEditHabit(item.habit) },
                                onToggleToday = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.incrementOrToggleCheckIn(
                                        habit = item.habit,
                                        currentProgress = item.todayProgressCount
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
        }
    }

    if (showOverviewSheet) {
        HabitsOverviewSheet(
            habits = state.habits,
            onToggleCheckIn = { habitId, epochDay, currentlyCompleted ->
                viewModel.toggleCheckIn(
                    habitId = habitId,
                    epochDay = epochDay,
                    currentlyCompleted = currentlyCompleted
                )
            },
            onDismiss = { showOverviewSheet = false }
        )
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
private fun CompactHabitCard(
    model: HabitUiModel,
    modifier: Modifier = Modifier,
    onCardClick: () -> Unit,
    onToggleToday: () -> Unit
) {
    val habit = model.habit
    val checkBg by animateColorAsState(
        targetValue = if (model.isCompletedToday) {
            TazkColors.SilverPrimary
        } else {
            TazkColors.ObsidianElevated
        },
        label = "compactHabitCheckBg"
    )
    val locale = Locale.getDefault()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .obsidianCard(shape = RoundedCornerShape(16.dp))
            .clickable(onClick = onCardClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = habit.name,
                color = TazkColors.SilverPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = formatHabitMetaSubtitle(model, locale),
                    color = TazkColors.SilverSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (model.currentStreak > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = TazkColors.PriorityMedium,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (habit.frequencyType == HabitFrequencyType.X_PER_WEEK) {
                                "${model.currentStreak}w"
                            } else {
                                "${model.currentStreak}d"
                            },
                            color = TazkColors.SilverPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(checkBg)
                .border(
                    width = 1.dp,
                    color = if (model.isCompletedToday) TazkColors.SilverPrimary else TazkColors.ObsidianBorderActive,
                    shape = CircleShape
                )
                .clickable(onClick = onToggleToday),
            contentAlignment = Alignment.Center
        ) {
            if (habit.dailyTargetCount > 1 && !model.isCompletedToday) {
                Text(
                    text = "${model.todayProgressCount}/${habit.dailyTargetCount}",
                    color = TazkColors.SilverPrimary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = if (model.isCompletedToday) TazkColors.AmoledBlack else TazkColors.SilverMuted,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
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
            TazkColors.SilverPrimary
        } else {
            TazkColors.ObsidianElevated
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
                    color = TazkColors.SilverPrimary,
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
                        text = formatHabitMetaSubtitle(model, locale),
                        color = TazkColors.SilverSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (model.currentStreak > 0) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(TazkColors.ObsidianElevated)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = TazkColors.PriorityMedium,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (habit.frequencyType == HabitFrequencyType.X_PER_WEEK) {
                                    "${model.currentStreak}w"
                                } else {
                                    "${model.currentStreak}d"
                                },
                                color = TazkColors.SilverPrimary,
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
                            val rayColor = if (i % 2 == 0) TazkColors.SuccessGreen else TazkColors.SilverPrimary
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
                                TazkColors.SilverPrimary
                            } else {
                                TazkColors.ObsidianBorderActive
                            },
                            shape = CircleShape
                        )
                        .clickable(onClick = onToggleToday),
                    contentAlignment = Alignment.Center
                ) {
                    if (habit.dailyTargetCount > 1 && !model.isCompletedToday) {
                        Text(
                            text = "${model.todayProgressCount}/${habit.dailyTargetCount}",
                            color = TazkColors.SilverPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (model.isCompletedToday) {
                                TazkColors.AmoledBlack
                            } else {
                                TazkColors.SilverSecondary
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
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
                            TazkColors.SilverPrimary
                        } else {
                            TazkColors.SilverSecondary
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
                                    status.isCompleted -> TazkColors.SilverPrimary.copy(alpha = 0.92f)
                                    status.isScheduled -> TazkColors.ObsidianElevated
                                    else -> Color.Transparent
                                }
                            )
                            .border(
                                width = if (status.isToday) 1.2.dp else 0.7.dp,
                                color = when {
                                    status.isCompleted -> TazkColors.SilverPrimary
                                    status.isToday -> TazkColors.SilverSecondary
                                    status.isScheduled -> TazkColors.ObsidianBorder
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
                                tint = TazkColors.AmoledBlack,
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
                tint = TazkColors.SilverSecondary,
                modifier = Modifier.size(25.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.habits_empty_title),
            color = TazkColors.SilverPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.habits_empty_subtitle),
            color = TazkColors.SilverSecondary,
            fontSize = 13.sp
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitEditorBottomSheet(
    editingHabit: HabitEntity?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        frequencyType: HabitFrequencyType,
        daysMask: Int,
        targetPerWeek: Int,
        reminderHour: Int?,
        reminderMinute: Int?,
        section: HabitSection,
        startEpochDay: Long?,
        goalDays: Int?,
        dailyTargetCount: Int,
        unitLabel: String
    ) -> Unit,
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
    var section by remember(editingHabit) {
        mutableStateOf(editingHabit?.section ?: HabitSection.ANYTIME)
    }
    val initialGoal = editingHabit?.goalDays
    val presetGoals = remember { listOf(7, 21, 30, 100, 365) }
    var goalDays by remember(editingHabit) { mutableStateOf(initialGoal) }
    var customGoalMode by remember(editingHabit) {
        mutableStateOf(initialGoal != null && initialGoal !in presetGoals)
    }
    var customGoalInput by remember(editingHabit) {
        mutableStateOf(initialGoal?.toString() ?: "14")
    }
    var startEpochDay by remember(editingHabit) {
        mutableStateOf(editingHabit?.startEpochDay ?: LocalDate.now().toEpochDay())
    }
    var showStartDatePicker by remember { mutableStateOf(false) }

    var isQuantityGoal by remember(editingHabit) {
        mutableStateOf((editingHabit?.dailyTargetCount ?: 1) > 1)
    }
    var dailyTargetCount by remember(editingHabit) {
        mutableIntStateOf((editingHabit?.dailyTargetCount ?: 1).coerceAtLeast(2))
    }
    var unitLabel by remember(editingHabit) {
        mutableStateOf(editingHabit?.unitLabel ?: "")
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

    fun submitHabit() {
        if (name.isBlank()) return
        val resolvedGoal = if (customGoalMode) {
            customGoalInput.toIntOrNull()?.takeIf { it > 0 }
        } else {
            goalDays
        }
        onSave(
            name,
            freqType,
            daysMask,
            targetPerWeek,
            if (reminderEnabled) reminderHour else null,
            if (reminderEnabled) reminderMinute else null,
            section,
            if (resolvedGoal != null) startEpochDay else null,
            resolvedGoal,
            if (isQuantityGoal) dailyTargetCount else 1,
            if (isQuantityGoal) unitLabel else ""
        )
    }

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
                    color = TazkColors.SilverSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                IconButton(onClick = dismiss, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = TazkColors.SilverSecondary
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
                        color = TazkColors.SilverMuted
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { submitHabit() }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TazkColors.SilverPrimary,
                    unfocusedTextColor = TazkColors.SilverPrimary,
                    cursorColor = TazkColors.SilverPrimary,
                    focusedBorderColor = TazkColors.ObsidianBorderActive,
                    unfocusedBorderColor = TazkColors.ObsidianBorder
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
                            color = if (selected) TazkColors.SilverPrimary else TazkColors.SilverSecondary,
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
                                    if (selected) TazkColors.SilverPrimary
                                    else TazkColors.ObsidianElevated
                                )
                                .border(
                                    0.7.dp,
                                    if (selected) TazkColors.SilverPrimary else TazkColors.ObsidianBorder,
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
                                color = if (selected) TazkColors.AmoledBlack else TazkColors.SilverSecondary,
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
                            tint = TazkColors.SilverPrimary
                        )
                    }
                    Text(
                        text = stringResource(R.string.habit_per_week_fmt, targetPerWeek),
                        color = TazkColors.SilverPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    IconButton(onClick = { if (targetPerWeek < 6) targetPerWeek++ }) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = TazkColors.SilverPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Section (Time of day)
            Text(
                text = stringResource(R.string.habit_section_label),
                color = TazkColors.SilverSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HabitSection.entries.forEach { item ->
                    val selected = section == item
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) TazkColors.SilverPrimary else TazkColors.ObsidianElevated)
                            .border(
                                width = 1.dp,
                                color = if (selected) TazkColors.SilverPrimary else TazkColors.ObsidianBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { section = item }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = sectionLabel(item),
                            color = if (selected) TazkColors.AmoledBlack else TazkColors.SilverSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Goal Duration (Forever vs finite days)
            Text(
                text = stringResource(R.string.habit_goal_days_label),
                color = TazkColors.SilverSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val foreverSelected = !customGoalMode && goalDays == null
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (foreverSelected) TazkColors.SilverPrimary else TazkColors.ObsidianElevated)
                        .border(
                            width = 1.dp,
                            color = if (foreverSelected) TazkColors.SilverPrimary else TazkColors.ObsidianBorder,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            customGoalMode = false
                            goalDays = null
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = stringResource(R.string.habit_goal_forever),
                        color = if (foreverSelected) TazkColors.AmoledBlack else TazkColors.SilverSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (foreverSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
                presetGoals.forEach { days ->
                    val selected = !customGoalMode && goalDays == days
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) TazkColors.SilverPrimary else TazkColors.ObsidianElevated)
                            .border(
                                width = 1.dp,
                                color = if (selected) TazkColors.SilverPrimary else TazkColors.ObsidianBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                customGoalMode = false
                                goalDays = days
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "${days}d",
                            color = if (selected) TazkColors.AmoledBlack else TazkColors.SilverSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (customGoalMode) TazkColors.SilverPrimary else TazkColors.ObsidianElevated)
                        .border(
                            width = 1.dp,
                            color = if (customGoalMode) TazkColors.SilverPrimary else TazkColors.ObsidianBorder,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { customGoalMode = true }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = stringResource(R.string.habit_goal_custom),
                        color = if (customGoalMode) TazkColors.AmoledBlack else TazkColors.SilverSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (customGoalMode) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }

            if (customGoalMode || goalDays != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (customGoalMode) {
                        OutlinedTextField(
                            value = customGoalInput,
                            onValueChange = { value ->
                                customGoalInput = value.filter { it.isDigit() }.take(4)
                            },
                            singleLine = true,
                            label = {
                                Text(
                                    text = stringResource(R.string.habit_goal_custom_days),
                                    fontSize = 11.5.sp
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TazkColors.SilverPrimary,
                                unfocusedTextColor = TazkColors.SilverPrimary,
                                cursorColor = TazkColors.SilverPrimary,
                                focusedBorderColor = TazkColors.ObsidianBorderActive,
                                unfocusedBorderColor = TazkColors.ObsidianBorder,
                                focusedLabelColor = TazkColors.SilverSecondary,
                                unfocusedLabelColor = TazkColors.SilverMuted
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    val startDateFormatted = remember(startEpochDay, locale) {
                        LocalDate.ofEpochDay(startEpochDay)
                            .format(DateTimeFormatter.ofPattern("d MMM", locale))
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .obsidianCard(shape = RoundedCornerShape(12.dp), elevated = true)
                            .clickable { showStartDatePicker = true }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.habit_start_date_fmt, startDateFormatted),
                            color = TazkColors.SilverPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Daily Target (Simple check vs Quantity)
            Text(
                text = stringResource(R.string.habit_target_label),
                color = TazkColors.SilverSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    false to stringResource(R.string.habit_target_simple),
                    true to stringResource(R.string.habit_target_quantity)
                ).forEach { (qtyMode, label) ->
                    val selected = isQuantityGoal == qtyMode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) TazkColors.SilverPrimary else TazkColors.ObsidianElevated)
                            .border(
                                width = 1.dp,
                                color = if (selected) TazkColors.SilverPrimary else TazkColors.ObsidianBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { isQuantityGoal = qtyMode }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) TazkColors.AmoledBlack else TazkColors.SilverSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }

            if (isQuantityGoal) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .obsidianCard(shape = RoundedCornerShape(12.dp), elevated = true)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (dailyTargetCount > 2) dailyTargetCount-- },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = null,
                                tint = TazkColors.SilverPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "$dailyTargetCount",
                            color = TazkColors.SilverPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        IconButton(
                            onClick = { if (dailyTargetCount < 99) dailyTargetCount++ },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = TazkColors.SilverPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = unitLabel,
                        onValueChange = { unitLabel = it.take(18) },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.habit_unit_placeholder),
                                color = TazkColors.SilverMuted,
                                fontSize = 12.5.sp
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TazkColors.SilverPrimary,
                            unfocusedTextColor = TazkColors.SilverPrimary,
                            cursorColor = TazkColors.SilverPrimary,
                            focusedBorderColor = TazkColors.ObsidianBorderActive,
                            unfocusedBorderColor = TazkColors.ObsidianBorder
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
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
                        tint = TazkColors.SilverSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.habit_reminder_toggle),
                            color = TazkColors.SilverPrimary,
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
                                color = TazkColors.SilverSecondary,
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
                        checkedThumbColor = TazkColors.AmoledBlack,
                        checkedTrackColor = TazkColors.SilverPrimary,
                        uncheckedThumbColor = TazkColors.SilverSecondary,
                        uncheckedTrackColor = TazkColors.ObsidianElevated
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
                            .background(TazkColors.PriorityHigh.copy(alpha = 0.14f))
                            .clickable { onDelete(editingHabit) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = TazkColors.PriorityHigh,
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
                            if (canSave) TazkColors.SilverPrimary
                            else TazkColors.ObsidianElevated
                        )
                        .clickable(enabled = canSave) { submitHabit() }
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.action_save),
                        color = if (canSave) TazkColors.AmoledBlack else TazkColors.SilverSecondary,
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
            containerColor = TazkColors.ObsidianCard,
            titleContentColor = TazkColors.SilverPrimary,
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(onClick = {
                    reminderHour = timePickerState.hour
                    reminderMinute = timePickerState.minute
                    showTimePicker = false
                }) {
                    Text(stringResource(R.string.action_save), color = TazkColors.SilverPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.action_delete), color = TazkColors.SilverSecondary)
                }
            }
        )
    }

    if (showStartDatePicker) {
        val initialMillis = remember(startEpochDay) {
            LocalDate.ofEpochDay(startEpochDay)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        }
        val datePickerState = androidx.compose.material3.rememberDatePickerState(
            initialSelectedDateMillis = initialMillis
        )
        androidx.compose.material3.DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        startEpochDay = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                            .toEpochDay()
                    }
                    showStartDatePicker = false
                }) {
                    Text(stringResource(R.string.action_save), color = TazkColors.SilverPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) {
                    Text(stringResource(R.string.action_delete), color = TazkColors.SilverSecondary)
                }
            }
        ) {
            androidx.compose.material3.DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun sectionLabel(section: HabitSection): String = when (section) {
    HabitSection.MORNING -> stringResource(R.string.habit_section_morning)
    HabitSection.AFTERNOON -> stringResource(R.string.habit_section_afternoon)
    HabitSection.EVENING -> stringResource(R.string.habit_section_evening)
    HabitSection.ANYTIME -> stringResource(R.string.habit_section_anytime)
}

@Composable
private fun formatHabitMetaSubtitle(model: HabitUiModel, locale: Locale): String {
    val habit = model.habit
    val base = formatHabitSubtitle(habit, locale)
    val parts = buildList {
        add(base)
        if (habit.dailyTargetCount > 1) {
            val unitSuffix = if (habit.unitLabel.isNotBlank()) " ${habit.unitLabel}" else ""
            add("${model.todayProgressCount}/${habit.dailyTargetCount}$unitSuffix")
        }
        if (habit.goalDays != null) {
            val goalText = if (model.isGoalReached) {
                stringResource(R.string.habit_goal_reached_fmt, habit.goalDays)
            } else {
                "${model.goalCompletedDays}/${habit.goalDays}d"
            }
            add(goalText)
        }
    }
    return parts.joinToString(" • ")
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
