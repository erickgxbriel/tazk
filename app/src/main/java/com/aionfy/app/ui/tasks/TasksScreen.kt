package com.aionfy.app.ui.tasks

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aionfy.app.R
import com.aionfy.app.data.local.TaskEntity
import com.aionfy.app.data.local.TaskPriority
import com.aionfy.app.data.local.TaskRecurrenceRule
import com.aionfy.app.ui.components.LiquidGlassSegmentedControl
import com.aionfy.app.ui.components.TopHeaderBar
import com.aionfy.app.ui.components.obsidianCard
import com.aionfy.app.ui.theme.AionfyColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TasksScreen(
    viewModel: TasksViewModel,
    userName: String,
    hazeState: HazeState,
    onFocusTask: (Long) -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onShowMessage: (String, (() -> Unit)?) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val msgCompleted = stringResource(R.string.msg_task_completed)
    val msgPostponed = stringResource(R.string.msg_task_postponed)
    val locale = Locale.getDefault()

    val todayFormatted = remember(locale) {
        LocalDate.now()
            .format(DateTimeFormatter.ofPattern("EEE, d MMM", locale))
            .replaceFirstChar { it.uppercase() }
    }

    val headerTitle = if (userName.isNotBlank()) {
        stringResource(R.string.greeting_hello_fmt, userName)
    } else {
        stringResource(R.string.app_name)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .statusBarsPadding()
        ) {
            TopHeaderBar(
                title = headerTitle,
                subtitle = todayFormatted,
                onOpenStats = onOpenStats,
                onOpenSettings = onOpenSettings
            )

            val filterOptions = listOf(
                stringResource(R.string.filter_inbox),
                stringResource(R.string.filter_today)
            )
            LiquidGlassSegmentedControl(
                options = filterOptions,
                selectedIndex = state.selectedFilter.ordinal,
                onSelect = { index -> viewModel.selectFilter(TaskFilter.entries[index]) },
                hazeState = null,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            var completedExpanded by rememberSaveable { mutableStateOf(false) }
            val todayEpoch = remember { LocalDate.now().toEpochDay() }
            val startOfTodayMillis = remember {
                LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
            val completedForView = remember(state.selectedFilter, state.completedTasks, todayEpoch, startOfTodayMillis) {
                when (state.selectedFilter) {
                    TaskFilter.INBOX -> state.completedTasks
                    TaskFilter.TODAY -> state.completedTasks.filter {
                        it.dueDateEpochDay == todayEpoch || (it.completedAtMillis ?: 0L) >= startOfTodayMillis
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
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                when (state.selectedFilter) {
                    TaskFilter.INBOX -> {
                        if (state.inboxTasks.isEmpty() && completedForView.isEmpty()) {
                            item("empty_inbox") {
                                TasksEmptyState(
                                    title = stringResource(R.string.empty_inbox_title),
                                    subtitle = stringResource(R.string.empty_inbox_subtitle)
                                )
                            }
                        } else {
                            items(state.inboxTasks, key = { it.id }) { task ->
                                SwipeableTaskCard(
                                    task = task,
                                    modifier = Modifier.animateItem(),
                                    onClick = { viewModel.openEdit(task) },
                                    onComplete = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.toggleComplete(task)
                                        onShowMessage(msgCompleted) { viewModel.restoreTask(task) }
                                    },
                                    onPostponeTomorrow = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.postponeToTomorrow(task)
                                        onShowMessage(msgPostponed) { viewModel.restoreTask(task) }
                                    }
                                )
                            }
                        }
                    }

                    TaskFilter.TODAY -> {
                        if (state.overdueTasks.isEmpty() && state.todayTasks.isEmpty() && completedForView.isEmpty()) {
                            item("empty_today") {
                                TasksEmptyState(
                                    title = stringResource(R.string.empty_today_title),
                                    subtitle = stringResource(R.string.empty_today_subtitle)
                                )
                            }
                        } else {
                            if (state.overdueTasks.isNotEmpty()) {
                                item("overdue_header") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.section_overdue),
                                            color = AionfyColors.PriorityHigh,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = stringResource(R.string.action_postpone_all_today),
                                            color = AionfyColors.SilverPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier
                                                .obsidianCard(shape = RoundedCornerShape(12.dp))
                                                .clickable { viewModel.postponeAllOverdueToToday() }
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                items(state.overdueTasks, key = { it.id }) { task ->
                                    SwipeableTaskCard(
                                        task = task,
                                        modifier = Modifier.animateItem(),
                                        onClick = { viewModel.openEdit(task) },
                                        onComplete = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.toggleComplete(task)
                                            onShowMessage(msgCompleted) { viewModel.restoreTask(task) }
                                        },
                                        onPostponeTomorrow = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.postponeToTomorrow(task)
                                            onShowMessage(msgPostponed) { viewModel.restoreTask(task) }
                                        }
                                    )
                                }
                            }

                            if (state.todayTasks.isNotEmpty()) {
                                if (state.overdueTasks.isNotEmpty()) {
                                    item("today_header") {
                                        Text(
                                            text = stringResource(R.string.section_today),
                                            color = AionfyColors.SilverSecondary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(
                                                start = 4.dp,
                                                top = 8.dp,
                                                bottom = 2.dp
                                            )
                                        )
                                    }
                                }
                                items(state.todayTasks, key = { it.id }) { task ->
                                    SwipeableTaskCard(
                                        task = task,
                                        modifier = Modifier.animateItem(),
                                        onClick = { viewModel.openEdit(task) },
                                        onComplete = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.toggleComplete(task)
                                            onShowMessage(msgCompleted) { viewModel.restoreTask(task) }
                                        },
                                        onPostponeTomorrow = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.postponeToTomorrow(task)
                                            onShowMessage(msgPostponed) { viewModel.restoreTask(task) }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (completedForView.isNotEmpty()) {
                    item("collapsible_completed") {
                        CollapsibleCompletedSection(
                            tasks = completedForView,
                            expanded = completedExpanded,
                            onToggleExpand = { completedExpanded = !completedExpanded },
                            onTaskClick = { viewModel.openEdit(it) },
                            onToggleComplete = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleComplete(it)
                            }
                        )
                    }
                }
            }
        }
    }

    if (state.isSheetOpen) {
        TaskEditorBottomSheet(
            editingTask = state.editingTask,
            defaultDueEpochDay = state.defaultDueEpochDayForNew,
            onDismiss = viewModel::dismissSheet,
            onSave = viewModel::saveTask,
            onDelete = { task -> viewModel.deleteTask(task) },
            onFocusTask = { task ->
                viewModel.dismissSheet()
                onFocusTask(task.id)
            }
        )
    }
}

@Composable
private fun CollapsibleCompletedSection(
    tasks: List<TaskEntity>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onTaskClick: (TaskEntity) -> Unit,
    onToggleComplete: (TaskEntity) -> Unit
) {
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "completedChevron"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .obsidianCard(shape = RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.section_completed),
                color = AionfyColors.SilverSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${tasks.size}",
                    color = AionfyColors.SilverSecondary,
                    fontSize = 12.5.sp
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = AionfyColors.SilverSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(arrowRotation)
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier.padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tasks.forEach { task ->
                    TaskCardContent(
                        task = task,
                        onClick = { onTaskClick(task) },
                        onCheckClick = { onToggleComplete(task) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTaskCard(
    task: TaskEntity,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onComplete: () -> Unit,
    onPostponeTomorrow: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onComplete()
                    true
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onPostponeTomorrow()
                    true
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val bgColor by animateColorAsState(
                targetValue = when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> AionfyColors.SuccessGreen.copy(alpha = 0.16f)
                    SwipeToDismissBoxValue.EndToStart -> AionfyColors.PriorityMedium.copy(alpha = 0.16f)
                    SwipeToDismissBoxValue.Settled -> Color.Transparent
                },
                label = "swipeBg"
            )
            val alignment = when (direction) {
                SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                else -> Alignment.CenterStart
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = alignment
            ) {
                when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = AionfyColors.SuccessGreen
                            )
                            Text(
                                text = stringResource(R.string.action_swipe_complete),
                                color = AionfyColors.SuccessGreen,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    SwipeToDismissBoxValue.EndToStart -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.action_swipe_tomorrow),
                                color = AionfyColors.PriorityMedium,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Icon(
                                imageVector = Icons.Rounded.WbTwilight,
                                contentDescription = null,
                                tint = AionfyColors.PriorityMedium
                            )
                        }
                    }
                    SwipeToDismissBoxValue.Settled -> Unit
                }
            }
        }
    ) {
        TaskCardContent(
            task = task,
            onClick = onClick,
            onCheckClick = onComplete
        )
    }
}

