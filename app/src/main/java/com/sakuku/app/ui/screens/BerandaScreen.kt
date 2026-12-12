package com.sakuku.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakuku.app.R
import com.sakuku.app.data.local.QuickPresetEntity
import com.sakuku.app.data.local.SavingsGoalEntity
import com.sakuku.app.data.local.ScheduleEntity
import com.sakuku.app.data.local.TransactionEntity
import com.sakuku.app.data.local.TransactionType
import com.sakuku.app.data.preferences.WeatherMood
import com.sakuku.app.domain.MoneyFormatter
import com.sakuku.app.domain.SavingsGoalProgress
import com.sakuku.app.domain.ScheduleCalculator
import com.sakuku.app.domain.WalletWithBalance
import com.sakuku.app.ui.MainUiState
import com.sakuku.app.ui.components.DayTimePhase
import com.sakuku.app.ui.components.DonutProgressRing
import com.sakuku.app.ui.components.EmptyStateView
import com.sakuku.app.ui.components.GlassCircleButton
import com.sakuku.app.ui.components.IconCatalog
import com.sakuku.app.ui.components.LiquidGlassCard
import com.sakuku.app.ui.components.ObserveScrollForDock
import com.sakuku.app.ui.components.WordRevealHeading
import com.sakuku.app.ui.theme.SakuKuNumericStyles
import com.sakuku.app.ui.theme.SakuKuRadius
import com.sakuku.app.ui.theme.SakuKuSpacing
import com.sakuku.app.ui.theme.SakuKuThemeTokens
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val indoLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()
private val todayHeaderFmt = DateTimeFormatter.ofPattern("EEEE, d MMMM", indoLocale)
private val txTimeFmt = DateTimeFormatter.ofPattern("HH:mm", indoLocale)

