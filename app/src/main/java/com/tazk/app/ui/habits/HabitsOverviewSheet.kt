package com.tazk.app.ui.habits

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tazk.app.R
import com.tazk.app.ui.components.FastBottomSheet
import com.tazk.app.ui.components.LiquidGlassSegmentedControl
import com.tazk.app.ui.components.obsidianCard
import com.tazk.app.ui.theme.TazkColors
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private enum class HabitsOverviewTab {
    WEEK,
    MONTH,
    RECORD
}

@Composable
fun HabitsOverviewSheet(
    habits: List<HabitUiModel>,
    onToggleCheckIn: (habitId: Long, epochDay: Long, currentlyCompleted: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(HabitsOverviewTab.WEEK) }
    var weekOffset by remember { mutableIntStateOf(0) }
    var monthOffset by remember { mutableIntStateOf(0) }
    val today = remember { LocalDate.now() }
    val locale = Locale.getDefault()

    FastBottomSheet(onDismissRequest = onDismiss) { dismiss ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.habits_overview_title),
                        color = TazkColors.SilverPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.habits_overview_subtitle),
                        color = TazkColors.SilverSecondary,
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = dismiss, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = TazkColors.SilverSecondary
                    )
                }
            }

            LiquidGlassSegmentedControl(
                options = listOf(
                    stringResource(R.string.habits_overview_tab_week),
                    stringResource(R.string.habits_overview_tab_month),
                    stringResource(R.string.habits_overview_tab_record)
                ),
                selectedIndex = selectedTab.ordinal,
                onSelect = { idx -> selectedTab = HabitsOverviewTab.entries[idx] },
                hazeState = null
            )

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                    (slideInHorizontally(
                        animationSpec = tween(220, easing = FastOutSlowInEasing)
                    ) { fullWidth -> (fullWidth / 10) * direction } +
                        fadeIn(animationSpec = tween(200, easing = FastOutSlowInEasing))) togetherWith (
                        slideOutHorizontally(
                            animationSpec = tween(180, easing = FastOutSlowInEasing)
                        ) { fullWidth -> -(fullWidth / 10) * direction } +
                            fadeOut(animationSpec = tween(140, easing = FastOutSlowInEasing))
                        ) using SizeTransform(clip = true) { _, _ ->
                        tween(durationMillis = 220, easing = FastOutSlowInEasing)
                    }
                },
                label = "habitsOverviewSubTab"
            ) { tab ->
                if (habits.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .obsidianCard(shape = RoundedCornerShape(18.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.habits_empty_subtitle),
                            color = TazkColors.SilverSecondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    when (tab) {
                        HabitsOverviewTab.WEEK -> HabitsWeekMatrix(
                            habits = habits,
                            today = today,
                            weekOffset = weekOffset,
                            locale = locale,
                            onPrevWeek = { weekOffset-- },
                            onNextWeek = { if (weekOffset < 0) weekOffset++ },
                            onToggleCheckIn = onToggleCheckIn
                        )
                        HabitsOverviewTab.MONTH -> HabitsMonthHeatmaps(
                            habits = habits,
                            today = today,
                            monthOffset = monthOffset,
                            locale = locale,
                            onPrevMonth = { monthOffset-- },
                            onNextMonth = { if (monthOffset < 0) monthOffset++ }
                        )
                        HabitsOverviewTab.RECORD -> HabitsRecordTimeline(
                            habits = habits,
                            today = today,
                            locale = locale
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitsWeekMatrix(
    habits: List<HabitUiModel>,
    today: LocalDate,
    weekOffset: Int,
    locale: Locale,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onToggleCheckIn: (habitId: Long, epochDay: Long, currentlyCompleted: Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val monday = remember(today, weekOffset) {
        today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .plusWeeks(weekOffset.toLong())
    }
    val weekDates = remember(monday) {
        (0L..6L).map { monday.plusDays(it) }
    }
    val rangeLabel = remember(weekOffset, monday, locale) {
        if (weekOffset == 0) {
            null
        } else {
            val fmt = DateTimeFormatter.ofPattern("d MMM", locale)
            "${weekDates.first().format(fmt)} – ${weekDates.last().format(fmt)}"
        }
    }
    val dayInitials = remember(locale) {
        DayOfWeek.entries.map {
            it.getDisplayName(TextStyle.NARROW, locale).uppercase(locale)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .obsidianCard(shape = RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PeriodNavigatorRow(
            label = rangeLabel ?: stringResource(R.string.habits_overview_this_week),
            canGoNext = weekOffset < 0,
            onPrev = onPrevWeek,
            onNext = onNextWeek
        )

        // Day initials header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(modifier = Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                weekDates.forEachIndexed { idx, date ->
                    val isToday = date == today
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (isToday) TazkColors.SilverPrimary else TazkColors.AmoledBlack.copy(alpha = 0f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = dayInitials[idx],
                            color = if (isToday) TazkColors.AmoledBlack else TazkColors.SilverSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Habit rows
        habits.forEach { model ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = model.habit.name,
                    color = TazkColors.SilverPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    weekDates.forEach { date ->
                        val epoch = date.toEpochDay()
                        val completed = epoch in model.completedEpochDays
                        val isFuture = date.isAfter(today)
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    when {
                                        completed -> TazkColors.SilverPrimary
                                        isFuture -> TazkColors.ObsidianCard
                                        else -> TazkColors.ObsidianElevated
                                    }
                                )
                                .border(
                                    width = if (date == today && !completed) 1.dp else 0.5.dp,
                                    color = if (date == today && !completed) TazkColors.SilverSecondary else TazkColors.ObsidianBorder,
                                    shape = RoundedCornerShape(7.dp)
                                )
                                .clickable(enabled = !isFuture) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleCheckIn(model.habit.id, epoch, completed)
                                }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitsMonthHeatmaps(
    habits: List<HabitUiModel>,
    today: LocalDate,
    monthOffset: Int,
    locale: Locale,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val targetMonth = remember(today, monthOffset) {
        YearMonth.from(today).plusMonths(monthOffset.toLong())
    }
    val monthLabel = remember(targetMonth, locale) {
        targetMonth.atDay(1).format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
            .replaceFirstChar { it.titlecase(locale) }
    }
    val daysInMonth = targetMonth.lengthOfMonth()
    // Monday-based leading offset: Monday=0 .. Sunday=6
    val leadingEmpty = targetMonth.atDay(1).dayOfWeek.value - 1

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .obsidianCard(shape = RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PeriodNavigatorRow(
            label = monthLabel,
            canGoNext = monthOffset < 0,
            onPrev = onPrevMonth,
            onNext = onNextMonth
        )

        val rows = habits.chunked(2)
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { model ->
                    val completedInMonth = (1..daysInMonth).count { day ->
                        targetMonth.atDay(day).toEpochDay() in model.completedEpochDays
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .obsidianCard(shape = RoundedCornerShape(14.dp), elevated = true)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = model.habit.name,
                                color = TazkColors.SilverPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$completedInMonth/$daysInMonth",
                                color = TazkColors.SilverSecondary,
                                fontSize = 10.5.sp
                            )
                        }

                        // 7-column calendar cells
                        val totalCells = leadingEmpty + daysInMonth
                        val weekRows = (totalCells + 6) / 7
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (r in 0 until weekRows) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    for (c in 0 until 7) {
                                        val cellIdx = r * 7 + c
                                        val dayNum = cellIdx - leadingEmpty + 1
                                        if (dayNum < 1 || dayNum > daysInMonth) {
                                            Spacer(modifier = Modifier.size(13.dp))
                                        } else {
                                            val date = targetMonth.atDay(dayNum)
                                            val done = date.toEpochDay() in model.completedEpochDays
                                            val future = date.isAfter(today)
                                            Box(
                                                modifier = Modifier
                                                    .size(13.dp)
                                                    .clip(RoundedCornerShape(3.5.dp))
                                                    .background(
                                                        when {
                                                            done -> TazkColors.SilverPrimary
                                                            future -> TazkColors.ObsidianCard.copy(alpha = 0.5f)
                                                            else -> TazkColors.ObsidianBorder
                                                        }
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun HabitsRecordTimeline(
    habits: List<HabitUiModel>,
    today: LocalDate,
    locale: Locale
) {
    val todayEpoch = today.toEpochDay()
    val recordDates = remember(habits, todayEpoch) {
        val activeDays = habits.flatMap { it.completedEpochDays }
            .filter { it in (todayEpoch - 60L)..todayEpoch }
            .toSortedSet(compareByDescending { it })
        buildList {
            add(todayEpoch)
            activeDays.filterTo(this) { it != todayEpoch }
        }.take(20)
    }
    val dateFmt = remember(locale) { DateTimeFormatter.ofPattern("d MMM • EEE", locale) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        recordDates.forEach { epoch ->
            val date = LocalDate.ofEpochDay(epoch)
            val dateLabel = if (epoch == todayEpoch) {
                stringResource(R.string.date_today) + " • " + date.format(DateTimeFormatter.ofPattern("d MMM", locale))
            } else {
                date.format(dateFmt).replaceFirstChar { it.titlecase(locale) }
            }
            val doneCount = habits.count { epoch in it.completedEpochDays }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .obsidianCard(shape = RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dateLabel,
                        color = TazkColors.SilverPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "$doneCount/${habits.size}",
                        color = TazkColors.SilverSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                habits.forEach { model ->
                    val target = model.habit.dailyTargetCount.coerceAtLeast(1)
                    val progress = model.progressByEpochDay[epoch] ?: 0
                    val completed = progress >= target
                    val fraction = (progress.toFloat() / target.toFloat()).coerceIn(0f, 1f)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(
                                    if (completed) TazkColors.SilverPrimary else TazkColors.ObsidianElevated
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (completed) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = TazkColors.AmoledBlack,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                        Text(
                            text = model.habit.name,
                            color = if (completed) TazkColors.SilverPrimary else TazkColors.SilverSecondary,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (target > 1) {
                            val unit = if (model.habit.unitLabel.isNotBlank()) " ${model.habit.unitLabel}" else ""
                            Text(
                                text = "$progress/$target$unit",
                                color = TazkColors.SilverSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(TazkColors.ObsidianElevated)
                        ) {
                            if (fraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction)
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (completed) TazkColors.SilverPrimary else TazkColors.SilverSecondary
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodNavigatorRow(
    label: String,
    canGoNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrev, modifier = Modifier.size(30.dp)) {
            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = null,
                tint = TazkColors.SilverPrimary
            )
        }
        Text(
            text = label,
            color = TazkColors.SilverPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold
        )
        IconButton(
            onClick = onNext,
            enabled = canGoNext,
            modifier = Modifier.size(30.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = if (canGoNext) TazkColors.SilverPrimary else TazkColors.SilverMuted
            )
        }
    }
}
