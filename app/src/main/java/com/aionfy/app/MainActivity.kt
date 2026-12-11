package com.aionfy.app

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aionfy.app.ui.agenda.AgendaScreen
import com.aionfy.app.ui.agenda.AgendaViewModel
import com.aionfy.app.ui.components.AionfyTab
import com.aionfy.app.ui.components.LiquidGlassBottomBar
import com.aionfy.app.ui.focus.FocusScreen
import com.aionfy.app.ui.focus.FocusViewModel
import com.aionfy.app.ui.habits.HabitsScreen
import com.aionfy.app.ui.habits.HabitsViewModel
import com.aionfy.app.ui.search.GlobalSearchSheet
import com.aionfy.app.ui.settings.SettingsSheet
import com.aionfy.app.ui.stats.StatsSheet
import com.aionfy.app.ui.tasks.TasksScreen
import com.aionfy.app.ui.tasks.TasksViewModel
import com.aionfy.app.ui.theme.AionfyColors
import com.aionfy.app.ui.theme.AionfyTheme
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LaunchCommand(
    val tabName: String? = null,
    val openQuickAdd: Boolean = false,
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
            AionfyTheme {
                com.aionfy.app.ui.components.FastSheetHost {
                    TazkRootScreen(
                        launchCommandState = launchCommand,
                        onConsumeLaunchCommand = { launchCommand.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        dispatchLaunchIntent(intent)
    }

    private fun dispatchLaunchIntent(intent: Intent?) {
        val openQuickAdd = intent?.getBooleanExtra(EXTRA_OPEN_QUICK_ADD, false) == true
        val tabName = intent?.getStringExtra(EXTRA_OPEN_TAB)
        if (openQuickAdd || !tabName.isNullOrBlank()) {
            launchCommand.value = LaunchCommand(tabName = tabName, openQuickAdd = openQuickAdd)
        }
    }

    companion object {
        const val EXTRA_OPEN_QUICK_ADD = "com.tazk.app.EXTRA_OPEN_QUICK_ADD"
        const val EXTRA_OPEN_TAB = "com.tazk.app.EXTRA_OPEN_TAB"
    }
}

@Composable
private fun TazkRootScreen(
    launchCommandState: StateFlow<LaunchCommand?>,
    onConsumeLaunchCommand: () -> Unit
) {
    val container = (LocalContext.current.applicationContext as AionfyApplication).container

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

    var selectedTab by rememberSaveable { mutableStateOf(AionfyTab.TASKS) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var showStatsSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    val userName by container.userPreferences.userName.collectAsState()
    val tasksUiState by tasksViewModel.uiState.collectAsState()
    val pendingLaunchCommand by launchCommandState.collectAsState()

    LaunchedEffect(pendingLaunchCommand) {
        val cmd = pendingLaunchCommand ?: return@LaunchedEffect
        cmd.tabName?.let { name ->
            AionfyTab.entries.firstOrNull { it.name == name }?.let { selectedTab = it }
        }
        if (cmd.openQuickAdd) {
            selectedTab = AionfyTab.TASKS
            tasksViewModel.openQuickAdd()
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

    var hasEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        hasEntered = true
    }
    val entranceAlpha by animateFloatAsState(
        targetValue = if (hasEntered) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "entranceAlpha"
    )
    val entranceOffsetY by animateFloatAsState(
        targetValue = if (hasEntered) 0f else 24f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "entranceOffsetY"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AionfyColors.AmoledBlack)
            .graphicsLayer {
                alpha = entranceAlpha
                translationY = entranceOffsetY
            }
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
                AionfyTab.TASKS -> TasksScreen(
                    viewModel = tasksViewModel,
                    userName = userName,
                    hazeState = hazeState,
                    onFocusTask = { taskId ->
                        focusViewModel.linkTaskById(taskId)
                        selectedTab = AionfyTab.FOCUS
                    },
                    onOpenSearch = { showSearchSheet = true },
                    onOpenStats = { showStatsSheet = true },
                    onOpenSettings = { showSettingsSheet = true },
                    onShowMessage = ::showMessage
                )
                AionfyTab.AGENDA -> AgendaScreen(
                    viewModel = agendaViewModel,
                    hazeState = hazeState,
                    onEditTask = { task ->
                        tasksViewModel.openEdit(task)
                        selectedTab = AionfyTab.TASKS
                    },
                    onOpenSearch = { showSearchSheet = true },
                    onOpenStats = { showStatsSheet = true },
                    onOpenSettings = { showSettingsSheet = true }
                )
                AionfyTab.FOCUS -> FocusScreen(
                    viewModel = focusViewModel,
                    hazeState = hazeState,
                    onOpenSearch = { showSearchSheet = true },
                    onOpenStats = { showStatsSheet = true },
                    onOpenSettings = { showSettingsSheet = true }
                )
                AionfyTab.HABITS -> HabitsScreen(
                    viewModel = habitsViewModel,
                    hazeState = hazeState,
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
                containerColor = AionfyColors.ObsidianElevated,
                contentColor = AionfyColors.SilverPrimary,
                action = {
                    val label = data.visuals.actionLabel
                    if (label != null) {
                        TextButton(onClick = { data.performAction() }) {
                            Text(
                                text = label,
                                color = AionfyColors.SilverPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            ) {
                Text(text = data.visuals.message)
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = !(selectedTab == AionfyTab.TASKS && tasksUiState.isSheetOpen),
            enter = fadeIn(animationSpec = tween(140)),
            exit = fadeOut(animationSpec = tween(80)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            LiquidGlassBottomBar(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                onQuickAdd = {
                    when (selectedTab) {
                        AionfyTab.HABITS -> habitsViewModel.openAddHabit()
                        AionfyTab.AGENDA -> {
                            val day = agendaViewModel.currentSelectedEpochDay
                            selectedTab = AionfyTab.TASKS
                            tasksViewModel.openQuickAdd(defaultDueEpochDay = day)
                        }
                        AionfyTab.TASKS, AionfyTab.FOCUS -> {
                            selectedTab = AionfyTab.TASKS
                            tasksViewModel.openQuickAdd()
                        }
                    }
                },
                hazeState = hazeState
            )
        }
    }

    if (showSearchSheet) {
        GlobalSearchSheet(
            repository = container.repository,
            onSelectTask = { task ->
                showSearchSheet = false
                tasksViewModel.openEdit(task)
                selectedTab = AionfyTab.TASKS
            },
            onSelectHabit = {
                showSearchSheet = false
                selectedTab = AionfyTab.HABITS
            },
            onSelectFocus = {
                showSearchSheet = false
                selectedTab = AionfyTab.FOCUS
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
            taskReminderScheduler = container.taskReminderScheduler,
            habitReminderScheduler = container.habitReminderScheduler,
            onShowMessage = { showMessage(it) },
            onDismiss = { showSettingsSheet = false }
        )
    }
}
