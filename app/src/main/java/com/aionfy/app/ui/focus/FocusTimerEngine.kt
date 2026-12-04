package com.aionfy.app.ui.focus

import com.aionfy.app.data.local.FocusMode
import com.aionfy.app.data.local.FocusSessionEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class FocusPhase {
    IDLE,
    RUNNING,
    PAUSED,
    FOCUS_COMPLETED,
    BREAK_RUNNING,
    BREAK_PAUSED,
    BREAK_COMPLETED
}

data class FocusTimerState(
    val mode: FocusMode = FocusMode.POMODORO,
    val phase: FocusPhase = FocusPhase.IDLE,
    val focusDurationMinutes: Int = 25,
    val breakDurationMinutes: Int = 5,
    val remainingSeconds: Int = 25 * 60,
    val elapsedSeconds: Int = 0,
    val netFocusSeconds: Int = 0,
    val pausedSeconds: Int = 0,
    val linkedTaskId: Long? = null,
    val linkedTaskTitle: String? = null,
    val sessionStartedAtMillis: Long = 0L
) {
    val displaySeconds: Int
        get() = when {
            phase == FocusPhase.BREAK_RUNNING || phase == FocusPhase.BREAK_PAUSED -> remainingSeconds
            mode == FocusMode.POMODORO -> remainingSeconds
            else -> elapsedSeconds
        }

    val progressFraction: Float
        get() = when {
            phase == FocusPhase.BREAK_RUNNING || phase == FocusPhase.BREAK_PAUSED -> {
                val total = (breakDurationMinutes * 60).coerceAtLeast(1)
                1f - (remainingSeconds.toFloat() / total.toFloat())
            }
            mode == FocusMode.POMODORO -> {
                val total = (focusDurationMinutes * 60).coerceAtLeast(1)
                1f - (remainingSeconds.toFloat() / total.toFloat())
            }
            else -> ((elapsedSeconds % 60) / 60f)
        }
}

