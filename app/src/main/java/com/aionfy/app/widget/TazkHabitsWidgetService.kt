package com.aionfy.app.widget

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Binder
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.aionfy.app.AionfyApplication
import com.aionfy.app.R
import com.aionfy.app.data.local.HabitEntity
import com.aionfy.app.data.local.HabitFrequencyType
import com.aionfy.app.domain.HabitStreakCalculator
import java.time.LocalDate
import kotlinx.coroutines.runBlocking

private data class HabitWidgetItem(
    val habit: HabitEntity,
    val completedToday: Boolean,
    val streak: Int
)

class TazkHabitsWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        TazkHabitsViewsFactory(applicationContext)
}

private class TazkHabitsViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var items: List<HabitWidgetItem> = emptyList()

    override fun onCreate() = Unit

    override fun onDataSetChanged() {
        val identityToken = Binder.clearCallingIdentity()
        try {
            val repo = (context.applicationContext as AionfyApplication).container.repository
            val todayDate = LocalDate.now()
            val today = todayDate.toEpochDay()
            val todayDow = todayDate.dayOfWeek.value

            val (habits, logs) = runBlocking {
                repo.getAllHabitsOnce() to repo.getAllHabitLogsOnce()
            }
            val logsByHabit = logs.groupBy({ it.habitId }, { it.epochDay })

            items = habits
                .filter { h ->
                    when (h.frequencyType) {
                        HabitFrequencyType.DAILY, HabitFrequencyType.X_PER_WEEK -> true
                        HabitFrequencyType.SPECIFIC_DAYS ->
                            HabitStreakCalculator.isDayScheduled(h.daysMask, todayDow)
                    }
                }
                .map { h ->
                    val completedDays = logsByHabit[h.id].orEmpty().toSet()
                    HabitWidgetItem(
                        habit = h,
                        completedToday = today in completedDays,
                        streak = HabitStreakCalculator.calculateCurrentStreak(h, completedDays, today)
                    )
                }
        } finally {
            Binder.restoreCallingIdentity(identityToken)
        }
    }

    override fun onDestroy() {
        items = emptyList()
    }

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews {
        val item = items.getOrNull(position) ?: return loadingView
        val rv = RemoteViews(context.packageName, R.layout.widget_tazk_habits_item)
        rv.setImageViewResource(
            R.id.widget_habit_check,
            if (item.completedToday) R.drawable.bg_widget_check_done else R.drawable.bg_widget_check_circle
        )
        rv.setTextViewText(R.id.widget_habit_name, item.habit.name)
        rv.setTextColor(
            R.id.widget_habit_name,
            if (item.completedToday) Color.parseColor("#8E8E93") else Color.parseColor("#F5F5F7")
        )
        rv.setTextViewText(
            R.id.widget_habit_streak,
            if (item.streak > 0) "${item.streak}d" else ""
        )

        val fillInIntent = Intent().apply {
            putExtra(TazkHabitsWidgetProvider.EXTRA_HABIT_ID, item.habit.id)
            putExtra(TazkHabitsWidgetProvider.EXTRA_COMPLETED_TODAY, item.completedToday)
        }
        rv.setOnClickFillInIntent(R.id.widget_habit_item_root, fillInIntent)
        return rv
    }

    override fun getLoadingView(): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_tazk_habits_item)

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = items.getOrNull(position)?.habit?.id ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}
