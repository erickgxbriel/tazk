package com.tazk.app

import android.content.Context
import androidx.room.withTransaction
import com.tazk.app.data.AutoBackupManager
import com.tazk.app.data.SyncthingFolderSyncManager
import com.tazk.app.data.TazkRepository
import com.tazk.app.data.UserPreferences
import com.tazk.app.data.local.FocusMode
import com.tazk.app.data.local.TazkDatabase
import com.tazk.app.ui.focus.FocusTimerEngine
import com.tazk.app.ui.habits.HabitReminderScheduler
import com.tazk.app.ui.tasks.TaskReminderScheduler
import com.tazk.app.widget.TazkHabitsWidgetProvider
import com.tazk.app.widget.TazkTodayWidgetProvider

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val userPreferences: UserPreferences by lazy {
        UserPreferences(appContext)
    }

    private val database: TazkDatabase by lazy {
        TazkDatabase.build(appContext)
    }

    val repository: TazkRepository by lazy {
        TazkRepository(
            taskDao = database.taskDao(),
            subtaskDao = database.subtaskDao(),
            noteDao = database.noteDao(),
            focusSessionDao = database.focusSessionDao(),
            habitDao = database.habitDao(),
            smartFilterDao = database.smartFilterDao(),
            runInTransaction = { block -> database.withTransaction { block() } },
            onTasksChanged = { TazkTodayWidgetProvider.requestUpdate(appContext) },
            onHabitsChanged = { TazkHabitsWidgetProvider.requestUpdate(appContext) }
        )
    }

    val autoBackupManager: AutoBackupManager by lazy {
        AutoBackupManager(appContext, repository, userPreferences)
    }

    val syncthingFolderSyncManager: SyncthingFolderSyncManager by lazy {
        SyncthingFolderSyncManager(appContext, repository)
    }

    val focusTimerEngine: FocusTimerEngine by lazy {
        FocusTimerEngine(
            onPersistSession = { session ->
                repository.saveFocusSession(session)
                if (session.mode == FocusMode.POMODORO && session.isCompleted && session.taskId != null) {
                    repository.incrementTaskCompletedPomodoros(session.taskId)
                }
            },
            autoStartBreakProvider = { userPreferences.autoStartBreak.value },
            autoStartNextPomodoroProvider = { userPreferences.autoStartNextPomodoro.value }
        )
    }

    val taskReminderScheduler: TaskReminderScheduler by lazy {
        TaskReminderScheduler(appContext)
    }

    val habitReminderScheduler: HabitReminderScheduler by lazy {
        HabitReminderScheduler(appContext)
    }
}
