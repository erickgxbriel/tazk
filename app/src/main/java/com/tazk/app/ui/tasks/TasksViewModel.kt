package com.tazk.app.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tazk.app.data.TazkRepository
import com.tazk.app.data.local.NoteEntity
import com.tazk.app.data.local.SmartFilterDueWindow
import com.tazk.app.data.local.SmartFilterEntity
import com.tazk.app.data.local.SubtaskEntity
import com.tazk.app.data.local.TaskEntity
import com.tazk.app.data.local.TaskPriority
import com.tazk.app.data.local.TaskRecurrenceRule
import com.tazk.app.domain.MarkdownParser
import com.tazk.app.domain.SmartFilterEvaluator
import com.tazk.app.domain.TaskRecurrenceCalculator
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TaskFilter {
    INBOX,
    TODAY,
    MATRIX,
    NOTES
}

data class SubtaskDraft(
    val title: String,
    val isCompleted: Boolean = false
)

data class TasksUiState(
    val selectedFilter: TaskFilter = TaskFilter.INBOX,
    val selectedTag: String? = null,
    val availableTags: List<String> = emptyList(),
    val smartFilters: List<SmartFilterEntity> = emptyList(),
    val selectedSmartFilterId: Long? = null,
    val inboxTasks: List<TaskEntity> = emptyList(),
    val overdueTasks: List<TaskEntity> = emptyList(),
    val todayTasks: List<TaskEntity> = emptyList(),
    val allActiveTasks: List<TaskEntity> = emptyList(),
    val completedTasks: List<TaskEntity> = emptyList(),
    val subtasksByTaskId: Map<Long, List<SubtaskEntity>> = emptyMap(),
    val notes: List<NoteEntity> = emptyList(),
    val trashedNotes: List<NoteEntity> = emptyList(),
    val isSheetOpen: Boolean = false,
    val editingTask: TaskEntity? = null,
    val defaultDueEpochDayForNew: Long? = null,
    val isNoteSheetOpen: Boolean = false,
    val editingNote: NoteEntity? = null,
    val isSmartFilterSheetOpen: Boolean = false,
    val editingSmartFilter: SmartFilterEntity? = null
)

