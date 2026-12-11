package com.aionfy.app.ui.tasks

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aionfy.app.AionfyApplication
import com.aionfy.app.R
import com.aionfy.app.ui.components.obsidianCard
import com.aionfy.app.ui.theme.AionfyColors
import com.aionfy.app.ui.theme.AionfyTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TaskAlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        val taskId = intent.getLongExtra(TaskReminderReceiver.EXTRA_TASK_ID, -1L)
        val taskTitle = intent.getStringExtra(TaskReminderReceiver.EXTRA_TASK_TITLE).orEmpty()
        val app = application as AionfyApplication

        setContent {
            AionfyTheme {
                val scope = rememberCoroutineScope()
                TaskAlarmScreen(
                    taskTitle = taskTitle.ifBlank { stringResource(R.string.app_name) },
                    onComplete = {
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                if (taskId > 0L) {
                                    TaskReminderReceiver.cancelNotification(this@TaskAlarmActivity, taskId)
                                    TaskReminderReceiver.completeTaskWithRecurrence(app, taskId)
                                }
                            }
                            finish()
                        }
                    },
                    onSnooze10m = {
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                if (taskId > 0L) {
                                    TaskReminderReceiver.cancelNotification(this@TaskAlarmActivity, taskId)
                                    val task = app.container.repository.getTaskById(taskId)
                                    if (task != null && !task.isCompleted) {
                                        app.container.taskReminderScheduler.scheduleSnooze(task, 10)
                                    }
                                }
                            }
                            finish()
                        }
                    },
                    onDismiss = {
                        if (taskId > 0L) {
                            TaskReminderReceiver.cancelNotification(this@TaskAlarmActivity, taskId)
                        }
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
private fun TaskAlarmScreen(
    taskTitle: String,
    onComplete: () -> Unit,
    onSnooze10m: () -> Unit,
    onDismiss: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "taskAlarmPulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AionfyColors.AmoledBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.app_name),
            color = AionfyColors.SilverSecondary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.2.sp
        )

        Spacer(modifier = Modifier.weight(1f))

        Box(
            modifier = Modifier
                .size(132.dp)
                .scale(pulse)
                .obsidianCard(shape = CircleShape, active = true, elevated = true)
                .border(
                    width = 1.5.dp,
                    color = AionfyColors.PriorityHigh,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = AionfyColors.PriorityHigh,
                modifier = Modifier.size(52.dp)
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = stringResource(R.string.task_alarm_subtitle),
            color = AionfyColors.PriorityHigh,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = taskTitle,
            color = AionfyColors.SilverPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.weight(1f))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFF5F5F7), Color(0xFFDADADE))
                    )
                )
                .clickable(onClick = onComplete),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = AionfyColors.AmoledBlack,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = stringResource(R.string.action_swipe_complete),
                color = AionfyColors.AmoledBlack,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .obsidianCard(shape = RoundedCornerShape(26.dp), active = true)
                .clickable(onClick = onSnooze10m),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.task_alarm_snooze_10m),
                color = AionfyColors.SilverPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(onClick = onDismiss) {
            Text(
                text = stringResource(R.string.focus_done_dismiss),
                color = AionfyColors.SilverSecondary,
                fontSize = 14.sp
            )
        }
    }
}