@Composable
private fun TaskCardContent(
    task: TaskEntity,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onCheckClick: () -> Unit
) {
    val priorityColor = priorityColor(task.priority)
    val checkScale by animateFloatAsState(
        targetValue = if (task.isCompleted) 1.08f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "checkScale"
    )
    val today = remember { LocalDate.now().toEpochDay() }
    val isOverdue = !task.isCompleted && task.dueDateEpochDay != null && task.dueDateEpochDay < today
    val todayLabel = stringResource(R.string.date_today)
    val tomorrowLabel = stringResource(R.string.date_tomorrow)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .obsidianCard(shape = RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(23.dp)
                .scale(checkScale)
                .clip(CircleShape)
                .background(
                    if (task.isCompleted) AionfyColors.SilverPrimary.copy(alpha = 0.20f)
                    else Color.Transparent
                )
                .border(
                    width = 1.75.dp,
                    color = if (task.isCompleted) AionfyColors.SilverSecondary else priorityColor,
                    shape = CircleShape
                )
                .clickable(onClick = onCheckClick),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = task.isCompleted,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = AionfyColors.SilverPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                color = if (task.isCompleted) AionfyColors.SilverSecondary else AionfyColors.SilverPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium,
                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            val dateLabel = formatTaskSchedule(
                epochDay = task.dueDateEpochDay,
                timeMinutes = task.dueTimeMinutes,
                todayEpochDay = today,
                todayLabel = todayLabel,
                tomorrowLabel = tomorrowLabel
            )
            if (dateLabel != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = if (isOverdue) AionfyColors.PriorityHigh else AionfyColors.SilverSecondary,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = dateLabel,
                        color = if (isOverdue) AionfyColors.PriorityHigh else AionfyColors.SilverSecondary,
                        fontSize = 12.sp
                    )
                    if (task.recurrenceRule != TaskRecurrenceRule.NONE) {
                        Icon(
                            imageVector = Icons.Rounded.Repeat,
                            contentDescription = null,
                            tint = AionfyColors.SilverSecondary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }

        if (task.priority != TaskPriority.NONE && !task.isCompleted) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(priorityColor)
            )
        }
    }
}

