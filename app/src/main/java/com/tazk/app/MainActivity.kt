package com.tazk.app

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tazk.app.ui.agenda.AgendaScreen
import com.tazk.app.ui.agenda.AgendaViewModel
import com.tazk.app.ui.components.TazkTab
import com.tazk.app.ui.components.LiquidGlassBottomBar
import com.tazk.app.ui.focus.FocusScreen
import com.tazk.app.ui.focus.FocusViewModel
import com.tazk.app.ui.habits.HabitsScreen
import com.tazk.app.ui.habits.HabitsViewModel
import com.tazk.app.ui.notes.NoteEditorSheet
import com.tazk.app.ui.search.GlobalSearchSheet
import com.tazk.app.ui.settings.SettingsSheet
import com.tazk.app.ui.stats.StatsSheet
import com.tazk.app.ui.tasks.TaskFilter
import com.tazk.app.ui.tasks.TasksScreen
import com.tazk.app.ui.tasks.TasksViewModel
import com.tazk.app.ui.theme.TazkColors
import com.tazk.app.ui.theme.TazkTheme
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LaunchCommand(
    val tabName: String? = null,
    val openQuickAdd: Boolean = false,
    val openNewNote: Boolean = false,
    val nonce: Long = System.nanoTime()
)

class MainActivity : ComponentActivity() {

    private val launchCommand = MutableStateFlow<LaunchCommand?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        dispatchLaunchIntent(intent)

