package com.sakuku.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakuku.app.data.preferences.WeatherMood
import com.sakuku.app.ui.AppTab
import com.sakuku.app.ui.theme.SakuKuRadius
import com.sakuku.app.ui.theme.SakuKuThemeTokens
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

val LocalBackdropHazeState = compositionLocalOf<HazeState?> { null }
val LocalContentHazeState = compositionLocalOf<HazeState?> { null }

enum class DayTimePhase(val greeting: String, val badgeLabel: String) {
    MORNING("Selamat pagi,", "Pagi Cerah"),
    NOON("Selamat siang,", "Siang Terang"),
    EVENING("Selamat sore,", "Senja Sore"),
    NIGHT("Selamat malam,", "Terang Bulan");

    companion object {
        fun fromHour(hour: Int): DayTimePhase = when (hour) {
            in 5..10 -> MORNING
            in 11..14 -> NOON
            in 15..17 -> EVENING
            else -> NIGHT
        }
    }
}

@Composable
fun rememberCurrentDayPhase(): DayTimePhase {
    var hour by remember { mutableIntStateOf(LocalTime.now().hour) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            hour = LocalTime.now().hour
        }
    }
    return DayTimePhase.fromHour(hour)
}

@Composable
fun ObserveScrollForDock(
    listState: LazyListState,
    onDockCompactChange: (Boolean) -> Unit
) {
    LaunchedEffect(listState) {
        var prevIndex = listState.firstVisibleItemIndex
        var prevOffset = listState.firstVisibleItemScrollOffset
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (idx, off) ->
                if (idx == 0 && off < 36) {
                    onDockCompactChange(false)
                } else {
                    val scrollingDown = idx > prevIndex || (idx == prevIndex && off > prevOffset + 12)
                    val scrollingUp = idx < prevIndex || (idx == prevIndex && off < prevOffset - 12)
                    if (scrollingDown) onDockCompactChange(true)
                    else if (scrollingUp) onDockCompactChange(false)
                }
                prevIndex = idx
                prevOffset = off
            }
    }
}

/**
 * Full-screen living atmospheric backdrop:
 * Dynamically adapts to real-time clock (Pagi / Siang / Sore / Malam Terang Bulan + Angin Malam)
 * and user weather mood (Cerah / Berangin / Hujan / Berawan) at silky 60fps.
 * Acts as the Haze blur source for all Crystal Liquid Glass cards above it.
 */
