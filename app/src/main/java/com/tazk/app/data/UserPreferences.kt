package com.tazk.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class FocusAlertMode {
    SOUND_AND_VIBRATE,
    VIBRATE_ONLY,
    SILENT
}

class UserPreferences(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("tazk_prefs", Context.MODE_PRIVATE)

    private val _userName = MutableStateFlow(prefs.getString(KEY_USER_NAME, "").orEmpty())
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _focusAlertMode = MutableStateFlow(
        runCatching {
            FocusAlertMode.valueOf(
                prefs.getString(KEY_FOCUS_ALERT_MODE, FocusAlertMode.SOUND_AND_VIBRATE.name)
                    ?: FocusAlertMode.SOUND_AND_VIBRATE.name
            )
        }.getOrDefault(FocusAlertMode.SOUND_AND_VIBRATE)
    )
    val focusAlertMode: StateFlow<FocusAlertMode> = _focusAlertMode.asStateFlow()

    private val _autoStartBreak = MutableStateFlow(prefs.getBoolean(KEY_AUTO_START_BREAK, false))
    val autoStartBreak: StateFlow<Boolean> = _autoStartBreak.asStateFlow()

    private val _autoStartNextPomodoro =
        MutableStateFlow(prefs.getBoolean(KEY_AUTO_START_NEXT_POMODORO, false))
    val autoStartNextPomodoro: StateFlow<Boolean> = _autoStartNextPomodoro.asStateFlow()

    private val _autoBackupTreeUri = MutableStateFlow(prefs.getString(KEY_AUTO_BACKUP_TREE_URI, null))
    val autoBackupTreeUri: StateFlow<String?> = _autoBackupTreeUri.asStateFlow()

    private val _autoBackupEnabled = MutableStateFlow(prefs.getBoolean(KEY_AUTO_BACKUP_ENABLED, false))
    val autoBackupEnabled: StateFlow<Boolean> = _autoBackupEnabled.asStateFlow()

    private val _lastBackupMillis = MutableStateFlow(prefs.getLong(KEY_LAST_BACKUP_MILLIS, 0L))
    val lastBackupMillis: StateFlow<Long> = _lastBackupMillis.asStateFlow()

    private val _syncthingTreeUri = MutableStateFlow(prefs.getString(KEY_SYNCTHING_TREE_URI, null))
    val syncthingTreeUri: StateFlow<String?> = _syncthingTreeUri.asStateFlow()

    private val _lastSyncMillis = MutableStateFlow(prefs.getLong(KEY_LAST_SYNC_MILLIS, 0L))
    val lastSyncMillis: StateFlow<Long> = _lastSyncMillis.asStateFlow()

    private val _autoSyncEnabled = MutableStateFlow(prefs.getBoolean(KEY_AUTO_SYNC_ENABLED, true))
    val autoSyncEnabled: StateFlow<Boolean> = _autoSyncEnabled.asStateFlow()

    private val _lastSyncPeerCount = MutableStateFlow(prefs.getInt(KEY_LAST_SYNC_PEER_COUNT, 0))
    val lastSyncPeerCount: StateFlow<Int> = _lastSyncPeerCount.asStateFlow()

    private val _notesGridEnabled = MutableStateFlow(prefs.getBoolean(KEY_NOTES_GRID_ENABLED, false))
    val notesGridEnabled: StateFlow<Boolean> = _notesGridEnabled.asStateFlow()

    private val _habitsCompactMode = MutableStateFlow(prefs.getBoolean(KEY_HABITS_COMPACT_MODE, false))
    val habitsCompactMode: StateFlow<Boolean> = _habitsCompactMode.asStateFlow()

    fun setUserName(name: String) {
        val cleaned = name.trim()
        prefs.edit().putString(KEY_USER_NAME, cleaned).apply()
        _userName.value = cleaned
    }

    fun setFocusAlertMode(mode: FocusAlertMode) {
        prefs.edit().putString(KEY_FOCUS_ALERT_MODE, mode.name).apply()
        _focusAlertMode.value = mode
    }

    fun setAutoStartBreak(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_START_BREAK, enabled).apply()
        _autoStartBreak.value = enabled
    }

    fun setAutoStartNextPomodoro(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_START_NEXT_POMODORO, enabled).apply()
        _autoStartNextPomodoro.value = enabled
    }

    fun setAutoBackupFolder(treeUri: String?) {
        prefs.edit().putString(KEY_AUTO_BACKUP_TREE_URI, treeUri).apply()
        _autoBackupTreeUri.value = treeUri
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_BACKUP_ENABLED, enabled).apply()
        _autoBackupEnabled.value = enabled
    }

    fun setLastBackupMillis(millis: Long) {
        prefs.edit().putLong(KEY_LAST_BACKUP_MILLIS, millis).apply()
        _lastBackupMillis.value = millis
    }

    fun setSyncthingFolder(treeUri: String?) {
        prefs.edit().putString(KEY_SYNCTHING_TREE_URI, treeUri).apply()
        _syncthingTreeUri.value = treeUri
    }

    fun setLastSyncMillis(millis: Long) {
        prefs.edit().putLong(KEY_LAST_SYNC_MILLIS, millis).apply()
        _lastSyncMillis.value = millis
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SYNC_ENABLED, enabled).apply()
        _autoSyncEnabled.value = enabled
    }

    fun setLastSyncInfo(millis: Long, peerCount: Int) {
        prefs.edit()
            .putLong(KEY_LAST_SYNC_MILLIS, millis)
            .putInt(KEY_LAST_SYNC_PEER_COUNT, peerCount)
            .apply()
        _lastSyncMillis.value = millis
        _lastSyncPeerCount.value = peerCount
    }

    fun setNotesGridEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTES_GRID_ENABLED, enabled).apply()
        _notesGridEnabled.value = enabled
    }

    fun setHabitsCompactMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HABITS_COMPACT_MODE, enabled).apply()
        _habitsCompactMode.value = enabled
    }

    private companion object {
        const val KEY_USER_NAME = "user_name"
        const val KEY_FOCUS_ALERT_MODE = "focus_alert_mode"
        const val KEY_AUTO_START_BREAK = "auto_start_break"
        const val KEY_AUTO_START_NEXT_POMODORO = "auto_start_next_pomodoro"
        const val KEY_AUTO_BACKUP_TREE_URI = "auto_backup_tree_uri"
        const val KEY_AUTO_BACKUP_ENABLED = "auto_backup_enabled"
        const val KEY_LAST_BACKUP_MILLIS = "last_backup_millis"
        const val KEY_SYNCTHING_TREE_URI = "syncthing_tree_uri"
        const val KEY_LAST_SYNC_MILLIS = "last_sync_millis"
        const val KEY_AUTO_SYNC_ENABLED = "auto_sync_enabled"
        const val KEY_LAST_SYNC_PEER_COUNT = "last_sync_peer_count"
        const val KEY_NOTES_GRID_ENABLED = "notes_grid_enabled"
        const val KEY_HABITS_COMPACT_MODE = "habits_compact_mode"
    }
}