@Composable
fun BerandaScreen(
    state: MainUiState,
    dayPhase: DayTimePhase,
    onDockCompactChange: (Boolean) -> Unit,
    onCycleWeatherMood: () -> Unit,
    onTogglePrivacyBlur: () -> Unit,
    onShiftCycle: (Int) -> Unit,
    onResetCycle: () -> Unit,
    onOpenNewTransaction: () -> Unit,
    onOpenNewSchedule: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenProfile: () -> Unit,
    onTriggerIslandTest: () -> Unit,
    onPinScheduleIsland: (ScheduleEntity) -> Unit,
    onCompleteSchedule: (ScheduleEntity) -> Unit,
    onTopUpGoal: (SavingsGoalEntity) -> Unit,
    onInstantLogPreset: (QuickPresetEntity) -> Unit,
    onEditPreset: (QuickPresetEntity) -> Unit,
    onAddPreset: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onViewAllHistory: () -> Unit,
    onViewAllSchedules: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SakuKuThemeTokens.colors
    val blur = state.preferences.privacyBlurEnabled
    val listState = rememberLazyListState()
    ObserveScrollForDock(listState = listState, onDockCompactChange = onDockCompactChange)

    val walletsById = state.walletsWithBalance.associateBy { it.wallet.id }
    val categoriesById = state.categories.associateBy { it.id }
    val activeWallets = state.walletsWithBalance.filter { !it.wallet.isArchived }
    // Compact anti-scroll-fatigue: show top 3 recent items in ONE sleek grouped glass card!
    val recentTransactions = state.cycleTransactions.take(3)

    val todayLabel = remember {
        LocalDate.now().format(todayHeaderFmt)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(indoLocale) else it.toString() }
    }
    val firstName = remember(state.preferences.displayName) {
        state.preferences.displayName.trim().split(Regex("\\s+")).firstOrNull()?.take(20) ?: "Sahabat"
    }

    val weatherIcon = when (state.preferences.weatherMood) {
        WeatherMood.RAINY -> Icons.Outlined.WaterDrop
        WeatherMood.WINDY -> Icons.Outlined.Air
        WeatherMood.CLOUDY -> Icons.Outlined.Cloud
        WeatherMood.CLEAR -> if (dayPhase == DayTimePhase.NIGHT) Icons.Outlined.NightsStay else Icons.Outlined.WbSunny
        WeatherMood.AUTO -> if (dayPhase == DayTimePhase.NIGHT) Icons.Outlined.NightsStay else Icons.Outlined.WbSunny
    }
    val weatherPillText = when (state.preferences.weatherMood) {
        WeatherMood.AUTO -> dayPhase.badgeLabel
        else -> "${dayPhase.badgeLabel.split(" ").first()} · ${state.preferences.weatherMood.label}"
    }

    val totalBudgetLimit = state.budgetProgress.sumOf { it.budget.limitAmount }
    val totalBudgetSpent = state.budgetProgress.sumOf { it.spentAmount }
    val ringMetricTitle: String
    val ringMetricPct: Int
    val ringMetricSub: String
    if (state.scheduleStats.totalCount > 0) {
        ringMetricTitle = "Ketepatan"
        ringMetricPct = state.scheduleStats.onTimePercent
        ringMetricSub = "${state.scheduleStats.completedCount}/${state.scheduleStats.totalCount} jadwal"
    } else if (totalBudgetLimit > 0L) {
        val remainPct = (100 - ((totalBudgetSpent * 100.0) / totalBudgetLimit).toInt()).coerceIn(0, 100)
        ringMetricTitle = "Sisa anggaran"
        ringMetricPct = remainPct
        ringMetricSub = "${state.budgetProgress.size} kategori aktif"
    } else {
        ringMetricTitle = "Kesiapan"
        ringMetricPct = 100
        ringMetricSub = "Siap catat & jadwal"
    }

    val topPadding = if (state.activeIsland != null) 74.dp else 10.dp

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = SakuKuSpacing.md,
            end = SakuKuSpacing.md,
            top = topPadding,
            bottom = 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top-right glass action row + dynamic real-time weather pill & greeting
        item(key = "hero_greeting") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Interactive Live Weather & Time-of-Day Glass Pill (1-tap switches outdoor weather mood!)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White.copy(alpha = if (colors.isDark) 0.12f else 0.56f))
                            .border(BorderStroke(1.dp, colors.glassRimTop.copy(alpha = 0.38f)), RoundedCornerShape(20.dp))
                            .clickable(onClick = onCycleWeatherMood)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = weatherIcon,
                            contentDescription = "Ubah suasana cuaca",
                            tint = if (dayPhase == DayTimePhase.NIGHT) Color(0xFFBAE6FD) else Color(0xFFFDE047),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = weatherPillText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlassCircleButton(
                            icon = if (blur) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (blur) "Tampilkan nominal" else "Samarkan nominal",
                            onClick = onTogglePrivacyBlur,
                            size = 42.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        GlassCircleButton(
                            icon = Icons.Outlined.NotificationsNone,
                            contentDescription = "Tes Dynamic Island & Pengingat",
                            onClick = onTriggerIslandTest,
                            size = 42.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .border(BorderStroke(1.5.dp, Color.White.copy(alpha = 0.78f)), CircleShape)
                                .clickable(onClick = onOpenProfile)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.sakuku_mascot_avatar),
                                contentDescription = "Buka Profil SakuKu",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = todayLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (colors.isDark) Color(0xFFDCE8FF) else colors.textMuted
                    )
                    WordRevealHeading(
                        text = "${dayPhase.greeting} $firstName",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 30.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = colors.textPrimary
                    )
                }
            }
        }

        // Featured Crystal Cobalt-Glass Hero Card with LIVE SHIMMER SWEEP
        item(key = "hero_featured_card") {
            val nextSched = state.nextSchedule
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                isHero = true,
                enableShimmer = true
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .border(1.dp, Color.White.copy(alpha = 0.34f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (nextSched != null) Icons.Outlined.CalendarMonth else Icons.Outlined.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            if (nextSched != null) {
                                val startMs = ScheduleCalculator.scheduleStartMillis(nextSched)
                                val countdown = ScheduleCalculator.computeCountdownReadable(startMs)
                                val range = ScheduleCalculator.formatTimeRange(nextSched.startMinute, nextSched.endMinute)
                                Text(
                                    text = nextSched.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$range · $countdown",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            } else {
                                Text(
                                    text = "Belum ada jadwal ke depan",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = "Tambahkan jadwal kerja atau tagihan agar tampil di Dynamic Island.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }

                    if (nextSched != null) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onPinScheduleIsland(nextSched) },
                                shape = RoundedCornerShape(26.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF0F172A)),
                                modifier = Modifier.weight(1f).height(46.dp)
                            ) {
                                Text(text = "Tampilkan di Island", fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                            Button(
                                onClick = { onCompleteSchedule(nextSched) },
                                shape = RoundedCornerShape(26.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.22f), contentColor = Color.White),
                                modifier = Modifier.height(46.dp)
                            ) {
                                Text(text = "Selesai", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else {
                        Button(
                            onClick = onOpenNewSchedule,
                            shape = RoundedCornerShape(26.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF0F172A)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Tambah jadwal & pengingat", fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                        }
                    }
                }
            }
        }

        // Ultra-Satset Quick Presets (1-tap INSTANT LOG + inline Edit button, compact horizontal strip!)
        item(key = "quick_presets_section") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WordRevealHeading(
                        text = "Catat Satset 1-Tap",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "+ Tambah",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accentBlue,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onAddPreset)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }

                if (state.quickPresets.isEmpty()) {
                    LiquidGlassCard(
                        onClick = onAddPreset,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Bolt, contentDescription = null, tint = colors.primary)
                            Text("Buat template pengeluaran rutin agar catat cuma 1 ketuk", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.quickPresets, key = { it.id }) { preset ->
                            LiquidGlassCard(
                                onClick = { onInstantLogPreset(preset) },
                                shape = RoundedCornerShape(18.dp),
                                animateEntrance = false
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(colors.primary.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Bolt,
                                            contentDescription = "Catat instan ${preset.title}",
                                            tint = colors.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = preset.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.textPrimary,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = MoneyFormatter.formatRupiah(preset.amount, blur),
                                            style = SakuKuNumericStyles.captionAmount,
                                            color = colors.textMuted
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = if (colors.isDark) 0.10f else 0.55f))
                                            .clickable { onEditPreset(preset) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Ubah template ${preset.title}",
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Ringkasan 2x2 Bento Glass Grid
        item(key = "ringkasan_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ringkasan · ${state.activeCycle.label}",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textMuted
                    )
                    Text(
                        text = "Statistik",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accentBlue,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenStats)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BentoMetricCard(
                        icon = Icons.Outlined.AccountBalanceWallet,
                        iconBg = colors.accentBlue.copy(alpha = 0.22f),
                        iconTint = colors.accentBlue,
                        label = "Saldo total",
                        value = MoneyFormatter.formatRupiah(state.summary.totalBalance, blur),
                        subtitle = "${activeWallets.size} dompet aktif",
                        onClick = onTogglePrivacyBlur,
                        modifier = Modifier.weight(1f)
                    )
                    BentoRingCard(
                        icon = Icons.Outlined.CheckCircleOutline,
                        iconBg = colors.primary.copy(alpha = 0.22f),
                        iconTint = colors.primary,
                        label = ringMetricTitle,
                        percentage = ringMetricPct,
                        subtitle = ringMetricSub,
                        onClick = onViewAllSchedules,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BentoMetricCard(
                        icon = Icons.Outlined.ArrowDownward,
                        iconBg = colors.accentPurple.copy(alpha = 0.22f),
                        iconTint = colors.accentPurple,
                        label = "Pemasukan",
                        value = MoneyFormatter.formatRupiah(state.summary.cycleIncome, blur),
                        subtitle = "Siklus berjalan",
                        valueColor = colors.income,
                        onClick = onViewAllHistory,
                        modifier = Modifier.weight(1f)
                    )
                    BentoMetricCard(
                        icon = Icons.Outlined.HourglassBottom,
                        iconBg = colors.warning.copy(alpha = 0.22f),
                        iconTint = colors.warning,
                        label = "Pengeluaran",
                        value = MoneyFormatter.formatRupiah(state.summary.cycleExpense, blur),
                        subtitle = if (state.scheduleStats.upcomingCount > 0) "${state.scheduleStats.upcomingCount} jadwal menunggu" else "Semua jadwal aman",
                        valueColor = if (state.summary.cycleExpense > 0) colors.expense else colors.textPrimary,
                        onClick = onViewAllHistory,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Cycle switcher pill
        item(key = "cycle_switcher") {
            CycleHeaderBar(
                cycleLabel = state.activeCycle.label,
                isCurrentCycle = state.cycleOffset == 0,
                onPrev = { onShiftCycle(-1) },
                onNext = { onShiftCycle(1) },
                onReset = onResetCycle
            )
        }

        // Savings Goals strip (horizontal compact)
        if (state.savingsGoals.isNotEmpty()) {
            item(key = "savings_goals_strip") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WordRevealHeading("Target Tabungan", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(
                            text = "Kelola",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accentBlue,
                            modifier = Modifier.clickable(onClick = onOpenStats).padding(4.dp)
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.savingsGoals, key = { it.goal.id }) { item ->
                            SavingsMiniCard(item = item, privacyBlur = blur, onTopUp = { onTopUpGoal(item.goal) })
                        }
                    }
                }
            }
        }

        // Compact Wallets strip
        if (activeWallets.isNotEmpty()) {
            item(key = "wallets_section") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WordRevealHeading("Dompet Anda", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(activeWallets, key = { it.wallet.id }) { item ->
                            WalletMiniCard(item = item, privacyBlur = blur)
                        }
                    }
                }
            }
        }

        // Compact Unified Recent Transactions Card (ZERO vertical sprawl!)
        item(key = "recent_compact_card") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    WordRevealHeading(
                        text = "Transaksi Terbaru",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    if (state.cycleTransactions.isNotEmpty()) {
                        TextButton(
                            onClick = onViewAllHistory,
                            modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                        ) {
                            Text(text = "Semua (${state.cycleTransactions.size})", color = colors.accentBlue)
                        }
                    }
                }

                if (recentTransactions.isEmpty()) {
                    EmptyStateView(
                        title = "Belum ada catatan di siklus ini",
                        description = "Ketuk tombol + atau template 1-tap di atas untuk mencatat dalam sedetik.",
                        actionLabel = "Catat Transaksi",
                        onAction = onOpenNewTransaction
                    )
                } else {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            recentTransactions.forEachIndexed { idx, tx ->
                                CompactTransactionLine(
                                    tx = tx,
                                    walletName = walletsById[tx.walletId]?.wallet?.name ?: "-",
                                    targetWalletName = tx.targetWalletId?.let { walletsById[it]?.wallet?.name },
                                    categoryName = tx.categoryId?.let { categoriesById[it]?.name },
                                    iconKey = if (tx.type == TransactionType.TRANSFER) "transfer" else (tx.categoryId?.let { categoriesById[it]?.iconKey } ?: "other"),
                                    privacyBlur = blur,
                                    onClick = { onEditTransaction(tx) }
                                )
                                if (idx < recentTransactions.lastIndex) {
                                    HorizontalDivider(
                                        color = colors.border.copy(alpha = 0.45f),
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CompactTransactionLine(
    tx: TransactionEntity,
    walletName: String,
    targetWalletName: String?,
    categoryName: String?,
    iconKey: String,
    privacyBlur: Boolean,
    onClick: () -> Unit
) {
    val colors = SakuKuThemeTokens.colors
    val title = if (tx.type == TransactionType.TRANSFER) "Pindah Saldo" else (categoryName ?: "Lainnya")
    val sub = buildString {
        if (tx.type == TransactionType.TRANSFER) append("$walletName -> ${targetWalletName ?: "-"}")
        else append(walletName)
        if (tx.note.isNotBlank()) append(" · ${tx.note}")
        val t = Instant.ofEpochMilli(tx.occurredAt).atZone(ZoneId.systemDefault()).format(txTimeFmt)
        append(" · $t")
    }
    val amtColor = when (tx.type) {
        TransactionType.INCOME -> colors.income
        TransactionType.EXPENSE -> colors.expense
        TransactionType.TRANSFER -> colors.accentBlue
    }
    val badgeBg = when (tx.type) {
        TransactionType.INCOME -> colors.incomeSoft
        TransactionType.EXPENSE -> colors.expenseSoft
        TransactionType.TRANSFER -> colors.accentBlueSoft
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = IconCatalog.resolve(iconKey),
                contentDescription = null,
                tint = amtColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = MoneyFormatter.formatSignedRupiah(tx.amount, tx.type, privacyBlur),
            style = SakuKuNumericStyles.rowAmount.copy(fontSize = 14.sp),
            color = amtColor,
            maxLines = 1
        )
    }
}

@Composable
private fun BentoMetricCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    valueColor: Color = SakuKuThemeTokens.colors.textPrimary,
    onClick: (() -> Unit)? = null
) {
    val colors = SakuKuThemeTokens.colors
    LiquidGlassCard(
        modifier = modifier.height(136.dp),
        shape = RoundedCornerShape(SakuKuRadius.bento),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(15.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier.size(28.dp).clip(CircleShape).background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(15.dp))
                }
                Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(value, style = SakuKuNumericStyles.bentoAmount, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun BentoRingCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    label: String,
    percentage: Int,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SakuKuThemeTokens.colors
    LiquidGlassCard(
        modifier = modifier.height(136.dp),
        shape = RoundedCornerShape(SakuKuRadius.bento),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(15.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier.size(28.dp).clip(CircleShape).background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(15.dp))
                }
                Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("$percentage%", style = SakuKuNumericStyles.bentoAmount.copy(fontSize = 23.sp), color = colors.textPrimary)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(modifier = Modifier.width(6.dp))
                DonutProgressRing(
                    progress = percentage / 100f,
                    color = colors.primary,
                    trackColor = colors.expense.copy(alpha = 0.26f),
                    size = 44.dp,
                    strokeWidth = 5.dp
                )
            }
        }
    }
}

@Composable
private fun SavingsMiniCard(item: SavingsGoalProgress, privacyBlur: Boolean, onTopUp: () -> Unit) {
    val colors = SakuKuThemeTokens.colors
    LiquidGlassCard(shape = RoundedCornerShape(SakuKuRadius.bento), onClick = onTopUp, modifier = Modifier.width(196.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Savings, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                    Text(item.goal.title, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("${item.percentage}%", style = SakuKuNumericStyles.captionAmount, color = colors.primary)
            }
            LinearProgressIndicator(
                progress = { (item.percentage / 100f).coerceIn(0f, 1f) },
                color = colors.primary,
                trackColor = colors.surfaceVariant,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
            )
            Text(
                text = "${MoneyFormatter.formatRupiah(item.goal.currentAmount, privacyBlur)} / ${MoneyFormatter.formatRupiah(item.goal.targetAmount, privacyBlur)}",
                style = SakuKuNumericStyles.captionAmount,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CycleHeaderBar(
    cycleLabel: String,
    isCurrentCycle: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SakuKuThemeTokens.colors
    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(SakuKuRadius.input),
        animateEntrance = false
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPrev, modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)) {
                Icon(Icons.Outlined.ChevronLeft, contentDescription = "Siklus sebelumnya", tint = colors.textPrimary)
            }
            TextButton(onClick = onReset, enabled = !isCurrentCycle, modifier = Modifier.defaultMinSize(minHeight = 44.dp)) {
                Text(
                    text = if (isCurrentCycle) cycleLabel else "$cycleLabel (Kembali)",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isCurrentCycle) colors.textPrimary else colors.accentBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onNext, modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)) {
                Icon(Icons.Outlined.ChevronRight, contentDescription = "Siklus berikutnya", tint = colors.textPrimary)
            }
        }
    }
}

@Composable
private fun WalletMiniCard(item: WalletWithBalance, privacyBlur: Boolean) {
    val colors = SakuKuThemeTokens.colors
    LiquidGlassCard(shape = RoundedCornerShape(SakuKuRadius.bento), modifier = Modifier.width(152.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(IconCatalog.resolve(item.wallet.iconKey), contentDescription = null, tint = colors.accentBlue, modifier = Modifier.size(18.dp))
                Text(item.wallet.name, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                text = MoneyFormatter.formatRupiah(item.currentBalance, privacyBlur),
                style = SakuKuNumericStyles.rowAmount,
                color = if (item.currentBalance >= 0) colors.textPrimary else colors.expense,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
