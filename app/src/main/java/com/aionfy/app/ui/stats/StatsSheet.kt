package com.aionfy.app.ui.stats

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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aionfy.app.R
import com.aionfy.app.data.AionfyRepository
import com.aionfy.app.data.local.FocusMode
import com.aionfy.app.data.local.FocusSessionEntity
import com.aionfy.app.data.local.HabitFrequencyType
import com.aionfy.app.data.local.TaskEntity
import com.aionfy.app.domain.HabitStreakCalculator
import com.aionfy.app.ui.components.FastBottomSheet
import com.aionfy.app.ui.components.LiquidGlassSegmentedControl
import com.aionfy.app.ui.components.obsidianCard
import com.aionfy.app.ui.theme.AionfyColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch

private enum class StatsSubTab {
    OVERVIEW, HISTORY
}

private enum class StatsPeriod {
    DAY, WEEK, MONTH, ALL
}

private data class DailyFocusBar(
    val dayLetter: String,
    val minutes: Int,
    val isToday: Boolean
)

@Composable
fun StatsSheet(
    repository: AionfyRepository,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val locale = Locale.getDefault()
    val today = remember { LocalDate.now() }
    val todayEpoch = today.toEpochDay()
    val zone = remember { ZoneId.systemDefault() }

    val startOfTodayMillis = remember(today) { today.atStartOfDay(zone).toInstant().toEpochMilli() }
    val startOfYesterdayMillis = remember(today) { today.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() }
    val startOf7DaysMillis = remember(today) { today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli() }
    val startOf30DaysMillis = remember(today) { today.minusDays(29).atStartOfDay(zone).toInstant().toEpochMilli() }

    var selectedTab by remember { mutableStateOf(StatsSubTab.OVERVIEW) }
    var selectedPeriod by remember { mutableStateOf(StatsPeriod.WEEK) }
    var showManualFocusDialog by remember { mutableStateOf(false) }

    val tasks by repository.observeAllTasks().collectAsState(initial = emptyList())
    val sessions by repository.observeAllFocusSessions().collectAsState(initial = emptyList())
    val habits by repository.observeHabits().collectAsState(initial = emptyList())
    val habitLogs by repository.observeHabitLogsInRange(todayEpoch - 29L, todayEpoch)
        .collectAsState(initial = emptyList())

    val periodStartMillis = when (selectedPeriod) {
        StatsPeriod.DAY -> startOfTodayMillis
        StatsPeriod.WEEK -> startOf7DaysMillis
        StatsPeriod.MONTH -> startOf30DaysMillis
        StatsPeriod.ALL -> 0L
    }

    val completedSessions = remember(sessions, periodStartMillis) {
        sessions.filter { it.isCompleted && it.startedAtMillis >= periodStartMillis }
    }
    val todayFocusSecs = remember(sessions, startOfTodayMillis) {
        sessions.filter { it.isCompleted && it.startedAtMillis >= startOfTodayMillis }
            .sumOf { it.netFocusSeconds }
    }
    val yesterdayFocusSecs = remember(sessions, startOfYesterdayMillis, startOfTodayMillis) {
        sessions.filter {
            it.isCompleted && it.startedAtMillis >= startOfYesterdayMillis && it.startedAtMillis < startOfTodayMillis
        }.sumOf { it.netFocusSeconds }
    }
    val focusDeltaMins = (todayFocusSecs - yesterdayFocusSecs) / 60

    val sevenDayBars = remember(sessions, today, zone, locale) {
        val allCompleted = sessions.filter { it.isCompleted && it.startedAtMillis >= startOf7DaysMillis }
        val minutesByDate = allCompleted.groupBy {
            Instant.ofEpochMilli(it.startedAtMillis).atZone(zone).toLocalDate()
        }.mapValues { (_, list) -> list.sumOf { it.netFocusSeconds } / 60 }

        (6L downTo 0L).map { offset ->
            val date = today.minusDays(offset)
            val letter = date.dayOfWeek.getDisplayName(TextStyle.NARROW, locale).uppercase(locale)
            DailyFocusBar(
                dayLetter = letter,
                minutes = minutesByDate[date] ?: 0,
                isToday = offset == 0L
            )
        }
    }

    val totalTasks = tasks.size
    val completedTasksAll = tasks.count { it.isCompleted }
    val pendingTasks = totalTasks - completedTasksAll
    val completionRate = if (totalTasks > 0) (completedTasksAll * 100f / totalTasks).toInt() else 0
    val completedInPeriod = tasks.count {
        it.isCompleted && (it.completedAtMillis ?: 0L) >= periodStartMillis
    }
    val completedToday = tasks.count { it.isCompleted && (it.completedAtMillis ?: 0L) >= startOfTodayMillis }

    val totalNetSecs = completedSessions.sumOf { it.netFocusSeconds }
    val totalPausedSecs = completedSessions.sumOf { it.pausedSeconds }
    val efficiency = if (totalNetSecs + totalPausedSecs > 0) {
        (totalNetSecs * 100f / (totalNetSecs + totalPausedSecs)).toInt()
    } else 100
    val avgSessionMins = if (completedSessions.isNotEmpty()) {
        (totalNetSecs / completedSessions.size) / 60
    } else 0

    val taskTitleById = remember(tasks) { tasks.associate { it.id to it.title } }
    val unlinkedLabel = stringResource(R.string.stats_unlinked_focus)
    val rankingItems = remember(completedSessions, taskTitleById, unlinkedLabel) {
        completedSessions
            .groupBy { it.taskId?.let { id -> taskTitleById[id] } ?: unlinkedLabel }
            .mapValues { (_, list) -> list.sumOf { it.netFocusSeconds } }
            .entries
            .sortedByDescending { it.value }
            .take(5)
    }

    val logsByHabit = habitLogs.groupBy({ it.habitId }, { it.epochDay }).mapValues { it.value.toSet() }
    val bestStreak = habits.maxOfOrNull { h ->
        HabitStreakCalculator.calculateCurrentStreak(h, logsByHabit[h.id].orEmpty(), todayEpoch)
    } ?: 0

    val last7Expected = habits.sumOf { h ->
        when (h.frequencyType) {
            HabitFrequencyType.DAILY -> 7
            HabitFrequencyType.SPECIFIC_DAYS -> (0L..6L).count { offset ->
                val dow = today.minusDays(offset).dayOfWeek.value
                HabitStreakCalculator.isDayScheduled(h.daysMask, dow)
            }
            HabitFrequencyType.X_PER_WEEK -> h.targetPerWeek
        }
    }
    val last7Actual = habitLogs.count { it.epochDay >= todayEpoch - 6L }
    val consistency7d = if (last7Expected > 0) {
        ((last7Actual * 100f) / last7Expected).toInt().coerceIn(0, 100)
    } else 0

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
                        text = stringResource(R.string.stats_title),
                        color = AionfyColors.SilverPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.stats_subtitle),
                        color = AionfyColors.SilverSecondary,
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = dismiss, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = AionfyColors.SilverSecondary
                    )
                }
            }

            LiquidGlassSegmentedControl(
                options = listOf(
                    stringResource(R.string.stats_tab_overview),
                    stringResource(R.string.stats_tab_history)
                ),
                selectedIndex = selectedTab.ordinal,
                onSelect = { idx -> selectedTab = StatsSubTab.entries[idx] },
                hazeState = null
            )

            LiquidGlassSegmentedControl(
                options = listOf(
                    stringResource(R.string.stats_period_day),
                    stringResource(R.string.stats_period_week),
                    stringResource(R.string.stats_period_month),
                    stringResource(R.string.stats_period_all)
                ),
                selectedIndex = selectedPeriod.ordinal,
                onSelect = { idx -> selectedPeriod = StatsPeriod.entries[idx] },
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
                label = "statsSubTab"
            ) { tab ->
                when (tab) {
                    StatsSubTab.OVERVIEW -> OverviewTabContent(
                        selectedPeriod = selectedPeriod,
                        totalNetSecs = totalNetSecs,
                        totalPausedSecs = totalPausedSecs,
                        efficiency = efficiency,
                        sessionsCount = completedSessions.size,
                        avgSessionMins = avgSessionMins,
                        focusDeltaMins = focusDeltaMins,
                        sevenDayBars = sevenDayBars,
                        rankingItems = rankingItems,
                        completedToday = completedToday,
                        completedInPeriod = completedInPeriod,
                        completedTasksAll = completedTasksAll,
                        pendingTasks = pendingTasks,
                        completionRate = completionRate,
                        consistency7d = consistency7d,
                        bestStreak = bestStreak,
                        totalHabitCheckins = habitLogs.size
                    )

                    StatsSubTab.HISTORY -> HistoryTabContent(
                        completedSessions = completedSessions,
                        taskTitleById = taskTitleById,
                        unlinkedLabel = unlinkedLabel,
                        today = today,
                        zone = zone,
                        locale = locale,
                        onAddManualClick = { showManualFocusDialog = true },
                        onDeleteSession = { sessionId ->
                            scope.launch { repository.deleteFocusSession(sessionId) }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showManualFocusDialog) {
        ManualFocusLogDialog(
            activeTasks = tasks.filter { !it.isCompleted },
            onSave = { minutes, task ->
                scope.launch {
                    val now = System.currentTimeMillis()
                    val secs = minutes * 60
                    repository.saveFocusSession(
                        FocusSessionEntity(
                            taskId = task?.id,
                            mode = FocusMode.POMODORO,
                            plannedSeconds = secs,
                            netFocusSeconds = secs,
                            pausedSeconds = 0,
                            startedAtMillis = now - secs * 1000L,
                            endedAtMillis = now,
                            isCompleted = true
                        )
                    )
                    showManualFocusDialog = false
                }
            },
            onDismiss = { showManualFocusDialog = false }
        )
    }
}

@Composable
private fun OverviewTabContent(
    selectedPeriod: StatsPeriod,
    totalNetSecs: Int,
    totalPausedSecs: Int,
    efficiency: Int,
    sessionsCount: Int,
    avgSessionMins: Int,
    focusDeltaMins: Int,
    sevenDayBars: List<DailyFocusBar>,
    rankingItems: List<Map.Entry<String, Int>>,
    completedToday: Int,
    completedInPeriod: Int,
    completedTasksAll: Int,
    pendingTasks: Int,
    completionRate: Int,
    consistency7d: Int,
    bestStreak: Int,
    totalHabitCheckins: Int
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Compact 3-KPI top strip
        val focusSub = if (selectedPeriod == StatsPeriod.DAY) {
            val sign = if (focusDeltaMins >= 0) "+" else ""
            val arrow = if (focusDeltaMins >= 0) "↑" else "↓"
            stringResource(R.string.stats_vs_yesterday_fmt, "$sign${focusDeltaMins}m $arrow")
        } else {
            stringResource(R.string.stats_sessions_count_fmt, sessionsCount)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactKpiCard(
                label = stringResource(R.string.stats_focus_total),
                value = formatDuration(totalNetSecs),
                sublabel = focusSub,
                accentColor = AionfyColors.PriorityLow,
                modifier = Modifier.weight(1f)
            )
            CompactKpiCard(
                label = stringResource(R.string.stats_tasks_section),
                value = "$completedInPeriod",
                sublabel = "$completionRate% • $pendingTasks pend.",
                accentColor = AionfyColors.SilverPrimary,
                modifier = Modifier.weight(1f)
            )
            CompactKpiCard(
                label = stringResource(R.string.stats_habits_section),
                value = "$consistency7d%",
                sublabel = "${bestStreak}d streak",
                accentColor = AionfyColors.SuccessGreen,
                modifier = Modifier.weight(1f)
            )
        }

        // 7-day minimal bar chart
        Focus7DayBarChartCard(bars = sevenDayBars)

        // Focus efficiency + top tasks card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .obsidianCard(shape = RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.stats_focus_section),
                    color = AionfyColors.SilverSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = "${stringResource(R.string.stats_net_efficiency)}: $efficiency%",
                    color = AionfyColors.PriorityLow,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniMetric(stringResource(R.string.focus_stats_sessions), "$sessionsCount")
                MiniMetric(stringResource(R.string.stats_avg_session), "${avgSessionMins}m")
                MiniMetric(stringResource(R.string.stats_paused_total), formatDuration(totalPausedSecs))
            }

            if (rankingItems.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.stats_focus_ranking),
                    color = AionfyColors.SilverSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                val maxSecs = rankingItems.first().value.coerceAtLeast(1)
                rankingItems.forEach { (title, secs) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = title,
                                color = AionfyColors.SilverPrimary,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatDuration(secs),
                                color = AionfyColors.SilverSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(AionfyColors.ObsidianElevated)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = (secs.toFloat() / maxSecs.toFloat()).coerceIn(0.06f, 1f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(AionfyColors.SilverPrimary)
                            )
                        }
                    }
                }
            }
        }

        // Side-by-side compact Tasks & Habits breakdowns
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .obsidianCard(shape = RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.stats_tasks_section),
                    color = AionfyColors.SilverSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp
                )
                BreakdownLine(stringResource(R.string.stats_completed_today), "$completedToday")
                BreakdownLine(stringResource(R.string.stats_completed_total), "$completedTasksAll")
                BreakdownLine(stringResource(R.string.stats_pending_total), "$pendingTasks")
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .obsidianCard(shape = RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.stats_habits_section),
                    color = AionfyColors.SilverSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp
                )
                BreakdownLine(stringResource(R.string.stats_consistency_7d), "$consistency7d%")
                BreakdownLine(stringResource(R.string.stats_best_streak), "${bestStreak}d")
                BreakdownLine(stringResource(R.string.stats_total_checkins), "$totalHabitCheckins")
            }
        }
    }
}

