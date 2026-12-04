package com.aionfy.app.ui.focus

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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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

class FocusAlarmActivity : ComponentActivity() {

    private val engine: FocusTimerEngine
        get() = (application as AionfyApplication).container.focusTimerEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        setContent {
            AionfyTheme {
                val state by engine.state.collectAsState()
                val isFocusDone = state.phase == FocusPhase.FOCUS_COMPLETED
                val isBreakDone = state.phase == FocusPhase.BREAK_COMPLETED

                LaunchedEffect(state.phase) {
                    if (!isFocusDone && !isBreakDone) {
                        finish()
                    }
                }

                if (isFocusDone || isBreakDone) {
                    FocusAlarmScreen(
                        isFocusDone = isFocusDone,
                        focusMinutes = state.focusDurationMinutes,
                        breakMinutes = state.breakDurationMinutes,
                        linkedTaskTitle = state.linkedTaskTitle,
                        onPrimaryAction = {
                            FocusForegroundService.cancelAlarmNotification(this)
                            if (isFocusDone) {
                                engine.startBreakFromAlert()
                            } else {
                                engine.startNextPomodoroFromAlert()
                            }
                            FocusForegroundService.sync(this)
                            finish()
                        },
                        onDismiss = {
                            FocusForegroundService.cancelAlarmNotification(this)
                            engine.dismissCompletionToIdle()
                            finish()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FocusAlarmScreen(
    isFocusDone: Boolean,
    focusMinutes: Int,
    breakMinutes: Int,
    linkedTaskTitle: String?,
    onPrimaryAction: () -> Unit,
    onDismiss: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "alarmPulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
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
            .padding(horizontal = 24.dp, vertical = 28.dp),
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
                    color = if (isFocusDone) AionfyColors.SilverPrimary else AionfyColors.PriorityLow,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isFocusDone) Icons.Rounded.Check else Icons.Rounded.Timer,
                contentDescription = null,
                tint = if (isFocusDone) AionfyColors.SilverPrimary else AionfyColors.PriorityLow,
                modifier = Modifier.size(52.dp)
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = stringResource(
                if (isFocusDone) R.string.focus_done_title else R.string.break_done_title
            ),
            color = AionfyColors.SilverPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (isFocusDone) {
                stringResource(R.string.focus_done_subtitle_fmt, focusMinutes)
            } else {
                stringResource(R.string.break_done_subtitle)
            },
            color = AionfyColors.SilverSecondary,
            fontSize = 15.sp,
            textAlign = TextAlign.Center
        )

        if (linkedTaskTitle != null) {
            Spacer(modifier = Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .obsidianCard(shape = RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = linkedTaskTitle,
                    color = AionfyColors.SilverPrimary,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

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
                .clickable(onClick = onPrimaryAction),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = AionfyColors.AmoledBlack,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = if (isFocusDone) {
                    stringResource(R.string.focus_start_break_fmt, breakMinutes)
                } else {
                    stringResource(R.string.focus_start_next)
                },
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
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(
                    if (isFocusDone) R.string.focus_done_dismiss else R.string.focus_finish
                ),
                color = AionfyColors.SilverPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
