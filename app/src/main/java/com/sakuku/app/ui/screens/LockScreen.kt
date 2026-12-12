package com.sakuku.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sakuku.app.data.preferences.WeatherMood
import com.sakuku.app.ui.components.LiquidGlassCard
import com.sakuku.app.ui.components.LivingAtmosphereBackdrop
import com.sakuku.app.ui.components.LocalBackdropHazeState
import com.sakuku.app.ui.components.WordRevealHeading
import com.sakuku.app.ui.components.rememberCurrentDayPhase
import com.sakuku.app.ui.theme.SakuKuRadius
import com.sakuku.app.ui.theme.SakuKuSpacing
import com.sakuku.app.ui.theme.SakuKuThemeTokens
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun LockScreen(
    errorText: String?,
    onUnlockClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SakuKuThemeTokens.colors
    val hazeState = rememberHazeState()
    val dayPhase = rememberCurrentDayPhase()

    CompositionLocalProvider(LocalBackdropHazeState provides hazeState) {
        Box(modifier = modifier.fillMaxSize()) {
            LivingAtmosphereBackdrop(
                dayPhase = dayPhase,
                weatherMood = WeatherMood.AUTO,
                emphasizeSky = true,
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(hazeState)
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(SakuKuSpacing.lg),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    isHero = true,
                    enableShimmer = true
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(SakuKuSpacing.lg),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(SakuKuSpacing.md))
                        WordRevealHeading(
                            text = "SakuKu Terkunci",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(SakuKuSpacing.xs))
                        Text(
                            text = errorText ?: "Gunakan sidik jari atau kunci perangkat Anda untuk melihat catatan keuangan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (errorText != null) colors.expense else colors.textMuted,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(SakuKuSpacing.lg))
                        Button(
                            onClick = onUnlockClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            ),
                            shape = RoundedCornerShape(SakuKuRadius.input),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                        ) {
                            Text("Buka Kunci")
                        }
                    }
                }
            }
        }
    }
}
