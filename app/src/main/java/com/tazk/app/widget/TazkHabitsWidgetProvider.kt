package com.tazk.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.tazk.app.MainActivity
import com.tazk.app.R
import com.tazk.app.TazkApplication
import com.tazk.app.data.local.HabitFrequencyType
import com.tazk.app.domain.HabitStreakCalculator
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

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = (context.applicationContext as TazkApplication).container.repository
                val todayDate = LocalDate.now()
                val today = todayDate.toEpochDay()
                val todayDow = todayDate.dayOfWeek.value
                val habits = repo.getActiveHabitsOnce().filter { h ->
                    when (h.frequencyType) {
                        HabitFrequencyType.DAILY, HabitFrequencyType.X_PER_WEEK -> true
                        HabitFrequencyType.SPECIFIC_DAYS ->
                            HabitStreakCalculator.isDayScheduled(h.daysMask, todayDow)
                    }
                }
                val logsByHabit = repo.getAllHabitLogsOnce().groupBy({ it.habitId }, { it.epochDay })
                val itemsBuilder = RemoteViews.RemoteCollectionItems.Builder()
                    .setHasStableIds(true)
                    .setViewTypeCount(1)
                var doneCount = 0

                habits.forEach { habit ->
                    val completedDays = logsByHabit[habit.id].orEmpty().toSet()
                    val completedToday = today in completedDays
                    if (completedToday) doneCount++
                    val streak = HabitStreakCalculator.calculateCurrentStreak(habit, completedDays, today)

                    val rv = RemoteViews(context.packageName, R.layout.widget_tazk_habits_item).apply {
                        setImageViewResource(
                            R.id.widget_habit_check,
                            if (completedToday) R.drawable.bg_widget_check_done else R.drawable.bg_widget_check_circle
                        )
                        setTextViewText(R.id.widget_habit_name, habit.name)
                        setTextColor(
                            R.id.widget_habit_name,
                            if (completedToday) Color.parseColor("#8E8E93") else Color.parseColor("#F5F5F7")
                        )
                        setTextViewText(
                            R.id.widget_habit_streak,
                            if (streak > 0) "${streak}d" else ""
                        )
                        setOnClickFillInIntent(
                            R.id.widget_habit_item_root,
                            Intent().apply {
                                putExtra(EXTRA_HABIT_ID, habit.id)
                                putExtra(EXTRA_COMPLETED_TODAY, completedToday)
                            }
                        )
                    }
                    itemsBuilder.addItem(habit.id, rv)
                }

                val progressText = if (habits.isNotEmpty()) "$doneCount/${habits.size}" else ""
                val items = itemsBuilder.build()
                appWidgetIds.forEach { id ->
                    val views = RemoteViews(context.packageName, R.layout.widget_tazk_habits).apply {
                        setRemoteAdapter(R.id.widget_habits_list, items)
                        setEmptyView(R.id.widget_habits_list, R.id.widget_habits_empty)
                        setOnClickPendingIntent(R.id.widget_habits_header, openHabitsPi)
                        setPendingIntentTemplate(R.id.widget_habits_list, toggleTemplatePi)
                        setTextViewText(R.id.widget_habits_progress, progressText)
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
        if (intent.action == ACTION_TOGGLE_HABIT) {
            val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
            if (habitId <= 0L) return
            val wasCompleted = intent.getBooleanExtra(EXTRA_COMPLETED_TODAY, false)

            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = (context.applicationContext as TazkApplication).container.repository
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

            val updateIntent = Intent(context, TazkHabitsWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(updateIntent)
        }
    }
}
