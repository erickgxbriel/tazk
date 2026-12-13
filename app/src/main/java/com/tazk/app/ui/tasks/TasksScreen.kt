package com.tazk.app.ui.tasks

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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tazk.app.R
import com.tazk.app.data.local.SmartFilterDueWindow
import com.tazk.app.data.local.SmartFilterEntity
import com.tazk.app.data.local.SubtaskEntity
import com.tazk.app.data.local.TaskEntity
import com.tazk.app.data.local.TaskPriority
import com.tazk.app.data.local.TaskRecurrenceRule
import com.tazk.app.domain.EisenhowerClassifier
import com.tazk.app.domain.EisenhowerQuadrant
import com.tazk.app.domain.ParsedTaskInput
import com.tazk.app.domain.TaskNaturalLanguageParser
import com.tazk.app.domain.TaskReminderOffsets
import com.tazk.app.domain.TaskReorderHelper
import com.tazk.app.ui.components.FastBottomSheet
import com.tazk.app.ui.components.LiquidGlassSegmentedControl
import com.tazk.app.ui.components.TopHeaderBar
import com.tazk.app.ui.components.obsidianCard
import com.tazk.app.ui.notes.NoteBiometricHelper
import com.tazk.app.ui.notes.NoteCard
import com.tazk.app.ui.notes.NotesTrashSheet
import com.tazk.app.ui.notes.SwipeableNoteCard
import com.tazk.app.ui.theme.TazkColors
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
    notesGridEnabled: Boolean = false,
    onToggleNotesGrid: () -> Unit = {},
    onFocusTask: (Long) -> Unit,
    onOpenSearch: () -> Unit = {},
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onShowMessage: (String, (() -> Unit)?) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val msgCompleted = stringResource(R.string.msg_task_completed)
    val msgPostponed = stringResource(R.string.msg_task_postponed)
    val msgConvertedToNote = stringResource(R.string.msg_task_converted_note)
    val msgNoteDeleted = stringResource(R.string.msg_note_deleted)
    val msgNotesDeletedFmt = stringResource(R.string.msg_notes_deleted_fmt)
    val msgNoteRestored = stringResource(R.string.msg_note_restored)
    val noteAuthTitle = stringResource(R.string.note_auth_title)
    val noteAuthSubtitle = stringResource(R.string.note_auth_subtitle)
    var selectedNoteIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showNotesTrashSheet by remember { mutableStateOf(false) }
    LaunchedEffect(state.selectedFilter) {
        if (state.selectedFilter != TaskFilter.NOTES) {
            selectedNoteIds = emptySet()
        }
    }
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
                onOpenSearch = onOpenSearch,
                onOpenStats = onOpenStats,
                onOpenSettings = onOpenSettings
            )

            val filterOptions = listOf(
                stringResource(R.string.filter_inbox),
                stringResource(R.string.filter_today),
                stringResource(R.string.filter_matrix),
                stringResource(R.string.filter_notes)
            )
            LiquidGlassSegmentedControl(
                options = filterOptions,
                selectedIndex = state.selectedFilter.ordinal,
                onSelect = { index -> viewModel.selectFilter(TaskFilter.entries[index]) },
                hazeState = null,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
            )

            if ((state.availableTags.isNotEmpty() || state.smartFilters.isNotEmpty()) && state.selectedFilter != TaskFilter.NOTES) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TagFilterPill(
                        label = stringResource(R.string.tasks_all_tags),
                        selected = state.selectedTag == null && state.selectedSmartFilterId == null,
                        onClick = {
                            viewModel.selectTag(null)
                            viewModel.selectSmartFilter(null)
                        }
                    )
                    state.smartFilters.forEach { sf ->
                        val sfSelected = state.selectedSmartFilterId == sf.id
                        SmartFilterPill(
                            label = sf.name,
                            selected = sfSelected,
                            onClick = { viewModel.selectSmartFilter(sf.id) },
                            onLongClick = { viewModel.openSmartFilterEditor(sf) }
                        )
                    }
                    state.availableTags.forEach { tag ->
                        TagFilterPill(
                            label = "#$tag",
                            selected = state.selectedTag == tag,
                            onClick = { viewModel.selectTag(tag) }
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
            }

            var completedExpanded by rememberSaveable { mutableStateOf(false) }
            val todayEpoch = remember { LocalDate.now().toEpochDay() }
            val startOfTodayMillis = remember {
                LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
            val completedForView = remember(state.selectedFilter, state.completedTasks, todayEpoch, startOfTodayMillis) {
                when (state.selectedFilter) {
                    TaskFilter.INBOX, TaskFilter.MATRIX -> state.completedTasks
                    TaskFilter.TODAY -> state.completedTasks.filter {
                        it.dueDateEpochDay == todayEpoch || (it.completedAtMillis ?: 0L) >= startOfTodayMillis
                    }
                    TaskFilter.NOTES -> emptyList()
                }
            }

            if (state.selectedFilter == TaskFilter.MATRIX) {
                EisenhowerMatrixGrid(
                    tasks = state.allActiveTasks,
                    todayEpochDay = todayEpoch,
                    onTaskClick = { viewModel.openEdit(it) },
                    onCompleteTask = { task ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.toggleComplete(task)
                        onShowMessage(msgCompleted) { viewModel.restoreTask(task) }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 104.dp)
                )
            } else {

            val itemStepPx = with(LocalDensity.current) { 76.dp.toPx() }
            val inboxReorderState = rememberReorderableTasksState(
                tasks = state.inboxTasks,
                itemStepPx = itemStepPx,
                haptic = haptic,
                onCommitOrder = viewModel::reorderTasks
            )
            val overdueReorderState = rememberReorderableTasksState(
                tasks = state.overdueTasks,
                itemStepPx = itemStepPx,
                haptic = haptic,
                onCommitOrder = viewModel::reorderTasks
            )
            val todayReorderState = rememberReorderableTasksState(
                tasks = state.todayTasks,
                itemStepPx = itemStepPx,
                haptic = haptic,
                onCommitOrder = viewModel::reorderTasks
            )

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
                            reorderableTaskItems(
                                reorderState = inboxReorderState,
                                subtasksByTaskId = state.subtasksByTaskId,
                                haptic = haptic,
                                msgCompleted = msgCompleted,
                                msgPostponed = msgPostponed,
                                viewModel = viewModel,
                                onShowMessage = onShowMessage
                            )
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
                                            color = TazkColors.PriorityHigh,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = stringResource(R.string.action_postpone_all_today),
                                            color = TazkColors.SilverPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier
                                                .obsidianCard(shape = RoundedCornerShape(12.dp))
                                                .clickable { viewModel.postponeAllOverdueToToday() }
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                reorderableTaskItems(
                                    reorderState = overdueReorderState,
                                    subtasksByTaskId = state.subtasksByTaskId,
                                    haptic = haptic,
                                    msgCompleted = msgCompleted,
                                    msgPostponed = msgPostponed,
                                    viewModel = viewModel,
                                    onShowMessage = onShowMessage
                                )
                            }

                            if (state.todayTasks.isNotEmpty()) {
                                if (state.overdueTasks.isNotEmpty()) {
                                    item("today_header") {
                                        Text(
                                            text = stringResource(R.string.section_today),
                                            color = TazkColors.SilverSecondary,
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
                                reorderableTaskItems(
                                    reorderState = todayReorderState,
                                    subtasksByTaskId = state.subtasksByTaskId,
                                    haptic = haptic,
                                    msgCompleted = msgCompleted,
                                    msgPostponed = msgPostponed,
                                    viewModel = viewModel,
                                    onShowMessage = onShowMessage
                                )
                            }
                        }
                    }

                    TaskFilter.MATRIX -> Unit

                    TaskFilter.NOTES -> {
                        if (selectedNoteIds.isNotEmpty()) {
                            item("notes_selection_bar") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .obsidianCard(shape = RoundedCornerShape(16.dp), active = true)
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.notes_selected_fmt, selectedNoteIds.size),
                                        color = TazkColors.SilverPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_select_all),
                                            color = TazkColors.SilverSecondary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    selectedNoteIds = if (selectedNoteIds.size == state.notes.size) {
                                                        emptySet()
                                                    } else {
                                                        state.notes.map { it.id }.toSet()
                                                    }
                                                }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                        IconButton(
                                            onClick = {
                                                val toDelete = state.notes.filter { it.id in selectedNoteIds }
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                viewModel.deleteNotes(toDelete)
                                                selectedNoteIds = emptySet()
                                                val msg = if (toDelete.size == 1) {
                                                    msgNoteDeleted
                                                } else {
                                                    String.format(msgNotesDeletedFmt, toDelete.size)
                                                }
                                                onShowMessage(msg, null)
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = stringResource(R.string.action_delete),
                                                tint = TazkColors.PriorityHigh,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { selectedNoteIds = emptySet() },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = stringResource(R.string.note_back),
                                                tint = TazkColors.SilverSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (state.notes.isNotEmpty() || state.trashedNotes.isNotEmpty()) {
                            item("notes_controls_bar") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (state.trashedNotes.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier
                                                .obsidianCard(shape = RoundedCornerShape(14.dp))
                                                .clickable { showNotesTrashSheet = true }
                                                .padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = null,
                                                tint = TazkColors.SilverSecondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.notes_trash_title, state.trashedNotes.size),
                                                color = TazkColors.SilverSecondary,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }

                                    IconButton(
                                        onClick = onToggleNotesGrid,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (notesGridEnabled) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                                            contentDescription = stringResource(R.string.cd_notes_grid_toggle),
                                            tint = TazkColors.SilverSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (state.notes.isEmpty()) {
                            item("empty_notes") {
                                TasksEmptyState(
                                    title = stringResource(R.string.empty_notes_title),
                                    subtitle = stringResource(R.string.empty_notes_subtitle)
                                )
                            }
                        } else if (notesGridEnabled) {
                            val selectionMode = selectedNoteIds.isNotEmpty()
                            items(state.notes.chunked(2), key = { "grid_row_${it.first().id}" }) { pair ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { note ->
                                        val isSelected = note.id in selectedNoteIds
                                        NoteCard(
                                            note = note,
                                            selected = isSelected,
                                            selectionMode = selectionMode,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                if (selectionMode) {
                                                    selectedNoteIds = if (isSelected) {
                                                        selectedNoteIds - note.id
                                                    } else {
                                                        selectedNoteIds + note.id
                                                    }
                                                } else if (note.isLocked) {
                                                    NoteBiometricHelper.authenticate(
                                                        context = context,
                                                        title = noteAuthTitle,
                                                        subtitle = noteAuthSubtitle,
                                                        onSuccess = { viewModel.openEditNote(note) },
                                                        onError = {}
                                                    )
                                                } else {
                                                    viewModel.openEditNote(note)
                                                }
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                selectedNoteIds = if (isSelected) {
                                                    selectedNoteIds - note.id
                                                } else {
                                                    selectedNoteIds + note.id
                                                }
                                            },
                                            onTogglePin = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.togglePinNote(note)
                                            }
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            val selectionMode = selectedNoteIds.isNotEmpty()
                            items(state.notes, key = { "note_${it.id}" }) { note ->
                                val isSelected = note.id in selectedNoteIds
                                SwipeableNoteCard(
                                    note = note,
                                    selectionMode = selectionMode,
                                    selected = isSelected,
                                    modifier = Modifier.animateItem(),
                                    onClick = {
                                        if (selectionMode) {
                                            selectedNoteIds = if (isSelected) {
                                                selectedNoteIds - note.id
                                            } else {
                                                selectedNoteIds + note.id
                                            }
                                        } else if (note.isLocked) {
                                            NoteBiometricHelper.authenticate(
                                                context = context,
                                                title = noteAuthTitle,
                                                subtitle = noteAuthSubtitle,
                                                onSuccess = { viewModel.openEditNote(note) },
                                                onError = {}
                                            )
                                        } else {
                                            viewModel.openEditNote(note)
                                        }
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        selectedNoteIds = if (isSelected) {
                                            selectedNoteIds - note.id
                                        } else {
                                            selectedNoteIds + note.id
                                        }
                                    },
                                    onTogglePin = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.togglePinNote(note)
                                    },
                                    onDelete = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.deleteNote(note)
                                        onShowMessage(msgNoteDeleted) { viewModel.restoreFromTrash(note) }
                                    }
                                )
                            }
                        }
                    }
                }

                if (completedForView.isNotEmpty()) {
                    item("collapsible_completed") {
                        CollapsibleCompletedSection(
                            tasks = completedForView,
                            subtasksByTaskId = state.subtasksByTaskId,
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
            val editingTask = state.editingTask
            TaskEditorBottomSheet(
                editingTask = editingTask,
                existingSubtasks = editingTask?.let { state.subtasksByTaskId[it.id].orEmpty() }.orEmpty(),
                defaultDueEpochDay = state.defaultDueEpochDayForNew,
                onDismiss = viewModel::dismissSheet,
                onSave = viewModel::saveTask,
                onDelete = { task -> viewModel.deleteTask(task) },
                onFocusTask = { task ->
                    viewModel.dismissSheet()
                    onFocusTask(task.id)
                },
                onConvertToNote = { task ->
                    viewModel.convertTaskToNote(task)
                    onShowMessage(msgConvertedToNote, null)
                }
            )
        }

        if (state.isSmartFilterSheetOpen) {
            SmartFilterEditorSheet(
                editingFilter = state.editingSmartFilter,
                onDismiss = viewModel::dismissSmartFilterEditor,
                onSave = { name, priorityLevel, tagFilter, dueWindow ->
                    viewModel.saveSmartFilter(name, priorityLevel, tagFilter, dueWindow, state.editingSmartFilter)
                    viewModel.dismissSmartFilterEditor()
                },
                onDelete = { filter ->
                    viewModel.deleteSmartFilter(filter)
                    viewModel.dismissSmartFilterEditor()
                }
            )
        }

        if (showNotesTrashSheet) {
            NotesTrashSheet(
                trashedNotes = state.trashedNotes,
                onDismiss = { showNotesTrashSheet = false },
                onRestore = { note ->
                    viewModel.restoreFromTrash(note)
                    onShowMessage(msgNoteRestored, null)
                },
                onDeleteForever = { note -> viewModel.permanentlyDeleteNote(note) },
                onEmptyTrash = {
                    viewModel.emptyNoteTrash()
                    showNotesTrashSheet = false
                }
            )
        }
    }
}

private class ReorderableTasksState(
    initialTasks: List<TaskEntity>,
    private val itemStepPx: Float,
    private val haptic: HapticFeedback,
    private val onCommitOrder: (List<Long>) -> Unit
) {
    var items by mutableStateOf(initialTasks)
    var draggedTaskId by mutableStateOf<Long?>(null)
    var dragOffsetY by mutableFloatStateOf(0f)

    fun onDragStart(taskId: Long) {
        draggedTaskId = taskId
        dragOffsetY = 0f
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun onDrag(deltaY: Float) {
        val currentId = draggedTaskId ?: return
        val currentIndex = items.indexOfFirst { it.id == currentId }
        if (currentIndex == -1) return
        dragOffsetY += deltaY
        val targetIndex = when {
            dragOffsetY > itemStepPx * 0.55f && currentIndex < items.lastIndex -> currentIndex + 1
            dragOffsetY < -itemStepPx * 0.55f && currentIndex > 0 -> currentIndex - 1
            else -> currentIndex
        }
        if (targetIndex != currentIndex) {
            items = TaskReorderHelper.moveItem(items, currentIndex, targetIndex)
            dragOffsetY -= (targetIndex - currentIndex) * itemStepPx
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun onDragEnd() {
        if (draggedTaskId != null) {
            val orderedIds = items.map { it.id }
            draggedTaskId = null
            dragOffsetY = 0f
            onCommitOrder(orderedIds)
        }
    }
}

@Composable
private fun rememberReorderableTasksState(
    tasks: List<TaskEntity>,
    itemStepPx: Float,
    haptic: HapticFeedback,
    onCommitOrder: (List<Long>) -> Unit
): ReorderableTasksState {
    val state = remember(itemStepPx, haptic, onCommitOrder) {
        ReorderableTasksState(tasks, itemStepPx, haptic, onCommitOrder)
    }
    LaunchedEffect(tasks) {
        if (state.draggedTaskId == null) {
            state.items = tasks
        }
    }
    return state
}

private fun LazyListScope.reorderableTaskItems(
    reorderState: ReorderableTasksState,
    subtasksByTaskId: Map<Long, List<SubtaskEntity>>,
    haptic: HapticFeedback,
    msgCompleted: String,
    msgPostponed: String,
    viewModel: TasksViewModel,
    onShowMessage: (String, (() -> Unit)?) -> Unit
) {
    items(reorderState.items, key = { it.id }) { task ->
        val isDragging = reorderState.draggedTaskId == task.id
        Box(
            modifier = Modifier
                .zIndex(if (isDragging) 1f else 0f)
                .graphicsLayer {
                    translationY = if (isDragging) reorderState.dragOffsetY else 0f
                    scaleX = if (isDragging) 1.02f else 1f
                    scaleY = if (isDragging) 1.02f else 1f
                }
                .then(if (!isDragging) Modifier.animateItem() else Modifier)
                .pointerInput(task.id) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { reorderState.onDragStart(task.id) },
                        onDragEnd = { reorderState.onDragEnd() },
                        onDragCancel = { reorderState.onDragEnd() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            reorderState.onDrag(dragAmount.y)
                        }
                    )
                }
        ) {
            SwipeableTaskCard(
                task = task,
                subtasks = subtasksByTaskId[task.id].orEmpty(),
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

@Composable
private fun CollapsibleCompletedSection(
    tasks: List<TaskEntity>,
    subtasksByTaskId: Map<Long, List<SubtaskEntity>>,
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
                color = TazkColors.SilverSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${tasks.size}",
                    color = TazkColors.SilverSecondary,
                    fontSize = 12.5.sp
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = TazkColors.SilverSecondary,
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
                        subtasks = subtasksByTaskId[task.id].orEmpty(),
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
    subtasks: List<SubtaskEntity> = emptyList(),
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
                    SwipeToDismissBoxValue.StartToEnd -> TazkColors.SuccessGreen.copy(alpha = 0.16f)
                    SwipeToDismissBoxValue.EndToStart -> TazkColors.PriorityMedium.copy(alpha = 0.16f)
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
                                tint = TazkColors.SuccessGreen
                            )
                            Text(
                                text = stringResource(R.string.action_swipe_complete),
                                color = TazkColors.SuccessGreen,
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
                                color = TazkColors.PriorityMedium,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Icon(
                                imageVector = Icons.Rounded.WbTwilight,
                                contentDescription = null,
                                tint = TazkColors.PriorityMedium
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
            subtasks = subtasks,
            onClick = onClick,
            onCheckClick = onComplete
        )
    }
}

@Composable
private fun TaskCardContent(
    task: TaskEntity,
    subtasks: List<SubtaskEntity> = emptyList(),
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
                    if (task.isCompleted) TazkColors.SilverPrimary.copy(alpha = 0.20f)
                    else Color.Transparent
                )
                .border(
                    width = 1.75.dp,
                    color = if (task.isCompleted) TazkColors.SilverSecondary else priorityColor,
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
                    tint = TazkColors.SilverPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                color = if (task.isCompleted) TazkColors.SilverSecondary else TazkColors.SilverPrimary,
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
            val taskTags = task.tagList()
            val hasNotes = task.notes.isNotBlank()
            val hasSubtasks = subtasks.isNotEmpty()
            if (dateLabel != null || hasSubtasks || hasNotes || taskTags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (dateLabel != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = if (isOverdue) TazkColors.PriorityHigh else TazkColors.SilverSecondary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = dateLabel,
                                color = if (isOverdue) TazkColors.PriorityHigh else TazkColors.SilverSecondary,
                                fontSize = 12.sp
                            )
                            if (task.recurrenceRule != TaskRecurrenceRule.NONE) {
                                Icon(
                                    imageVector = Icons.Rounded.Repeat,
                                    contentDescription = null,
                                    tint = TazkColors.SilverSecondary,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            if (task.isAlarm && !task.isCompleted) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = TazkColors.PriorityMedium,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                    if (hasSubtasks) {
                        val doneCount = subtasks.count { it.isCompleted }
                        val allDone = doneCount == subtasks.size
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Checklist,
                                contentDescription = null,
                                tint = if (allDone) TazkColors.SuccessGreen else TazkColors.SilverSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "$doneCount/${subtasks.size}",
                                color = if (allDone) TazkColors.SuccessGreen else TazkColors.SilverSecondary,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                    if (hasNotes) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = TazkColors.SilverSecondary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    val estPomos = task.estimatedPomodoros
                    if (estPomos != null && estPomos > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = if (task.completedPomodoros >= estPomos) TazkColors.SuccessGreen else TazkColors.SilverSecondary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${task.completedPomodoros}/$estPomos",
                                color = if (task.completedPomodoros >= estPomos) TazkColors.SuccessGreen else TazkColors.SilverSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                    taskTags.take(2).forEach { tag ->
                        Text(
                            text = "#$tag",
                            color = TazkColors.SilverSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                tint = TazkColors.SilverSecondary,
                modifier = Modifier.size(25.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            color = TazkColors.SilverPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            color = TazkColors.SilverSecondary,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun TaskEditorBottomSheet(
    editingTask: TaskEntity?,
    existingSubtasks: List<SubtaskEntity>,
    defaultDueEpochDay: Long?,
    onDismiss: () -> Unit,
    onSave: (String, String, TaskPriority, Long?, Int?, Int?, String, Int?, TaskRecurrenceRule, List<SubtaskDraft>, List<String>, Boolean) -> Unit,
    onDelete: (TaskEntity) -> Unit,
    onFocusTask: (TaskEntity) -> Unit,
    onConvertToNote: (TaskEntity) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val today = remember { LocalDate.now().toEpochDay() }
    val todayLabel = stringResource(R.string.date_today)
    val tomorrowLabel = stringResource(R.string.date_tomorrow)

    var title by remember(editingTask) { mutableStateOf(editingTask?.title ?: "") }
    var notes by remember(editingTask) { mutableStateOf(editingTask?.notes ?: "") }
    var priority by remember(editingTask) {
        mutableStateOf(editingTask?.priority ?: TaskPriority.NONE)
    }
    var dueEpochDay by remember(editingTask, defaultDueEpochDay) {
        mutableStateOf(editingTask?.dueDateEpochDay ?: if (editingTask == null) defaultDueEpochDay else null)
    }
    var dueTimeMinutes by remember(editingTask) { mutableStateOf(editingTask?.dueTimeMinutes) }
    var durationMinutes by remember(editingTask) { mutableStateOf(editingTask?.durationMinutes) }
    var reminderOffsets by remember(editingTask) {
        mutableStateOf(TaskReminderOffsets.parse(editingTask?.reminderOffsetsMinutes.orEmpty()).toSet())
    }
    var estimatedPomodoros by remember(editingTask) { mutableStateOf(editingTask?.estimatedPomodoros) }
    var recurrenceRule by remember(editingTask) {
        mutableStateOf(editingTask?.recurrenceRule ?: TaskRecurrenceRule.NONE)
    }
    var isAlarm by remember(editingTask) {
        mutableStateOf(editingTask?.isAlarm ?: false)
    }
    val initialTags = remember(editingTask) { editingTask?.tagList().orEmpty() }
    val tagList = remember(editingTask) {
        mutableStateListOf<String>().apply { addAll(initialTags) }
    }
    val initialSubtasks = remember(editingTask, existingSubtasks) {
        existingSubtasks.map { SubtaskDraft(title = it.title, isCompleted = it.isCompleted) }
    }
    val subtaskDrafts = remember(editingTask, existingSubtasks) {
        mutableStateListOf<SubtaskDraft>().apply { addAll(initialSubtasks) }
    }
    var newSubtaskTitle by remember(editingTask) { mutableStateOf("") }
    var showDatePicker by remember(editingTask) { mutableStateOf(false) }
    var showPriorityBar by remember(editingTask) { mutableStateOf(false) }
    var handled by remember(editingTask) { mutableStateOf(false) }

    val parsedNlp = remember(title, editingTask) {
        if (editingTask == null) TaskNaturalLanguageParser.parse(title)
        else ParsedTaskInput(cleanedTitle = title)
    }
    val effectiveDueEpochDay = if (editingTask == null) {
        parsedNlp.dueDateEpochDay ?: dueEpochDay
    } else dueEpochDay
    val effectiveDueTimeMinutes = if (editingTask == null) {
        parsedNlp.dueTimeMinutes ?: dueTimeMinutes
    } else dueTimeMinutes
    val effectiveDurationMinutes = if (editingTask == null) {
        parsedNlp.durationMinutes ?: durationMinutes
    } else durationMinutes
    val effectivePriority = if (editingTask == null && priority == TaskPriority.NONE) {
        parsedNlp.priority ?: TaskPriority.NONE
    } else priority
    val effectiveTags = (tagList.toList() + parsedNlp.tags).distinct()

    fun effectiveSubtasks(): List<SubtaskDraft> {
        val pending = newSubtaskTitle.trim().takeIf { it.isNotEmpty() }?.let { SubtaskDraft(title = it) }
        return if (pending != null) subtaskDrafts.toList() + pending else subtaskDrafts.toList()
    }

    fun submitIfValid() {
        val finalTitle = if (editingTask == null) parsedNlp.cleanedTitle else title.trim()
        if (finalTitle.isBlank()) return
        handled = true
        keyboardController?.hide()
        onSave(
            finalTitle,
            notes,
            effectivePriority,
            effectiveDueEpochDay,
            effectiveDueTimeMinutes,
            effectiveDurationMinutes,
            TaskReminderOffsets.format(reminderOffsets),
            estimatedPomodoros,
            recurrenceRule,
            effectiveSubtasks(),
            effectiveTags,
            isAlarm
        )
    }

    fun handleDismiss() {
        if (handled) {
            keyboardController?.hide()
            onDismiss()
            return
        }
        val finalSubtasks = effectiveSubtasks()
        val hasChanged = editingTask == null ||
            title.trim() != editingTask.title ||
            notes.trim() != editingTask.notes ||
            priority != editingTask.priority ||
            dueEpochDay != editingTask.dueDateEpochDay ||
            dueTimeMinutes != editingTask.dueTimeMinutes ||
            durationMinutes != editingTask.durationMinutes ||
            estimatedPomodoros != editingTask.estimatedPomodoros ||
            TaskReminderOffsets.format(reminderOffsets) != TaskReminderOffsets.format(
                TaskReminderOffsets.parse(editingTask.reminderOffsetsMinutes)
            ) ||
            recurrenceRule != editingTask.recurrenceRule ||
            isAlarm != editingTask.isAlarm ||
            effectiveTags != initialTags ||
            finalSubtasks != initialSubtasks
        val finalTitle = if (editingTask == null) parsedNlp.cleanedTitle else title.trim()
        if (hasChanged && finalTitle.isNotBlank()) {
            submitIfValid()
        } else {
            keyboardController?.hide()
            onDismiss()
        }
    }

    val focusRequester = remember { FocusRequester() }

    FastBottomSheet(onDismissRequest = ::handleDismiss) {
        LaunchedEffect(editingTask) {
            if (editingTask == null) {
                withFrameNanos {}
                runCatching { focusRequester.requestFocus() }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.task_title_placeholder),
                        color = TazkColors.SilverMuted,
                        fontSize = 16.sp
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { submitIfValid() }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TazkColors.SilverPrimary,
                    unfocusedTextColor = TazkColors.SilverPrimary,
                    cursorColor = TazkColors.SilverPrimary,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.task_notes_placeholder),
                        color = TazkColors.SilverMuted,
                        fontSize = 13.5.sp
                    )
                },
                minLines = 1,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TazkColors.SilverPrimary,
                    unfocusedTextColor = TazkColors.SilverSecondary,
                    cursorColor = TazkColors.SilverPrimary,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Inline subtasks checklist
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (subtaskDrafts.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.task_subtasks_label),
                        color = TazkColors.SilverSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                    )
                    subtaskDrafts.forEachIndexed { idx, draft ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .obsidianCard(shape = RoundedCornerShape(12.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    subtaskDrafts[idx] = draft.copy(isCompleted = !draft.isCompleted)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (draft.isCompleted) TazkColors.SilverPrimary.copy(alpha = 0.22f)
                                        else Color.Transparent
                                    )
                                    .border(
                                        1.4.dp,
                                        if (draft.isCompleted) TazkColors.SilverPrimary else TazkColors.SilverSecondary,
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (draft.isCompleted) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = TazkColors.SilverPrimary,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = draft.title,
                                color = if (draft.isCompleted) TazkColors.SilverSecondary else TazkColors.SilverPrimary,
                                fontSize = 13.5.sp,
                                textDecoration = if (draft.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { subtaskDrafts.removeAt(idx) },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = TazkColors.SilverSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                fun appendSubtask() {
                    val cleaned = newSubtaskTitle.trim()
                    if (cleaned.isNotEmpty()) {
                        subtaskDrafts.add(SubtaskDraft(title = cleaned))
                        newSubtaskTitle = ""
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newSubtaskTitle,
                        onValueChange = { newSubtaskTitle = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.task_subtask_placeholder),
                                color = TazkColors.SilverMuted,
                                fontSize = 13.sp
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { appendSubtask() }),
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
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .obsidianCard(
                                shape = CircleShape,
                                active = newSubtaskTitle.isNotBlank(),
                                elevated = newSubtaskTitle.isNotBlank()
                            )
                            .clickable(enabled = newSubtaskTitle.isNotBlank()) { appendSubtask() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = if (newSubtaskTitle.isNotBlank()) TazkColors.SilverPrimary else TazkColors.SilverMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Active metadata chips (including NLP-detected schedule/priority/tags)
            val scheduleBadge = formatTaskSchedule(
                epochDay = effectiveDueEpochDay,
                timeMinutes = effectiveDueTimeMinutes,
                durationMinutes = effectiveDurationMinutes,
                todayEpochDay = today,
                todayLabel = todayLabel,
                tomorrowLabel = tomorrowLabel
            )
            if (scheduleBadge != null || recurrenceRule != TaskRecurrenceRule.NONE || effectivePriority != TaskPriority.NONE || effectiveTags.isNotEmpty()) {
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
                    if (effectivePriority != TaskPriority.NONE) {
                        ObsidianFilterChip(
                            label = when (effectivePriority) {
                                TaskPriority.HIGH -> stringResource(R.string.priority_high)
                                TaskPriority.MEDIUM -> stringResource(R.string.priority_medium)
                                TaskPriority.LOW -> stringResource(R.string.priority_low)
                                TaskPriority.NONE -> ""
                            },
                            selected = true,
                            icon = Icons.Rounded.Flag,
                            tint = priorityColor(effectivePriority),
                            onClick = { showPriorityBar = !showPriorityBar }
                        )
                    }
                    effectiveTags.forEach { tag ->
                        Row(
                            modifier = Modifier
                                .height(34.dp)
                                .obsidianCard(shape = RoundedCornerShape(17.dp), active = true, elevated = true)
                                .clickable { tagList.remove(tag) }
                                .padding(horizontal = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "#$tag",
                                color = TazkColors.SilverPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            if (tag in tagList) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = TazkColors.SilverSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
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

            AnimatedVisibility(visible = effectiveDueTimeMinutes != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.task_duration_label),
                            color = TazkColors.SilverSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(end = 2.dp)
                        )
                        listOf(
                            15 to "15m",
                            30 to "30m",
                            45 to "45m",
                            60 to "1h",
                            90 to "1h30",
                            120 to "2h"
                        ).forEach { (mins, label) ->
                            val selected = effectiveDurationMinutes == mins
                            ObsidianFilterChip(
                                label = label,
                                selected = selected,
                                icon = Icons.Rounded.Schedule,
                                onClick = {
                                    durationMinutes = if (durationMinutes == mins) null else mins
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.task_reminders_label),
                            color = TazkColors.SilverSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(end = 2.dp)
                        )
                        listOf(
                            0 to R.string.reminder_at_time,
                            15 to R.string.reminder_15m_before,
                            60 to R.string.reminder_1h_before,
                            1440 to R.string.reminder_1d_before
                        ).forEach { (offset, labelRes) ->
                            val selected = offset in reminderOffsets
                            ObsidianFilterChip(
                                label = stringResource(labelRes),
                                selected = selected,
                                icon = Icons.Rounded.NotificationsNone,
                                onClick = {
                                    reminderOffsets = if (selected) {
                                        reminderOffsets - offset
                                    } else {
                                        reminderOffsets + offset
                                    }
                                }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.task_pomodoro_goal_label),
                    color = TazkColors.SilverSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(end = 2.dp)
                )
                listOf(1, 2, 3, 4, 6, 8).forEach { target ->
                    ObsidianFilterChip(
                        label = "$target",
                        selected = estimatedPomodoros == target,
                        icon = Icons.Rounded.Timer,
                        onClick = {
                            estimatedPomodoros = if (estimatedPomodoros == target) null else target
                        }
                    )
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
                            tint = if (dueEpochDay != null) TazkColors.SilverPrimary else TazkColors.SilverSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(onClick = { showPriorityBar = !showPriorityBar }) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = stringResource(R.string.priority_label),
                            tint = if (priority != TaskPriority.NONE) priorityColor(priority) else TazkColors.SilverSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (effectiveDueEpochDay != null && effectiveDueTimeMinutes != null) {
                                isAlarm = !isAlarm
                            } else {
                                showDatePicker = true
                            }
                        }
                    ) {
                        val alarmReady = isAlarm && effectiveDueEpochDay != null && effectiveDueTimeMinutes != null
                        Icon(
                            imageVector = if (alarmReady) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                            contentDescription = stringResource(R.string.cd_task_alarm),
                            tint = if (alarmReady) TazkColors.PriorityHigh else TazkColors.SilverSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    if (editingTask != null && !editingTask.isCompleted) {
                        IconButton(
                            onClick = {
                                handled = true
                                onFocusTask(editingTask)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.action_focus_on_task),
                                tint = TazkColors.SilverPrimary,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    }
                    if (editingTask != null) {
                        IconButton(
                            onClick = {
                                handled = true
                                onConvertToNote(editingTask)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = stringResource(R.string.task_convert_to_note),
                                tint = TazkColors.SilverSecondary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                handled = true
                                onDelete(editingTask)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = TazkColors.PriorityHigh,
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
                            if (canSave) TazkColors.SilverPrimary
                            else TazkColors.ObsidianElevated
                        )
                        .clickable(enabled = canSave) { submitIfValid() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = stringResource(R.string.action_save),
                        tint = if (canSave) TazkColors.AmoledBlack else TazkColors.SilverMuted,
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
    tint: Color = TazkColors.SilverPrimary,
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
            tint = if (selected) tint else TazkColors.SilverSecondary,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            color = if (selected) TazkColors.SilverPrimary else TazkColors.SilverSecondary,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

private fun priorityColor(priority: TaskPriority): Color = when (priority) {
    TaskPriority.HIGH -> TazkColors.PriorityHigh
    TaskPriority.MEDIUM -> TazkColors.PriorityMedium
    TaskPriority.LOW -> TazkColors.PriorityLow
    TaskPriority.NONE -> TazkColors.SilverSecondary
}

private fun formatMinutes(totalMinutes: Int): String {
    val h = totalMinutes / 60
    val m = totalMinutes % 60
    return String.format(Locale.getDefault(), "%02d:%02d", h, m)
}

private fun formatTaskSchedule(
    epochDay: Long?,
    timeMinutes: Int?,
    durationMinutes: Int? = null,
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
    if (timeMinutes == null) return dayPart
    val timeRange = if (durationMinutes != null && durationMinutes > 0) {
        val endMinutes = (timeMinutes + durationMinutes) % 1440
        "${formatMinutes(timeMinutes)} – ${formatMinutes(endMinutes)}"
    } else {
        formatMinutes(timeMinutes)
    }
    return "$dayPart • $timeRange"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SmartFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(30.dp)
            .obsidianCard(shape = RoundedCornerShape(15.dp), active = selected, elevated = selected)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.FilterList,
            contentDescription = null,
            tint = if (selected) TazkColors.SilverPrimary else TazkColors.SilverSecondary,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            color = if (selected) TazkColors.SilverPrimary else TazkColors.SilverSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun SmartFilterAddPill(
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(30.dp)
            .obsidianCard(shape = RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            tint = TazkColors.SilverSecondary,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            color = TazkColors.SilverSecondary,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun SmartFilterEditorSheet(
    editingFilter: SmartFilterEntity?,
    onDismiss: () -> Unit,
    onSave: (String, Int?, String, SmartFilterDueWindow) -> Unit,
    onDelete: (SmartFilterEntity) -> Unit
) {
    var name by remember(editingFilter) { mutableStateOf(editingFilter?.name ?: "") }
    var priorityLevel by remember(editingFilter) { mutableStateOf(editingFilter?.priorityLevel) }
    var tagInput by remember(editingFilter) { mutableStateOf(editingFilter?.tagFilter ?: "") }
    var dueWindow by remember(editingFilter) {
        mutableStateOf(editingFilter?.dueWindow ?: SmartFilterDueWindow.ANY)
    }

    FastBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.smart_filter_title_new),
                color = TazkColors.SilverPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.smart_filter_name_placeholder),
                        color = TazkColors.SilverMuted,
                        fontSize = 14.sp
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
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = tagInput,
                onValueChange = { tagInput = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.smart_filter_tag_placeholder),
                        color = TazkColors.SilverMuted,
                        fontSize = 13.5.sp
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
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    null to stringResource(R.string.priority_none),
                    TaskPriority.HIGH.level to stringResource(R.string.priority_high),
                    TaskPriority.MEDIUM.level to stringResource(R.string.priority_medium),
                    TaskPriority.LOW.level to stringResource(R.string.priority_low)
                ).forEach { (level, label) ->
                    ObsidianFilterChip(
                        label = label,
                        selected = priorityLevel == level,
                        icon = Icons.Rounded.Flag,
                        tint = if (level != null) priorityColor(TaskPriority.fromLevel(level)) else TazkColors.SilverSecondary,
                        onClick = { priorityLevel = if (priorityLevel == level) null else level }
                    )
                }
            }

            Text(
                text = stringResource(R.string.smart_filter_window_label),
                color = TazkColors.SilverSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    SmartFilterDueWindow.ANY to R.string.smart_filter_window_any,
                    SmartFilterDueWindow.TODAY to R.string.smart_filter_window_today,
                    SmartFilterDueWindow.NEXT_7_DAYS to R.string.smart_filter_window_7d,
                    SmartFilterDueWindow.OVERDUE to R.string.smart_filter_window_overdue
                ).forEach { (w, labelRes) ->
                    ObsidianFilterChip(
                        label = stringResource(labelRes),
                        selected = dueWindow == w,
                        icon = Icons.Rounded.CalendarMonth,
                        onClick = { dueWindow = w }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (editingFilter != null) {
                    IconButton(onClick = { onDelete(editingFilter) }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = TazkColors.PriorityHigh
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }
                val canSave = name.isNotBlank()
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (canSave) TazkColors.SilverPrimary else TazkColors.ObsidianElevated)
                        .clickable(enabled = canSave) {
                            onSave(name, priorityLevel, tagInput, dueWindow)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.action_save),
                        tint = if (canSave) TazkColors.AmoledBlack else TazkColors.SilverMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TagFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(30.dp)
            .obsidianCard(shape = RoundedCornerShape(15.dp), active = selected, elevated = selected)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) TazkColors.SilverPrimary else TazkColors.SilverSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun EisenhowerMatrixGrid(
    tasks: List<TaskEntity>,
    todayEpochDay: Long,
    onTaskClick: (TaskEntity) -> Unit,
    onCompleteTask: (TaskEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val grouped = remember(tasks, todayEpochDay) {
        tasks.groupBy { EisenhowerClassifier.classify(it, todayEpochDay) }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MatrixQuadrantCard(
                title = stringResource(R.string.matrix_q1_title),
                accentColor = TazkColors.PriorityHigh,
                tasks = grouped[EisenhowerQuadrant.DO_FIRST].orEmpty(),
                onTaskClick = onTaskClick,
                onCompleteTask = onCompleteTask,
                modifier = Modifier.weight(1f).fillMaxSize()
            )
            MatrixQuadrantCard(
                title = stringResource(R.string.matrix_q2_title),
                accentColor = TazkColors.PriorityLow,
                tasks = grouped[EisenhowerQuadrant.SCHEDULE].orEmpty(),
                onTaskClick = onTaskClick,
                onCompleteTask = onCompleteTask,
                modifier = Modifier.weight(1f).fillMaxSize()
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MatrixQuadrantCard(
                title = stringResource(R.string.matrix_q3_title),
                accentColor = TazkColors.PriorityMedium,
                tasks = grouped[EisenhowerQuadrant.DELEGATE].orEmpty(),
                onTaskClick = onTaskClick,
                onCompleteTask = onCompleteTask,
                modifier = Modifier.weight(1f).fillMaxSize()
            )
            MatrixQuadrantCard(
                title = stringResource(R.string.matrix_q4_title),
                accentColor = TazkColors.SilverSecondary,
                tasks = grouped[EisenhowerQuadrant.ELIMINATE].orEmpty(),
                onTaskClick = onTaskClick,
                onCompleteTask = onCompleteTask,
                modifier = Modifier.weight(1f).fillMaxSize()
            )
        }
    }
}

@Composable
private fun MatrixQuadrantCard(
    title: String,
    accentColor: Color,
    tasks: List<TaskEntity>,
    onTaskClick: (TaskEntity) -> Unit,
    onCompleteTask: (TaskEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .obsidianCard(shape = RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = title,
                    color = TazkColors.SilverPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${tasks.size}",
                color = TazkColors.SilverSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            )
        }

        if (tasks.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.matrix_empty_quadrant),
                    color = TazkColors.SilverMuted,
                    fontSize = 12.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(tasks, key = { "matrix_${it.id}" }) { task ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(TazkColors.ObsidianElevated.copy(alpha = 0.65f))
                            .clickable { onTaskClick(task) }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .border(1.3.dp, accentColor, CircleShape)
                                .clickable { onCompleteTask(task) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = task.title,
                            color = TazkColors.SilverPrimary,
                            fontSize = 12.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
