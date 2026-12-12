package com.sakuku.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakuku.app.ui.AppTab
import com.sakuku.app.ui.theme.SakuKuRadius
import com.sakuku.app.ui.theme.SakuKuThemeTokens
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val LocalHazeState = compositionLocalOf<HazeState?> { null }

@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    showSkyAtmosphere: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = SakuKuThemeTokens.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(colors.background, colors.backgroundBottom)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (showSkyAtmosphere) {
                // Top sky atmosphere wash matching reference Beranda
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to colors.skyTop,
                        0.32f to colors.skyMid.copy(alpha = 0.85f),
                        0.58f to Color.Transparent
                    ),
                    size = Size(size.width, size.height * 0.62f)
                )
                // Sun/moon ambient orb & delicate rays on upper-right
                val sunCenter = Offset(size.width * 0.85f, size.height * 0.145f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFF8DC).copy(alpha = if (colors.isDark) 0.90f else 0.95f),
                            Color(0xFFFDE68A).copy(alpha = if (colors.isDark) 0.38f else 0.42f),
                            Color(0xFF60A5FA).copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = sunCenter,
                        radius = size.width * 0.42f
                    ),
                    radius = size.width * 0.42f,
                    center = sunCenter
                )
                // Crisp inner sun core
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFFBEB), Color(0xFFFEF08A).copy(alpha = 0.72f), Color.Transparent),
                        center = sunCenter,
                        radius = size.width * 0.11f
                    ),
                    radius = size.width * 0.11f,
                    center = sunCenter
                )
            } else {
                // Deep cobalt-indigo & emerald liquid orbs for Jadwal/Riwayat/Profil
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.orbPrimary, Color.Transparent),
                        center = Offset(size.width * 0.14f, size.height * 0.08f),
                        radius = size.width * 0.90f
                    ),
                    radius = size.width * 0.90f,
                    center = Offset(size.width * 0.14f, size.height * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.orbSecondary, Color.Transparent),
                        center = Offset(size.width * 0.90f, size.height * 0.34f),
                        radius = size.width * 0.76f
                    ),
                    radius = size.width * 0.76f,
                    center = Offset(size.width * 0.90f, size.height * 0.34f)
                )
            }
            // Lower soft atmospheric glow so floating dock always refracts color
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.orbPrimary.copy(alpha = colors.orbPrimary.alpha * 0.75f), Color.Transparent),
                    center = Offset(size.width * 0.32f, size.height * 0.95f),
                    radius = size.width * 0.78f
                ),
                radius = size.width * 0.78f,
                center = Offset(size.width * 0.32f, size.height * 0.95f)
            )
        }
        content()
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(SakuKuRadius.card),
    isHero: Boolean = false,
    accentBorderColor: Color? = null,
    animateEntrance: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = SakuKuThemeTokens.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.982f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_press_scale"
    )

    val enterProgress = remember { Animatable(if (animateEntrance) 0f else 1f) }
    LaunchedEffect(animateEntrance) {
        if (animateEntrance && enterProgress.value < 1f) {
            enterProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.84f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    val fillBrush = if (isHero) {
        Brush.verticalGradient(listOf(colors.glassHeroTop, colors.glassHeroBottom))
    } else {
        Brush.verticalGradient(listOf(colors.glassFillTop, colors.glassFillBottom))
    }

    val rimBrush = if (accentBorderColor != null) {
        Brush.linearGradient(listOf(accentBorderColor.copy(alpha = 0.72f), colors.glassRimBottom))
    } else if (isHero) {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.12f)))
    } else {
        Brush.linearGradient(listOf(colors.glassRimTop, colors.glassRimBottom))
    }

    val baseModifier = modifier
        .graphicsLayer {
            val p = enterProgress.value
            alpha = p
            translationY = (1f - p) * 18f
            scaleX = pressScale
            scaleY = pressScale
        }
        .clip(shape)
        .background(fillBrush)
        .border(BorderStroke(1.dp, rimBrush), shape)
        .let { m ->
            if (onClick != null) {
                m.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
            } else {
                m
            }
        }

    Box(modifier = baseModifier, content = content)
}

