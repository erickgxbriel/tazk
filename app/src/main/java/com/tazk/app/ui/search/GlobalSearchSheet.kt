package com.tazk.app.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tazk.app.R
import com.tazk.app.data.TazkRepository
import com.tazk.app.data.local.FocusMode
import com.tazk.app.data.local.NoteEntity
import com.tazk.app.data.local.TaskEntity
import com.tazk.app.domain.GlobalSearchFilter
import com.tazk.app.domain.MarkdownParser
import com.tazk.app.ui.components.FastBottomSheet
import com.tazk.app.ui.components.obsidianCard
import com.tazk.app.ui.theme.TazkColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun GlobalSearchSheet(
    repository: TazkRepository,
    onSelectTask: (TaskEntity) -> Unit,
    onSelectNote: (NoteEntity) -> Unit,
    onSelectHabit: () -> Unit,
    onSelectFocus: () -> Unit,
    onCreateSmartFilter: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    val tasks by repository.observeAllTasks().collectAsState(initial = emptyList())
    val subtasks by repository.observeAllSubtasks().collectAsState(initial = emptyList())
    val notes by repository.observeNotes().collectAsState(initial = emptyList())
    val habits by repository.observeHabits().collectAsState(initial = emptyList())
    val sessions by repository.observeAllFocusSessions().collectAsState(initial = emptyList())

    val subtasksByTaskId = remember(subtasks) { subtasks.groupBy { it.taskId } }
    val result = remember(query, tasks, subtasksByTaskId, notes, habits, sessions) {
        GlobalSearchFilter.search(
            query = query,
            tasks = tasks,
            subtasksByTaskId = subtasksByTaskId,
            habits = habits,
            sessions = sessions,
            notes = notes
        )
    }

    FastBottomSheet(onDismissRequest = onDismiss) { dismiss ->
        LaunchedEffect(Unit) {
            withFrameNanos {}
            runCatching { focusRequester.requestFocus() }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 340.dp, max = 580.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.search_title),
                    color = TazkColors.SilverPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .obsidianCard(shape = RoundedCornerShape(14.dp), elevated = true)
                            .clickable {
                                dismiss()
                                onCreateSmartFilter()
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterList,
                            contentDescription = null,
                            tint = TazkColors.SilverPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.smart_filter_add),
                            color = TazkColors.SilverPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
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
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_placeholder),
                        color = TazkColors.SilverMuted,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = TazkColors.SilverSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = TazkColors.SilverSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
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
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )

            when {
                query.isBlank() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.search_hint),
                            color = TazkColors.SilverSecondary,
                            fontSize = 13.5.sp
                        )
                    }
                }

                result.isEmpty -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.search_empty),
                            color = TazkColors.SilverSecondary,
                            fontSize = 13.5.sp
                        )
                    }
                }

                else -> {
                    val dateFormatter = remember {
                        DateTimeFormatter.ofPattern("d MMM • HH:mm", Locale.getDefault())
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (result.tasks.isNotEmpty()) {
                            item("hdr_tasks") {
                                SearchSectionLabel(stringResource(R.string.search_section_tasks))
                            }
                            items(result.tasks, key = { "task_${it.id}" }) { task ->
                                val taskSubtasks = subtasksByTaskId[task.id].orEmpty()
                                val subtitle = when {
                                    taskSubtasks.isNotEmpty() ->
                                        "${taskSubtasks.count { it.isCompleted }}/${taskSubtasks.size}"
                                    task.notes.isNotBlank() -> task.notes
                                    else -> null
                                }
                                SearchResultRow(
                                    icon = Icons.Rounded.CheckCircleOutline,
                                    title = task.title,
                                    subtitle = subtitle,
                                    strikethrough = task.isCompleted,
                                    onClick = { onSelectTask(task) }
                                )
                            }
                        }

                        if (result.notes.isNotEmpty()) {
                            item("hdr_notes") {
                                Spacer(modifier = Modifier.height(4.dp))
                                SearchSectionLabel(stringResource(R.string.search_section_notes))
                            }
                            items(result.notes, key = { "note_${it.id}" }) { note ->
                                SearchResultRow(
                                    icon = Icons.Rounded.Description,
                                    title = note.title,
                                    subtitle = MarkdownParser.previewSnippet(note.content).takeIf { it.isNotBlank() },
                                    strikethrough = false,
                                    onClick = { onSelectNote(note) }
                                )
                            }
                        }

                        if (result.habits.isNotEmpty()) {
                            item("hdr_habits") {
                                Spacer(modifier = Modifier.height(4.dp))
                                SearchSectionLabel(stringResource(R.string.search_section_habits))
                            }
                            items(result.habits, key = { "habit_${it.id}" }) { habit ->
                                SearchResultRow(
                                    icon = Icons.Rounded.Loop,
                                    title = habit.name,
                                    subtitle = null,
                                    strikethrough = false,
                                    onClick = onSelectHabit
                                )
                            }
                        }

                        if (result.sessions.isNotEmpty()) {
                            item("hdr_sessions") {
                                Spacer(modifier = Modifier.height(4.dp))
                                SearchSectionLabel(stringResource(R.string.search_section_focus))
                            }
                            items(result.sessions, key = { "session_${it.session.id}" }) { match ->
                                val mins = (match.session.netFocusSeconds / 60).coerceAtLeast(1)
                                val modeName = stringResource(
                                    if (match.session.mode == FocusMode.POMODORO) {
                                        R.string.focus_mode_pomodoro
                                    } else {
                                        R.string.focus_mode_stopwatch
                                    }
                                )
                                val dateStr = Instant.ofEpochMilli(match.session.startedAtMillis)
                                    .atZone(ZoneId.systemDefault())
                                    .format(dateFormatter)
                                SearchResultRow(
                                    icon = Icons.Rounded.Timer,
                                    title = match.taskTitle ?: modeName,
                                    subtitle = "$modeName • ${mins} min • $dateStr",
                                    strikethrough = false,
                                    onClick = onSelectFocus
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
private fun SearchSectionLabel(title: String) {
    Text(
        text = title,
        color = TazkColors.SilverSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
    )
}

@Composable
private fun SearchResultRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    strikethrough: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .obsidianCard(shape = RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = TazkColors.SilverSecondary,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (strikethrough) TazkColors.SilverSecondary else TazkColors.SilverPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                textDecoration = if (strikethrough) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = TazkColors.SilverSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
