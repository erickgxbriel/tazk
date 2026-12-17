package com.tazk.app.ui.tasks

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.tazk.app.MainActivity
import com.tazk.app.data.local.TaskEntity
import com.tazk.app.domain.TaskReminderOffsets
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class TaskReminderScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun schedule(task: TaskEntity) {
        cancel(task.id)
        val epochDay = task.dueDateEpochDay
        val timeMinutes = task.dueTimeMinutes
        if (task.isCompleted || epochDay == null || timeMinutes == null) {
            return
        }

        val date = LocalDate.ofEpochDay(epochDay)
        val time = LocalTime.of(timeMinutes / 60, timeMinutes % 60)
        val dueTime = ZonedDateTime.of(date, time, ZoneId.systemDefault())
        val now = ZonedDateTime.now()

        val offsets = TaskReminderOffsets.parse(task.reminderOffsetsMinutes)
        for (offsetMinutes in offsets) {
            val triggerTime = dueTime.minusMinutes(offsetMinutes.toLong())
            if (!triggerTime.isAfter(now)) continue

            val triggerAtMillis = triggerTime.toInstant().toEpochMilli()
            val pendingIntent = buildPendingIntent(task.id, task.title, offsetMinutes)

            if (alarmManager.canScheduleExactAlarms()) {
                if (task.isAlarm) {
                    val showIntent = PendingIntent.getActivity(
                        context,
                        (10_000 + task.id).toInt(),
                        Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                        },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    alarmManager.setAlarmClock(
                        AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                        pendingIntent
                    )
                } else {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }
    }

    fun scheduleSnooze(task: TaskEntity, delayMinutes: Int) {
        if (task.isCompleted) return
        val triggerAtMillis = System.currentTimeMillis() + delayMinutes * 60_000L
        val pendingIntent = buildPendingIntent(task.id, task.title, 0)

        if (alarmManager.canScheduleExactAlarms()) {
            if (task.isAlarm) {
                val showIntent = PendingIntent.getActivity(
                    context,
                    (10_000 + task.id).toInt(),
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                    pendingIntent
                )
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancel(taskId: Long) {
        TaskReminderOffsets.KNOWN_PRESETS.forEach { offset ->
            cancelRequestCode(requestCodeFor(taskId, offset))
        }
        cancelRequestCode((10_000 + taskId).toInt())
    }

    private fun cancelRequestCode(reqCode: Int) {
        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            action = TaskReminderReceiver.ACTION_TASK_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private fun requestCodeFor(taskId: Long, offsetMinutes: Int): Int {
        return (10_000L + taskId * 31L + offsetMinutes.toLong()).toInt()
    }

    private fun buildPendingIntent(taskId: Long, title: String, offsetMinutes: Int): PendingIntent {
        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            action = TaskReminderReceiver.ACTION_TASK_REMINDER
            putExtra(TaskReminderReceiver.EXTRA_TASK_ID, taskId)
            putExtra(TaskReminderReceiver.EXTRA_TASK_TITLE, title)
            putExtra(TaskReminderReceiver.EXTRA_OFFSET_MINUTES, offsetMinutes)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeFor(taskId, offsetMinutes),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
