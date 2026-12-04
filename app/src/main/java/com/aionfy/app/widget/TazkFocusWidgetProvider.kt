package com.aionfy.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.aionfy.app.AionfyApplication
import com.aionfy.app.MainActivity
import com.aionfy.app.R
import com.aionfy.app.ui.focus.FocusForegroundService
import com.aionfy.app.ui.focus.FocusPhase
import com.aionfy.app.ui.focus.formatTimerSeconds

class TazkFocusWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val state = (context.applicationContext as AionfyApplication).container.focusTimerEngine.state.value
        val phaseLabel = when (state.phase) {
            FocusPhase.RUNNING -> context.getString(R.string.focus_phase_focus)
            FocusPhase.PAUSED -> context.getString(R.string.focus_phase_paused)
            FocusPhase.BREAK_RUNNING -> context.getString(R.string.focus_phase_break)
            FocusPhase.BREAK_PAUSED -> context.getString(R.string.focus_phase_paused)
            FocusPhase.FOCUS_COMPLETED -> context.getString(R.string.focus_done_title)
            FocusPhase.BREAK_COMPLETED -> context.getString(R.string.break_done_title)
            FocusPhase.IDLE -> context.getString(R.string.focus_phase_ready)
        }
        val actionLabel = when (state.phase) {
            FocusPhase.RUNNING, FocusPhase.BREAK_RUNNING -> context.getString(R.string.focus_pause)
            FocusPhase.PAUSED, FocusPhase.BREAK_PAUSED -> context.getString(R.string.focus_resume)
            FocusPhase.FOCUS_COMPLETED -> context.getString(R.string.focus_phase_break)
            FocusPhase.BREAK_COMPLETED, FocusPhase.IDLE -> context.getString(R.string.focus_start)
        }
        val timeText = formatTimerSeconds(state.displaySeconds)

        val openFocusPi = PendingIntent.getActivity(
            context,
            230,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_TAB, "FOCUS")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleFocusPi = PendingIntent.getBroadcast(
            context,
            231,
            Intent(context, TazkFocusWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_FOCUS
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        appWidgetIds.forEach { appWidgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_tazk_focus).apply {
                setTextViewText(R.id.widget_focus_phase, phaseLabel)
                setTextViewText(R.id.widget_focus_time, timeText)
                setTextViewText(R.id.widget_focus_action, actionLabel)
                setOnClickPendingIntent(R.id.widget_focus_info, openFocusPi)
                setOnClickPendingIntent(R.id.widget_focus_action, toggleFocusPi)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_FOCUS) {
            val engine = (context.applicationContext as AionfyApplication).container.focusTimerEngine
            when (engine.state.value.phase) {
                FocusPhase.IDLE,
                FocusPhase.PAUSED,
                FocusPhase.BREAK_PAUSED,
                FocusPhase.RUNNING,
                FocusPhase.BREAK_RUNNING -> engine.togglePlayPause()
                FocusPhase.FOCUS_COMPLETED -> engine.startBreakFromAlert()
                FocusPhase.BREAK_COMPLETED -> engine.startNextPomodoroFromAlert()
            }
            FocusForegroundService.sync(context)
            requestUpdate(context)
        }
    }

    companion object {
        const val ACTION_TOGGLE_FOCUS = "com.tazk.app.widget.ACTION_TOGGLE_FOCUS"

        fun requestUpdate(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, TazkFocusWidgetProvider::class.java)
            val ids = appWidgetManager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            val updateIntent = Intent(context, TazkFocusWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(updateIntent)
        }
    }
}
