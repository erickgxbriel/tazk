package com.aionfy.app.ui.tasks

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.aionfy.app.R
import com.aionfy.app.data.local.TaskRecurrenceRule
import com.aionfy.app.ui.components.obsidianCard
import com.aionfy.app.ui.theme.AionfyColors
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDatePickerSheet(
    initialEpochDay: Long?,
    initialTimeMinutes: Int?,
    initialRecurrence: TaskRecurrenceRule,
    onConfirm: (Long?, Int?, TaskRecurrenceRule) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val locale = Locale.getDefault()
    val today = remember { LocalDate.now() }
    val todayEpochDay = today.toEpochDay()
    val tomorrowEpochDay = todayEpochDay + 1L
    val nextMondayEpochDay = remember(today) {
        today.with(TemporalAdjusters.next(DayOfWeek.MONDAY)).toEpochDay()
    }

    var selectedEpochDay by remember { mutableStateOf(initialEpochDay) }
    var selectedTimeMinutes by remember { mutableStateOf(initialTimeMinutes) }
    var selectedRecurrence by remember { mutableStateOf(initialRecurrence) }
    var displayedMonth by remember {
        mutableStateOf(
            if (initialEpochDay != null) YearMonth.from(LocalDate.ofEpochDay(initialEpochDay))
            else YearMonth.now()
        )
    }
    var showTimePicker by remember { mutableStateOf(false) }
    var showRecurrenceDialog by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        showTimePicker = true
    }

    val weekDaysHeader = remember(locale) {
        DayOfWeek.entries.map {
            it.getDisplayName(TextStyle.SHORT, locale).replace(".", "").lowercase(locale)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0E0E11),
        contentColor = AionfyColors.SilverPrimary,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // TickTick-style header: X | Data | Check
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = AionfyColors.SilverSecondary
                    )
                }
                Text(
                    text = stringResource(R.string.picker_date_title),
                    color = AionfyColors.SilverPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(
                    onClick = { onConfirm(selectedEpochDay, selectedTimeMinutes, selectedRecurrence) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.action_save),
                        tint = AionfyColors.SilverPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick shortcut pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickDayPill(
                    label = stringResource(R.string.date_today),
                    selected = selectedEpochDay == todayEpochDay,
                    onClick = {
                        selectedEpochDay = todayEpochDay
                        displayedMonth = YearMonth.from(today)
                    },
                    modifier = Modifier.weight(1f)
                )
                QuickDayPill(
                    label = stringResource(R.string.date_tomorrow),
                    selected = selectedEpochDay == tomorrowEpochDay,
                    onClick = {
                        selectedEpochDay = tomorrowEpochDay
                        displayedMonth = YearMonth.from(LocalDate.ofEpochDay(tomorrowEpochDay))
                    },
                    modifier = Modifier.weight(1f)
                )
                QuickDayPill(
                    label = stringResource(R.string.date_next_monday),
                    selected = selectedEpochDay == nextMondayEpochDay,
                    onClick = {
                        selectedEpochDay = nextMondayEpochDay
                        displayedMonth = YearMonth.from(LocalDate.ofEpochDay(nextMondayEpochDay))
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Month & Year header with < > navigation
            val monthLabel = remember(displayedMonth, locale) {
                val m = displayedMonth.month.getDisplayName(TextStyle.FULL, locale)
                    .replaceFirstChar { it.uppercase(locale) }
                if (displayedMonth.year == today.year) m else "$m ${displayedMonth.year}"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = monthLabel,
                    color = AionfyColors.SilverPrimary,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = { displayedMonth = displayedMonth.minusMonths(1) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = null,
                            tint = AionfyColors.SilverSecondary
                        )
                    }
                    IconButton(
                        onClick = { displayedMonth = displayedMonth.plusMonths(1) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = AionfyColors.SilverSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Weekday labels
            Row(modifier = Modifier.fillMaxWidth()) {
                weekDaysHeader.forEach { label ->
                    Text(
                        text = label,
                        color = AionfyColors.SilverSecondary,
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Monthly calendar grid
            val firstDayOfMonth = displayedMonth.atDay(1)
            val leadingEmptyCells = firstDayOfMonth.dayOfWeek.value - 1
            val daysInMonth = displayedMonth.lengthOfMonth()
            val totalCells = leadingEmptyCells + daysInMonth
            val rows = (totalCells + 6) / 7

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (r in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (c in 0 until 7) {
                            val cellIndex = r * 7 + c
                            val dayNumber = cellIndex - leadingEmptyCells + 1
                            if (dayNumber in 1..daysInMonth) {
                                val cellDate = displayedMonth.atDay(dayNumber)
                                val cellEpoch = cellDate.toEpochDay()
                                val isSelected = selectedEpochDay == cellEpoch
                                val isToday = cellEpoch == todayEpochDay
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1.15f)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) AionfyColors.SilverPrimary
                                            else Color.Transparent
                                        )
                                        .then(
                                            if (!isSelected && isToday) {
                                                Modifier.border(
                                                    1.dp,
                                                    AionfyColors.ObsidianBorderActive,
                                                    CircleShape
                                                )
                                            } else Modifier
                                        )
                                        .clickable { selectedEpochDay = cellEpoch },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$dayNumber",
                                        color = when {
                                            isSelected -> AionfyColors.AmoledBlack
                                            cellEpoch < todayEpochDay -> AionfyColors.SilverMuted
                                            else -> AionfyColors.SilverPrimary
                                        },
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            } else {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1.15f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Time & Repeat obsidian settings card (matching TickTick print 090942)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .obsidianCard(shape = RoundedCornerShape(18.dp))
            ) {
                PickerOptionRow(
                    icon = Icons.Rounded.AccessTime,
                    label = stringResource(R.string.picker_time),
                    value = selectedTimeMinutes?.let {
                        String.format(Locale.getDefault(), "%02d:%02d", it / 60, it % 60)
                    } ?: stringResource(R.string.picker_none),
                    onClick = {
                        if (selectedEpochDay == null) selectedEpochDay = todayEpochDay
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            showTimePicker = true
                        } else {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
                HorizontalDivider(
                    color = AionfyColors.ObsidianBorder,
                    thickness = 0.7.dp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                PickerOptionRow(
                    icon = Icons.Rounded.Repeat,
                    label = stringResource(R.string.picker_repeat),
                    value = recurrenceLabel(selectedRecurrence),
                    onClick = {
                        if (selectedEpochDay == null) selectedEpochDay = todayEpochDay
                        showRecurrenceDialog = true
                    }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Red 'Limpar' button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        onConfirm(null, null, TaskRecurrenceRule.NONE)
                    }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.picker_clear),
                    color = AionfyColors.PriorityHigh,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }

    if (showTimePicker) {
        val initialHour = (selectedTimeMinutes ?: (9 * 60)) / 60
        val initialMinute = (selectedTimeMinutes ?: 0) % 60
        val timePickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = AionfyColors.ObsidianCard,
            titleContentColor = AionfyColors.SilverPrimary,
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(onClick = {
                    selectedTimeMinutes = timePickerState.hour * 60 + timePickerState.minute
                    showTimePicker = false
                }) {
                    Text(stringResource(R.string.action_save), color = AionfyColors.SilverPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    selectedTimeMinutes = null
                    showTimePicker = false
                }) {
                    Text(stringResource(R.string.time_clear), color = AionfyColors.SilverSecondary)
                }
            }
        )
    }

    if (showRecurrenceDialog) {
        AlertDialog(
            onDismissRequest = { showRecurrenceDialog = false },
            containerColor = AionfyColors.ObsidianCard,
            title = {
                Text(
                    text = stringResource(R.string.picker_repeat),
                    color = AionfyColors.SilverPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskRecurrenceRule.entries.forEach { rule ->
                        val isSelected = selectedRecurrence == rule
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .obsidianCard(
                                    shape = RoundedCornerShape(14.dp),
                                    active = isSelected,
                                    elevated = isSelected
                                )
                                .clickable {
                                    selectedRecurrence = rule
                                    showRecurrenceDialog = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = recurrenceLabel(rule),
                                color = if (isSelected) AionfyColors.SilverPrimary else AionfyColors.SilverSecondary,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = AionfyColors.SilverPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
private fun QuickDayPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .obsidianCard(shape = RoundedCornerShape(14.dp), active = selected, elevated = selected)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) AionfyColors.SilverPrimary else AionfyColors.SilverSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun PickerOptionRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AionfyColors.SilverSecondary,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = label,
                color = AionfyColors.SilverPrimary,
                fontSize = 14.5.sp
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                color = AionfyColors.SilverSecondary,
                fontSize = 13.5.sp
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = AionfyColors.SilverMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun recurrenceLabel(rule: TaskRecurrenceRule): String = when (rule) {
    TaskRecurrenceRule.NONE -> stringResource(R.string.picker_repeat_none)
    TaskRecurrenceRule.DAILY -> stringResource(R.string.repeat_daily)
    TaskRecurrenceRule.WEEKDAYS -> stringResource(R.string.repeat_weekdays)
    TaskRecurrenceRule.WEEKLY -> stringResource(R.string.repeat_weekly)
    TaskRecurrenceRule.MONTHLY -> stringResource(R.string.repeat_monthly)
}
