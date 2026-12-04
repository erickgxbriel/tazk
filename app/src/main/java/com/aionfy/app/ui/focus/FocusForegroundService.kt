package com.aionfy.app.ui.focus

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.service.quicksettings.TileService
import androidx.core.app.NotificationCompat
import com.aionfy.app.AionfyApplication
import com.aionfy.app.MainActivity
import com.aionfy.app.R
import com.aionfy.app.data.FocusAlertMode
import com.aionfy.app.widget.TazkFocusWidgetProvider
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class FocusForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectorJob: Job? = null
    private var lastAlertedPhase: FocusPhase? = null
    private var lastTilePhase: FocusPhase? = null
    private var lastWidgetMinute: Int = -1

    private val engine: FocusTimerEngine
        get() = (application as AionfyApplication).container.focusTimerEngine

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_PAUSE -> engine.togglePlayPause()
            ACTION_STOP -> {
                engine.stopAndSave()
                cancelAlarmNotification(this)
                stopSelfCleanly()
                return START_NOT_STICKY
            }
            ACTION_START_BREAK -> {
                cancelAlarmNotification(this)
                engine.startBreakFromAlert()
            }
            ACTION_START_NEXT -> {
                cancelAlarmNotification(this)
                engine.startNextPomodoroFromAlert()
            }
            ACTION_DISMISS_ALARM -> {
                cancelAlarmNotification(this)
                engine.dismissCompletionToIdle()
                stopSelfCleanly()
                return START_NOT_STICKY
            }
        }

        val currentState = engine.state.value
        if (currentState.phase == FocusPhase.IDLE) {
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        startForeground(
            NOTIFICATION_ID,
            buildOngoingNotification(currentState),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        )

        if (collectorJob == null) {
            collectorJob = serviceScope.launch {
                val manager = getSystemService(NotificationManager::class.java)
                engine.state.collect { state ->
                    val currentMinute = state.displaySeconds / 60
                    val phaseChanged = lastTilePhase != state.phase
                    if (phaseChanged) {
                        lastTilePhase = state.phase
                        requestTileRefresh()
                    }
                    if (phaseChanged || lastWidgetMinute != currentMinute) {
                        lastWidgetMinute = currentMinute
                        TazkFocusWidgetProvider.requestUpdate(this@FocusForegroundService)
                    }
                    when (state.phase) {
                        FocusPhase.IDLE -> {
                            lastAlertedPhase = null
                            manager.cancel(ALARM_NOTIFICATION_ID)
                            stopSelfCleanly()
                        }
                        FocusPhase.FOCUS_COMPLETED, FocusPhase.BREAK_COMPLETED -> {
                            manager.notify(NOTIFICATION_ID, buildOngoingNotification(state))
                            if (lastAlertedPhase != state.phase) {
                                lastAlertedPhase = state.phase
                                triggerFullScreenAlarm(manager, state)
                            }
                        }
                        else -> {
                            if (lastAlertedPhase != null) {
                                lastAlertedPhase = null
                                manager.cancel(ALARM_NOTIFICATION_ID)
                            }
                            manager.notify(NOTIFICATION_ID, buildOngoingNotification(state))
                        }
                    }
                }
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun stopSelfCleanly() {
        collectorJob?.cancel()
        collectorJob = null
        lastTilePhase = null
        lastWidgetMinute = -1
        requestTileRefresh()
        TazkFocusWidgetProvider.requestUpdate(this)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun requestTileRefresh() {
        runCatching {
            TileService.requestListeningState(
                this,
                ComponentName(this, FocusQuickSettingsTileService::class.java)
            )
        }
    }

    private fun ensureNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.focus_notif_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.focus_notif_channel_desc)
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
            manager.createNotificationChannel(channel)
        }
        if (manager.getNotificationChannel(ALARM_CHANNEL_ID) == null) {
            val alarmChannel = NotificationChannel(
                ALARM_CHANNEL_ID,
                getString(R.string.focus_alarm_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.focus_alarm_channel_desc)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(alarmChannel)
        }
        if (manager.getNotificationChannel(ALARM_VIBRATE_CHANNEL_ID) == null) {
            val vibrateChannel = NotificationChannel(
                ALARM_VIBRATE_CHANNEL_ID,
                getString(R.string.focus_alarm_vibrate_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.focus_alarm_channel_desc)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null)
                enableVibration(true)
            }
            manager.createNotificationChannel(vibrateChannel)
        }
        if (manager.getNotificationChannel(ALARM_SILENT_CHANNEL_ID) == null) {
            val silentChannel = NotificationChannel(
                ALARM_SILENT_CHANNEL_ID,
                getString(R.string.focus_alarm_silent_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.focus_alarm_channel_desc)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null)
                enableVibration(false)
            }
            manager.createNotificationChannel(silentChannel)
        }
    }

    private fun triggerFullScreenAlarm(manager: NotificationManager, state: FocusTimerState) {
        val isFocusDone = state.phase == FocusPhase.FOCUS_COMPLETED
        val alarmIntent = Intent(this, FocusAlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val fullScreenPi = PendingIntent.getActivity(
            this,
            10,
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val primaryIntent = PendingIntent.getService(
            this,
            11,
            Intent(this, FocusForegroundService::class.java).apply {
                action = if (isFocusDone) ACTION_START_BREAK else ACTION_START_NEXT
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val dismissIntent = PendingIntent.getService(
            this,
            12,
            Intent(this, FocusForegroundService::class.java).apply {
                action = ACTION_DISMISS_ALARM
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = getString(
            if (isFocusDone) R.string.focus_done_title else R.string.break_done_title
        )
        val body = if (isFocusDone) {
            val mins = getString(R.string.focus_done_subtitle_fmt, state.focusDurationMinutes)
            state.linkedTaskTitle?.let { "$it • $mins" } ?: mins
        } else {
            getString(R.string.break_done_subtitle)
        }
        val primaryLabel = if (isFocusDone) {
            getString(R.string.focus_start_break_fmt, state.breakDurationMinutes)
        } else {
            getString(R.string.focus_start_next)
        }
        val dismissLabel = getString(
            if (isFocusDone) R.string.focus_done_dismiss else R.string.focus_finish
        )

        val alertMode = (application as AionfyApplication).container.userPreferences.focusAlertMode.value
        val alarmChannelId = when (alertMode) {
            FocusAlertMode.SOUND_AND_VIBRATE -> ALARM_CHANNEL_ID
            FocusAlertMode.VIBRATE_ONLY -> ALARM_VIBRATE_CHANNEL_ID
            FocusAlertMode.SILENT -> ALARM_SILENT_CHANNEL_ID
        }

        val alarmNotification = NotificationCompat.Builder(this, alarmChannelId)
            .setSmallIcon(R.drawable.ic_stat_tazk)
            .setContentTitle(title)
            .setContentText(body)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setOngoing(true)
            .setContentIntent(fullScreenPi)
            .setFullScreenIntent(fullScreenPi, true)
            .addAction(0, primaryLabel, primaryIntent)
            .addAction(0, dismissLabel, dismissIntent)
            .build()

        manager.notify(ALARM_NOTIFICATION_ID, alarmNotification)
        runCatching { startActivity(alarmIntent) }
    }

    private fun buildOngoingNotification(state: FocusTimerState): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FocusForegroundService::class.java).apply { action = ACTION_TOGGLE_PAUSE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, FocusForegroundService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isRunning = state.phase == FocusPhase.RUNNING || state.phase == FocusPhase.BREAK_RUNNING
        val phaseLabel = when (state.phase) {
            FocusPhase.RUNNING -> getString(R.string.focus_phase_focus)
            FocusPhase.PAUSED -> getString(R.string.focus_phase_paused)
            FocusPhase.BREAK_RUNNING -> getString(R.string.focus_phase_break)
            FocusPhase.BREAK_PAUSED -> getString(R.string.focus_phase_paused)
            FocusPhase.FOCUS_COMPLETED -> getString(R.string.focus_done_title)
            FocusPhase.BREAK_COMPLETED -> getString(R.string.break_done_title)
            FocusPhase.IDLE -> getString(R.string.focus_phase_ready)
        }

        val timeText = formatTimerSeconds(state.displaySeconds)
        val title = "$phaseLabel • $timeText"
        val subtitle = state.linkedTaskTitle ?: getString(R.string.app_name)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tazk)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openAppIntent)
            .addAction(
                0,
                getString(if (isRunning) R.string.focus_pause else R.string.focus_resume),
                toggleIntent
            )
            .addAction(0, getString(R.string.focus_finish), stopIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "tazk_focus_v2"
        private const val ALARM_CHANNEL_ID = "tazk_focus_alarm"
        private const val ALARM_VIBRATE_CHANNEL_ID = "tazk_focus_alarm_vibrate"
        private const val ALARM_SILENT_CHANNEL_ID = "tazk_focus_alarm_silent"
        private const val NOTIFICATION_ID = 1001
        private const val ALARM_NOTIFICATION_ID = 1002
        private const val ACTION_START_OR_SYNC = "com.tazk.app.focus.START"
        private const val ACTION_TOGGLE_PAUSE = "com.tazk.app.focus.TOGGLE_PAUSE"
        private const val ACTION_STOP = "com.tazk.app.focus.STOP"
        private const val ACTION_START_BREAK = "com.tazk.app.focus.START_BREAK"
        private const val ACTION_START_NEXT = "com.tazk.app.focus.START_NEXT"
        private const val ACTION_DISMISS_ALARM = "com.tazk.app.focus.DISMISS_ALARM"

        fun sync(context: Context) {
            val intent = Intent(context, FocusForegroundService::class.java).apply {
                action = ACTION_START_OR_SYNC
            }
            context.startForegroundService(intent)
        }

        fun cancelAlarmNotification(context: Context) {
            context.getSystemService(NotificationManager::class.java)
                ?.cancel(ALARM_NOTIFICATION_ID)
        }
    }
}

fun formatTimerSeconds(totalSeconds: Int): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }
}
