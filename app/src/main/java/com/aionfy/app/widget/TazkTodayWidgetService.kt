package com.aionfy.app.widget

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Binder
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.aionfy.app.AionfyApplication
import com.aionfy.app.R
import com.aionfy.app.data.local.TaskEntity
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.runBlocking

class TazkTodayWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        TazkTodayViewsFactory(applicationContext)
}

private class TazkTodayViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var tasks: List<TaskEntity> = emptyList()

    override fun onCreate() = Unit

    override fun onDataSetChanged() {
        val identityToken = Binder.clearCallingIdentity()
        try {
            val repo = (context.applicationContext as AionfyApplication).container.repository
            val today = LocalDate.now().toEpochDay()
            tasks = runBlocking { repo.getTodayAndOverdueTasksOnce(today) }
        } finally {
            Binder.restoreCallingIdentity(identityToken)
        }
    }

    override fun onDestroy() {
        tasks = emptyList()
    }

    override fun getCount(): Int = tasks.size

    override fun getViewAt(position: Int): RemoteViews {
        val task = tasks.getOrNull(position) ?: return loadingView
        val today = LocalDate.now().toEpochDay()
        val isOverdue = task.dueDateEpochDay != null && task.dueDateEpochDay < today

        val rv = RemoteViews(context.packageName, R.layout.widget_tazk_today_item)
        rv.setTextViewText(R.id.widget_item_title, task.title)

        val metaText = when {
            isOverdue -> context.getString(R.string.widget_overdue_tag)
            task.dueTimeMinutes != null -> {
                val h = task.dueTimeMinutes / 60
                val m = task.dueTimeMinutes % 60
                String.format(Locale.getDefault(), "%02d:%02d", h, m)
            }
            else -> ""
        }
        if (metaText.isNotEmpty()) {
            rv.setViewVisibility(R.id.widget_item_meta, View.VISIBLE)
            rv.setTextViewText(R.id.widget_item_meta, metaText)
            rv.setTextColor(
                R.id.widget_item_meta,
                if (isOverdue) Color.parseColor("#FF453A") else Color.parseColor("#8E8E93")
            )
        } else {
            rv.setViewVisibility(R.id.widget_item_meta, View.GONE)
        }

        val fillInIntent = Intent().apply {
            putExtra(TazkTodayWidgetProvider.EXTRA_TASK_ID, task.id)
        }
        rv.setOnClickFillInIntent(R.id.widget_item_root, fillInIntent)
        return rv
    }

    override fun getLoadingView(): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_tazk_today_item)

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = tasks.getOrNull(position)?.id ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}
