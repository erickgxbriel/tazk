package com.aionfy.app.ui.focus

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aionfy.app.data.AionfyRepository
import com.aionfy.app.data.local.FocusMode
import com.aionfy.app.data.local.TaskEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class FocusUiState(
    val timer: FocusTimerState = FocusTimerState(),
    val activeTasks: List<TaskEntity> = emptyList(),
    val todayFocusMinutes: Int = 0,
    val weekFocusMinutes: Int = 0,
    val weekCompletedSessions: Int = 0
)

class FocusViewModel(
    private val repository: AionfyRepository,
    private val engine: FocusTimerEngine
) : ViewModel() {

    private val zone = ZoneId.systemDefault()
    private val startOfTodayMillis: Long
        get() = LocalDate.now().atStartOfDay(zone).toInstant().toEpochMilli()
    private val startOfWeekMillis: Long
        get() = LocalDate.now()
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .atStartOfDay(zone)
            .toInstant()
            .toEpochMilli()

    val uiState: StateFlow<FocusUiState> = combine(
        engine.state,
        repository.observeAllActiveTasks(),
        repository.observeFocusSecondsSince(startOfTodayMillis),
        repository.observeFocusSecondsSince(startOfWeekMillis),
        repository.observeCompletedSessionsCountSince(startOfWeekMillis)
    ) { timer, tasks, todaySecs, weekSecs, weekSessions ->
        FocusUiState(
            timer = timer,
            activeTasks = tasks,
            todayFocusMinutes = todaySecs / 60,
            weekFocusMinutes = weekSecs / 60,
            weekCompletedSessions = weekSessions
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FocusUiState()
    )

    fun setMode(mode: FocusMode) = engine.setMode(mode)

    fun selectPreset(focusMinutes: Int, breakMinutes: Int) =
        engine.selectPreset(focusMinutes, breakMinutes)

    fun linkTask(task: TaskEntity?) = engine.linkTask(task?.id, task?.title)

    fun linkTaskById(taskId: Long) {
        val task = uiState.value.activeTasks.firstOrNull { it.id == taskId }
        if (task != null) {
            engine.linkTask(task.id, task.title)
        }
    }

    fun startOrResume(context: Context) {
        engine.startOrResume()
        try {
            FocusForegroundService.sync(context)
        } catch (e: Exception) {
            android.util.Log.e("FocusViewModel", "Failed to start FocusForegroundService", e)
        }
    }

    fun pause() = engine.pause()

    fun stopAndSave() = engine.stopAndSave()

    fun skipBreak() = engine.skipBreak()

    class Factory(
        private val repository: AionfyRepository,
        private val engine: FocusTimerEngine
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            FocusViewModel(repository, engine) as T
    }
}