@Composable
private fun TasksEmptyState(title: String, subtitle: String) {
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
                imageVector = Icons.Rounded.Inbox,
                contentDescription = null,
                tint = AionfyColors.SilverSecondary,
                modifier = Modifier.size(25.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            color = AionfyColors.SilverPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            color = AionfyColors.SilverSecondary,
            fontSize = 13.sp
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskEditorBottomSheet(
    editingTask: TaskEntity?,
    defaultDueEpochDay: Long?,
    onDismiss: () -> Unit,
    onSave: (String, TaskPriority, Long?, Int?, TaskRecurrenceRule) -> Unit,
    onDelete: (TaskEntity) -> Unit,
    onFocusTask: (TaskEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val today = remember { LocalDate.now().toEpochDay() }
    val todayLabel = stringResource(R.string.date_today)
    val tomorrowLabel = stringResource(R.string.date_tomorrow)

    var title by remember(editingTask) { mutableStateOf(editingTask?.title ?: "") }
    var priority by remember(editingTask) {
        mutableStateOf(editingTask?.priority ?: TaskPriority.NONE)
    }
    var dueEpochDay by remember(editingTask, defaultDueEpochDay) {
        mutableStateOf(editingTask?.dueDateEpochDay ?: if (editingTask == null) defaultDueEpochDay else null)
    }
    var dueTimeMinutes by remember(editingTask) { mutableStateOf(editingTask?.dueTimeMinutes) }
    var recurrenceRule by remember(editingTask) {
        mutableStateOf(editingTask?.recurrenceRule ?: TaskRecurrenceRule.NONE)
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showPriorityBar by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (editingTask == null) {
            focusRequester.requestFocus()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF101013),
        contentColor = AionfyColors.SilverPrimary,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.task_title_placeholder),
                        color = AionfyColors.SilverMuted,
                        fontSize = 16.sp
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (title.isNotBlank()) {
                            onSave(title, priority, dueEpochDay, dueTimeMinutes, recurrenceRule)
                        }
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = AionfyColors.SilverPrimary,
                    unfocusedTextColor = AionfyColors.SilverPrimary,
                    cursorColor = AionfyColors.SilverPrimary,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )

            // Active metadata chips (when date/time/recurrence/priority are set)
            val scheduleBadge = formatTaskSchedule(
                epochDay = dueEpochDay,
                timeMinutes = dueTimeMinutes,
                todayEpochDay = today,
                todayLabel = todayLabel,
                tomorrowLabel = tomorrowLabel
            )
            if (scheduleBadge != null || recurrenceRule != TaskRecurrenceRule.NONE || priority != TaskPriority.NONE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (scheduleBadge != null) {
                        ObsidianFilterChip(
                            label = scheduleBadge,
                            selected = true,
                            icon = Icons.Rounded.CalendarMonth,
                            onClick = { showDatePicker = true }
                        )
                    }
                    if (recurrenceRule != TaskRecurrenceRule.NONE) {
                        ObsidianFilterChip(
                            label = recurrenceLabel(recurrenceRule),
                            selected = true,
                            icon = Icons.Rounded.Repeat,
                            onClick = { showDatePicker = true }
                        )
                    }
                    if (priority != TaskPriority.NONE) {
                        ObsidianFilterChip(
                            label = when (priority) {
                                TaskPriority.HIGH -> stringResource(R.string.priority_high)
                                TaskPriority.MEDIUM -> stringResource(R.string.priority_medium)
                                TaskPriority.LOW -> stringResource(R.string.priority_low)
                                TaskPriority.NONE -> ""
                            },
                            selected = true,
                            icon = Icons.Rounded.Flag,
                            tint = priorityColor(priority),
                            onClick = { showPriorityBar = !showPriorityBar }
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showPriorityBar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 6.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        TaskPriority.NONE to stringResource(R.string.priority_none),
                        TaskPriority.LOW to stringResource(R.string.priority_low),
                        TaskPriority.MEDIUM to stringResource(R.string.priority_medium),
                        TaskPriority.HIGH to stringResource(R.string.priority_high)
                    ).forEach { (prio, label) ->
                        ObsidianFilterChip(
                            label = label,
                            selected = priority == prio,
                            icon = Icons.Rounded.Flag,
                            tint = priorityColor(prio),
                            onClick = {
                                priority = prio
                                showPriorityBar = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // TickTick-style compact icon toolbar + send button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = stringResource(R.string.picker_date_title),
                            tint = if (dueEpochDay != null) AionfyColors.SilverPrimary else AionfyColors.SilverSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(onClick = { showPriorityBar = !showPriorityBar }) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = stringResource(R.string.priority_label),
                            tint = if (priority != TaskPriority.NONE) priorityColor(priority) else AionfyColors.SilverSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    if (editingTask != null && !editingTask.isCompleted) {
                        IconButton(onClick = { onFocusTask(editingTask) }) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.action_focus_on_task),
                                tint = AionfyColors.SilverPrimary,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    }
                    if (editingTask != null) {
                        IconButton(onClick = { onDelete(editingTask) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = AionfyColors.PriorityHigh,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }

                val canSave = title.isNotBlank()
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (canSave) AionfyColors.SilverPrimary
                            else AionfyColors.ObsidianElevated
                        )
                        .clickable(enabled = canSave) {
                            onSave(title, priority, dueEpochDay, dueTimeMinutes, recurrenceRule)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = stringResource(R.string.action_save),
                        tint = if (canSave) AionfyColors.AmoledBlack else AionfyColors.SilverMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        TaskDatePickerSheet(
            initialEpochDay = dueEpochDay,
            initialTimeMinutes = dueTimeMinutes,
            initialRecurrence = recurrenceRule,
            onConfirm = { newDay, newTime, newRule ->
                dueEpochDay = newDay
                dueTimeMinutes = newTime
                recurrenceRule = newRule
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }
}

@Composable
private fun ObsidianFilterChip(
    label: String,
    selected: Boolean,
    icon: ImageVector,
    tint: Color = AionfyColors.SilverPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(34.dp)
            .obsidianCard(shape = RoundedCornerShape(17.dp), active = selected, elevated = selected)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) tint else AionfyColors.SilverSecondary,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            color = if (selected) AionfyColors.SilverPrimary else AionfyColors.SilverSecondary,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

private fun priorityColor(priority: TaskPriority): Color = when (priority) {
    TaskPriority.HIGH -> AionfyColors.PriorityHigh
    TaskPriority.MEDIUM -> AionfyColors.PriorityMedium
    TaskPriority.LOW -> AionfyColors.PriorityLow
    TaskPriority.NONE -> AionfyColors.SilverSecondary
}

private fun formatMinutes(totalMinutes: Int): String {
    val h = totalMinutes / 60
    val m = totalMinutes % 60
    return String.format(Locale.getDefault(), "%02d:%02d", h, m)
}

private fun formatTaskSchedule(
    epochDay: Long?,
    timeMinutes: Int?,
    todayEpochDay: Long,
    todayLabel: String,
    tomorrowLabel: String
): String? {
    if (epochDay == null) return null
    val dayPart = when (epochDay) {
        todayEpochDay -> todayLabel
        todayEpochDay + 1L -> tomorrowLabel
        else -> LocalDate.ofEpochDay(epochDay)
            .format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
    }
    return if (timeMinutes != null) "$dayPart • ${formatMinutes(timeMinutes)}" else dayPart
}