@Composable
fun GlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    tint: Color = SakuKuThemeTokens.colors.textPrimary,
    useHaze: Boolean = false
) {
    val colors = SakuKuThemeTokens.colors
    val hazeState = LocalHazeState.current
    val fill = if (colors.isDark) {
        Color(0xFF1D2B4C).copy(alpha = 0.56f)
    } else {
        Color.White.copy(alpha = 0.78f)
    }

    val hazeMod = if (useHaze && hazeState != null) {
        Modifier.hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = colors.surface,
                tint = HazeTint(fill),
                blurRadius = 20.dp,
                noiseFactor = 0.06f
            )
        )
    } else {
        Modifier.background(fill)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(hazeMod)
            .border(
                BorderStroke(
                    1.dp,
                    Brush.linearGradient(listOf(colors.glassRimTop, colors.glassRimBottom))
                ),
                CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun FloatingGlassBottomDock(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    navItems: List<Triple<AppTab, ImageVector, String>>,
    actionIcon: ImageVector,
    actionDescription: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SakuKuThemeTokens.colors
    val hazeState = LocalHazeState.current
    val dockShape = RoundedCornerShape(SakuKuRadius.pill)

    val dockStyle = HazeStyle(
        backgroundColor = colors.surface,
        tint = HazeTint(colors.dockFill),
        blurRadius = 24.dp,
        noiseFactor = 0.08f
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Frosted floating pill navigation capsule (real Haze backdrop blur!)
        Row(
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
                .clip(dockShape)
                .then(
                    if (hazeState != null) {
                        Modifier.hazeEffect(state = hazeState, style = dockStyle)
                    } else {
                        Modifier.background(colors.dockFill)
                    }
                )
                .border(
                    BorderStroke(
                        1.dp,
                        Brush.linearGradient(listOf(colors.glassRimTop, colors.glassRimBottom))
                    ),
                    dockShape
                )
                .padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            for ((tab, icon, label) in navItems) {
                val selected = activeTab == tab
                val contentColor = if (selected) colors.accentBlue else colors.textMuted
                val pillBg = if (selected) colors.dockActivePill else Color.Transparent

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(pillBg)
                        .let { m ->
                            if (selected) {
                                m.border(
                                    BorderStroke(
                                        0.75.dp,
                                        colors.glassRimTop.copy(alpha = if (colors.isDark) 0.20f else 0.55f)
                                    ),
                                    RoundedCornerShape(26.dp)
                                )
                            } else m
                        }
                        .clickable { onSelectTab(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = contentColor,
                            modifier = Modifier.size(21.dp)
                        )
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Detached circular frosted glass action button on right (reference signature!)
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .then(
                    if (hazeState != null) {
                        Modifier.hazeEffect(state = hazeState, style = dockStyle)
                    } else {
                        Modifier.background(colors.dockFill)
                    }
                )
                .border(
                    BorderStroke(
                        1.dp,
                        Brush.linearGradient(listOf(colors.glassRimTop, colors.glassRimBottom))
                    ),
                    CircleShape
                )
                .clickable(onClick = onActionClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = actionIcon,
                contentDescription = actionDescription,
                tint = colors.textPrimary,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
fun DonutProgressRing(
    progress: Float,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    strokeWidth: Dp = 5.5.dp,
    centerContent: (@Composable BoxScope.() -> Unit)? = null
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sw = strokeWidth.toPx()
            val inset = sw / 2f
            val arcSize = Size(this.size.width - sw, this.size.height - sw)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = sw, cap = StrokeCap.Round)
            )
            if (clamped > 0f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * clamped,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
            }
        }
        if (centerContent != null) {
            centerContent()
        }
    }
}

@Composable
fun GlassIconTile(
    icon: ImageVector,
    backgroundColor: Color,
    iconTint: Color = Color.White,
    size: Dp = 36.dp,
    cornerRadius: Dp = 11.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(size * 0.54f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordRevealHeading(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = SakuKuThemeTokens.colors.textPrimary,
    wordGap: Dp = 5.dp
) {
    val words = remember(text) { text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() } }
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(wordGap),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        words.forEachIndexed { idx, word ->
            val progress = remember(text, idx) { Animatable(0f) }
            LaunchedEffect(text, idx) {
                delay((idx * 42L).coerceAtMost(280L))
                launch {
                    progress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 300)
                    )
                }
            }
            Text(
                text = word,
                style = style,
                color = color,
                modifier = Modifier.graphicsLayer {
                    val p = progress.value
                    alpha = p
                    translationY = (1f - p) * 16f
                }
            )
        }
    }
}