@Composable
fun LivingAtmosphereBackdrop(
    dayPhase: DayTimePhase,
    weatherMood: WeatherMood,
    emphasizeSky: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = SakuKuThemeTokens.colors
    val infinite = rememberInfiniteTransition(label = "living_atmosphere")

    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val driftPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift_phase"
    )
    val rainPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rain_phase"
    )

    val topSkyGradient = when {
        !colors.isDark -> when (dayPhase) {
            DayTimePhase.MORNING -> listOf(Color(0xFF9AC9FF), Color(0xFFD6E9FF), Color(0xFFFFEFE0), colors.backgroundBottom)
            DayTimePhase.NOON -> listOf(Color(0xFF8CC4FF), Color(0xFFCDE5FF), colors.background, colors.backgroundBottom)
            DayTimePhase.EVENING -> listOf(Color(0xFFC0B6F5), Color(0xFFF6C6B3), Color(0xFFECEEFF), colors.backgroundBottom)
            DayTimePhase.NIGHT -> listOf(Color(0xFFBCCEF2), Color(0xFFDCE6FA), colors.background, colors.backgroundBottom)
        }
        else -> when (dayPhase) {
            DayTimePhase.MORNING -> listOf(Color(0xFF194B8E), Color(0xFF28558F), Color(0xFF0E1B3A), colors.backgroundBottom)
            DayTimePhase.NOON -> listOf(Color(0xFF1856B8), Color(0xFF10306D), Color(0xFF081228), colors.backgroundBottom)
            DayTimePhase.EVENING -> listOf(Color(0xFF42276E), Color(0xFF7C3867), Color(0xFF141838), colors.backgroundBottom)
            DayTimePhase.NIGHT -> listOf(Color(0xFF081433), Color(0xFF0D214D), Color(0xFF060C1E), Color(0xFF040814))
        }
    }

    val effectiveWeather = when (weatherMood) {
        WeatherMood.AUTO -> if (dayPhase == DayTimePhase.NIGHT) WeatherMood.WINDY else WeatherMood.CLEAR
        else -> weatherMood
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(topSkyGradient))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. Vivid drifting liquid aurora / ambient refraction orbs (makes crystal glass visibly translucent!)
            val orb1X = w * (0.16f + 0.08f * cos(wavePhase))
            val orb1Y = h * (0.14f + 0.04f * sin(wavePhase))
            val orb1Color = when (dayPhase) {
                DayTimePhase.MORNING -> Color(0xFFFBBF24).copy(alpha = if (colors.isDark) 0.24f else 0.28f)
                DayTimePhase.EVENING -> Color(0xFFFB7185).copy(alpha = if (colors.isDark) 0.26f else 0.24f)
                DayTimePhase.NIGHT -> Color(0xFF2563EB).copy(alpha = if (colors.isDark) 0.36f else 0.22f)
                DayTimePhase.NOON -> Color(0xFF38BDF8).copy(alpha = if (colors.isDark) 0.32f else 0.24f)
            }
            drawCircle(
                brush = Brush.radialGradient(listOf(orb1Color, Color.Transparent), center = Offset(orb1X, orb1Y), radius = w * 0.85f),
                radius = w * 0.85f,
                center = Offset(orb1X, orb1Y)
            )

            val orb2X = w * (0.86f - 0.07f * sin(wavePhase))
            val orb2Y = h * (0.46f + 0.05f * cos(wavePhase))
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF10B981).copy(alpha = if (colors.isDark) 0.26f else 0.20f), Color.Transparent),
                    center = Offset(orb2X, orb2Y),
                    radius = w * 0.78f
                ),
                radius = w * 0.78f,
                center = Offset(orb2X, orb2Y)
            )

            val orb3X = w * (0.30f + 0.09f * sin(wavePhase * 0.7f))
            val orb3Y = h * (0.84f + 0.03f * cos(wavePhase))
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF6366F1).copy(alpha = if (colors.isDark) 0.30f else 0.20f), Color.Transparent),
                    center = Offset(orb3X, orb3Y),
                    radius = w * 0.82f
                ),
                radius = w * 0.82f,
                center = Offset(orb3X, orb3Y)
            )

            // 2. Time-of-day celestial elements (Moon + Twinkling Stars at Night, Sun + Rays at Day/Morning/Evening)
            if (emphasizeSky) {
                when (dayPhase) {
                    DayTimePhase.NIGHT -> drawNightMoonAndStars(wavePhase, colors.isDark)
                    DayTimePhase.MORNING -> drawCelestialSun(
                        center = Offset(w * 0.84f, h * 0.135f),
                        coreColor = Color(0xFFFFFBEB),
                        haloColor = Color(0xFFFDE68A),
                        rayColor = Color(0xFFFED7AA),
                        wavePhase = wavePhase,
                        isDark = colors.isDark
                    )
                    DayTimePhase.NOON -> drawCelestialSun(
                        center = Offset(w * 0.84f, h * 0.13f),
                        coreColor = Color(0xFFFFFFFF),
                        haloColor = Color(0xFFFEF08A),
                        rayColor = Color(0xFF93C5FD),
                        wavePhase = wavePhase,
                        isDark = colors.isDark
                    )
                    DayTimePhase.EVENING -> drawCelestialSun(
                        center = Offset(w * 0.83f, h * 0.16f),
                        coreColor = Color(0xFFFFEDD5),
                        haloColor = Color(0xFFFB923C),
                        rayColor = Color(0xFFF472B6),
                        wavePhase = wavePhase,
                        isDark = colors.isDark
                    )
                }
            } else if (dayPhase == DayTimePhase.NIGHT) {
                // Keep delicate twinkling stars subtly alive even on Jadwal/Riwayat/Profil at night!
                drawTwinklingStarsOnly(wavePhase, colors.isDark, alphaScale = 0.55f)
            }

            // 3. Weather Motion Layers (Night Wind ribbons, Glass Rain streaks, or Drifting Clouds)
            when (effectiveWeather) {
                WeatherMood.WINDY -> drawNightWindRibbons(driftPhase, wavePhase, colors.isDark)
                WeatherMood.RAINY -> drawGlassRain(rainPhase, colors.isDark)
                WeatherMood.CLOUDY -> drawDriftingClouds(driftPhase, colors.isDark)
                else -> {
                    // Subtle soft breeze shimmer even on clear mode so background never looks static
                    drawNightWindRibbons(driftPhase, wavePhase, colors.isDark, alphaScale = 0.36f)
                }
            }
        }
    }
}