        setContent {
            TazkTheme {
                com.tazk.app.ui.components.FastSheetHost {
                    TazkRootScreen(
                        launchCommandState = launchCommand,
                        onConsumeLaunchCommand = { launchCommand.value = null }
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val container = (application as TazkApplication).container
        lifecycleScope.launch(Dispatchers.IO) {
            container.syncthingFolderSyncManager.syncIfDue(container.userPreferences)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        dispatchLaunchIntent(intent)
    }

    private fun dispatchLaunchIntent(intent: Intent?) {
        when (intent?.action) {
            ACTION_SHORTCUT_NEW_TASK -> {
                launchCommand.value = LaunchCommand(tabName = TazkTab.TASKS.name, openQuickAdd = true)
                return
            }
            ACTION_SHORTCUT_NEW_NOTE -> {
                launchCommand.value = LaunchCommand(tabName = TazkTab.TASKS.name, openNewNote = true)
                return
            }
            ACTION_SHORTCUT_START_FOCUS -> {
                launchCommand.value = LaunchCommand(tabName = TazkTab.FOCUS.name)
                return
            }
        }
        val openQuickAdd = intent?.getBooleanExtra(EXTRA_OPEN_QUICK_ADD, false) == true
        val tabName = intent?.getStringExtra(EXTRA_OPEN_TAB)
        if (openQuickAdd || !tabName.isNullOrBlank()) {
            launchCommand.value = LaunchCommand(tabName = tabName, openQuickAdd = openQuickAdd)
        }
    }

    companion object {
        const val EXTRA_OPEN_QUICK_ADD = "com.tazk.app.EXTRA_OPEN_QUICK_ADD"
        const val EXTRA_OPEN_TAB = "com.tazk.app.EXTRA_OPEN_TAB"
        const val ACTION_SHORTCUT_NEW_TASK = "com.tazk.app.action.NEW_TASK"
        const val ACTION_SHORTCUT_NEW_NOTE = "com.tazk.app.action.NEW_NOTE"
        const val ACTION_SHORTCUT_START_FOCUS = "com.tazk.app.action.START_FOCUS"
    }
}

@Composable
private fun TazkRootScreen(
    launchCommandState: StateFlow<LaunchCommand?>,
    onConsumeLaunchCommand: () -> Unit
) {
    val currentContext = LocalContext.current
    val container = (currentContext.applicationContext as TazkApplication).container

    val tasksViewModel: TasksViewModel = viewModel(
        factory = TasksViewModel.Factory(container.repository, container.taskReminderScheduler)
    )
    val agendaViewModel: AgendaViewModel = viewModel(
        factory = AgendaViewModel.Factory(container.repository, container.taskReminderScheduler)
    )
    val focusViewModel: FocusViewModel = viewModel(
        factory = FocusViewModel.Factory(container.repository, container.focusTimerEngine)
    )
    val habitsViewModel: HabitsViewModel = viewModel(
        factory = HabitsViewModel.Factory(container.repository, container.habitReminderScheduler)
    )

    var selectedTab by rememberSaveable { mutableStateOf(TazkTab.TASKS) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var showStatsSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    val userName by container.userPreferences.userName.collectAsState()
    val pendingLaunchCommand by launchCommandState.collectAsState()

    LaunchedEffect(pendingLaunchCommand) {
        val cmd = pendingLaunchCommand ?: return@LaunchedEffect
        cmd.tabName?.let { name ->
            TazkTab.entries.firstOrNull { it.name == name }?.let { selectedTab = it }
        }
        if (cmd.openQuickAdd) {
            selectedTab = TazkTab.TASKS
            tasksViewModel.openQuickAdd()
        }
        if (cmd.openNewNote) {
            selectedTab = TazkTab.TASKS
            tasksViewModel.selectFilter(TaskFilter.NOTES)
            tasksViewModel.openAddNote()
        }
        onConsumeLaunchCommand()
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            container.autoBackupManager.runIfDue()
        }
    }

    val hazeState = remember { HazeState() }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val undoLabel = stringResource(R.string.action_undo)
    val msgConvertedToTask = stringResource(R.string.msg_note_converted_task)
    val notesGridEnabled by container.userPreferences.notesGridEnabled.collectAsState()
    val habitsCompactMode by container.userPreferences.habitsCompactMode.collectAsState()
    val tasksUiState by tasksViewModel.uiState.collectAsState()

    fun showMessage(message: String, undoAction: (() -> Unit)? = null) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = if (undoAction != null) undoLabel else null,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                undoAction?.invoke()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TazkColors.AmoledBlack)
    ) {
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                (slideInHorizontally(
                    animationSpec = tween(260, easing = FastOutSlowInEasing)
                ) { fullWidth -> (fullWidth / 7) * direction } +
                    fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                    scaleIn(
                        initialScale = 0.97f,
                        animationSpec = tween(260, easing = FastOutSlowInEasing)
                    )) togetherWith (
                    slideOutHorizontally(
                        animationSpec = tween(220, easing = FastOutSlowInEasing)
                    ) { fullWidth -> -(fullWidth / 7) * direction } +
                        fadeOut(animationSpec = tween(160, easing = FastOutSlowInEasing))
                    )
            },
            label = "tabContent"
        ) { tab ->
            when (tab) {
                TazkTab.TASKS -> TasksScreen(
                    viewModel = tasksViewModel,
                    userName = userName,
                    hazeState = hazeState,
                    notesGridEnabled = notesGridEnabled,
                    onToggleNotesGrid = { container.userPreferences.setNotesGridEnabled(!notesGridEnabled) },
                    onFocusTask = { taskId ->
                        focusViewModel.linkTaskById(taskId)
                        selectedTab = TazkTab.FOCUS
                    },
                    onOpenSearch = { showSearchSheet = true },
                    onOpenStats = { showStatsSheet = true },
                    onOpenSettings = { showSettingsSheet = true },
                    onShowMessage = ::showMessage
                )
                TazkTab.AGENDA -> AgendaScreen(
                    viewModel = agendaViewModel,
                    hazeState = hazeState,
                    onEditTask = { task ->
                        tasksViewModel.openEdit(task)
                        selectedTab = TazkTab.TASKS
                    },
                    onOpenSearch = { showSearchSheet = true },
                    onOpenStats = { showStatsSheet = true },
                    onOpenSettings = { showSettingsSheet = true }
                )
                TazkTab.FOCUS -> FocusScreen(
                    viewModel = focusViewModel,
                    hazeState = hazeState,
                    onOpenSearch = { showSearchSheet = true },
                    onOpenStats = { showStatsSheet = true },
                    onOpenSettings = { showSettingsSheet = true }
                )
                TazkTab.HABITS -> HabitsScreen(
                    viewModel = habitsViewModel,
                    hazeState = hazeState,
                    compactMode = habitsCompactMode,
                    onToggleCompactMode = { container.userPreferences.setHabitsCompactMode(!habitsCompactMode) },
                    onOpenSearch = { showSearchSheet = true },
                    onOpenStats = { showStatsSheet = true },
                    onOpenSettings = { showSettingsSheet = true }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 86.dp)
        ) { data ->
            Snackbar(
                shape = RoundedCornerShape(16.dp),
                containerColor = TazkColors.ObsidianElevated,
                contentColor = TazkColors.SilverPrimary,
                action = {
                    val label = data.visuals.actionLabel
                    if (label != null) {
                        TextButton(onClick = { data.performAction() }) {
                            Text(
                                text = label,
                                color = TazkColors.SilverPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            ) {
                Text(text = data.visuals.message)
            }
        }

        LiquidGlassBottomBar(
            selectedTab = selectedTab,
            onSelectTab = { selectedTab = it },
            onQuickAdd = {
                when (selectedTab) {
                    TazkTab.HABITS -> habitsViewModel.openAddHabit()
                    TazkTab.AGENDA -> {
                        val day = agendaViewModel.currentSelectedEpochDay
                        selectedTab = TazkTab.TASKS
                        tasksViewModel.openQuickAdd(defaultDueEpochDay = day)
                    }
                    TazkTab.TASKS -> {
                        selectedTab = TazkTab.TASKS
                        if (tasksViewModel.uiState.value.selectedFilter == TaskFilter.NOTES) {
                            tasksViewModel.openAddNote()
                        } else {
                            tasksViewModel.openQuickAdd()
                        }
                    }
                    TazkTab.FOCUS -> {
                        selectedTab = TazkTab.TASKS
                        tasksViewModel.openQuickAdd()
                    }
                }
            },
            hazeState = hazeState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        AnimatedVisibility(
            visible = tasksUiState.isNoteSheetOpen,
            enter = slideInHorizontally(animationSpec = tween(240, easing = FastOutSlowInEasing)) { it / 3 } +
                fadeIn(animationSpec = tween(200, easing = FastOutSlowInEasing)),
            exit = slideOutHorizontally(animationSpec = tween(190, easing = FastOutSlowInEasing)) { it / 3 } +
                fadeOut(animationSpec = tween(160, easing = FastOutSlowInEasing))
        ) {
            NoteEditorSheet(
                editingNote = tasksUiState.editingNote,
                onDismiss = tasksViewModel::dismissNoteSheet,
                onSave = tasksViewModel::saveNote,
                onDelete = tasksViewModel::deleteNote,
                onToggleChecklistLine = tasksViewModel::toggleNoteChecklistLine,
                onConvertToTask = { title, content, tagsRaw ->
                    tasksViewModel.convertNoteToTask(title, content, tagsRaw)
                    showMessage(msgConvertedToTask)
                },
                onShowMessage = { msg -> showMessage(msg) }
            )
        }
    }

    if (showSearchSheet) {
        GlobalSearchSheet(
            repository = container.repository,
            onSelectTask = { task ->
                showSearchSheet = false
                tasksViewModel.openEdit(task)
                selectedTab = TazkTab.TASKS
            },
            onSelectNote = { note ->
                showSearchSheet = false
                tasksViewModel.selectFilter(TaskFilter.NOTES)
                selectedTab = TazkTab.TASKS
                tasksViewModel.openEditNote(note)
            },
            onSelectHabit = {
                showSearchSheet = false
                selectedTab = TazkTab.HABITS
            },
            onSelectFocus = {
                showSearchSheet = false
                selectedTab = TazkTab.FOCUS
            },
            onCreateSmartFilter = {
                showSearchSheet = false
                selectedTab = TazkTab.TASKS
                if (tasksViewModel.uiState.value.selectedFilter == TaskFilter.NOTES) {
                    tasksViewModel.selectFilter(TaskFilter.INBOX)
                }
                tasksViewModel.openSmartFilterEditor()
            },
            onDismiss = { showSearchSheet = false }
        )
    }

    if (showStatsSheet) {
        StatsSheet(
            repository = container.repository,
            onDismiss = { showStatsSheet = false }
        )
    }

    if (showSettingsSheet) {
        SettingsSheet(
            repository = container.repository,
            userPreferences = container.userPreferences,
            autoBackupManager = container.autoBackupManager,
            syncthingFolderSyncManager = container.syncthingFolderSyncManager,
            taskReminderScheduler = container.taskReminderScheduler,
            habitReminderScheduler = container.habitReminderScheduler,
            onShowMessage = { showMessage(it) },
            onDismiss = { showSettingsSheet = false }
        )
    }
}
