package com.aionfy.app.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aionfy.app.data.AionfyRepository
import com.aionfy.app.data.local.SubtaskEntity
import com.aionfy.app.data.local.TaskEntity
import com.aionfy.app.data.local.TaskPriority
import com.aionfy.app.data.local.TaskRecurrenceRule
import com.aionfy.app.domain.TaskRecurrenceCalculator
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TaskFilter {
    INBOX,
    TODAY
}

data class SubtaskDraft(
    val title: String,
    val isCompleted: Boolean = false
)

data class TasksUiState(
    val selectedFilter: TaskFilter = TaskFilter.INBOX,
    val inboxTasks: List<TaskEntity> = emptyList(),
    val overdueTasks: List<TaskEntity> = emptyList(),
    val todayTasks: List<TaskEntity> = emptyList(),
    val completedTasks: List<TaskEntity> = emptyList(),
    val subtasksByTaskId: Map<Long, List<SubtaskEntity>> = emptyMap(),
    val isSheetOpen: Boolean = false,
    val editingTask: TaskEntity? = null,
    val defaultDueEpochDayForNew: Long? = null
)

class TasksViewModel(
    private val repository: AionfyRepository,
    private val reminderScheduler: TaskReminderScheduler
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(TaskFilter.INBOX)
    private val sheetState = MutableStateFlow<Pair<Boolean, TaskEntity?>>(false to null)
    private val customDefaultDueEpochDay = MutableStateFlow<Long?>(null)
    private val todayEpochDay: Long
        get() = LocalDate.now().toEpochDay()

    val uiState: StateFlow<TasksUiState> = combine(
        selectedFilter,
        repository.observeInboxTasks(),
        repository.observeTodayAndOverdueTasks(todayEpochDay),
        combine(repository.observeCompletedTasks(), repository.observeAllSubtasks()) { completed, allSubtasks ->
            completed to allSubtasks
        },
        combine(sheetState, customDefaultDueEpochDay) { sheet, customDue -> sheet to customDue }
    ) { filter, inbox, todayAndOverdue, (completed, allSubtasks), (sheet, customDue) ->
        val (isOpen, editing) = sheet
        val today = todayEpochDay
        val overdue = todayAndOverdue.filter { (it.dueDateEpochDay ?: today) < today }
        val todayOnly = todayAndOverdue.filter { it.dueDateEpochDay == today }
        TasksUiState(
            selectedFilter = filter,
            inboxTasks = inbox,
            overdueTasks = overdue,
            todayTasks = todayOnly,
            completedTasks = completed,
            subtasksByTaskId = allSubtasks.groupBy { it.taskId },
            isSheetOpen = isOpen,
            editingTask = editing,
            defaultDueEpochDayForNew = customDue ?: if (filter == TaskFilter.TODAY) today else null
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TasksUiState()
    )

    fun selectFilter(filter: TaskFilter) {
        selectedFilter.value = filter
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
        recurrenceRule: TaskRecurrenceRule,
        subtaskDrafts: List<SubtaskDraft> = emptyList()
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val cleanedNotes = notes.trim()
        val existing = sheetState.value.second
        viewModelScope.launch {
            val entity = existing?.copy(
                title = trimmed,
                notes = cleanedNotes,
                priority = priority,
                dueDateEpochDay = dueDateEpochDay,
                dueTimeMinutes = dueTimeMinutes,
                recurrenceRule = recurrenceRule
            ) ?: TaskEntity(
                title = trimmed,
                notes = cleanedNotes,
                priority = priority,
                dueDateEpochDay = dueDateEpochDay,
                dueTimeMinutes = dueTimeMinutes,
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
                        priority = task.priority,
                        dueDateEpochDay = nextDay,
                        dueTimeMinutes = task.dueTimeMinutes,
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

    class Factory(
        private val repository: AionfyRepository,
        private val reminderScheduler: TaskReminderScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TasksViewModel(repository, reminderScheduler) as T
    }
}
