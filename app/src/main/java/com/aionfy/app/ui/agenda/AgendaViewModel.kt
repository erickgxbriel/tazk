package com.aionfy.app.ui.agenda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aionfy.app.data.AionfyRepository
import com.aionfy.app.data.local.TaskEntity
import com.aionfy.app.domain.AgendaTimelineBuilder
import com.aionfy.app.domain.AgendaTimelineEntry
import com.aionfy.app.domain.HabitStreakCalculator
import com.aionfy.app.ui.tasks.TaskReminderScheduler
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AgendaUiState(
    val selectedEpochDay: Long = LocalDate.now().toEpochDay(),
    val weekDays: List<Long> = HabitStreakCalculator.weekDaysFor(LocalDate.now().toEpochDay()),
    val allDayTasks: List<TaskEntity> = emptyList(),
    val timedEntries: List<AgendaTimelineEntry> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class AgendaViewModel(
    private val repository: AionfyRepository,
    private val taskReminderScheduler: TaskReminderScheduler
) : ViewModel() {

    private val _selectedEpochDay = MutableStateFlow(LocalDate.now().toEpochDay())

    val currentSelectedEpochDay: Long
        get() = _selectedEpochDay.value

    val uiState: StateFlow<AgendaUiState> = _selectedEpochDay
        .flatMapLatest { day ->
            combine(
                repository.observeTasksForDate(day),
                repository.observeHabits(),
                repository.observeHabitLogsInRange(day, day)
            ) { tasks, habits, logs ->
                val completedHabitIds = logs.map { it.habitId }.toSet()
                val items = AgendaTimelineBuilder.build(
                    epochDay = day,
                    tasksForDay = tasks,
                    habits = habits,
                    completedHabitIdsForDay = completedHabitIds
                )
                AgendaUiState(
                    selectedEpochDay = day,
                    weekDays = HabitStreakCalculator.weekDaysFor(day),
                    allDayTasks = items.allDayTasks,
                    timedEntries = items.timedEntries
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AgendaUiState()
        )

    fun selectDay(epochDay: Long) {
        _selectedEpochDay.value = epochDay
    }

    fun previousWeek() {
        _selectedEpochDay.value -= 7L
    }

    fun nextWeek() {
        _selectedEpochDay.value += 7L
    }

    fun goToToday() {
        _selectedEpochDay.value = LocalDate.now().toEpochDay()
    }

    fun toggleTaskComplete(task: TaskEntity) {
        viewModelScope.launch {
            val nowCompleted = !task.isCompleted
            val updated = task.copy(
                isCompleted = nowCompleted,
                completedAtMillis = if (nowCompleted) System.currentTimeMillis() else null
            )
            repository.saveTask(updated)
            taskReminderScheduler.schedule(updated)
        }
    }

    fun toggleHabitCheckIn(habitId: Long, epochDay: Long, currentlyCompleted: Boolean) {
        viewModelScope.launch {
            repository.setHabitCompleted(habitId, epochDay, !currentlyCompleted)
        }
    }

    class Factory(
        private val repository: AionfyRepository,
        private val taskReminderScheduler: TaskReminderScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AgendaViewModel(repository, taskReminderScheduler) as T
    }
}