private fun DrawScope.drawNightMoonAndStars(wavePhase: Float, isDark: Boolean) {
    val w = size.width
    val h = size.height
    drawTwinklingStarsOnly(wavePhase, isDark, alphaScale = 1f)

    // Luminous Moon (Terang Bulan) top-right
    val moonCenter = Offset(w * 0.83f, h * 0.125f)
    val pulse = 1f + 0.06f * sin(wavePhase)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFE0F2FE).copy(alpha = if (isDark) 0.52f else 0.65f),
                Color(0xFF60A5FA).copy(alpha = if (isDark) 0.22f else 0.18f),
                Color.Transparent
            ),
            center = moonCenter,
            radius = w * 0.32f * pulse
        ),
        radius = w * 0.32f * pulse,
        center = moonCenter
    )

    val moonR = w * 0.062f
    // Main luminous lunar disc
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFE0F2FE), Color(0xFFBAE6FD)),
            center = Offset(moonCenter.x - moonR * 0.2f, moonCenter.y - moonR * 0.2f),
            radius = moonR * 1.4f
        ),
        radius = moonR,
        center = moonCenter
    )
    // Soft crescent shadow bite so it reads unmistakably as a glowing moon!
    val biteCenter = Offset(moonCenter.x + moonR * 0.44f, moonCenter.y - moonR * 0.22f)
    drawCircle(
        color = if (isDark) Color(0xFF0A1738).copy(alpha = 0.88f) else Color(0xFFBED3F4).copy(alpha = 0.78f),
        radius = moonR * 0.84f,
        center = biteCenter
    )
}

private fun DrawScope.drawTwinklingStarsOnly(wavePhase: Float, isDark: Boolean, alphaScale: Float) {
    val w = size.width
    val h = size.height
    val starColor = if (isDark) Color(0xFFE0F2FE) else Color(0xFF1E3A8A)
    for (i in 0 until 28) {
        val sx = ((i * 73 + 19) % 97) / 97f * w
        val sy = ((i * 41 + 11) % 89) / 89f * (h * 0.44f)
        val twinkle = (0.25f + 0.75f * (0.5f + 0.5f * sin(wavePhase * 1.6f + i * 0.9f))) * alphaScale
        val r = if (i % 5 == 0) 2.6f else 1.5f
        drawCircle(
            color = starColor.copy(alpha = twinkle * if (isDark) 0.85f else 0.35f),
            radius = r,
            center = Offset(sx, sy)
        )
    }
}

private fun DrawScope.drawCelestialSun(
    center: Offset,
    coreColor: Color,
    haloColor: Color,
    rayColor: Color,
    wavePhase: Float,
    isDark: Boolean
) {
    val w = size.width
    val pulse = 1f + 0.07f * sin(wavePhase)
    // Rotating delicate sunbeams
    for (i in 0 until 8) {
        val angle = wavePhase * 0.25f + i * (PI / 4f).toFloat()
        val start = Offset(center.x + cos(angle) * w * 0.08f, center.y + sin(angle) * w * 0.08f)
        val end = Offset(center.x + cos(angle) * w * 0.36f, center.y + sin(angle) * w * 0.36f)
        drawLine(
            brush = Brush.linearGradient(
                listOf(rayColor.copy(alpha = if (isDark) 0.24f else 0.32f), Color.Transparent),
                start = start,
                end = end
            ),
            start = start,
            end = end,
            strokeWidth = 10f,
            cap = StrokeCap.Round
        )
    }
    drawCircle(
        brush = Brush.radialGradient(
            listOf(haloColor.copy(alpha = 0.52f), rayColor.copy(alpha = 0.16f), Color.Transparent),
            center = center,
            radius = w * 0.38f * pulse
        ),
        radius = w * 0.38f * pulse,
        center = center
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(coreColor, haloColor.copy(alpha = 0.82f), Color.Transparent), center = center, radius = w * 0.105f),
        radius = w * 0.105f,
        center = center
    )
}

