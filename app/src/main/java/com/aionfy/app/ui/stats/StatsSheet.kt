package com.aionfy.app.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.aionfy.app.ui.components.LiquidGlassSegmentedControl
import com.aionfy.app.ui.components.obsidianCard
import com.aionfy.app.ui.theme.AionfyColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

private enum class StatsPeriod {
    DAY, WEEK, MONTH, ALL
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsSheet(
    repository: AionfyRepository,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val locale = Locale.getDefault()
    val today = remember { LocalDate.now() }
    val todayEpoch = today.toEpochDay()
    val zone = remember { ZoneId.systemDefault() }

    val startOfTodayMillis = remember(today) { today.atStartOfDay(zone).toInstant().toEpochMilli() }
    val startOfYesterdayMillis = remember(today) { today.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() }
    val startOf7DaysMillis = remember(today) { today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli() }
    val startOf30DaysMillis = remember(today) { today.minusDays(29).atStartOfDay(zone).toInstant().toEpochMilli() }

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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0A0A0C),
        contentColor = AionfyColors.SilverPrimary,
        dragHandle = null,
        modifier = Modifier.statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        fontSize = 12.5.sp
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = AionfyColors.SilverSecondary
                    )
                }
            }

            // Period Switcher: Dia | Semana | Mês | Tudo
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

            // Focus Card with vs-yesterday delta
            val deltaBadge = if (selectedPeriod == StatsPeriod.DAY) {
                val sign = if (focusDeltaMins >= 0) "+" else ""
                val arrow = if (focusDeltaMins >= 0) "↑" else "↓"
                stringResource(R.string.stats_vs_yesterday_fmt, "$sign${focusDeltaMins}m $arrow")
            } else null

            StatRingCard(
                sectionTitle = stringResource(R.string.stats_focus_section),
                badgeText = deltaBadge,
                ringPercent = efficiency,
                ringLabel = stringResource(R.string.stats_net_efficiency),
                ringColor = AionfyColors.PriorityLow,
                metrics = listOf(
                    stringResource(R.string.stats_focus_total) to formatDuration(totalNetSecs),
                    stringResource(R.string.stats_paused_total) to formatDuration(totalPausedSecs),
                    stringResource(R.string.focus_stats_sessions) to "${completedSessions.size}",
                    stringResource(R.string.stats_avg_session) to "${avgSessionMins}m"
                )
            )

            // Focus Records + Manual Focus Log button (TickTick Print 3)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .obsidianCard(shape = RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.stats_focus_history),
                        color = AionfyColors.SilverSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .obsidianCard(shape = CircleShape, elevated = true)
                            .clickable { showManualFocusDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.stats_log_manual_focus),
                            tint = AionfyColors.SilverPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (completedSessions.isEmpty()) {
                    Text(
                        text = stringResource(R.string.stats_no_records),
                        color = AionfyColors.SilverMuted,
                        fontSize = 13.sp
                    )
                } else {
                    val dateFormatter = remember(locale) {
                        DateTimeFormatter.ofPattern("d MMM", locale)
                    }
                    val timeFormatter = remember(locale) {
                        DateTimeFormatter.ofPattern("HH:mm", locale)
                    }
                    completedSessions.take(6).forEach { session ->
                        val startDt = Instant.ofEpochMilli(session.startedAtMillis).atZone(zone)
                        val endDt = Instant.ofEpochMilli(session.endedAtMillis).atZone(zone)
                        val taskName = session.taskId?.let { taskTitleById[it] } ?: unlinkedLabel
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = taskName,
                                    color = AionfyColors.SilverPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${startDt.format(dateFormatter)} • ${startDt.format(timeFormatter)} - ${endDt.format(timeFormatter)}",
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
                        }
                    }
                }
            }

            // Focus Ranking Card
            if (rankingItems.isNotEmpty()) {
                val maxSecs = rankingItems.first().value.coerceAtLeast(1)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .obsidianCard(shape = RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.stats_focus_ranking),
                        color = AionfyColors.SilverSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp
                    )
                    rankingItems.forEach { (title, secs) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = title,
                                    color = AionfyColors.SilverPrimary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = formatDuration(secs),
                                    color = AionfyColors.SilverSecondary,
                                    fontSize = 12.5.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(AionfyColors.ObsidianElevated)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction = (secs.toFloat() / maxSecs.toFloat()).coerceIn(0.06f, 1f))
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(AionfyColors.SilverPrimary)
                                )
                            }
                        }
                    }
                }
            }

            // Tasks Card
            StatRingCard(
                sectionTitle = stringResource(R.string.stats_tasks_section),
                ringPercent = completionRate,
                ringLabel = stringResource(R.string.stats_completion_rate),
                ringColor = AionfyColors.SilverPrimary,
                metrics = listOf(
                    stringResource(R.string.stats_completed_today) to "$completedToday",
                    stringResource(R.string.stats_completed_week) to "$completedInPeriod",
                    stringResource(R.string.stats_completed_total) to "$completedTasksAll",
                    stringResource(R.string.stats_pending_total) to "$pendingTasks"
                )
            )

            // Habits Card
            StatRingCard(
                sectionTitle = stringResource(R.string.stats_habits_section),
                ringPercent = consistency7d,
                ringLabel = stringResource(R.string.stats_consistency_7d),
                ringColor = AionfyColors.SuccessGreen,
                metrics = listOf(
                    stringResource(R.string.stats_best_streak) to "$bestStreak",
                    stringResource(R.string.stats_total_checkins) to "${habitLogs.size}"
                )
            )

            Spacer(modifier = Modifier.height(10.dp))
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

@Composable
private fun StatRingCard(
    sectionTitle: String,
    badgeText: String? = null,
    ringPercent: Int,
    ringLabel: String,
    ringColor: Color,
    metrics: List<Pair<String, String>>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .obsidianCard(shape = RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = sectionTitle,
                color = AionfyColors.SilverSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp
            )
            if (badgeText != null) {
                Text(
                    text = badgeText,
                    color = AionfyColors.SuccessGreen,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier.size(86.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(86.dp)) {
                    val stroke = 6.dp.toPx()
                    drawArc(
                        color = AionfyColors.ObsidianBorder,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = stroke)
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = (ringPercent.coerceIn(0, 100) / 100f) * 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "$ringPercent%",
                    color = AionfyColors.SilverPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = ringLabel,
                    color = AionfyColors.SilverSecondary,
                    fontSize = 11.5.sp
                )
                metrics.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { (label, value) ->
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = value,
                                    color = AionfyColors.SilverPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = label,
                                    color = AionfyColors.SilverSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatDuration(totalSeconds: Int): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}
