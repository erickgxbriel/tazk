package com.aionfy.app.ui.settings

import android.Manifest
import android.app.AlarmManager
import android.app.LocaleManager
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.LocaleList
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aionfy.app.R
import com.aionfy.app.data.AionfyRepository
import com.aionfy.app.data.BackupManager
import com.aionfy.app.data.UserPreferences
import com.aionfy.app.ui.components.obsidianCard
import com.aionfy.app.ui.habits.HabitReminderScheduler
import com.aionfy.app.ui.tasks.TaskReminderScheduler
import com.aionfy.app.ui.theme.AionfyColors
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    repository: AionfyRepository,
    userPreferences: UserPreferences,
    taskReminderScheduler: TaskReminderScheduler,
    habitReminderScheduler: HabitReminderScheduler,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val savedName by userPreferences.userName.collectAsState()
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
                onShowMessage(if (ok) msgExported else msgBackupError)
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0A0A0C),
        contentColor = AionfyColors.SilverPrimary,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    color = AionfyColors.SilverPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = AionfyColors.SilverSecondary
                    )
                }
            }

            // Profile section (optional name for home greeting)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .obsidianCard(shape = RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_profile_section),
                    color = AionfyColors.SilverSecondary,
                    fontSize = 12.sp,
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
                            color = AionfyColors.SilverMuted
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = AionfyColors.SilverPrimary,
                        unfocusedTextColor = AionfyColors.SilverPrimary,
                        cursorColor = AionfyColors.SilverPrimary,
                        focusedBorderColor = AionfyColors.ObsidianBorderActive,
                        unfocusedBorderColor = AionfyColors.ObsidianBorder
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Language section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .obsidianCard(shape = RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_language),
                    color = AionfyColors.SilverSecondary,
                    fontSize = 12.sp,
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
                                .height(40.dp)
                                .obsidianCard(
                                    shape = RoundedCornerShape(14.dp),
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
                                color = if (selected) AionfyColors.SilverPrimary else AionfyColors.SilverSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Local Backup section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .obsidianCard(shape = RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_backup_section),
                    color = AionfyColors.SilverSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.settings_backup_hint),
                    color = AionfyColors.SilverSecondary,
                    fontSize = 12.5.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .obsidianCard(shape = RoundedCornerShape(14.dp), active = true, elevated = true)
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
                            tint = AionfyColors.SilverPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.settings_export_json),
                            color = AionfyColors.SilverPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .obsidianCard(shape = RoundedCornerShape(14.dp), elevated = true)
                            .clickable {
                                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = AionfyColors.SilverPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.settings_import_json),
                            color = AionfyColors.SilverPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Notifications diagnostics section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .obsidianCard(shape = RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_notifications_section),
                    color = AionfyColors.SilverSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(
                        if (notifGranted) R.string.settings_notif_granted else R.string.settings_notif_denied
                    ),
                    color = if (notifGranted) AionfyColors.SuccessGreen else AionfyColors.PriorityHigh,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable {
                        if (!notifGranted) {
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(AionfyColors.SilverPrimary)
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
                            tint = AionfyColors.AmoledBlack,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.settings_test_notif),
                            color = AionfyColors.AmoledBlack,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .height(42.dp)
                            .obsidianCard(shape = RoundedCornerShape(14.dp), elevated = true)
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
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.settings_open_sys_notif),
                            color = AionfyColors.SilverPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (!canFullScreen && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .obsidianCard(shape = RoundedCornerShape(14.dp), active = true, elevated = true)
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
                            color = AionfyColors.SilverPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
