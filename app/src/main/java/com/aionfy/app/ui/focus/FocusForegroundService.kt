package com.aionfy.app.ui.focus

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.aionfy.app.AionfyApplication
import com.aionfy.app.MainActivity
import com.aionfy.app.R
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

    private val engine: FocusTimerEngine
        get() = (application as AionfyApplication).container.focusTimerEngine

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_PAUSE -> engine.togglePlayPause()
            ACTION_STOP -> {
                engine.stopAndSave()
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
            buildNotification(currentState),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        )

        if (collectorJob == null) {
            collectorJob = serviceScope.launch {
                val manager = getSystemService(NotificationManager::class.java)
                engine.state.collect { state ->
                    if (state.phase == FocusPhase.IDLE) {
                        stopSelfCleanly()
                    } else {
                        manager.notify(NOTIFICATION_ID, buildNotification(state))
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
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureNotificationChannel() {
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
    }

    private fun buildNotification(state: FocusTimerState): Notification {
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
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_START_OR_SYNC = "com.tazk.app.focus.START"
        private const val ACTION_TOGGLE_PAUSE = "com.tazk.app.focus.TOGGLE_PAUSE"
        private const val ACTION_STOP = "com.tazk.app.focus.STOP"

        fun sync(context: Context) {
            val intent = Intent(context, FocusForegroundService::class.java).apply {
                action = ACTION_START_OR_SYNC
            }
            context.startForegroundService(intent)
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
