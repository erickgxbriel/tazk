package com.tazk.app.ui.habits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tazk.app.data.TazkRepository
import com.tazk.app.data.local.HabitEntity
import com.tazk.app.data.local.HabitFrequencyType
import com.tazk.app.data.local.HabitSection
import com.tazk.app.domain.HabitStreakCalculator
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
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
    val todayProgressCount: Int = 0,
    val currentStreak: Int,
    val weekStatuses: List<HabitDayStatus>,
    val completedEpochDays: Set<Long> = emptySet(),
    val progressByEpochDay: Map<Long, Int> = emptyMap(),
    val goalCompletedDays: Int = 0,
    val isGoalReached: Boolean = false
)

data class HabitsUiState(
    val habits: List<HabitUiModel> = emptyList(),
    val completedTodayCount: Int = 0,
    val isSheetOpen: Boolean = false,
    val editingHabit: HabitEntity? = null
)

class HabitsViewModel(
    private val repository: TazkRepository,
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
        val logsByHabit = logs.groupBy { it.habitId }
        val zone = ZoneId.systemDefault()

        val uiModels = habits
            .sortedBy { it.section.ordinal }
            .map { habit ->
                val target = habit.dailyTargetCount.coerceAtLeast(1)
                val habitLogs = logsByHabit[habit.id].orEmpty()
                val progressMap = habitLogs.associate { it.epochDay to it.progressCount.coerceAtLeast(1) }
                val completedDays = progressMap.filterValues { it >= target }.keys
                val todayProgress = progressMap[today] ?: 0
                val effectiveStartDay = habit.startEpochDay ?: Instant.ofEpochMilli(habit.createdAtMillis)
                    .atZone(zone)
                    .toLocalDate()
                    .toEpochDay()
                val goalDone = if (habit.goalDays != null) {
                    completedDays.count { it >= effectiveStartDay }
                } else {
                    0
                }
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
                    isCompletedToday = todayProgress >= target,
                    todayProgressCount = todayProgress,
                    currentStreak = HabitStreakCalculator.calculateCurrentStreak(
                        habit = habit,
                        completedEpochDays = completedDays,
                        todayEpochDay = today
                    ),
                    weekStatuses = weekStatuses,
                    completedEpochDays = completedDays,
                    progressByEpochDay = progressMap,
                    goalCompletedDays = goalDone,
                    isGoalReached = habit.goalDays != null && goalDone >= habit.goalDays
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

    fun incrementOrToggleCheckIn(habit: HabitEntity, epochDay: Long = todayEpochDay, currentProgress: Int) {
        val target = habit.dailyTargetCount.coerceAtLeast(1)
        viewModelScope.launch {
            if (target <= 1) {
                repository.setHabitCompleted(habit.id, epochDay, currentProgress <= 0)
            } else {
                val next = if (currentProgress < target) currentProgress + 1 else 0
                repository.setHabitProgress(habit.id, epochDay, next)
            }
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
        reminderMinute: Int?,
        section: HabitSection = HabitSection.ANYTIME,
        startEpochDay: Long? = null,
        goalDays: Int? = null,
        dailyTargetCount: Int = 1,
        unitLabel: String = ""
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val existing = sheetState.value.second
        val cleanTarget = dailyTargetCount.coerceIn(1, 999)
        val cleanUnit = if (cleanTarget > 1) unitLabel.trim() else ""
        val cleanGoal = goalDays?.takeIf { it > 0 }
        val effectiveStart = if (cleanGoal != null) (startEpochDay ?: todayEpochDay) else startEpochDay
        viewModelScope.launch {
            val entity = existing?.copy(
                name = trimmed,
                frequencyType = frequencyType,
                daysMask = daysMask,
                targetPerWeek = targetPerWeek,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
                section = section,
                startEpochDay = effectiveStart,
                goalDays = cleanGoal,
                dailyTargetCount = cleanTarget,
                unitLabel = cleanUnit
            ) ?: HabitEntity(
                name = trimmed,
                frequencyType = frequencyType,
                daysMask = daysMask,
                targetPerWeek = targetPerWeek,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
                section = section,
                startEpochDay = effectiveStart,
                goalDays = cleanGoal,
                dailyTargetCount = cleanTarget,
                unitLabel = cleanUnit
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
        private val repository: TazkRepository,
        private val reminderScheduler: HabitReminderScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HabitsViewModel(repository, reminderScheduler) as T
    }
}
