package com.aionfy.app.ui.components

import android.graphics.RuntimeShader
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aionfy.app.R
import com.aionfy.app.ui.theme.AionfyColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import org.intellij.lang.annotations.Language

@Language("AGSL")
private const val LIQUID_GLASS_SHEEN_SHADER = """
    uniform float2 iResolution;
    uniform float iSheenAlpha;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(iResolution, float2(1.0));
        float diag = (1.0 - uv.x) * 0.55 + (1.0 - uv.y) * 0.45;
        float topRim = smoothstep(0.18, 0.0, uv.y) * 0.65;
        float caustic = pow(clamp(diag, 0.0, 1.0), 3.0) * 0.55 + topRim * 0.45;
        float bottomBounce = smoothstep(0.75, 1.0, uv.y) * 0.16;
        float alpha = clamp((caustic + bottomBounce) * iSheenAlpha, 0.0, 0.32);
        return half4(half3(0.96, 0.96, 0.98) * alpha, alpha);
    }
"""

/**
 * Bipa/Kast-inspired obsidian surface: deep charcoal (#111113) with a crisp 0.8dp hairline border
 * over pure #000000 AMOLED black.
 */
fun Modifier.obsidianCard(
    shape: Shape = RoundedCornerShape(18.dp),
    active: Boolean = false,
    elevated: Boolean = false
): Modifier = this
    .clip(shape)
    .background(if (elevated) AionfyColors.ObsidianElevated else AionfyColors.ObsidianCard)
    .border(
        width = 0.8.dp,
        color = if (active) AionfyColors.ObsidianBorderActive else AionfyColors.ObsidianBorder,
        shape = shape
    )

/**
 * Apple-style Liquid Glass reserved for floating overlays (bottom capsule, FAB, sheets):
 * real GPU backdrop blur via Haze + AGSL specular sheen + diagonal hairline border.
 */
fun Modifier.liquidGlass(
    hazeState: HazeState?,
    shape: Shape = RoundedCornerShape(24.dp),
    blurRadius: Dp = 26.dp,
    tintAlpha: Float = 0.07f,
    sheenAlpha: Float = 0.12f,
    borderAlpha: Float = 0.26f
): Modifier = this
    .clip(shape)
    .then(
        if (hazeState != null) {
            Modifier.hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = Color(0xFF0A0A0C),
                    tint = HazeTint(Color.White.copy(alpha = tintAlpha)),
                    blurRadius = blurRadius,
                    noiseFactor = 0.015f
                )
            )
        } else {
            Modifier.background(AionfyColors.ObsidianCard)
        }
    )
    .drawBehind {
        val shader = RuntimeShader(LIQUID_GLASS_SHEEN_SHADER).apply {
            setFloatUniform("iResolution", size.width, size.height)
            setFloatUniform("iSheenAlpha", sheenAlpha)
        }
        drawRect(brush = ShaderBrush(shader))
    }
    .border(
        width = 0.75.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = borderAlpha),
                Color.White.copy(alpha = borderAlpha * 0.22f),
                Color.White.copy(alpha = borderAlpha * 0.48f)
            ),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        ),
        shape = shape
    )

@Composable
fun TopHeaderBar(
    title: String,
    subtitle: String? = null,
    onOpenSearch: (() -> Unit)? = null,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = title,
                color = AionfyColors.SilverPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.7).sp
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = AionfyColors.SilverSecondary,
                    fontSize = 12.5.sp
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onOpenSearch != null) {
                HeaderCircleButton(
                    icon = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.cd_search),
                    onClick = onOpenSearch
                )
            }
            HeaderCircleButton(
                icon = Icons.Rounded.BarChart,
                contentDescription = stringResource(R.string.cd_stats),
                onClick = onOpenStats
            )
            HeaderCircleButton(
                icon = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.cd_settings),
                onClick = onOpenSettings
            )
        }
    }
}

@Composable
private fun HeaderCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "headerBtnScale"
    )
    Box(
        modifier = Modifier
            .size(38.dp)
            .scale(scale)
            .obsidianCard(shape = CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = AionfyColors.SilverPrimary,
            modifier = Modifier.size(18.dp)
        )
    }
}

/**
 * Kast-inspired compact pill switcher with crisp obsidian surface and smooth sliding indicator.
 */
@Composable
fun LiquidGlassSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    hazeState: HazeState?,
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(19.dp)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .obsidianCard(shape = pillShape)
            .padding(3.dp)
    ) {
        val itemWidth = maxWidth / options.size.coerceAtLeast(1)
        val indicatorOffset by animateDpAsState(
            targetValue = itemWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "segmentedIndicator"
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(itemWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(16.dp))
                .background(AionfyColors.ObsidianElevated)
                .border(
                    width = 0.75.dp,
                    color = AionfyColors.ObsidianBorderActive,
                    shape = RoundedCornerShape(16.dp)
                )
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { index, label ->
                val isSelected = index == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) AionfyColors.SilverPrimary else AionfyColors.SilverSecondary,
                    label = "segmentTextColor"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = textColor,
                        fontSize = 12.5.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

enum class AionfyTab(val labelRes: Int, val icon: ImageVector) {
    TASKS(R.string.tab_tasks, Icons.Rounded.CheckCircleOutline),
    AGENDA(R.string.tab_agenda, Icons.Rounded.CalendarMonth),
    FOCUS(R.string.tab_focus, Icons.Rounded.Timer),
    HABITS(R.string.tab_habits, Icons.Rounded.Loop)
}

/**
 * Bipa-inspired sleek smoked Liquid Glass bottom capsule + spring-animated '+' quick-add button.
 */
@Composable
fun LiquidGlassBottomBar(
    selectedTab: AionfyTab,
    onSelectTab: (AionfyTab) -> Unit,
    onQuickAdd: () -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val fabInteraction = remember { MutableInteractionSource() }
    val fabPressed by fabInteraction.collectIsPressedAsState()
    val fabScale by animateFloatAsState(
        targetValue = if (fabPressed) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "fabSpring"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(58.dp)
                .liquidGlass(
                    hazeState = hazeState,
                    shape = RoundedCornerShape(29.dp),
                    blurRadius = 26.dp,
                    tintAlpha = 0.08f,
                    sheenAlpha = 0.11f,
                    borderAlpha = 0.28f
                )
                .padding(horizontal = 5.dp, vertical = 5.dp)
        ) {
            val selectedIndex = selectedTab.ordinal
            val tabWidth = maxWidth / AionfyTab.entries.size.coerceAtLeast(1)
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "bottomTabIndicator"
            )

            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(
                        0.6.dp,
                        Color.White.copy(alpha = 0.24f),
                        RoundedCornerShape(24.dp)
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AionfyTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val scale by animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0.94f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "tabScale"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) AionfyColors.SilverPrimary else AionfyColors.SilverSecondary,
                        label = "tabTint"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .scale(scale)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (!isSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tab)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = stringResource(tab.labelRes),
                                tint = tint,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = stringResource(tab.labelRes),
                                color = tint,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Detached circular '+' button with tactile spring feedback
        Box(
            modifier = Modifier
                .size(58.dp)
                .scale(fabScale)
                .liquidGlass(
                    hazeState = hazeState,
                    shape = CircleShape,
                    blurRadius = 26.dp,
                    tintAlpha = 0.14f,
                    sheenAlpha = 0.18f,
                    borderAlpha = 0.40f
                )
                .clickable(
                    interactionSource = fabInteraction,
                    indication = null
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onQuickAdd()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.cd_quick_add),
                tint = AionfyColors.SilverPrimary,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}
