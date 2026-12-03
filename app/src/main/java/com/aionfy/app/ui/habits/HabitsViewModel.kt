package com.aionfy.app.ui.habits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aionfy.app.data.AionfyRepository
import com.aionfy.app.data.local.HabitEntity
import com.aionfy.app.data.local.HabitFrequencyType
import com.aionfy.app.domain.HabitStreakCalculator
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HabitDayStatus(
    val epochDay: Long,
    val isCompleted: Boolean,
    val isToday: Boolean,
    val isScheduled: Boolean
)

data class HabitUiModel(
    val habit: HabitEntity,
    val isCompletedToday: Boolean,
    val currentStreak: Int,
    val weekStatuses: List<HabitDayStatus>
)

data class HabitsUiState(
    val habits: List<HabitUiModel> = emptyList(),
    val completedTodayCount: Int = 0,
    val isSheetOpen: Boolean = false,
    val editingHabit: HabitEntity? = null
)

class HabitsViewModel(
    private val repository: AionfyRepository,
    private val reminderScheduler: HabitReminderScheduler
) : ViewModel() {

    private val sheetState = MutableStateFlow<Pair<Boolean, HabitEntity?>>(false to null)
    private val todayEpochDay: Long
        get() = LocalDate.now().toEpochDay()

    val uiState: StateFlow<HabitsUiState> = combine(
        repository.observeHabits(),
        repository.observeHabitLogsInRange(todayEpochDay - 365L, todayEpochDay + 1L),
        sheetState
    ) { habits, logs, (isOpen, editing) ->
        val today = todayEpochDay
        val weekDays = HabitStreakCalculator.weekDaysFor(today)
        val logsByHabit = logs.groupBy({ it.habitId }, { it.epochDay })
            .mapValues { it.value.toSet() }

        val uiModels = habits.map { habit ->
            val completedDays = logsByHabit[habit.id].orEmpty()
            val weekStatuses = weekDays.map { day ->
                val dow = LocalDate.ofEpochDay(day).dayOfWeek.value
                val scheduled = when (habit.frequencyType) {
                    HabitFrequencyType.DAILY -> true
                    HabitFrequencyType.SPECIFIC_DAYS ->
                        HabitStreakCalculator.isDayScheduled(habit.daysMask, dow)
                    HabitFrequencyType.X_PER_WEEK -> true
                }
                HabitDayStatus(
                    epochDay = day,
                    isCompleted = day in completedDays,
                    isToday = day == today,
                    isScheduled = scheduled
                )
            }
            HabitUiModel(
                habit = habit,
                isCompletedToday = today in completedDays,
                currentStreak = HabitStreakCalculator.calculateCurrentStreak(
                    habit = habit,
                    completedEpochDays = completedDays,
                    todayEpochDay = today
                ),
                weekStatuses = weekStatuses
            )
        }

        HabitsUiState(
            habits = uiModels,
            completedTodayCount = uiModels.count { it.isCompletedToday },
            isSheetOpen = isOpen,
            editingHabit = editing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HabitsUiState()
    )

    fun toggleCheckIn(habitId: Long, epochDay: Long = todayEpochDay, currentlyCompleted: Boolean) {
        viewModelScope.launch {
            repository.setHabitCompleted(habitId, epochDay, !currentlyCompleted)
        }
    }

    fun openAddHabit() {
        sheetState.value = true to null
    }

    fun openEditHabit(habit: HabitEntity) {
        sheetState.value = true to habit
    }

    fun dismissSheet() {
        sheetState.value = false to null
    }

    fun saveHabit(
        name: String,
        frequencyType: HabitFrequencyType,
        daysMask: Int,
        targetPerWeek: Int,
        reminderHour: Int?,
        reminderMinute: Int?
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val existing = sheetState.value.second
        viewModelScope.launch {
            val entity = existing?.copy(
                name = trimmed,
                frequencyType = frequencyType,
                daysMask = daysMask,
                targetPerWeek = targetPerWeek,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute
            ) ?: HabitEntity(
                name = trimmed,
                frequencyType = frequencyType,
                daysMask = daysMask,
                targetPerWeek = targetPerWeek,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute
            )
            val savedId = repository.saveHabit(entity)
            val savedEntity = entity.copy(id = savedId)
            reminderScheduler.schedule(savedEntity)
            dismissSheet()
        }
    }

    fun deleteHabit(habit: HabitEntity) {
        viewModelScope.launch {
            reminderScheduler.cancel(habit.id)
            repository.deleteHabit(habit)
            if (sheetState.value.second?.id == habit.id) {
                dismissSheet()
            }
        }
    }

    class Factory(
        private val repository: AionfyRepository,
        private val reminderScheduler: HabitReminderScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HabitsViewModel(repository, reminderScheduler) as T
    }
}
