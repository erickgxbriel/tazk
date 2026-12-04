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
import com.aionfy.app.data.local.HabitFrequencyType
import com.aionfy.app.domain.HabitStreakCalculator
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TazkHabitsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val openHabitsPi = PendingIntent.getActivity(
            context,
            220,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_TAB, "HABITS")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleTemplatePi = PendingIntent.getBroadcast(
            context,
            221,
            Intent(context, TazkHabitsWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_HABIT
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )

        appWidgetIds.forEach { appWidgetId ->
            val serviceIntent = Intent(context, TazkHabitsWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }

            val views = RemoteViews(context.packageName, R.layout.widget_tazk_habits).apply {
                setRemoteAdapter(R.id.widget_habits_list, serviceIntent)
                setEmptyView(R.id.widget_habits_list, R.id.widget_habits_empty)
                setOnClickPendingIntent(R.id.widget_habits_header, openHabitsPi)
                setPendingIntentTemplate(R.id.widget_habits_list, toggleTemplatePi)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = (context.applicationContext as AionfyApplication).container.repository
                val todayDate = LocalDate.now()
                val today = todayDate.toEpochDay()
                val todayDow = todayDate.dayOfWeek.value
                val habits = repo.getAllHabitsOnce().filter { h ->
                    when (h.frequencyType) {
                        HabitFrequencyType.DAILY, HabitFrequencyType.X_PER_WEEK -> true
                        HabitFrequencyType.SPECIFIC_DAYS ->
                            HabitStreakCalculator.isDayScheduled(h.daysMask, todayDow)
                    }
                }
                val completedHabitIds = repo.getAllHabitLogsOnce()
                    .asSequence()
                    .filter { it.epochDay == today }
                    .map { it.habitId }
                    .toSet()
                val doneCount = habits.count { it.id in completedHabitIds }
                val progressText = if (habits.isNotEmpty()) "$doneCount/${habits.size}" else ""
                appWidgetIds.forEach { id ->
                    val progressUpdate = RemoteViews(context.packageName, R.layout.widget_tazk_habits).apply {
                        setTextViewText(R.id.widget_habits_progress, progressText)
                    }
                    appWidgetManager.partiallyUpdateAppWidget(id, progressUpdate)
                }
            } finally {
                runCatching { pendingResult.finish() }
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_HABIT) {
            val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
            if (habitId <= 0L) return
            val wasCompleted = intent.getBooleanExtra(EXTRA_COMPLETED_TODAY, false)

            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = (context.applicationContext as AionfyApplication).container.repository
                    val today = LocalDate.now().toEpochDay()
                    repo.setHabitCompleted(habitId, today, !wasCompleted)
                    requestUpdate(context)
                } finally {
                    runCatching { pendingResult.finish() }
                }
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_HABIT = "com.tazk.app.widget.ACTION_TOGGLE_HABIT"
        const val EXTRA_HABIT_ID = "extra_habit_id"
        const val EXTRA_COMPLETED_TODAY = "extra_completed_today"

        fun requestUpdate(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, TazkHabitsWidgetProvider::class.java)
            val ids = appWidgetManager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            appWidgetManager.notifyAppWidgetViewDataChanged(ids, R.id.widget_habits_list)
            val updateIntent = Intent(context, TazkHabitsWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(updateIntent)
        }
    }
}