private fun DrawScope.drawNightWindRibbons(
    driftPhase: Float,
    wavePhase: Float,
    isDark: Boolean,
    alphaScale: Float = 1f
) {
    val w = size.width
    val h = size.height
    val baseColor = if (isDark) Color(0xFF7DD3FC) else Color(0xFF2563EB)
    val secondColor = if (isDark) Color(0xFF6EE7B7) else Color(0xFF0EA5E9)

    for (i in 0 until 4) {
        val yBase = h * (0.12f + i * 0.16f)
        val shiftX = ((driftPhase + i * 0.27f) % 1f) * (w * 1.4f) - w * 0.2f
        val path = Path().apply {
            val startX = shiftX - w * 0.35f
            val endX = shiftX + w * 0.45f
            val amp = 18f + i * 7f
            moveTo(startX, yBase)
            cubicTo(
                startX + (endX - startX) * 0.33f, yBase - amp * sin(wavePhase + i),
                startX + (endX - startX) * 0.66f, yBase + amp * cos(wavePhase + i),
                endX, yBase - 8f
            )
        }
        val strokeColor = if (i % 2 == 0) baseColor else secondColor
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                listOf(
                    Color.Transparent,
                    strokeColor.copy(alpha = (if (isDark) 0.22f else 0.16f) * alphaScale),
                    Color.Transparent
                )
            ),
            style = Stroke(width = (3.5f + i * 1.2f), cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawGlassRain(rainPhase: Float, isDark: Boolean) {
    val w = size.width
    val h = size.height
    val dropColor = if (isDark) Color(0xFFBAE6FD).copy(alpha = 0.26f) else Color(0xFF2563EB).copy(alpha = 0.20f)
    for (i in 0 until 26) {
        val xBase = ((i * 53 + 17) % 100) / 100f * w
        val prog = (rainPhase + (i * 0.137f)) % 1f
        val y = prog * (h * 0.85f)
        val x = xBase - prog * 55f
        drawLine(
            color = dropColor,
            start = Offset(x, y),
            end = Offset(x - 10f, y + 36f),
            strokeWidth = 2.2f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawDriftingClouds(driftPhase: Float, isDark: Boolean) {
    val w = size.width
    val h = size.height
    val cloudColor = if (isDark) Color(0xFF93C5FD).copy(alpha = 0.13f) else Color.White.copy(alpha = 0.46f)
    for (i in 0 until 3) {
        val cx = ((driftPhase * 0.8f + i * 0.37f) % 1.3f - 0.15f) * w
        val cy = h * (0.14f + i * 0.12f)
        drawOval(
            color = cloudColor,
            topLeft = Offset(cx - w * 0.22f, cy - 34f),
            size = Size(w * 0.44f, 68f)
        )
        drawOval(
            color = cloudColor,
            topLeft = Offset(cx - w * 0.12f, cy - 52f),
            size = Size(w * 0.26f, 62f)
        )
    }
}

/**
 * True Crystal-Clear Liquid Glass Card (v3.0.0):
 * Applies real Haze backdrop blur over LivingAtmosphereBackdrop so moving sky/moon/aurora
 * shines cleanly through the card with specular rim refraction and optional live crystal shimmer sweep!
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(SakuKuRadius.card),
    isHero: Boolean = false,
    enableShimmer: Boolean = false,
    accentBorderColor: Color? = null,
    animateEntrance: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = SakuKuThemeTokens.colors
    val backdropHaze = LocalBackdropHazeState.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.978f else 1f,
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
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    val shimmerProgress = if (enableShimmer) {
        val inf = rememberInfiniteTransition(label = "card_shimmer")
        inf.animateFloat(
            initialValue = -0.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4_200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_x"
        ).value
    } else -1f

    val fillBrush = if (isHero) {
        Brush.linearGradient(listOf(colors.glassHeroTop, colors.glassHeroBottom))
    } else {
        Brush.verticalGradient(listOf(colors.glassFillTop, colors.glassFillBottom))
    }

    val rimBrush = if (accentBorderColor != null) {
        Brush.linearGradient(listOf(accentBorderColor.copy(alpha = 0.85f), colors.glassRimBottom, accentBorderColor.copy(alpha = 0.32f)))
    } else if (isHero) {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.56f), Color.White.copy(alpha = 0.14f), Color(0xFF7DD3FC).copy(alpha = 0.34f)))
    } else {
        Brush.linearGradient(listOf(colors.glassRimTop, Color.White.copy(alpha = 0.08f), colors.glassRimBottom))
    }

    val hazeTint = if (isHero) colors.glassHeroTop.copy(alpha = 0.42f) else colors.glassFillBottom
    val hazeMod = if (backdropHaze != null) {
        Modifier.hazeEffect(
            state = backdropHaze,
            style = HazeStyle(
                backgroundColor = colors.background,
                tint = HazeTint(hazeTint),
                blurRadius = 24.dp,
                noiseFactor = 0.04f
            )
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                val p = enterProgress.value
                alpha = p
                translationY = (1f - p) * 16f
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .then(hazeMod)
            .background(fillBrush)
            .border(BorderStroke(1.1.dp, rimBrush), shape)
            .let { m ->
                if (onClick != null) {
                    m.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else m
            }
    ) {
        // Subtle top-edge optical glass meniscus gloss + optional live sweeping shimmer!
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = if (colors.isDark) 0.14f else 0.34f),
                    0.26f to Color.Transparent
                ),
                size = Size(size.width, size.height * 0.45f)
            )
            if (enableShimmer && shimmerProgress in -0.5f..1.5f) {
                val startX = size.width * shimmerProgress
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (colors.isDark) 0.18f else 0.32f),
                            Color.Transparent
                        ),
                        start = Offset(startX - size.width * 0.28f, 0f),
                        end = Offset(startX + size.width * 0.28f, size.height)
                    )
                )
            }
        }
        content()
    }
}

/**
 * Synchronized Crystal Liquid Glass Bottom Sheet Overlay (replaces opaque Material sheet!)
 * Blurs live app content underneath via contentHazeState with glowing specular top glass rim.
 */
@Composable
fun LiquidGlassBottomSheetOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = SakuKuThemeTokens.colors
    val contentHaze = LocalContentHazeState.current
    val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(160))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (colors.isDark) 0.50f else 0.32f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                val hazeMod = if (contentHaze != null) {
                    Modifier.hazeEffect(
                        state = contentHaze,
                        style = HazeStyle(
                            backgroundColor = colors.background,
                            tint = HazeTint(colors.glassSheetBottom),
                            blurRadius = 30.dp,
                            noiseFactor = 0.05f
                        )
                    )
                } else Modifier

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.88f)
                        .clip(sheetShape)
                        .then(hazeMod)
                        .background(Brush.verticalGradient(listOf(colors.glassSheetTop, colors.glassSheetBottom)))
                        .border(
                            BorderStroke(
                                1.2.dp,
                                Brush.linearGradient(listOf(colors.glassRimTop, Color.White.copy(alpha = 0.08f), colors.glassRimBottom))
                            ),
                            sheetShape
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .imePadding()
                        .navigationBarsPadding()
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Luminous crystal drag pill handle
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, bottom = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(Color.White.copy(alpha = if (colors.isDark) 0.36f else 0.55f))
                            )
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), content = content)
                    }
                }
            }
        }
    }
}

