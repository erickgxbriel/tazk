package com.aionfy.app.ui.habits

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.aionfy.app.AionfyApplication
import com.aionfy.app.MainActivity
import com.aionfy.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class HabitReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? AionfyApplication ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    Intent.ACTION_BOOT_COMPLETED -> {
                        val habits = app.container.repository.getHabitsWithReminders()
                        habits.forEach { app.container.habitReminderScheduler.schedule(it) }
                    }
                    ACTION_HABIT_REMINDER -> {
                        val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
                        val fallbackName = intent.getStringExtra(EXTRA_HABIT_NAME)
                        if (habitId > 0L) {
                            val habit = app.container.repository.getHabitById(habitId)
                            if (habit != null) {
                                postReminderNotification(context, habit.id, habit.name)
                                app.container.habitReminderScheduler.schedule(habit)
                            } else if (!fallbackName.isNullOrBlank()) {
                                postReminderNotification(context, habitId, fallbackName)
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postReminderNotification(context: Context, habitId: Long, habitName: String) {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPermission) return

        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.habits_notif_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.habits_notif_channel_desc)
            }
            manager.createNotificationChannel(channel)
        }

        val openIntent = PendingIntent.getActivity(
            context,
            habitId.toInt(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tazk)
            .setContentTitle(habitName)
            .setContentText(context.getString(R.string.habit_reminder_body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()

        manager.notify(2000 + habitId.toInt(), notification)
    }

    companion object {
        const val ACTION_HABIT_REMINDER = "com.tazk.app.habits.REMINDER"
        const val EXTRA_HABIT_ID = "extra_habit_id"
        const val EXTRA_HABIT_NAME = "extra_habit_name"
        private const val CHANNEL_ID = "tazk_habits_v2"
    }
}
