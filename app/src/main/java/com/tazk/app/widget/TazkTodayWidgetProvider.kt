package com.tazk.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.tazk.app.MainActivity
import com.tazk.app.R
import com.tazk.app.TazkApplication
import com.tazk.app.data.local.TaskEntity
import com.tazk.app.data.local.TaskRecurrenceRule
import com.tazk.app.domain.TaskRecurrenceCalculator
import java.time.LocalDate
import java.util.Locale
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

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = (context.applicationContext as TazkApplication).container.repository
                val today = LocalDate.now().toEpochDay()
                val tasks = repo.getTodayAndOverdueTasksOnce(today)
                val itemsBuilder = RemoteViews.RemoteCollectionItems.Builder()
                    .setHasStableIds(true)
                    .setViewTypeCount(1)

                tasks.forEach { task ->
                    val isOverdue = task.dueDateEpochDay != null && task.dueDateEpochDay < today
                    val metaText = when {
                        isOverdue -> context.getString(R.string.widget_overdue_tag)
                        task.dueTimeMinutes != null -> {
                            val h = task.dueTimeMinutes / 60
                            val m = task.dueTimeMinutes % 60
                            String.format(Locale.getDefault(), "%02d:%02d", h, m)
                        }
                        else -> ""
                    }
                    val rv = RemoteViews(context.packageName, R.layout.widget_tazk_today_item).apply {
                        setTextViewText(R.id.widget_item_title, task.title)
                        if (metaText.isNotEmpty()) {
                            setViewVisibility(R.id.widget_item_meta, View.VISIBLE)
                            setTextViewText(R.id.widget_item_meta, metaText)
                            setTextColor(
                                R.id.widget_item_meta,
                                if (isOverdue) Color.parseColor("#FF453A") else Color.parseColor("#8E8E93")
                            )
                        } else {
                            setViewVisibility(R.id.widget_item_meta, View.GONE)
                        }
                        setOnClickFillInIntent(
                            R.id.widget_item_root,
                            Intent().apply {
                                putExtra(EXTRA_TASK_ID, task.id)
                            }
                        )
                    }
                    itemsBuilder.addItem(task.id, rv)
                }

                val countText = if (tasks.isNotEmpty()) "${tasks.size}" else ""
                val items = itemsBuilder.build()
                appWidgetIds.forEach { id ->
                    val views = RemoteViews(context.packageName, R.layout.widget_tazk_today).apply {
                        setRemoteAdapter(R.id.widget_list, items)
                        setEmptyView(R.id.widget_list, R.id.widget_empty)
                        setOnClickPendingIntent(R.id.widget_title, openAppPi)
                        setOnClickPendingIntent(R.id.widget_add_btn, quickAddPi)
                        setPendingIntentTemplate(R.id.widget_list, toggleTemplatePi)
                        setTextViewText(R.id.widget_count, countText)
                    }
                    appWidgetManager.updateAppWidget(id, views)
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
                    val container = (context.applicationContext as TazkApplication).container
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

            val updateIntent = Intent(context, TazkTodayWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(updateIntent)
        }
    }
}