@Composable
fun GlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = SakuKuThemeTokens.colors.textPrimary
) {
    val colors = SakuKuThemeTokens.colors
    val backdropHaze = LocalBackdropHazeState.current
    val fill = if (colors.isDark) Color.White.copy(alpha = 0.13f) else Color.White.copy(alpha = 0.58f)

    val hazeMod = if (backdropHaze != null) {
        Modifier.hazeEffect(
            state = backdropHaze,
            style = HazeStyle(
                backgroundColor = colors.background,
                tint = HazeTint(fill),
                blurRadius = 20.dp,
                noiseFactor = 0.04f
            )
        )
    } else Modifier.background(fill)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(hazeMod)
            .border(
                BorderStroke(
                    1.1.dp,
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
            modifier = Modifier.size(21.dp)
        )
    }
}

/**
 * Scroll-Reactive Sinking & Shrinking Crystal Liquid Glass Bottom Navigation Dock (v3.0.0):
 * - At rest / scrolling up: Full height (66dp) with crisp icons + labels.
 * - While scrolling down: Smoothly sinks & shrinks (48dp), fades labels out, keeps all 4 nav icons
 *   clearly visible and tappable, and compacts the detached circular '+' glass button!
 */
@Composable
fun FloatingGlassBottomDock(
    activeTab: AppTab,
    isCompact: Boolean,
    onSelectTab: (AppTab) -> Unit,
    navItems: List<Triple<AppTab, ImageVector, String>>,
    actionIcon: ImageVector,
    actionDescription: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SakuKuThemeTokens.colors
    val contentHaze = LocalContentHazeState.current

    val dockHeight by animateDpAsState(
        targetValue = if (isCompact) 50.dp else 66.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 340f),
        label = "dock_height"
    )
    val horizontalPad by animateDpAsState(
        targetValue = if (isCompact) 34.dp else 16.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 340f),
        label = "dock_hpad"
    )
    val sinkOffsetY by animateFloatAsState(
        targetValue = if (isCompact) 14f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 340f),
        label = "dock_sink_y"
    )
    val fabSize by animateDpAsState(
        targetValue = if (isCompact) 50.dp else 60.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 340f),
        label = "dock_fab_size"
    )
    val dockShape = RoundedCornerShape(SakuKuRadius.pill)

    val dockStyle = HazeStyle(
        backgroundColor = colors.background,
        tint = HazeTint(colors.dockFill),
        blurRadius = 28.dp,
        noiseFactor = 0.05f
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .graphicsLayer { translationY = sinkOffsetY }
            .padding(horizontal = horizontalPad, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Frosted crystal floating pill navigation capsule
        Row(
            modifier = Modifier
                .weight(1f)
                .height(dockHeight)
                .clip(dockShape)
                .then(
                    if (contentHaze != null) Modifier.hazeEffect(state = contentHaze, style = dockStyle)
                    else Modifier.background(colors.dockFill)
                )
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (colors.isDark) 0.14f else 0.45f),
                            Color.White.copy(alpha = if (colors.isDark) 0.04f else 0.16f)
                        )
                    )
                )
                .border(
                    BorderStroke(
                        1.15.dp,
                        Brush.linearGradient(listOf(colors.glassRimTop, Color.White.copy(alpha = 0.10f), colors.glassRimBottom))
                    ),
                    dockShape
                )
                .padding(horizontal = 5.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            for ((tab, icon, label) in navItems) {
                val selected = activeTab == tab
                val contentColor = if (selected) colors.accentBlue else colors.textMuted
                val pillBg = if (selected) colors.dockActivePill else Color.Transparent
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.12f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 420f),
                    label = "tab_icon_scale"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(26.dp))
                        .background(pillBg)
                        .let { m ->
                            if (selected) {
                                m.border(
                                    BorderStroke(
                                        0.9.dp,
                                        colors.glassRimTop.copy(alpha = if (colors.isDark) 0.36f else 0.72f)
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
                            modifier = Modifier
                                .size(if (isCompact) 22.dp else 21.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        AnimatedVisibility(
                            visible = !isCompact,
                            enter = fadeIn(tween(180)) + expandVertically(),
                            exit = fadeOut(tween(140)) + shrinkVertically()
                        ) {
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
        }

        // Detached circular crystal glass '+' button (also compacts smoothly with dock!)
        Box(
            modifier = Modifier
                .size(fabSize)
                .clip(CircleShape)
                .then(
                    if (contentHaze != null) Modifier.hazeEffect(state = contentHaze, style = dockStyle)
                    else Modifier.background(colors.dockFill)
                )
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (colors.isDark) 0.16f else 0.52f),
                            Color.White.copy(alpha = if (colors.isDark) 0.05f else 0.18f)
                        )
                    )
                )
                .border(
                    BorderStroke(
                        1.15.dp,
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
                modifier = Modifier.size(if (isCompact) 22.dp else 26.dp)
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
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700),
        label = "donut_sweep"
    )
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
            if (animProgress > 0f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * animProgress,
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
                delay((idx * 40L).coerceAtMost(260L))
                launch {
                    progress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 280)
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
                    translationY = (1f - p) * 14f
                }
            )
        }
    }
}
