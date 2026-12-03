package com.aionfy.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import com.aionfy.app.ui.settings.SettingsSheet
import com.aionfy.app.ui.stats.StatsSheet
import com.aionfy.app.ui.tasks.TasksScreen
import com.aionfy.app.ui.tasks.TasksViewModel
import com.aionfy.app.ui.theme.AionfyColors
import com.aionfy.app.ui.theme.AionfyTheme
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        setContent {
            AionfyTheme {
                TazkRootScreen()
            }
        }
    }
}

@Composable
private fun TazkRootScreen() {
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
    var showStatsSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    val userName by container.userPreferences.userName.collectAsState()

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AionfyColors.AmoledBlack)
    ) {
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                fadeIn(animationSpec = tween(130)) togetherWith fadeOut(animationSpec = tween(100))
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
                    onOpenStats = { showStatsSheet = true },
                    onOpenSettings = { showSettingsSheet = true }
                )
                AionfyTab.FOCUS -> FocusScreen(
                    viewModel = focusViewModel,
                    hazeState = hazeState,
                    onOpenStats = { showStatsSheet = true },
                    onOpenSettings = { showSettingsSheet = true }
                )
                AionfyTab.HABITS -> HabitsScreen(
                    viewModel = habitsViewModel,
                    hazeState = hazeState,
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
            hazeState = hazeState,
            modifier = Modifier.align(Alignment.BottomCenter)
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
            taskReminderScheduler = container.taskReminderScheduler,
            habitReminderScheduler = container.habitReminderScheduler,
            onShowMessage = { showMessage(it) },
            onDismiss = { showSettingsSheet = false }
        )
    }
}
