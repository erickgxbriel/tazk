package com.aionfy.app.ui.tasks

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

class TaskReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? AionfyApplication ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    Intent.ACTION_BOOT_COMPLETED -> {
                        val tasks = app.container.repository.getScheduledActiveTasks()
                        tasks.forEach { app.container.taskReminderScheduler.schedule(it) }
                    }
                    ACTION_TASK_REMINDER -> {
                        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                        val fallbackTitle = intent.getStringExtra(EXTRA_TASK_TITLE)
                        if (taskId > 0L) {
                            val task = app.container.repository.getTaskById(taskId)
                            if (task != null && !task.isCompleted) {
                                postTaskNotification(context, task.id, task.title)
                            } else if (task == null && !fallbackTitle.isNullOrBlank()) {
                                postTaskNotification(context, taskId, fallbackTitle)
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postTaskNotification(context: Context, taskId: Long, title: String) {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPermission) return

        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.tasks_notif_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.tasks_notif_channel_desc)
            }
            manager.createNotificationChannel(channel)
        }

        val openIntent = PendingIntent.getActivity(
            context,
            (10_000 + taskId).toInt(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tazk)
            .setContentTitle(title)
            .setContentText(context.getString(R.string.task_reminder_body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()

        manager.notify(3000 + taskId.toInt(), notification)
    }

    companion object {
        const val ACTION_TASK_REMINDER = "com.tazk.app.tasks.REMINDER"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TASK_TITLE = "extra_task_title"
        private const val CHANNEL_ID = "tazk_tasks"
    }
}