class TasksViewModel(
    private val repository: TazkRepository,
    private val reminderScheduler: TaskReminderScheduler
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(TaskFilter.INBOX)
    private val selectedTag = MutableStateFlow<String?>(null)
    private val selectedSmartFilterId = MutableStateFlow<Long?>(null)
    private val sheetState = MutableStateFlow<Pair<Boolean, TaskEntity?>>(false to null)
    private val noteSheetState = MutableStateFlow<Pair<Boolean, NoteEntity?>>(false to null)
    private val smartFilterSheetState = MutableStateFlow<Pair<Boolean, SmartFilterEntity?>>(false to null)
    private val customDefaultDueEpochDay = MutableStateFlow<Long?>(null)
    private val todayEpochDay: Long
        get() = LocalDate.now().toEpochDay()

    init {
        viewModelScope.launch {
            repository.purgeExpiredNoteTrash()
        }
    }

    val uiState: StateFlow<TasksUiState> = combine(
        combine(selectedFilter, selectedTag, selectedSmartFilterId) { filter, tag, smartId ->
            Triple(filter, tag, smartId)
        },
        repository.observeInboxTasks(),
        repository.observeTodayAndOverdueTasks(todayEpochDay),
        combine(
            repository.observeAllActiveTasks(),
            repository.observeCompletedTasks(),
            repository.observeAllSubtasks(),
            repository.observeNotes(),
            repository.observeTrashedNotes(),
            repository.observeSmartFilters()
        ) { flows ->
            flows.toList()
        },
        combine(sheetState, noteSheetState, smartFilterSheetState, customDefaultDueEpochDay) { sheet, noteSheet, sfSheet, customDue ->
            listOf(sheet, noteSheet, sfSheet, customDue)
        }
    ) { (filter, activeTag, activeSmartId), inbox, todayAndOverdue, combinedLists, uiSheetState ->
        @Suppress("UNCHECKED_CAST")
        val allActive = combinedLists[0] as List<TaskEntity>
        @Suppress("UNCHECKED_CAST")
        val completed = combinedLists[1] as List<TaskEntity>
        @Suppress("UNCHECKED_CAST")
        val allSubtasks = combinedLists[2] as List<SubtaskEntity>
        @Suppress("UNCHECKED_CAST")
        val allNotes = combinedLists[3] as List<NoteEntity>
        @Suppress("UNCHECKED_CAST")
        val trashedNotes = combinedLists[4] as List<NoteEntity>
        @Suppress("UNCHECKED_CAST")
        val smartFilters = combinedLists[5] as List<SmartFilterEntity>
        val sheetPair = uiSheetState[0] as Pair<*, *>
        val isOpen = sheetPair.first as Boolean
        val editing = sheetPair.second as TaskEntity?
        val noteSheetPair = uiSheetState[1] as Pair<*, *>
        val isNoteOpen = noteSheetPair.first as Boolean
        val editingNote = noteSheetPair.second as NoteEntity?
        val smartFilterPair = uiSheetState[2] as Pair<*, *>
        val isSmartFilterOpen = smartFilterPair.first as Boolean
        val editingSmartFilter = smartFilterPair.second as SmartFilterEntity?
        val customDue = uiSheetState[3] as Long?
        val today = todayEpochDay
        val availableTags = if (filter == TaskFilter.NOTES) {
            allNotes.flatMap { it.tagList() }.distinct().sorted()
        } else {
            allActive.flatMap { it.tagList() }.distinct().sorted()
        }
        val effectiveTag = activeTag?.takeIf { it in availableTags }
        val activeSmartFilter = smartFilters.firstOrNull { it.id == activeSmartId }
        fun List<TaskEntity>.filterByTag(): List<TaskEntity> =
            if (effectiveTag == null) this else filter { effectiveTag in it.tagList() }

        val filteredInbox = if (activeSmartFilter != null) {
            SmartFilterEvaluator.filterTasks(allActive.filterByTag(), activeSmartFilter, today)
        } else {
            inbox.filterByTag()
        }
        val filteredTodayAndOverdue = if (activeSmartFilter != null) {
            SmartFilterEvaluator.filterTasks(allActive.filterByTag(), activeSmartFilter, today)
        } else {
            todayAndOverdue.filterByTag()
        }
        val overdue = filteredTodayAndOverdue.filter { (it.dueDateEpochDay ?: today) < today }
        val todayOnly = if (activeSmartFilter != null) {
            filteredTodayAndOverdue.filter { (it.dueDateEpochDay ?: today) >= today }
        } else {
            filteredTodayAndOverdue.filter { it.dueDateEpochDay == today }
        }
        val filteredNotes = if (effectiveTag == null) allNotes else allNotes.filter { effectiveTag in it.tagList() }

        TasksUiState(
            selectedFilter = filter,
            selectedTag = effectiveTag,
            availableTags = availableTags,
            smartFilters = smartFilters,
            selectedSmartFilterId = activeSmartFilter?.id,
            inboxTasks = filteredInbox,
            overdueTasks = overdue,
            todayTasks = todayOnly,
            allActiveTasks = allActive.filterByTag().let { list ->
                if (activeSmartFilter != null) SmartFilterEvaluator.filterTasks(list, activeSmartFilter, today) else list
            },
            completedTasks = completed,
            subtasksByTaskId = allSubtasks.groupBy { it.taskId },
            notes = filteredNotes,
            trashedNotes = trashedNotes,
            isSheetOpen = isOpen,
            editingTask = editing,
            defaultDueEpochDayForNew = customDue ?: if (filter == TaskFilter.TODAY) today else null,
            isNoteSheetOpen = isNoteOpen,
            editingNote = editingNote,
            isSmartFilterSheetOpen = isSmartFilterOpen,
            editingSmartFilter = editingSmartFilter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TasksUiState()
    )

    fun selectFilter(filter: TaskFilter) {
        selectedFilter.value = filter
    }

    fun selectTag(tag: String?) {
        selectedTag.value = if (tag == null || selectedTag.value == tag) null else tag
    }

    fun selectSmartFilter(filterId: Long?) {
        selectedSmartFilterId.value = if (filterId == null || selectedSmartFilterId.value == filterId) null else filterId
    }

    fun openSmartFilterEditor(filter: SmartFilterEntity? = null) {
        smartFilterSheetState.value = true to filter
    }

    fun dismissSmartFilterEditor() {
        smartFilterSheetState.value = false to null
    }

    fun saveSmartFilter(
        name: String,
        priorityLevel: Int?,
        tagFilter: String,
        dueWindow: SmartFilterDueWindow,
        editing: SmartFilterEntity? = null
    ) {
        val cleanedName = name.trim()
        if (cleanedName.isEmpty()) return
        val cleanedTag = tagFilter.trim().removePrefix("#").lowercase()
        viewModelScope.launch {
            val entity = editing?.copy(
                name = cleanedName,
                priorityLevel = priorityLevel,
                tagFilter = cleanedTag,
                dueWindow = dueWindow
            ) ?: SmartFilterEntity(
                name = cleanedName,
                priorityLevel = priorityLevel,
                tagFilter = cleanedTag,
                dueWindow = dueWindow
            )
            val savedId = repository.saveSmartFilter(entity)
            if (savedId > 0L) selectedSmartFilterId.value = savedId
        }
    }

    fun deleteSmartFilter(filter: SmartFilterEntity) {
        viewModelScope.launch {
            repository.deleteSmartFilter(filter)
            if (selectedSmartFilterId.value == filter.id) {
                selectedSmartFilterId.value = null
            }
        }
    }

    fun openQuickAdd(defaultDueEpochDay: Long? = null) {
        customDefaultDueEpochDay.value = defaultDueEpochDay
        sheetState.value = true to null
    }

    fun openEdit(task: TaskEntity) {
        customDefaultDueEpochDay.value = null
        sheetState.value = true to task
    }

    fun dismissSheet() {
        customDefaultDueEpochDay.value = null
        sheetState.value = false to null
    }

    fun saveTask(
        title: String,
        notes: String = "",
        priority: TaskPriority,
        dueDateEpochDay: Long?,
        dueTimeMinutes: Int?,
        durationMinutes: Int? = null,
        reminderOffsetsMinutes: String = "",
        estimatedPomodoros: Int? = null,
        recurrenceRule: TaskRecurrenceRule,
        subtaskDrafts: List<SubtaskDraft> = emptyList(),
        tags: List<String> = emptyList(),
        isAlarm: Boolean = false
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val cleanedNotes = notes.trim()
        val normalizedTags = tags
            .map { it.trim().removePrefix("#").lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(",")
        val effectiveAlarm = isAlarm && dueDateEpochDay != null && dueTimeMinutes != null
        val existing = sheetState.value.second
        viewModelScope.launch {
            val entity = existing?.copy(
                title = trimmed,
                notes = cleanedNotes,
                tags = normalizedTags,
                isAlarm = effectiveAlarm,
                priority = priority,
                dueDateEpochDay = dueDateEpochDay,
                dueTimeMinutes = dueTimeMinutes,
                durationMinutes = if (dueTimeMinutes != null) durationMinutes else null,
                reminderOffsetsMinutes = if (dueDateEpochDay != null && dueTimeMinutes != null) reminderOffsetsMinutes else "",
                estimatedPomodoros = estimatedPomodoros,
                recurrenceRule = recurrenceRule
            ) ?: TaskEntity(
                title = trimmed,
                notes = cleanedNotes,
                tags = normalizedTags,
                isAlarm = effectiveAlarm,
                priority = priority,
                dueDateEpochDay = dueDateEpochDay,
                dueTimeMinutes = dueTimeMinutes,
                durationMinutes = if (dueTimeMinutes != null) durationMinutes else null,
                reminderOffsetsMinutes = if (dueDateEpochDay != null && dueTimeMinutes != null) reminderOffsetsMinutes else "",
                estimatedPomodoros = estimatedPomodoros,
                recurrenceRule = recurrenceRule
            )
            val savedId = repository.saveTask(entity)
            val subtaskEntities = subtaskDrafts.mapIndexed { idx, draft ->
                SubtaskEntity(
                    taskId = savedId,
                    title = draft.title,
                    isCompleted = draft.isCompleted,
                    position = idx
                )
            }
            repository.replaceSubtasksForTask(savedId, subtaskEntities)
            reminderScheduler.schedule(entity.copy(id = savedId))
            dismissSheet()
        }
    }

    fun toggleComplete(task: TaskEntity) {
        viewModelScope.launch {
            val nowCompleted = !task.isCompleted
            val updated = task.copy(
                isCompleted = nowCompleted,
                completedAtMillis = if (nowCompleted) System.currentTimeMillis() else null
            )
            repository.saveTask(updated)
            reminderScheduler.schedule(updated)

            if (nowCompleted && task.recurrenceRule != TaskRecurrenceRule.NONE) {
                val baseDay = task.dueDateEpochDay ?: todayEpochDay
                val nextDay = TaskRecurrenceCalculator.nextDueEpochDay(baseDay, task.recurrenceRule)
                if (nextDay != null) {
                    val nextTask = TaskEntity(
                        title = task.title,
                        notes = task.notes,
                        tags = task.tags,
                        isAlarm = task.isAlarm,
                        priority = task.priority,
                        dueDateEpochDay = nextDay,
                        dueTimeMinutes = task.dueTimeMinutes,
                        durationMinutes = task.durationMinutes,
                        reminderOffsetsMinutes = task.reminderOffsetsMinutes,
                        estimatedPomodoros = task.estimatedPomodoros,
                        recurrenceRule = task.recurrenceRule
                    )
                    val nextId = repository.saveTask(nextTask)
                    val existingSubtasks = repository.getSubtasksForTask(task.id)
                    if (existingSubtasks.isNotEmpty()) {
                        repository.replaceSubtasksForTask(
                            nextId,
                            existingSubtasks.map { it.copy(id = 0, taskId = nextId, isCompleted = false) }
                        )
                    }
                    reminderScheduler.schedule(nextTask.copy(id = nextId))
                }
            }
        }
    }

    fun restoreTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.saveTask(task)
            reminderScheduler.schedule(task)
        }
    }

    fun postponeToTomorrow(task: TaskEntity) {
        viewModelScope.launch {
            val tomorrow = LocalDate.now().plusDays(1).toEpochDay()
            val updated = task.copy(dueDateEpochDay = tomorrow)
            repository.saveTask(updated)
            reminderScheduler.schedule(updated)
        }
    }

    fun postponeAllOverdueToToday() {
        viewModelScope.launch {
            val today = todayEpochDay
            repository.postponeAllOverdueToToday(today)
            repository.getScheduledActiveTasks().forEach { reminderScheduler.schedule(it) }
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            reminderScheduler.cancel(task.id)
            repository.deleteTask(task)
            if (sheetState.value.second?.id == task.id) {
                dismissSheet()
            }
        }
    }

    fun reorderTasks(orderedIds: List<Long>) {
        if (orderedIds.isEmpty()) return
        viewModelScope.launch {
            repository.updateTaskSortOrders(orderedIds)
        }
    }

    // Notes
    fun openAddNote() {
        noteSheetState.value = true to null
    }

    fun openEditNote(note: NoteEntity) {
        noteSheetState.value = true to note
    }

    fun dismissNoteSheet() {
        noteSheetState.value = false to null
    }

    fun saveNote(
        title: String,
        content: String,
        tagsRaw: String,
        isPinned: Boolean,
        isLocked: Boolean = false
    ) {
        val finalTitle = title.trim().ifEmpty {
            content.lineSequence().firstOrNull { it.isNotBlank() }
                ?.trim()?.removePrefix("#")?.trim()?.take(48)
                .orEmpty()
        }
        if (finalTitle.isBlank() && content.isBlank()) {
            dismissNoteSheet()
            return
        }
        val normalizedTags = tagsRaw
            .split(',', ' ')
            .map { it.trim().removePrefix("#").lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(",")
        val existing = noteSheetState.value.second
        viewModelScope.launch {
            val entity = existing?.copy(
                title = finalTitle,
                content = content,
                tags = normalizedTags,
                isPinned = isPinned,
                isLocked = isLocked
            ) ?: NoteEntity(
                title = finalTitle,
                content = content,
                tags = normalizedTags,
                isPinned = isPinned,
                isLocked = isLocked
            )
            repository.saveNote(entity)
            dismissNoteSheet()
        }
    }

    fun toggleNoteChecklistLine(note: NoteEntity, lineIndex: Int) {
        val updatedContent = MarkdownParser.toggleChecklistLine(note.content, lineIndex)
        if (updatedContent == note.content) return
        val updated = note.copy(content = updatedContent)
        if (noteSheetState.value.second?.id == note.id) {
            noteSheetState.value = noteSheetState.value.first to updated
        }
        viewModelScope.launch {
            repository.saveNote(updated)
        }
    }

    fun togglePinNote(note: NoteEntity) {
        viewModelScope.launch {
            repository.saveNote(note.copy(isPinned = !note.isPinned))
        }
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch {
            repository.softDeleteNote(note.id)
            if (noteSheetState.value.second?.id == note.id) {
                dismissNoteSheet()
            }
        }
    }

    fun deleteNotes(notes: List<NoteEntity>) {
        if (notes.isEmpty()) return
        viewModelScope.launch {
            notes.forEach { repository.softDeleteNote(it.id) }
        }
    }

    fun restoreFromTrash(note: NoteEntity) {
        viewModelScope.launch {
            repository.restoreNoteFromTrash(note.id)
        }
    }

    fun permanentlyDeleteNote(note: NoteEntity) {
        viewModelScope.launch {
            repository.deleteNote(note)
        }
    }

    fun emptyNoteTrash() {
        viewModelScope.launch {
            repository.emptyNoteTrash()
        }
    }

    fun restoreNote(note: NoteEntity) {
        viewModelScope.launch {
            repository.saveNote(note.copy(id = 0))
        }
    }

    fun convertNoteToTask(title: String, content: String, tagsRaw: String) {
        val taskTitle = title.trim().ifEmpty {
            content.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.take(64).orEmpty()
        }
        if (taskTitle.isBlank()) return
        val normalizedTags = tagsRaw
            .split(',', ' ')
            .map { it.trim().removePrefix("#").lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(",")
        viewModelScope.launch {
            repository.saveTask(
                TaskEntity(
                    title = taskTitle,
                    notes = content.trim(),
                    tags = normalizedTags
                )
            )
            dismissNoteSheet()
        }
    }

    fun convertTaskToNote(task: TaskEntity) {
        viewModelScope.launch {
            repository.saveNote(
                NoteEntity(
                    title = task.title,
                    content = task.notes,
                    tags = task.tags
                )
            )
            dismissSheet()
        }
    }

    class Factory(
        private val repository: TazkRepository,
        private val reminderScheduler: TaskReminderScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TasksViewModel(repository, reminderScheduler) as T
    }
}
