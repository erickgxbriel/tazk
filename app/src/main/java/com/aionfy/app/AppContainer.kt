package com.aionfy.app

import android.content.Context
import androidx.room.withTransaction
import com.aionfy.app.data.AionfyRepository
import com.aionfy.app.data.UserPreferences
import com.aionfy.app.data.local.AionfyDatabase
import com.aionfy.app.ui.focus.FocusTimerEngine
import com.aionfy.app.ui.habits.HabitReminderScheduler
import com.aionfy.app.ui.tasks.TaskReminderScheduler

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val userPreferences: UserPreferences by lazy {
        UserPreferences(appContext)
    }

    private val database: AionfyDatabase by lazy {
        AionfyDatabase.build(appContext)
    }

    val repository: AionfyRepository by lazy {
        AionfyRepository(
            taskDao = database.taskDao(),
            focusSessionDao = database.focusSessionDao(),
            habitDao = database.habitDao(),
            runInTransaction = { block -> database.withTransaction { block() } }
        )
    }

    val focusTimerEngine: FocusTimerEngine by lazy {
        FocusTimerEngine(
            onPersistSession = { session ->
                repository.saveFocusSession(session)
            }
        )
    }

    val taskReminderScheduler: TaskReminderScheduler by lazy {
        TaskReminderScheduler(appContext)
    }

    val habitReminderScheduler: HabitReminderScheduler by lazy {
        HabitReminderScheduler(appContext)
    }
}
