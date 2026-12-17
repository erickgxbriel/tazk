package com.tazk.app

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TazkApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Pre-warm preferences and Room database off the main thread during cold start,
        // and re-sync reminders so legacy AlarmClock entries are migrated to exact alarms.
        appScope.launch {
            container.userPreferences
            val repo = container.repository
            runCatching {
                repo.getHabitsWithReminders().forEach { habit ->
                    container.habitReminderScheduler.schedule(habit)
                }
                repo.getScheduledActiveTasks().forEach { task ->
                    container.taskReminderScheduler.schedule(task)
                }
            }
        }
    }
}