@Composable
private fun Focus7DayBarChartCard(bars: List<DailyFocusBar>) {
    val maxMins = bars.maxOfOrNull { it.minutes }?.coerceAtLeast(1) ?: 1
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .obsidianCard(shape = RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.stats_chart_7d_title),
                color = AionfyColors.SilverSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp
            )
            val totalWeekMins = bars.sumOf { it.minutes }
            Text(
                text = formatDuration(totalWeekMins * 60),
                color = AionfyColors.SilverPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            bars.forEach { bar ->
                val ratio = if (bar.minutes == 0) 0.08f else (bar.minutes.toFloat() / maxMins.toFloat()).coerceIn(0.14f, 1f)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        modifier = Modifier.height(14.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        if (bar.minutes > 0) {
                            Text(
                                text = "${bar.minutes}m",
                                color = if (bar.isToday) AionfyColors.SilverPrimary else AionfyColors.SilverSecondary,
                                fontSize = 9.5.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(16.dp)
                            .height(52.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(fraction = ratio)
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                                .background(
                                    when {
                                        bar.minutes == 0 -> AionfyColors.ObsidianElevated
                                        bar.isToday -> AionfyColors.PriorityLow
                                        else -> AionfyColors.SilverPrimary.copy(alpha = 0.72f)
                                    }
                                )
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = bar.dayLetter,
                        color = if (bar.isToday) AionfyColors.SilverPrimary else AionfyColors.SilverSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (bar.isToday) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryTabContent(
    completedSessions: List<FocusSessionEntity>,
    taskTitleById: Map<Long, String>,
    unlinkedLabel: String,
    today: LocalDate,
    zone: ZoneId,
    locale: Locale,
    onAddManualClick: () -> Unit,
    onDeleteSession: (Long) -> Unit
) {
    val todayLabel = stringResource(R.string.date_today)
    val yesterdayLabel = stringResource(R.string.stats_day_yesterday)
    val dayHeaderFormatter = remember(locale) { DateTimeFormatter.ofPattern("EEE, d MMM", locale) }
    val timeFormatter = remember(locale) { DateTimeFormatter.ofPattern("HH:mm", locale) }

    val groupedByDate = remember(completedSessions, zone) {
        completedSessions
            .sortedByDescending { it.startedAtMillis }
            .groupBy { Instant.ofEpochMilli(it.startedAtMillis).atZone(zone).toLocalDate() }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .obsidianCard(shape = RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.stats_sessions_count_fmt, completedSessions.size),
                color = AionfyColors.SilverSecondary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            )
            Row(
                modifier = Modifier
                    .obsidianCard(shape = RoundedCornerShape(12.dp), active = true, elevated = true)
                    .clickable(onClick = onAddManualClick)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = AionfyColors.SilverPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stringResource(R.string.stats_log_manual_focus),
                    color = AionfyColors.SilverPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (groupedByDate.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .obsidianCard(shape = RoundedCornerShape(18.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.stats_no_records),
                    color = AionfyColors.SilverMuted,
                    fontSize = 13.sp
                )
            }
        } else {
            groupedByDate.forEach { (date, daySessions) ->
                val dayTitle = when (date) {
                    today -> todayLabel
                    today.minusDays(1) -> yesterdayLabel
                    else -> date.format(dayHeaderFormatter).replaceFirstChar { it.uppercase(locale) }
                }
                val dayNetTotal = daySessions.sumOf { it.netFocusSeconds }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .obsidianCard(shape = RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dayTitle,
                            color = AionfyColors.SilverPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = formatDuration(dayNetTotal),
                            color = AionfyColors.PriorityLow,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    daySessions.forEachIndexed { idx, session ->
                        val startDt = Instant.ofEpochMilli(session.startedAtMillis).atZone(zone)
                        val endDt = Instant.ofEpochMilli(session.endedAtMillis).atZone(zone)
                        val taskName = session.taskId?.let { taskTitleById[it] } ?: unlinkedLabel
                        val modeLabel = stringResource(
                            if (session.mode == FocusMode.POMODORO) R.string.focus_mode_pomodoro
                            else R.string.focus_mode_stopwatch
                        )
                        val isLast = idx == daySessions.lastIndex

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(16.dp)
                                    .fillMaxHeight(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (session.mode == FocusMode.POMODORO) AionfyColors.PriorityLow
                                            else AionfyColors.SilverPrimary
                                        )
                                )
                                if (!isLast) {
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .weight(1f)
                                            .background(AionfyColors.ObsidianBorder)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(bottom = if (isLast) 0.dp else 6.dp)
                            ) {
                                Text(
                                    text = taskName,
                                    color = AionfyColors.SilverPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${startDt.format(timeFormatter)} – ${endDt.format(timeFormatter)} • $modeLabel",
                                    color = AionfyColors.SilverSecondary,
                                    fontSize = 11.5.sp
                                )
                            }

                            Text(
                                text = formatDuration(session.netFocusSeconds),
                                color = AionfyColors.SilverPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                            IconButton(
                                onClick = { onDeleteSession(session.id) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = AionfyColors.SilverSecondary,
                                    modifier = Modifier.size(16.dp)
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
private fun CompactKpiCard(
    label: String,
    value: String,
    sublabel: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .obsidianCard(shape = RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            color = AionfyColors.SilverSecondary,
            fontSize = 10.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            color = accentColor,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        Text(
            text = sublabel,
            color = AionfyColors.SilverSecondary,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MiniMetric(label: String, value: String) {
    Column {
        Text(
            text = value,
            color = AionfyColors.SilverPrimary,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = label,
            color = AionfyColors.SilverSecondary,
            fontSize = 10.5.sp
        )
    }
}

@Composable
private fun BreakdownLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = AionfyColors.SilverSecondary,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            color = AionfyColors.SilverPrimary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ManualFocusLogDialog(
    activeTasks: List<TaskEntity>,
    onSave: (Int, TaskEntity?) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMinutes by remember { mutableIntStateOf(25) }
    var selectedTask by remember { mutableStateOf<TaskEntity?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AionfyColors.ObsidianCard,
        title = {
            Text(
                text = stringResource(R.string.stats_log_manual_focus),
                color = AionfyColors.SilverPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.stats_manual_duration),
                    color = AionfyColors.SilverSecondary,
                    fontSize = 12.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15, 25, 45, 60).forEach { mins ->
                        val selected = selectedMinutes == mins
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .obsidianCard(
                                    shape = RoundedCornerShape(12.dp),
                                    active = selected,
                                    elevated = selected
                                )
                                .clickable { selectedMinutes = mins },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${mins}m",
                                color = if (selected) AionfyColors.SilverPrimary else AionfyColors.SilverSecondary,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }

                if (activeTasks.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.focus_link_task_placeholder),
                        color = AionfyColors.SilverSecondary,
                        fontSize = 12.sp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        activeTasks.take(4).forEach { task ->
                            val isSelected = selectedTask?.id == task.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .obsidianCard(
                                        shape = RoundedCornerShape(12.dp),
                                        active = isSelected,
                                        elevated = isSelected
                                    )
                                    .clickable {
                                        selectedTask = if (isSelected) null else task
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = task.title,
                                    color = if (isSelected) AionfyColors.SilverPrimary else AionfyColors.SilverSecondary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(selectedMinutes, selectedTask) }) {
                Text(stringResource(R.string.action_save), color = AionfyColors.SilverPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.picker_clear), color = AionfyColors.SilverSecondary)
            }
        }
    )
}

private fun formatDuration(totalSeconds: Int): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}