class FocusTimerEngine(
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    private val onPersistSession: suspend (FocusSessionEntity) -> Unit = {},
    private val timeProvider: () -> Long = { System.currentTimeMillis() },
    private val autoRunTicker: Boolean = true,
    private val autoStartBreakProvider: () -> Boolean = { false },
    private val autoStartNextPomodoroProvider: () -> Boolean = { false }
) {
    private val _state = MutableStateFlow(FocusTimerState())
    val state: StateFlow<FocusTimerState> = _state.asStateFlow()

    private var tickerJob: Job? = null

    fun setMode(mode: FocusMode) {
        if (_state.value.phase != FocusPhase.IDLE) return
        _state.update {
            it.copy(
                mode = mode,
                remainingSeconds = it.focusDurationMinutes * 60,
                elapsedSeconds = 0,
                netFocusSeconds = 0,
                pausedSeconds = 0
            )
        }
    }

    fun selectPreset(focusMinutes: Int, breakMinutes: Int) {
        if (_state.value.phase != FocusPhase.IDLE) return
        _state.update {
            it.copy(
                focusDurationMinutes = focusMinutes,
                breakDurationMinutes = breakMinutes,
                remainingSeconds = focusMinutes * 60,
                elapsedSeconds = 0
            )
        }
    }

    fun linkTask(taskId: Long?, taskTitle: String?) {
        _state.update { it.copy(linkedTaskId = taskId, linkedTaskTitle = taskTitle) }
    }

    fun startOrResume() {
        val current = _state.value
        when (current.phase) {
            FocusPhase.IDLE -> {
                _state.update {
                    it.copy(
                        phase = FocusPhase.RUNNING,
                        remainingSeconds = it.focusDurationMinutes * 60,
                        elapsedSeconds = 0,
                        netFocusSeconds = 0,
                        pausedSeconds = 0,
                        sessionStartedAtMillis = timeProvider()
                    )
                }
                ensureTickerRunning()
            }
            FocusPhase.PAUSED -> {
                _state.update { it.copy(phase = FocusPhase.RUNNING) }
                ensureTickerRunning()
            }
            FocusPhase.BREAK_PAUSED -> {
                _state.update { it.copy(phase = FocusPhase.BREAK_RUNNING) }
                ensureTickerRunning()
            }
            FocusPhase.FOCUS_COMPLETED -> startBreakFromAlert()
            FocusPhase.BREAK_COMPLETED -> startNextPomodoroFromAlert()
            FocusPhase.RUNNING, FocusPhase.BREAK_RUNNING -> Unit
        }
    }

    fun startBreakFromAlert() {
        _state.update {
            it.copy(
                phase = FocusPhase.BREAK_RUNNING,
                remainingSeconds = it.breakDurationMinutes * 60
            )
        }
        ensureTickerRunning()
    }

    fun startNextPomodoroFromAlert() {
        _state.update {
            it.copy(
                mode = FocusMode.POMODORO,
                phase = FocusPhase.RUNNING,
                remainingSeconds = it.focusDurationMinutes * 60,
                elapsedSeconds = 0,
                netFocusSeconds = 0,
                pausedSeconds = 0,
                sessionStartedAtMillis = timeProvider()
            )
        }
        ensureTickerRunning()
    }

    fun dismissCompletionToIdle() {
        resetToIdle()
    }

    fun pause() {
        _state.update {
            when (it.phase) {
                FocusPhase.RUNNING -> it.copy(phase = FocusPhase.PAUSED)
                FocusPhase.BREAK_RUNNING -> it.copy(phase = FocusPhase.BREAK_PAUSED)
                else -> it
            }
        }
    }

    fun togglePlayPause() {
        when (_state.value.phase) {
            FocusPhase.RUNNING, FocusPhase.BREAK_RUNNING -> pause()
            FocusPhase.IDLE,
            FocusPhase.PAUSED,
            FocusPhase.BREAK_PAUSED,
            FocusPhase.FOCUS_COMPLETED,
            FocusPhase.BREAK_COMPLETED -> startOrResume()
        }
    }

    fun skipBreak() {
        val current = _state.value
        if (current.phase == FocusPhase.BREAK_RUNNING || current.phase == FocusPhase.BREAK_PAUSED) {
            resetToIdle()
        }
    }

    fun stopAndSave() {
        val current = _state.value
        val inFocusPhase = current.phase == FocusPhase.RUNNING || current.phase == FocusPhase.PAUSED
        // Only count Stopwatch sessions >= 60s; unfinished Pomodoro sessions are discarded.
        val shouldPersist = inFocusPhase &&
            current.mode == FocusMode.STOPWATCH &&
            current.netFocusSeconds >= MIN_STOPWATCH_SECONDS
        if (shouldPersist) {
            val session = FocusSessionEntity(
                taskId = current.linkedTaskId,
                mode = FocusMode.STOPWATCH,
                plannedSeconds = 0,
                netFocusSeconds = current.netFocusSeconds,
                pausedSeconds = current.pausedSeconds,
                startedAtMillis = current.sessionStartedAtMillis,
                endedAtMillis = timeProvider(),
                isCompleted = true
            )
            scope.launch { onPersistSession(session) }
        }
        resetToIdle()
    }

    private companion object {
        const val MIN_STOPWATCH_SECONDS = 60
    }

    fun tickOneSecond() {
        var completedPomodoroSession: FocusSessionEntity? = null
        _state.update { current ->
            when (current.phase) {
                FocusPhase.RUNNING -> {
                    val newNet = current.netFocusSeconds + 1
                    val newElapsed = current.elapsedSeconds + 1
                    if (current.mode == FocusMode.POMODORO) {
                        val newRemaining = (current.remainingSeconds - 1).coerceAtLeast(0)
                        if (newRemaining == 0) {
                            completedPomodoroSession = FocusSessionEntity(
                                taskId = current.linkedTaskId,
                                mode = FocusMode.POMODORO,
                                plannedSeconds = current.focusDurationMinutes * 60,
                                netFocusSeconds = newNet,
                                pausedSeconds = current.pausedSeconds,
                                startedAtMillis = current.sessionStartedAtMillis,
                                endedAtMillis = timeProvider(),
                                isCompleted = true
                            )
                            if (autoStartBreakProvider()) {
                                current.copy(
                                    phase = FocusPhase.BREAK_RUNNING,
                                    remainingSeconds = current.breakDurationMinutes * 60,
                                    elapsedSeconds = 0,
                                    netFocusSeconds = 0,
                                    pausedSeconds = 0,
                                    sessionStartedAtMillis = timeProvider()
                                )
                            } else {
                                current.copy(
                                    phase = FocusPhase.FOCUS_COMPLETED,
                                    remainingSeconds = 0,
                                    elapsedSeconds = newElapsed,
                                    netFocusSeconds = newNet
                                )
                            }
                        } else {
                            current.copy(
                                remainingSeconds = newRemaining,
                                elapsedSeconds = newElapsed,
                                netFocusSeconds = newNet
                            )
                        }
                    } else {
                        current.copy(
                            elapsedSeconds = newElapsed,
                            netFocusSeconds = newNet
                        )
                    }
                }
                FocusPhase.PAUSED -> current.copy(pausedSeconds = current.pausedSeconds + 1)
                FocusPhase.BREAK_RUNNING -> {
                    val newRemaining = (current.remainingSeconds - 1).coerceAtLeast(0)
                    if (newRemaining == 0) {
                        if (autoStartNextPomodoroProvider()) {
                            current.copy(
                                mode = FocusMode.POMODORO,
                                phase = FocusPhase.RUNNING,
                                remainingSeconds = current.focusDurationMinutes * 60,
                                elapsedSeconds = 0,
                                netFocusSeconds = 0,
                                pausedSeconds = 0,
                                sessionStartedAtMillis = timeProvider()
                            )
                        } else {
                            current.copy(
                                phase = FocusPhase.BREAK_COMPLETED,
                                remainingSeconds = 0
                            )
                        }
                    } else {
                        current.copy(remainingSeconds = newRemaining)
                    }
                }
                FocusPhase.IDLE,
                FocusPhase.BREAK_PAUSED,
                FocusPhase.FOCUS_COMPLETED,
                FocusPhase.BREAK_COMPLETED -> current
            }
        }
        completedPomodoroSession?.let { session ->
            scope.launch { onPersistSession(session) }
        }
        val currentPhase = _state.value.phase
        if (currentPhase == FocusPhase.IDLE ||
            currentPhase == FocusPhase.FOCUS_COMPLETED ||
            currentPhase == FocusPhase.BREAK_COMPLETED
        ) {
            tickerJob?.cancel()
            tickerJob = null
        }
    }

    private fun resetToIdle() {
        tickerJob?.cancel()
        tickerJob = null
        _state.update {
            it.copy(
                phase = FocusPhase.IDLE,
                remainingSeconds = it.focusDurationMinutes * 60,
                elapsedSeconds = 0,
                netFocusSeconds = 0,
                pausedSeconds = 0,
                sessionStartedAtMillis = 0L
            )
        }
    }

    private fun ensureTickerRunning() {
        if (!autoRunTicker) return
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (isActive && _state.value.phase != FocusPhase.IDLE) {
                delay(1_000L)
                tickOneSecond()
            }
        }
    }
}
