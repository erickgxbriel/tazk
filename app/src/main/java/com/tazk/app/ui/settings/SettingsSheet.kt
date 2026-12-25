package com.tazk.app.ui.settings

import android.Manifest
import android.app.AlarmManager
import android.app.LocaleManager
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.LocaleList
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tazk.app.R
import com.tazk.app.data.TazkRepository
import com.tazk.app.data.AutoBackupManager
import com.tazk.app.data.AutoBackupPolicy
import com.tazk.app.data.BackupManager
import com.tazk.app.data.FocusAlertMode
import com.tazk.app.data.SyncthingFolderSyncManager
import com.tazk.app.data.SyncthingSyncResult
import com.tazk.app.data.UserPreferences
import com.tazk.app.ui.components.FastBottomSheet
import com.tazk.app.ui.components.LiquidGlassSegmentedControl
import com.tazk.app.ui.components.obsidianCard
import com.tazk.app.ui.habits.HabitReminderScheduler
import com.tazk.app.ui.tasks.TaskReminderScheduler
import com.tazk.app.ui.theme.TazkColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class SettingsSubTab {
    GENERAL, DATA_ALERTS
}

@Composable
fun SettingsSheet(
    repository: TazkRepository,
    userPreferences: UserPreferences,
    autoBackupManager: AutoBackupManager,
    syncthingFolderSyncManager: SyncthingFolderSyncManager,
    taskReminderScheduler: TaskReminderScheduler,
    habitReminderScheduler: HabitReminderScheduler,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val savedName by userPreferences.userName.collectAsState()
    val focusAlertMode by userPreferences.focusAlertMode.collectAsState()
    val autoStartBreak by userPreferences.autoStartBreak.collectAsState()
    val autoStartNextPomodoro by userPreferences.autoStartNextPomodoro.collectAsState()
    val autoBackupTreeUri by userPreferences.autoBackupTreeUri.collectAsState()
    val autoBackupEnabled by userPreferences.autoBackupEnabled.collectAsState()
    val lastBackupMillis by userPreferences.lastBackupMillis.collectAsState()
    val syncthingTreeUri by userPreferences.syncthingTreeUri.collectAsState()
    val lastSyncMillis by userPreferences.lastSyncMillis.collectAsState()
    val autoSyncEnabled by userPreferences.autoSyncEnabled.collectAsState()
    val lastSyncPeerCount by userPreferences.lastSyncPeerCount.collectAsState()
    var syncingNow by remember { mutableStateOf(false) }
    var nameInput by remember(savedName) { mutableStateOf(savedName) }
    val localeManager = remember { context.getSystemService(LocaleManager::class.java) }
    val alarmManager = remember { context.getSystemService(AlarmManager::class.java) }
    val notificationManager = remember { context.getSystemService(NotificationManager::class.java) }

    val currentTag = remember(localeManager.applicationLocales) {
        val locales = localeManager.applicationLocales
        val tag = if (!locales.isEmpty) locales[0]?.toLanguageTag() else Locale.getDefault().toLanguageTag()
        when {
            tag?.startsWith("en") == true -> "en"
            tag?.startsWith("es") == true -> "es"
            else -> "pt-BR"
        }
    }

    var notifGranted by remember { mutableStateOf(NotificationTestHelper.hasNotificationPermission(context)) }
    val canExactAlarms = remember { alarmManager.canScheduleExactAlarms() }
    val canFullScreen = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            notificationManager.canUseFullScreenIntent()
        } else {
            true
        }
    }

    val msgTestSent = stringResource(R.string.msg_test_notif_sent)
    val msgExported = stringResource(R.string.msg_backup_exported)
    val msgImported = stringResource(R.string.msg_backup_imported)
    val msgBackupError = stringResource(R.string.msg_backup_error)
    val msgAutoBackupReady = stringResource(R.string.msg_auto_backup_ready)
    val msgCopiedUsdt = stringResource(R.string.msg_copied_usdt)
    val msgCopiedBtc = stringResource(R.string.msg_copied_btc)
    val msgCopiedBinance = stringResource(R.string.msg_copied_binance)

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted
        if (granted && NotificationTestHelper.sendTestNotification(context)) {
            onShowMessage(msgTestSent)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val json = BackupManager.toJson(repository.exportSnapshot())
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Null output stream")
                    }.isSuccess
                }
                if (ok) {
                    userPreferences.setLastBackupMillis(System.currentTimeMillis())
                }
                onShowMessage(if (ok) msgExported else msgBackupError)
            }
        }
    }

    val treeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            userPreferences.setAutoBackupFolder(uri.toString())
            userPreferences.setAutoBackupEnabled(true)
            scope.launch {
                val ok = withContext(Dispatchers.IO) { autoBackupManager.runBackupNow() }
                onShowMessage(if (ok) msgAutoBackupReady else msgBackupError)
            }
        }
    }

    val syncFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val persisted = runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }.isSuccess
            if (persisted) {
                userPreferences.setSyncthingFolder(uri.toString())
                onShowMessage(context.getString(R.string.msg_sync_folder_ready))
            } else {
                onShowMessage(context.getString(R.string.msg_sync_permission))
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val json = context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader(Charsets.UTF_8).readText()
                        } ?: error("Null input stream")
                        val snapshot = BackupManager.fromJson(json)
                        repository.importSnapshot(snapshot)
                        repository.getScheduledActiveTasks().forEach { taskReminderScheduler.schedule(it) }
                        repository.getHabitsWithReminders().forEach { habitReminderScheduler.schedule(it) }
                    }.isSuccess
                }
                onShowMessage(if (ok) msgImported else msgBackupError)
            }
        }
    }

    FastBottomSheet(onDismissRequest = onDismiss) { dismiss ->
        var selectedTab by remember { mutableStateOf(SettingsSubTab.GENERAL) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    color = TazkColors.SilverPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(onClick = dismiss, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = TazkColors.SilverSecondary
                    )
                }
            }

            LiquidGlassSegmentedControl(
                options = listOf(
                    stringResource(R.string.settings_tab_general),
                    stringResource(R.string.settings_tab_data_alerts)
                ),
                selectedIndex = selectedTab.ordinal,
                onSelect = { idx -> selectedTab = SettingsSubTab.entries[idx] },
                hazeState = null
            )

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                    (slideInHorizontally(
                        animationSpec = tween(220, easing = FastOutSlowInEasing)
                    ) { fullWidth -> (fullWidth / 10) * direction } +
                        fadeIn(animationSpec = tween(200, easing = FastOutSlowInEasing))) togetherWith (
                        slideOutHorizontally(
                            animationSpec = tween(180, easing = FastOutSlowInEasing)
                        ) { fullWidth -> -(fullWidth / 10) * direction } +
                            fadeOut(animationSpec = tween(140, easing = FastOutSlowInEasing))
                        ) using SizeTransform(clip = true) { _, _ ->
                        tween(durationMillis = 220, easing = FastOutSlowInEasing)
                    }
                },
                label = "settingsSubTab"
            ) { tab ->
                when (tab) {
                    SettingsSubTab.GENERAL -> Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Compact Profile & Language card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .obsidianCard(shape = RoundedCornerShape(18.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_profile_section),
                                color = TazkColors.SilverSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = {
                                    nameInput = it
                                    userPreferences.setUserName(it)
                                },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.settings_name_placeholder),
                                        color = TazkColors.SilverMuted,
                                        fontSize = 13.5.sp
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Done
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TazkColors.SilverPrimary,
                                    unfocusedTextColor = TazkColors.SilverPrimary,
                                    cursorColor = TazkColors.SilverPrimary,
                                    focusedBorderColor = TazkColors.ObsidianBorderActive,
                                    unfocusedBorderColor = TazkColors.ObsidianBorder
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = stringResource(R.string.settings_language),
                                color = TazkColors.SilverSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "pt-BR" to stringResource(R.string.settings_lang_pt),
                                    "en" to stringResource(R.string.settings_lang_en),
                                    "es" to stringResource(R.string.settings_lang_es)
                                ).forEach { (tag, label) ->
                                    val selected = currentTag == tag
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                            .obsidianCard(
                                                shape = RoundedCornerShape(12.dp),
                                                active = selected,
                                                elevated = selected
                                            )
                                            .clickable {
                                                localeManager.applicationLocales = LocaleList.forLanguageTags(tag)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (selected) TazkColors.SilverPrimary else TazkColors.SilverSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Compact Focus & Pomodoro card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .obsidianCard(shape = RoundedCornerShape(18.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_focus_section),
                                color = TazkColors.SilverSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.settings_focus_alert_mode),
                                color = TazkColors.SilverPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    FocusAlertMode.SOUND_AND_VIBRATE to stringResource(R.string.settings_focus_alert_sound),
                                    FocusAlertMode.VIBRATE_ONLY to stringResource(R.string.settings_focus_alert_vibrate),
                                    FocusAlertMode.SILENT to stringResource(R.string.settings_focus_alert_silent)
                                ).forEach { (mode, label) ->
                                    val selected = focusAlertMode == mode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                            .obsidianCard(
                                                shape = RoundedCornerShape(12.dp),
                                                active = selected,
                                                elevated = selected
                                            )
                                            .clickable { userPreferences.setFocusAlertMode(mode) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (selected) TazkColors.SilverPrimary else TazkColors.SilverSecondary,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            SettingsToggleRow(
                                label = stringResource(R.string.settings_focus_auto_break),
                                checked = autoStartBreak,
                                onCheckedChange = userPreferences::setAutoStartBreak
                            )
                            SettingsToggleRow(
                                label = stringResource(R.string.settings_focus_auto_pomodoro),
                                checked = autoStartNextPomodoro,
                                onCheckedChange = userPreferences::setAutoStartNextPomodoro
                            )
                        }

                        // Subtle Support card at the bottom of General
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .obsidianCard(shape = RoundedCornerShape(18.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_support_section),
                                color = TazkColors.SilverSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.settings_support_hint),
                                color = TazkColors.SilverMuted,
                                fontSize = 11.5.sp
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                fun copyAndNotify(label: String, value: String, msg: String) {
                                    val cm = context.getSystemService(ClipboardManager::class.java)
                                    cm?.setPrimaryClip(ClipData.newPlainText(label, value))
                                    onShowMessage(msg)
                                }
                                listOf(
                                    "Ko-fi" to {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse("https://ko-fi.com/erickgxbriel"))
                                            )
                                        }
                                        Unit
                                    },
                                    "USDT" to {
                                        copyAndNotify(
                                            "USDT (Polygon)",
                                            "0xc52EBedD9D9dDaEc8bF67A255a469fA30010a682",
                                            msgCopiedUsdt
                                        )
                                    },
                                    "BTC" to {
                                        copyAndNotify(
                                            "Bitcoin (BTC)",
                                            "3HUkYALoCuX4Ue2QX66KusLcjH7FkJMHBE",
                                            msgCopiedBtc
                                        )
                                    },
                                    "Binance" to {
                                        copyAndNotify(
                                            "Binance Pay ID",
                                            "962125055",
                                            msgCopiedBinance
                                        )
                                    }
                                ).forEach { (title, action) ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .obsidianCard(shape = RoundedCornerShape(10.dp), elevated = true)
                                            .clickable(onClick = action),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = title,
                                            color = TazkColors.SilverPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Text(
                                text = stringResource(R.string.settings_support_networks),
                                color = TazkColors.SilverMuted,
                                fontSize = 10.5.sp
                            )
                        }
                    }

                    SettingsSubTab.DATA_ALERTS -> Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Compact Local Backup card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .obsidianCard(shape = RoundedCornerShape(18.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_backup_section),
                                color = TazkColors.SilverSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.settings_backup_hint),
                                color = TazkColors.SilverSecondary,
                                fontSize = 12.sp
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .obsidianCard(shape = RoundedCornerShape(12.dp), active = true, elevated = true)
                                        .clickable {
                                            val fileName = "tazk-backup-${LocalDate.now()}.json"
                                            exportLauncher.launch(fileName)
                                        },
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Upload,
                                        contentDescription = null,
                                        tint = TazkColors.SilverPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = stringResource(R.string.settings_export_json),
                                        color = TazkColors.SilverPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .obsidianCard(shape = RoundedCornerShape(12.dp), elevated = true)
                                        .clickable {
                                            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                        },
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = TazkColors.SilverPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = stringResource(R.string.settings_import_json),
                                        color = TazkColors.SilverPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            SettingsToggleRow(
                                label = stringResource(R.string.settings_auto_backup_toggle),
                                checked = autoBackupEnabled && !autoBackupTreeUri.isNullOrBlank(),
                                onCheckedChange = { wantEnable ->
                                    if (wantEnable && autoBackupTreeUri.isNullOrBlank()) {
                                        treeLauncher.launch(null)
                                    } else {
                                        userPreferences.setAutoBackupEnabled(wantEnable)
                                    }
                                }
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp)
                                    .obsidianCard(shape = RoundedCornerShape(12.dp), elevated = true)
                                    .clickable { treeLauncher.launch(null) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(
                                        if (autoBackupTreeUri.isNullOrBlank()) R.string.settings_auto_backup_folder
                                        else R.string.settings_auto_backup_folder_set
                                    ),
                                    color = TazkColors.SilverPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            val nowMillis = remember { System.currentTimeMillis() }
                            val backupOverdue = AutoBackupPolicy.isBackupReminderDue(lastBackupMillis, nowMillis)
                            val lastBackupLabel = remember(lastBackupMillis) {
                                if (lastBackupMillis <= 0L) {
                                    null
                                } else {
                                    Instant.ofEpochMilli(lastBackupMillis)
                                        .atZone(ZoneId.systemDefault())
                                        .format(DateTimeFormatter.ofPattern("d MMM • HH:mm", Locale.getDefault()))
                                }
                            }
                            Text(
                                text = if (lastBackupLabel != null) {
                                    stringResource(R.string.settings_last_backup_fmt, lastBackupLabel)
                                } else {
                                    stringResource(R.string.settings_last_backup_never)
                                },
                                color = if (backupOverdue) TazkColors.PriorityMedium else TazkColors.SilverSecondary,
                                fontSize = 11.5.sp
                            )
                            if (backupOverdue) {
                                Text(
                                    text = stringResource(R.string.settings_backup_overdue_hint),
                                    color = TazkColors.PriorityMedium,
                                    fontSize = 11.5.sp
                                )
                            }
                        }

                        // Syncthing folder sync card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .obsidianCard(shape = RoundedCornerShape(18.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_sync_section),
                                color = TazkColors.SilverSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.settings_sync_hint),
                                color = TazkColors.SilverSecondary,
                                fontSize = 12.sp
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp)
                                    .obsidianCard(shape = RoundedCornerShape(12.dp), elevated = true)
                                    .clickable { syncFolderLauncher.launch(null) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(
                                        if (syncthingTreeUri.isNullOrBlank()) R.string.settings_sync_folder
                                        else R.string.settings_sync_folder_set
                                    ),
                                    color = TazkColors.SilverPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            SettingsToggleRow(
                                label = stringResource(R.string.settings_sync_auto_toggle),
                                checked = autoSyncEnabled,
                                onCheckedChange = userPreferences::setAutoSyncEnabled
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(TazkColors.SilverPrimary)
                                    .clickable(enabled = !syncingNow) {
                                        if (syncthingTreeUri.isNullOrBlank()) {
                                            onShowMessage(context.getString(R.string.msg_sync_no_folder))
                                        } else {
                                            syncingNow = true
                                            scope.launch {
                                                val result = withContext(Dispatchers.IO) {
                                                    syncthingFolderSyncManager.syncNow(
                                                        userPreferences.syncthingTreeUri.value
                                                    )
                                                }
                                                if (result is SyncthingSyncResult.Success) {
                                                    userPreferences.setLastSyncInfo(
                                                        System.currentTimeMillis(),
                                                        result.peerCount
                                                    )
                                                }
                                                val message = when (result) {
                                                    is SyncthingSyncResult.Success ->
                                                        context.getString(
                                                            R.string.msg_sync_success_fmt,
                                                            result.peerCount
                                                        )
                                                    SyncthingSyncResult.NoFolderSelected ->
                                                        context.getString(R.string.msg_sync_no_folder)
                                                    SyncthingSyncResult.PermissionRevoked ->
                                                        context.getString(R.string.msg_sync_permission)
                                                    is SyncthingSyncResult.Failure ->
                                                        context.getString(R.string.msg_sync_error)
                                                }
                                                syncingNow = false
                                                onShowMessage(message)
                                            }
                                        }
                                    },
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = null,
                                    tint = TazkColors.AmoledBlack,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = stringResource(
                                        if (syncingNow) R.string.settings_syncing
                                        else R.string.settings_sync_now
                                    ),
                                    color = TazkColors.AmoledBlack,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            val lastSyncLabel = remember(lastSyncMillis) {
                                if (lastSyncMillis <= 0L) {
                                    null
                                } else {
                                    Instant.ofEpochMilli(lastSyncMillis)
                                        .atZone(ZoneId.systemDefault())
                                        .format(DateTimeFormatter.ofPattern("d MMM • HH:mm", Locale.getDefault()))
                                }
                            }
                            Text(
                                text = if (lastSyncLabel != null) {
                                    stringResource(
                                        R.string.settings_last_sync_peers_fmt,
                                        lastSyncLabel,
                                        lastSyncPeerCount
                                    )
                                } else {
                                    stringResource(R.string.settings_last_sync_never)
                                },
                                color = TazkColors.SilverSecondary,
                                fontSize = 11.5.sp
                            )
                        }

                        // Compact Notifications card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .obsidianCard(shape = RoundedCornerShape(18.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_notifications_section),
                                    color = TazkColors.SilverSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = stringResource(
                                        if (notifGranted) R.string.settings_notif_granted else R.string.settings_notif_denied
                                    ),
                                    color = if (notifGranted) TazkColors.SuccessGreen else TazkColors.PriorityHigh,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.clickable {
                                        if (!notifGranted) {
                                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(TazkColors.SilverPrimary)
                                        .clickable {
                                            if (notifGranted) {
                                                if (NotificationTestHelper.sendTestNotification(context)) {
                                                    onShowMessage(msgTestSent)
                                                }
                                            } else {
                                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        },
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = TazkColors.AmoledBlack,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = stringResource(R.string.settings_test_notif),
                                        color = TazkColors.AmoledBlack,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .height(38.dp)
                                        .obsidianCard(shape = RoundedCornerShape(12.dp), elevated = true)
                                        .clickable {
                                            val intent = if (!canExactAlarms) {
                                                Intent(
                                                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                                    Uri.parse("package:${context.packageName}")
                                                )
                                            } else {
                                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                }
                                            }
                                            context.startActivity(intent)
                                        }
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_open_sys_notif),
                                        color = TazkColors.SilverPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }

                            if (!canFullScreen && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(36.dp)
                                        .obsidianCard(shape = RoundedCornerShape(12.dp), active = true, elevated = true)
                                        .clickable {
                                            context.startActivity(
                                                Intent(
                                                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                                    Uri.parse("package:${context.packageName}")
                                                )
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_fullscreen_perm),
                                        color = TazkColors.SilverPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = TazkColors.SilverPrimary,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TazkColors.AmoledBlack,
                checkedTrackColor = TazkColors.SilverPrimary,
                uncheckedThumbColor = TazkColors.SilverSecondary,
                uncheckedTrackColor = TazkColors.ObsidianCard,
                uncheckedBorderColor = TazkColors.ObsidianBorder
            )
        )
    }
}
