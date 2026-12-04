package com.aionfy.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.aionfy.app.AionfyApplication
import com.aionfy.app.MainActivity
import com.aionfy.app.R
import com.aionfy.app.data.local.TaskEntity
import com.aionfy.app.data.local.TaskRecurrenceRule
import com.aionfy.app.domain.TaskRecurrenceCalculator
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TazkTodayWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val openAppPi = PendingIntent.getActivity(
            context,
            200,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_TAB, "TASKS")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val quickAddPi = PendingIntent.getActivity(
            context,
            202,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_QUICK_ADD, true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleTemplatePi = PendingIntent.getBroadcast(
            context,
            201,
            Intent(context, TazkTodayWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_TASK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )

        appWidgetIds.forEach { appWidgetId ->
            val serviceIntent = Intent(context, TazkTodayWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }

            val views = RemoteViews(context.packageName, R.layout.widget_tazk_today).apply {
                setRemoteAdapter(R.id.widget_list, serviceIntent)
                setEmptyView(R.id.widget_list, R.id.widget_empty)
                setOnClickPendingIntent(R.id.widget_title, openAppPi)
                setOnClickPendingIntent(R.id.widget_add_btn, quickAddPi)
                setPendingIntentTemplate(R.id.widget_list, toggleTemplatePi)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = (context.applicationContext as AionfyApplication).container.repository
                val count = repo.getTodayAndOverdueTasksOnce(LocalDate.now().toEpochDay()).size
                appWidgetIds.forEach { id ->
                    val countUpdate = RemoteViews(context.packageName, R.layout.widget_tazk_today).apply {
                        setTextViewText(R.id.widget_count, if (count > 0) "$count" else "")
                    }
                    appWidgetManager.partiallyUpdateAppWidget(id, countUpdate)
                }
            } finally {
                runCatching { pendingResult.finish() }
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_TASK) {
            val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
            if (taskId <= 0L) return

            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val container = (context.applicationContext as AionfyApplication).container
                    val repo = container.repository
                    val scheduler = container.taskReminderScheduler
                    val task = repo.getTaskById(taskId) ?: return@launch
                    if (!task.isCompleted) {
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
                                    priority = task.priority,
                                    dueDateEpochDay = nextDay,
                                    dueTimeMinutes = task.dueTimeMinutes,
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
                    requestUpdate(context)
                } finally {
                    runCatching { pendingResult.finish() }
                }
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_TASK = "com.tazk.app.widget.ACTION_TOGGLE_TASK"
        const val EXTRA_TASK_ID = "extra_task_id"

        fun requestUpdate(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, TazkTodayWidgetProvider::class.java)
            val ids = appWidgetManager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            appWidgetManager.notifyAppWidgetViewDataChanged(ids, R.id.widget_list)
            val updateIntent = Intent(context, TazkTodayWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(updateIntent)
        }
    }
}
