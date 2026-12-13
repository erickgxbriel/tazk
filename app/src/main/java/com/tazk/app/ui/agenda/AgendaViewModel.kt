package com.tazk.app.ui.agenda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tazk.app.data.TazkRepository
import com.tazk.app.data.local.HabitFrequencyType
import com.tazk.app.data.local.TaskEntity
import com.tazk.app.domain.AgendaTimelineBuilder
import com.tazk.app.domain.AgendaTimelineEntry
import com.tazk.app.domain.HabitStreakCalculator
import com.tazk.app.ui.tasks.TaskReminderScheduler
import java.time.LocalDate
import java.time.YearMonth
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
    val isMonthView: Boolean = false,
    val dayLoadByEpoch: Map<Long, Int> = emptyMap(),
    val allDayTasks: List<TaskEntity> = emptyList(),
    val timedEntries: List<AgendaTimelineEntry> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class AgendaViewModel(
    private val repository: TazkRepository,
    private val taskReminderScheduler: TaskReminderScheduler
) : ViewModel() {

    private val _selectedEpochDay = MutableStateFlow(LocalDate.now().toEpochDay())
    private val _isMonthView = MutableStateFlow(false)

    val currentSelectedEpochDay: Long
        get() = _selectedEpochDay.value

    val uiState: StateFlow<AgendaUiState> = combine(_selectedEpochDay, _isMonthView) { day, monthView ->
        day to monthView
    }
        .flatMapLatest { (day, monthView) ->
            val ym = YearMonth.from(LocalDate.ofEpochDay(day))
            val monthStart = ym.atDay(1).toEpochDay()
            val monthEnd = ym.atEndOfMonth().toEpochDay()
            combine(
                repository.observeTasksForDate(day),
                repository.observeHabits(),
                repository.observeHabitLogsInRange(day, day),
                repository.observeTasksInRange(monthStart, monthEnd)
            ) { tasks, habits, logs, monthTasks ->
                val completedHabitIds = logs.map { it.habitId }.toSet()
                val items = AgendaTimelineBuilder.build(
                    epochDay = day,
                    tasksForDay = tasks,
                    habits = habits,
                    completedHabitIdsForDay = completedHabitIds
                )
                val loadMap = if (monthView) {
                    val map = mutableMapOf<Long, Int>()
                    monthTasks.filter { !it.isCompleted }.forEach { t ->
                        t.dueDateEpochDay?.let { d -> map[d] = (map[d] ?: 0) + 1 }
                    }
                    for (epoch in monthStart..monthEnd) {
                        val dow = LocalDate.ofEpochDay(epoch).dayOfWeek.value
                        val habitCount = habits.count { h ->
                            when (h.frequencyType) {
                                HabitFrequencyType.DAILY, HabitFrequencyType.X_PER_WEEK -> true
                                HabitFrequencyType.SPECIFIC_DAYS -> HabitStreakCalculator.isDayScheduled(h.daysMask, dow)
                            }
                        }
                        if (habitCount > 0) {
                            map[epoch] = (map[epoch] ?: 0) + habitCount
                        }
                    }
                    map
                } else {
                    emptyMap()
                }
                AgendaUiState(
                    selectedEpochDay = day,
                    weekDays = HabitStreakCalculator.weekDaysFor(day),
                    isMonthView = monthView,
                    dayLoadByEpoch = loadMap,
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

    fun toggleCalendarMode(monthView: Boolean) {
        _isMonthView.value = monthView
    }

    fun previousMonth() {
        val current = LocalDate.ofEpochDay(_selectedEpochDay.value)
        _selectedEpochDay.value = current.minusMonths(1).withDayOfMonth(1).toEpochDay()
    }

    fun nextMonth() {
        val current = LocalDate.ofEpochDay(_selectedEpochDay.value)
        _selectedEpochDay.value = current.plusMonths(1).withDayOfMonth(1).toEpochDay()
    }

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
        private val repository: TazkRepository,
        private val taskReminderScheduler: TaskReminderScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AgendaViewModel(repository, taskReminderScheduler) as T
    }
}
