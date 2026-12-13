package com.tazk.app.ui.tasks

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.tazk.app.TazkApplication
import com.tazk.app.MainActivity
import com.tazk.app.R
import com.tazk.app.data.local.TaskEntity
import com.tazk.app.data.local.TaskRecurrenceRule
import com.tazk.app.domain.TaskRecurrenceCalculator
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TaskReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? TazkApplication ?: return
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
                        val offsetMinutes = intent.getIntExtra(EXTRA_OFFSET_MINUTES, 0)
                        if (taskId > 0L) {
                            val task = app.container.repository.getTaskById(taskId)
                            if (task != null && !task.isCompleted) {
                                postTaskNotification(
                                    context = context,
                                    taskId = task.id,
                                    title = task.title,
                                    isAlarm = task.isAlarm && offsetMinutes == 0,
                                    offsetMinutes = offsetMinutes
                                )
                            } else if (task == null && !fallbackTitle.isNullOrBlank()) {
                                postTaskNotification(context, taskId, fallbackTitle, isAlarm = false, offsetMinutes = offsetMinutes)
                            }
                        }
                    }
                    ACTION_COMPLETE_TASK -> {
                        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                        if (taskId > 0L) {
                            cancelNotification(context, taskId)
                            completeTaskWithRecurrence(app, taskId)
                        }
                    }
                    ACTION_SNOOZE_1H -> {
                        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                        if (taskId > 0L) {
                            cancelNotification(context, taskId)
                            val task = app.container.repository.getTaskById(taskId)
                            if (task != null && !task.isCompleted) {
                                app.container.taskReminderScheduler.scheduleSnooze(task, 60)
                            }
                        }
                    }
                    ACTION_POSTPONE_TOMORROW -> {
                        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                        if (taskId > 0L) {
                            cancelNotification(context, taskId)
                            val task = app.container.repository.getTaskById(taskId)
                            if (task != null && !task.isCompleted) {
                                val tomorrow = LocalDate.now().plusDays(1).toEpochDay()
                                val updated = task.copy(dueDateEpochDay = tomorrow)
                                app.container.repository.saveTask(updated)
                                app.container.taskReminderScheduler.schedule(updated)
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postTaskNotification(
        context: Context,
        taskId: Long,
        title: String,
        isAlarm: Boolean,
        offsetMinutes: Int = 0
    ) {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPermission) return

        val manager = context.getSystemService(NotificationManager::class.java)
        ensureChannels(context, manager)

        val openIntent = PendingIntent.getActivity(
            context,
            (10_000 + taskId).toInt(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val completePi = buildActionPendingIntent(context, taskId, ACTION_COMPLETE_TASK, 20_000)
        val snoozePi = buildActionPendingIntent(context, taskId, ACTION_SNOOZE_1H, 30_000)
        val tomorrowPi = buildActionPendingIntent(context, taskId, ACTION_POSTPONE_TOMORROW, 40_000)

        val bodyText = when {
            isAlarm -> context.getString(R.string.task_alarm_subtitle)
            offsetMinutes == 1440 -> context.getString(R.string.notif_task_tomorrow)
            offsetMinutes >= 60 -> context.getString(R.string.notif_task_in_hours, offsetMinutes / 60)
            offsetMinutes > 0 -> context.getString(R.string.notif_task_in_minutes, offsetMinutes)
            else -> context.getString(R.string.task_reminder_body)
        }
        val channelId = if (isAlarm) ALARM_CHANNEL_ID else CHANNEL_ID
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_tazk)
            .setContentTitle(title)
            .setContentText(bodyText)
            .setPriority(if (isAlarm) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(!isAlarm)
            .setOngoing(isAlarm)
            .setContentIntent(openIntent)
            .addAction(0, context.getString(R.string.action_swipe_complete), completePi)
            .addAction(0, context.getString(R.string.task_notif_snooze_1h), snoozePi)
            .addAction(0, context.getString(R.string.action_swipe_tomorrow), tomorrowPi)

        if (isAlarm) {
            val alarmIntent = Intent(context, TaskAlarmActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_TASK_ID, taskId)
                putExtra(EXTRA_TASK_TITLE, title)
            }
            val fullScreenPi = PendingIntent.getActivity(
                context,
                (50_000 + taskId).toInt(),
                alarmIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setFullScreenIntent(fullScreenPi, true)

            manager.notify(3000 + taskId.toInt(), builder.build())
            runCatching { context.startActivity(alarmIntent) }
        } else {
            manager.notify(3000 + taskId.toInt(), builder.build())
        }
    }

    private fun buildActionPendingIntent(
        context: Context,
        taskId: Long,
        action: String,
        requestOffset: Int
    ): PendingIntent = PendingIntent.getBroadcast(
        context,
        requestOffset + taskId.toInt(),
        Intent(context, TaskReminderReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_TASK_ID, taskId)
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun ensureChannels(context: Context, manager: NotificationManager) {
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
        if (manager.getNotificationChannel(ALARM_CHANNEL_ID) == null) {
            val alarmChannel = NotificationChannel(
                ALARM_CHANNEL_ID,
                context.getString(R.string.task_alarm_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.task_alarm_channel_desc)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(alarmChannel)
        }
    }

    companion object {
        const val ACTION_TASK_REMINDER = "com.tazk.app.tasks.REMINDER"
        const val ACTION_COMPLETE_TASK = "com.tazk.app.tasks.ACTION_COMPLETE"
        const val ACTION_SNOOZE_1H = "com.tazk.app.tasks.ACTION_SNOOZE_1H"
        const val ACTION_POSTPONE_TOMORROW = "com.tazk.app.tasks.ACTION_POSTPONE_TOMORROW"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_TASK_TITLE = "extra_task_title"
        const val EXTRA_OFFSET_MINUTES = "extra_offset_minutes"
        private const val CHANNEL_ID = "tazk_tasks"
        private const val ALARM_CHANNEL_ID = "tazk_task_alarm"

        fun cancelNotification(context: Context, taskId: Long) {
            context.getSystemService(NotificationManager::class.java)
                ?.cancel(3000 + taskId.toInt())
        }

        suspend fun completeTaskWithRecurrence(app: TazkApplication, taskId: Long) {
            val repo = app.container.repository
            val scheduler = app.container.taskReminderScheduler
            val task = repo.getTaskById(taskId) ?: return
            if (task.isCompleted) return

            val updated = task.copy(
                isCompleted = true,
                completedAtMillis = System.currentTimeMillis()
            )
            repo.saveTask(updated)
            scheduler.schedule(updated)

            if (task.recurrenceRule != TaskRecurrenceRule.NONE) {
                val baseDay = task.dueDateEpochDay ?: LocalDate.now().toEpochDay()
                val nextDay = TaskRecurrenceCalculator.nextDueEpochDay(baseDay, task.recurrenceRule)
                if (nextDay != null) {
                    val nextTask = TaskEntity(
                        title = task.title,
                        notes = task.notes,
                        tags = task.tags,
                        isAlarm = task.isAlarm,
                        priority = task.priority,
                        dueDateEpochDay = nextDay,
                        dueTimeMinutes = task.dueTimeMinutes,
                        durationMinutes = task.durationMinutes,
                        reminderOffsetsMinutes = task.reminderOffsetsMinutes,
                        recurrenceRule = task.recurrenceRule
                    )
                    val nextId = repo.saveTask(nextTask)
                    val subtasks = repo.getSubtasksForTask(task.id)
                    if (subtasks.isNotEmpty()) {
                        repo.replaceSubtasksForTask(
                            nextId,
                            subtasks.map { it.copy(id = 0, taskId = nextId, isCompleted = false) }
                        )
                    }
                    scheduler.schedule(nextTask.copy(id = nextId))
                }
            }
        }
    }
}
