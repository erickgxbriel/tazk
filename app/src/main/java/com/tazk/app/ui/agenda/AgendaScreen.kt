package com.tazk.app.ui.agenda

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tazk.app.R
import com.tazk.app.data.local.TaskEntity
import com.tazk.app.data.local.TaskPriority
import com.tazk.app.domain.AgendaTimelineEntry
import com.tazk.app.ui.components.LiquidGlassSegmentedControl
import com.tazk.app.ui.components.TopHeaderBar
import com.tazk.app.ui.components.obsidianCard
import com.tazk.app.ui.theme.TazkColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun AgendaScreen(
    viewModel: AgendaViewModel,
    hazeState: HazeState,
    onEditTask: (TaskEntity) -> Unit,
    onOpenSearch: () -> Unit = {},
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val locale = Locale.getDefault()
    val todayEpochDay = remember { LocalDate.now().toEpochDay() }
    val selectedDate = remember(state.selectedEpochDay) { LocalDate.ofEpochDay(state.selectedEpochDay) }
    val monthTitle = remember(selectedDate, locale) {
        selectedDate.month.getDisplayName(TextStyle.FULL, locale)
            .replaceFirstChar { it.uppercase(locale) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .hazeSource(hazeState)
            .statusBarsPadding()
    ) {
        TopHeaderBar(
            title = monthTitle,
            subtitle = "${selectedDate.year}",
            onOpenSearch = onOpenSearch,
            onOpenStats = onOpenStats,
            onOpenSettings = onOpenSettings
        )

        LiquidGlassSegmentedControl(
            options = listOf(
                stringResource(R.string.agenda_view_week),
                stringResource(R.string.agenda_view_month)
            ),
            selectedIndex = if (state.isMonthView) 1 else 0,
            onSelect = { idx -> viewModel.toggleCalendarMode(idx == 1) },
            hazeState = null,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
        )

        AnimatedContent(
            targetState = state.isMonthView,
            transitionSpec = {
                fadeIn(tween(200, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(tween(150, easing = FastOutSlowInEasing))
            },
            label = "calendarMode"
        ) { monthMode ->
            if (!monthMode) {
                // Horizontal 7-day TickTick-style strip with week navigation
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = viewModel::previousWeek,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = null,
                            tint = TazkColors.SilverSecondary
                        )
                    }

                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        state.weekDays.forEach { epochDay ->
                            val date = LocalDate.ofEpochDay(epochDay)
                            val isSelected = epochDay == state.selectedEpochDay
                            val isToday = epochDay == todayEpochDay
                            val dowShort = date.dayOfWeek
                                .getDisplayName(TextStyle.SHORT, locale)
                                .replace(".", "")
                                .lowercase(locale)

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.selectDay(epochDay)
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = dowShort,
                                    color = if (isSelected) TazkColors.SilverPrimary else TazkColors.SilverSecondary,
                                    fontSize = 11.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) TazkColors.SilverPrimary
                                            else Color.Transparent
                                        )
                                        .then(
                                            if (!isSelected && isToday) {
                                                Modifier.border(
                                                    1.dp,
                                                    TazkColors.ObsidianBorderActive,
                                                    CircleShape
                                                )
                                            } else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${date.dayOfMonth}",
                                        color = if (isSelected) TazkColors.AmoledBlack else TazkColors.SilverPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = viewModel::nextWeek,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = TazkColors.SilverSecondary
                        )
                    }
                }
            } else {
                MonthCalendarGrid(
                    selectedDate = selectedDate,
                    todayEpochDay = todayEpochDay,
                    dayLoadByEpoch = state.dayLoadByEpoch,
                    locale = locale,
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth,
                    onSelectDay = { epochDay ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.selectDay(epochDay)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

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
            if (state.allDayTasks.isEmpty() && state.timedEntries.isEmpty()) {
                item("agenda_empty") {
                    AgendaEmptyState()
                }
            } else {
                if (state.allDayTasks.isNotEmpty()) {
                    item("all_day_label") {
                        Text(
                            text = stringResource(R.string.agenda_all_day),
                            color = TazkColors.SilverSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                        )
                    }
                    itemsIndexed(state.allDayTasks, key = { _, t -> "allday_${t.id}" }) { _, task ->
                        AllDayTaskRow(
                            task = task,
                            modifier = Modifier.animateItem(),
                            onToggleComplete = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.toggleTaskComplete(task)
                            },
                            onClick = { onEditTask(task) }
                        )
                    }
                }

                if (state.timedEntries.isNotEmpty()) {
                    itemsIndexed(
                        items = state.timedEntries,
                        key = { _, entry ->
                            when (entry) {
                                is AgendaTimelineEntry.TaskEntry -> "task_${entry.task.id}"
                                is AgendaTimelineEntry.HabitEntry -> "habit_${entry.habit.id}"
                            }
                        }
                    ) { index, entry ->
                        TimelineRow(
                            entry = entry,
                            showBottomConnector = index < state.timedEntries.lastIndex,
                            modifier = Modifier.animateItem(),
                            onToggleComplete = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                when (entry) {
                                    is AgendaTimelineEntry.TaskEntry ->
                                        viewModel.toggleTaskComplete(entry.task)
                                    is AgendaTimelineEntry.HabitEntry ->
                                        viewModel.toggleHabitCheckIn(
                                            entry.habit.id,
                                            state.selectedEpochDay,
                                            entry.isCompleted
                                        )
                                }
                            },
                            onClick = {
                                if (entry is AgendaTimelineEntry.TaskEntry) {
                                    onEditTask(entry.task)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthCalendarGrid(
    selectedDate: LocalDate,
    todayEpochDay: Long,
    dayLoadByEpoch: Map<Long, Int>,
    locale: Locale,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDay: (Long) -> Unit
) {
    val yearMonth = remember(selectedDate) { YearMonth.from(selectedDate) }
    val selectedEpoch = selectedDate.toEpochDay()
    val firstDay = yearMonth.atDay(1)
    val leadingBlanks = (firstDay.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
    val totalDays = yearMonth.lengthOfMonth()
    val totalCells = ((leadingBlanks + totalDays + 6) / 7) * 7
    val weekHeaders = remember(locale) {
        DayOfWeek.entries.map {
            it.getDisplayName(TextStyle.SHORT, locale).replace(".", "").lowercase(locale)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .obsidianCard(shape = RoundedCornerShape(18.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPreviousMonth, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = null,
                    tint = TazkColors.SilverSecondary
                )
            }
            Text(
                text = "${yearMonth.month.getDisplayName(TextStyle.FULL, locale).replaceFirstChar { it.uppercase(locale) }} ${yearMonth.year}",
                color = TazkColors.SilverPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            IconButton(onClick = onNextMonth, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = TazkColors.SilverSecondary
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            weekHeaders.forEach { header ->
                Text(
                    text = header,
                    color = TazkColors.SilverMuted,
                    fontSize = 10.5.sp,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }

        for (weekStart in 0 until totalCells step 7) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val cellIndex = weekStart + col
                    val dayNum = cellIndex - leadingBlanks + 1
                    if (dayNum !in 1..totalDays) {
                        Spacer(modifier = Modifier.weight(1f).height(38.dp))
                    } else {
                        val date = yearMonth.atDay(dayNum)
                        val epoch = date.toEpochDay()
                        val isSelected = epoch == selectedEpoch
                        val isToday = epoch == todayEpochDay
                        val loadCount = (dayLoadByEpoch[epoch] ?: 0).coerceAtMost(3)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectDay(epoch) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) TazkColors.SilverPrimary else Color.Transparent)
                                    .then(
                                        if (!isSelected && isToday) {
                                            Modifier.border(1.dp, TazkColors.ObsidianBorderActive, CircleShape)
                                        } else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$dayNum",
                                    color = if (isSelected) TazkColors.AmoledBlack else TazkColors.SilverPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                            if (loadCount > 0) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.padding(top = 1.dp)
                                ) {
                                    repeat(loadCount) {
                                        Box(
                                            modifier = Modifier
                                                .size(3.5.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) TazkColors.SilverPrimary else TazkColors.SilverSecondary)
                                        )
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.height(4.5.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AllDayTaskRow(
    task: TaskEntity,
    modifier: Modifier = Modifier,
    onToggleComplete: () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .obsidianCard(shape = RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StatusNodeCircle(
            isCompleted = task.isCompleted,
            accentColor = taskPriorityColor(task.priority),
            isHabit = false,
            onClick = onToggleComplete
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = task.title,
            color = if (task.isCompleted) TazkColors.SilverSecondary else TazkColors.SilverPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TimelineRow(
    entry: AgendaTimelineEntry,
    showBottomConnector: Boolean,
    modifier: Modifier = Modifier,
    onToggleComplete: () -> Unit,
    onClick: () -> Unit
) {
    val taskDuration = (entry as? AgendaTimelineEntry.TaskEntry)?.durationMinutes
    val timeText = remember(entry.timeMinutes, taskDuration) {
        val start = String.format(
            Locale.getDefault(),
            "%02d:%02d",
            entry.timeMinutes / 60,
            entry.timeMinutes % 60
        )
        if (taskDuration != null && taskDuration > 0) {
            val endMin = (entry.timeMinutes + taskDuration) % 1440
            val end = String.format(Locale.getDefault(), "%02d:%02d", endMin / 60, endMin % 60)
            "$start\n$end"
        } else {
            start
        }
    }
    val blockMinHeight = remember(taskDuration) {
        if (taskDuration == null || taskDuration <= 0) {
            50.dp
        } else {
            (48f + (taskDuration / 15f) * 12f).coerceIn(54f, 150f).dp
        }
    }
    val title = when (entry) {
        is AgendaTimelineEntry.TaskEntry -> entry.task.title
        is AgendaTimelineEntry.HabitEntry -> entry.habit.name
    }
    val isHabit = entry is AgendaTimelineEntry.HabitEntry
    val accent = when (entry) {
        is AgendaTimelineEntry.TaskEntry -> taskPriorityColor(entry.task.priority)
        is AgendaTimelineEntry.HabitEntry -> TazkColors.PriorityLow
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = timeText,
            color = TazkColors.SilverSecondary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .width(46.dp)
                .padding(top = 14.dp)
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(28.dp)
                .fillMaxHeight()
                .padding(top = 13.dp)
        ) {
            StatusNodeCircle(
                isCompleted = entry.isCompleted,
                accentColor = accent,
                isHabit = isHabit,
                onClick = onToggleComplete
            )
            if (showBottomConnector) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .weight(1f)
                        .padding(top = 6.dp)
                        .background(TazkColors.ObsidianBorder)
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = blockMinHeight)
                .obsidianCard(shape = RoundedCornerShape(16.dp))
                .clickable(enabled = !isHabit, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = if (taskDuration != null && taskDuration >= 60) Alignment.Top else Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                color = if (entry.isCompleted) TazkColors.SilverSecondary else TazkColors.SilverPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                textDecoration = if (entry.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.Alarm,
                contentDescription = null,
                tint = TazkColors.SilverMuted,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun StatusNodeCircle(
    isCompleted: Boolean,
    accentColor: Color,
    isHabit: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(
                when {
                    isCompleted -> TazkColors.SilverPrimary
                    isHabit -> accentColor.copy(alpha = 0.16f)
                    else -> TazkColors.AmoledBlack
                }
            )
            .border(
                width = 1.5.dp,
                color = if (isCompleted) TazkColors.SilverPrimary else accentColor,
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        when {
            isCompleted -> Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = TazkColors.AmoledBlack,
                modifier = Modifier.size(13.dp)
            )
            isHabit -> Icon(
                imageVector = Icons.Rounded.Loop,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
private fun AgendaEmptyState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 72.dp, start = 32.dp, end = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .obsidianCard(shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = TazkColors.SilverSecondary,
                modifier = Modifier.size(25.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.agenda_empty_title),
            color = TazkColors.SilverPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.agenda_empty_subtitle),
            color = TazkColors.SilverSecondary,
            fontSize = 13.sp
        )
    }
}

private fun taskPriorityColor(priority: TaskPriority): Color = when (priority) {
    TaskPriority.HIGH -> TazkColors.PriorityHigh
    TaskPriority.MEDIUM -> TazkColors.PriorityMedium
    TaskPriority.LOW -> TazkColors.PriorityLow
    TaskPriority.NONE -> TazkColors.SilverSecondary
}
