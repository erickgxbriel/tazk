package com.aionfy.app

import com.aionfy.app.data.local.FocusMode
import com.aionfy.app.data.local.FocusSessionEntity
import com.aionfy.app.ui.focus.FocusPhase
import com.aionfy.app.ui.focus.FocusTimerEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FocusTimerEngineTest {

    @Test
    fun `pomodoro tracks net focus separate from paused seconds and persists on completion`() = runTest {
        val saved = mutableListOf<FocusSessionEntity>()
        val scope = TestScope(testScheduler)
        val engine = FocusTimerEngine(
            scope = scope,
            onPersistSession = { saved.add(it) },
            timeProvider = { 1_000L },
            autoRunTicker = false
        )

        engine.selectPreset(focusMinutes = 1, breakMinutes = 1)
        engine.startOrResume()
        repeat(30) { engine.tickOneSecond() }

        engine.pause()
        repeat(10) { engine.tickOneSecond() }
        assertEquals(FocusPhase.PAUSED, engine.state.value.phase)
        assertEquals(30, engine.state.value.netFocusSeconds)
        assertEquals(10, engine.state.value.pausedSeconds)

        engine.startOrResume()
        repeat(30) { engine.tickOneSecond() }
        scope.advanceUntilIdle()

        assertEquals(FocusPhase.FOCUS_COMPLETED, engine.state.value.phase)
        assertEquals(1, saved.size)
        assertEquals(60, saved.first().netFocusSeconds)
        assertEquals(10, saved.first().pausedSeconds)
        assertTrue(saved.first().isCompleted)

        engine.startBreakFromAlert()
        assertEquals(FocusPhase.BREAK_RUNNING, engine.state.value.phase)
        repeat(60) { engine.tickOneSecond() }
        assertEquals(FocusPhase.BREAK_COMPLETED, engine.state.value.phase)

        engine.startNextPomodoroFromAlert()
        assertEquals(FocusPhase.RUNNING, engine.state.value.phase)
        engine.dismissCompletionToIdle()
        assertEquals(FocusPhase.IDLE, engine.state.value.phase)
    }

    @Test
    fun `incomplete pomodoro is discarded and not saved`() = runTest {
        val saved = mutableListOf<FocusSessionEntity>()
        val scope = TestScope(testScheduler)
        val engine = FocusTimerEngine(
            scope = scope,
            onPersistSession = { saved.add(it) },
            timeProvider = { 1_500L },
            autoRunTicker = false
        )

        engine.selectPreset(focusMinutes = 25, breakMinutes = 5)
        engine.startOrResume()
        repeat(120) { engine.tickOneSecond() }
        engine.stopAndSave()
        scope.advanceUntilIdle()

        assertEquals(FocusPhase.IDLE, engine.state.value.phase)
        assertEquals(0, saved.size)
    }

    @Test
    fun `stopwatch under 60s is discarded and 60s or more is saved`() = runTest {
        val saved = mutableListOf<FocusSessionEntity>()
        val scope = TestScope(testScheduler)
        val engine = FocusTimerEngine(
            scope = scope,
            onPersistSession = { saved.add(it) },
            timeProvider = { 2_000L },
            autoRunTicker = false
        )

        engine.setMode(FocusMode.STOPWATCH)
        engine.startOrResume()
        repeat(45) { engine.tickOneSecond() }
        engine.stopAndSave()
        scope.advanceUntilIdle()
        assertEquals(0, saved.size)

        engine.linkTask(42L, "Estudar Kotlin")
        engine.startOrResume()
        repeat(65) { engine.tickOneSecond() }
        engine.stopAndSave()
        scope.advanceUntilIdle()

        assertEquals(FocusPhase.IDLE, engine.state.value.phase)
        assertEquals(1, saved.size)
        assertEquals(FocusMode.STOPWATCH, saved.first().mode)
        assertEquals(42L, saved.first().taskId)
        assertEquals(65, saved.first().netFocusSeconds)
        assertTrue(saved.first().isCompleted)
    }

    @Test
    fun `autoStartBreak transitions directly from Pomodoro completion into Break`() = runTest {
        val saved = mutableListOf<FocusSessionEntity>()
        val scope = TestScope(testScheduler)
        val engine = FocusTimerEngine(
            scope = scope,
            onPersistSession = { saved.add(it) },
            timeProvider = { 3_000L },
            autoRunTicker = false,
            autoStartBreakProvider = { true },
            autoStartNextPomodoroProvider = { false }
        )

        engine.selectPreset(focusMinutes = 1, breakMinutes = 5)
        engine.startOrResume()
        repeat(60) { engine.tickOneSecond() }
        scope.advanceUntilIdle()

        assertEquals(1, saved.size)
        assertTrue(saved.first().isCompleted)
        assertEquals(FocusPhase.BREAK_RUNNING, engine.state.value.phase)
        assertEquals(5 * 60, engine.state.value.remainingSeconds)
    }

    @Test
    fun `autoStartNextPomodoro transitions directly from Break completion into Pomodoro`() = runTest {
        val scope = TestScope(testScheduler)
        val engine = FocusTimerEngine(
            scope = scope,
            onPersistSession = {},
            timeProvider = { 4_000L },
            autoRunTicker = false,
            autoStartBreakProvider = { true },
            autoStartNextPomodoroProvider = { true }
        )

        engine.selectPreset(focusMinutes = 2, breakMinutes = 1)
        engine.startOrResume()
        repeat(120) { engine.tickOneSecond() }
        assertEquals(FocusPhase.BREAK_RUNNING, engine.state.value.phase)

        repeat(60) { engine.tickOneSecond() }
        assertEquals(FocusPhase.RUNNING, engine.state.value.phase)
        assertEquals(FocusMode.POMODORO, engine.state.value.mode)
        assertEquals(2 * 60, engine.state.value.remainingSeconds)
    }
}
