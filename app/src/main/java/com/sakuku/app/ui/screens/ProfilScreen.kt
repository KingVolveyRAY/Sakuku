package com.sakuku.app.ui.screens

import androidx.biometric.BiometricManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakuku.app.R
import com.sakuku.app.data.local.CategoryEntity
import com.sakuku.app.data.local.QuickPresetEntity
import com.sakuku.app.data.local.TransactionType
import com.sakuku.app.data.local.WalletEntity
import com.sakuku.app.data.local.WalletType
import com.sakuku.app.data.preferences.ThemeMode
import com.sakuku.app.data.preferences.WeatherMood
import com.sakuku.app.domain.MoneyFormatter
import com.sakuku.app.notification.DynamicIslandNotifier
import com.sakuku.app.ui.MainUiState
import com.sakuku.app.ui.components.GlassCircleButton
import com.sakuku.app.ui.components.GlassIconTile
import com.sakuku.app.ui.components.IconCatalog
import com.sakuku.app.ui.components.LiquidGlassCard
import com.sakuku.app.ui.components.ObserveScrollForDock
import com.sakuku.app.ui.theme.SakuKuNumericStyles
import com.sakuku.app.ui.theme.SakuKuRadius
import com.sakuku.app.ui.theme.SakuKuSpacing
import com.sakuku.app.ui.theme.SakuKuThemeTokens

@Composable
fun ProfilScreen(
    state: MainUiState,
    onDockCompactChange: (Boolean) -> Unit,
    onOpenStats: () -> Unit,
    onUpdateProfile: (displayName: String, role: String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetWeatherMood: (WeatherMood) -> Unit,
    onSetPrivacyBlur: (Boolean) -> Unit,
    onSetPaydayStartDay: (Int) -> Unit,
    onSetBiometricLock: (Boolean) -> Unit,
    onSetDynamicIslandEnabled: (Boolean) -> Unit,
    onTriggerIslandTest: () -> Unit,
    onShowError: (String) -> Unit,
    onSaveWallet: (id: String?, name: String, type: WalletType, initialBalance: Long, iconKey: String, colorToken: String) -> Unit,
    onToggleWalletArchived: (WalletEntity) -> Unit,
    onSaveCustomCategory: (name: String, type: TransactionType, iconKey: String, colorToken: String) -> Unit,
    onDeleteCustomCategory: (CategoryEntity) -> Unit,
    onSaveQuickPreset: (existingId: String?, title: String, type: TransactionType, amount: Long, categoryId: String, walletId: String, note: String) -> Unit,
    onDeleteQuickPreset: (String) -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SakuKuThemeTokens.colors
    val context = LocalContext.current
    val listState = rememberLazyListState()
    ObserveScrollForDock(listState = listState, onDockCompactChange = onDockCompactChange)
    val isXiaomiPoco = remember { DynamicIslandNotifier.isXiaomiOrPocoDevice() }
    val activeWalletCount = state.walletsWithBalance.count { !it.wallet.isArchived }

    var showProfileDialog by remember { mutableStateOf(false) }
    var showPaydayDialog by remember { mutableStateOf(false) }
    var showWalletDialog by remember { mutableStateOf(false) }
    var editingWallet by remember { mutableStateOf<WalletEntity?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showPresetDialog by remember { mutableStateOf(false) }
    var editingPreset by remember { mutableStateOf<QuickPresetEntity?>(null) }
    var expandWallets by remember { mutableStateOf(false) }
    var expandPresets by remember { mutableStateOf(false) }
    var expandCategories by remember { mutableStateOf(false) }

    val shimmerTransition = rememberInfiniteTransition(label = "profil_card_shimmer")
    val shimmerX by shimmerTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3_800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "profil_shimmer_x"
    )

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
        // Top-right edit glass button matching Screenshot 4
        item(key = "profil_top_btn") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                GlassCircleButton(
                    icon = Icons.Outlined.Edit,
                    contentDescription = "Ubah profil lokal",
                    onClick = { showProfileDialog = true },
                    size = 44.dp
                )
            }
        }

        // Hero SakuKu Profile ID Glass Card matching Screenshot 4!
        item(key = "profil_hero_card") {
            // Hero SakuKu Profile ID Crystal Card with LIVE SHIMMERING GLASS SWEEP!
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            colors = if (colors.isDark) {
                                listOf(Color(0xFF1D4491).copy(alpha = 0.72f), Color(0xFF122759).copy(alpha = 0.62f), Color(0xFF0E3B43).copy(alpha = 0.64f))
                            } else {
                                listOf(Color(0xFF2563EB).copy(alpha = 0.88f), Color(0xFF1D4ED8).copy(alpha = 0.84f), Color(0xFF0F766E).copy(alpha = 0.82f))
                            }
                        )
                    )
                    .border(
                        BorderStroke(
                            1.25.dp,
                            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.56f), Color.White.copy(alpha = 0.14f), Color(0xFF6EE7B7).copy(alpha = 0.36f)))
                        ),
                        RoundedCornerShape(28.dp)
                    )
                    .clickable { showProfileDialog = true }
            ) {
                // Animated sweeping crystal glass shimmer across the entire profile card!
                Canvas(modifier = Modifier.matchParentSize()) {
                    val sx = size.width * shimmerX
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.22f),
                                Color(0xFF7DD3FC).copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            start = Offset(sx - size.width * 0.30f, 0f),
                            end = Offset(sx + size.width * 0.30f, size.height)
                        )
                    )
                }
                // Subtle mascot watermark on bottom right like Screenshot 4
                Image(
                    painter = painterResource(id = R.drawable.sakuku_mascot_avatar),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(160.dp)
                        .align(Alignment.BottomEnd)
                        .alpha(0.13f)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountBalanceWallet,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "SakuKu",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Asisten keuangan & jadwal lokal",
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 12.sp
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(CircleShape)
                                .border(BorderStroke(2.5.dp, Color.White.copy(alpha = 0.90f)), CircleShape)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.sakuku_mascot_avatar),
                                contentDescription = "Maskot Kuku SakuKu",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.preferences.displayName,
                                color = Color.White,
                                fontSize = 23.sp,
                                lineHeight = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = state.preferences.profileRole,
                                color = Color.White.copy(alpha = 0.80f),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeroProfilePill("v3.0.0 Lokal")
                        HeroProfilePill("$activeWalletCount dompet")
                        HeroProfilePill("Siklus Tgl ${state.preferences.paydayStartDay}")
                    }
                }
            }
        }

        // Featured Row: Statistik & Anggaran (Screenshot 4 signature!)
        item(key = "profil_stats_row") {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                onClick = onOpenStats
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    GlassIconTile(
                        icon = Icons.AutoMirrored.Outlined.TrendingUp,
                        backgroundColor = Color(0xFF9381FF),
                        size = 42.dp,
                        cornerRadius = 13.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Statistik & Anggaran saya",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Arus kas, anggaran kategori, dan target tabungan",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = colors.textMuted
                    )
                }
            }
        }

        // Dynamic Island & HyperOS Super Island section (tailored for POCO F8 Pro / Xiaomi)
        item(key = "sec_dynamic_island") {
            ProfileSectionGroup(title = "Dynamic Island & Pengingat") {
                ProfileSwitchRow(
                    icon = Icons.Outlined.NotificationsActive,
                    tileColor = Color(0xFF10B981),
                    title = "Notifikasi Dynamic Island",
                    subtitle = "Live pill jadwal di aplikasi, Android 16 Live Update & HyperOS Super Island",
                    checked = state.preferences.dynamicIslandEnabled,
                    onCheckedChange = onSetDynamicIslandEnabled
                )
                HorizontalDivider(color = colors.border.copy(alpha = 0.55f))
                ProfileActionRow(
                    icon = Icons.Outlined.AutoAwesome,
                    tileColor = Color(0xFF2563EB),
                    title = "Tes Dynamic Island sekarang",
                    subtitle = if (isXiaomiPoco) {
                        "Perangkat Xiaomi/POCO terdeteksi · kirim payload HyperOS Super Island & Live Update"
                    } else {
                        "Tampilkan live pill di atas layar & kirim notifikasi sistem Android 16"
                    },
                    onClick = onTriggerIslandTest
                )
                Text(
                    text = "Info POCO / Xiaomi HyperOS: SakuKu mengirim Android 16 Live Update dan payload HyperOS Focus (miui.focus.param). Pada sebagian ROM HyperOS tanpa whitelist portal Xiaomi, kapsul status bar bisa ditampilkan melalui fitur Live Update atau HyperBridge, sementara kapsul interaktif dalam aplikasi selalu aktif.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }

        // Akun & Keuangan section (Screenshot 4 grouped rows with colored icon tiles!)
        item(key = "sec_account_finance") {
            ProfileSectionGroup(title = "Akun & Keuangan") {
                ProfileActionRow(
                    icon = Icons.Outlined.Person,
                    tileColor = Color(0xFF3B82F6),
                    title = "Ubah profil lokal",
                    subtitle = "${state.preferences.displayName} · ${state.preferences.profileRole}",
                    onClick = { showProfileDialog = true }
                )
                HorizontalDivider(color = colors.border.copy(alpha = 0.55f))
                ProfileActionRow(
                    icon = Icons.Outlined.CalendarToday,
                    tileColor = Color(0xFF0EA5E9),
                    title = "Tanggal mulai siklus gajian",
                    subtitle = "Aktif setiap tanggal ${state.preferences.paydayStartDay}",
                    onClick = { showPaydayDialog = true }
                )
                HorizontalDivider(color = colors.border.copy(alpha = 0.55f))
                ProfileActionRow(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    tileColor = Color(0xFF10B981),
                    title = "Dompet & Rekening",
                    subtitle = "${state.walletsWithBalance.size} dompet tersimpan (ketuk untuk kelola)",
                    onClick = { expandWallets = !expandWallets }
                )
                if (expandWallets) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (item in state.walletsWithBalance) {
                            val wallet = item.wallet
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = IconCatalog.resolve(wallet.iconKey),
                                    contentDescription = null,
                                    tint = if (wallet.isArchived) colors.textMuted else colors.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (wallet.isArchived) "${wallet.name} (Arsip)" else wallet.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = MoneyFormatter.formatRupiah(item.currentBalance, state.preferences.privacyBlurEnabled),
                                        style = SakuKuNumericStyles.captionAmount,
                                        color = colors.textMuted
                                    )
                                }
                                IconButton(onClick = { editingWallet = wallet; showWalletDialog = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Ubah ${wallet.name}", tint = colors.textMuted)
                                }
                                IconButton(onClick = { onToggleWalletArchived(wallet) }) {
                                    Icon(
                                        imageVector = if (wallet.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                        contentDescription = if (wallet.isArchived) "Aktifkan" else "Arsipkan",
                                        tint = colors.textMuted
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { editingWallet = null; showWalletDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tambah Dompet")
                        }
                    }
                }
                HorizontalDivider(color = colors.border.copy(alpha = 0.55f))
                ProfileActionRow(
                    icon = Icons.Outlined.FlashOn,
                    tileColor = Color(0xFFF59E0B),
                    title = "Template Catat Cepat",
                    subtitle = "${state.quickPresets.size} template aktif",
                    onClick = { expandPresets = !expandPresets }
                )
                if (expandPresets) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (preset in state.quickPresets) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(preset.title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                    Text(MoneyFormatter.formatRupiah(preset.amount), style = SakuKuNumericStyles.captionAmount, color = colors.textMuted)
                                }
                                IconButton(onClick = { editingPreset = preset; showPresetDialog = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Ubah ${preset.title}", tint = colors.accentBlue)
                                }
                                IconButton(onClick = { onDeleteQuickPreset(preset.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus template", tint = colors.textMuted)
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { editingPreset = null; showPresetDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tambah Template Cepat")
                        }
                    }
                }
                HorizontalDivider(color = colors.border.copy(alpha = 0.55f))
                ProfileActionRow(
                    icon = Icons.Outlined.Category,
                    tileColor = Color(0xFF8B5CF6),
                    title = "Kategori Kustom",
                    subtitle = "${state.categories.size} total kategori",
                    onClick = { expandCategories = !expandCategories }
                )
                if (expandCategories) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val customCats = state.categories.filter { !it.isDefault }
                        if (customCats.isEmpty()) {
                            Text(
                                text = "Belum ada kategori kustom. Semua kategori bawaan sudah aktif.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        } else {
                            for (cat in customCats) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${cat.name} (${if (cat.type == TransactionType.EXPENSE) "Keluar" else "Masuk"})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { onDeleteCustomCategory(cat) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus kategori", tint = colors.textMuted)
                                    }
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { showCategoryDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tambah Kategori")
                        }
                    }
                }
            }
        }

        // Tampilan section matching Screenshot 4 (`Mode gelap` + `Ikuti tema sistem`!)
        item(key = "sec_appearance") {
            ProfileSectionGroup(title = "Tampilan") {
                ProfileSwitchRow(
                    icon = Icons.Outlined.DarkMode,
                    tileColor = Color(0xFF1D4ED8),
                    title = "Mode gelap",
                    subtitle = if (state.preferences.themeMode == ThemeMode.DARK) "Selalu gelap" else "Aktifkan tampilan malam Liquid Glass",
                    checked = state.preferences.themeMode == ThemeMode.DARK,
                    onCheckedChange = { isDark ->
                        onSetThemeMode(if (isDark) ThemeMode.DARK else ThemeMode.LIGHT)
                    }
                )
                HorizontalDivider(color = colors.border.copy(alpha = 0.55f))
                ProfileSwitchRow(
                    icon = Icons.Outlined.SettingsBrightness,
                    tileColor = Color(0xFF6366F1),
                    title = "Ikuti tema sistem",
                    subtitle = "Terang dan gelap mengikuti pengaturan perangkat",
                    checked = state.preferences.themeMode == ThemeMode.SYSTEM,
                    onCheckedChange = { follow ->
                        onSetThemeMode(if (follow) ThemeMode.SYSTEM else ThemeMode.DARK)
                    }
                )
                HorizontalDivider(color = colors.border.copy(alpha = 0.55f))
                ProfileSwitchRow(
                    icon = Icons.Outlined.VisibilityOff,
                    tileColor = Color(0xFF475569),
                    title = "Samarkan nominal saldo",
                    subtitle = "Sembunyikan angka Rupiah saat di tempat umum",
                    checked = state.preferences.privacyBlurEnabled,
                    onCheckedChange = onSetPrivacyBlur
                )
                HorizontalDivider(color = colors.border.copy(alpha = 0.55f))
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlassIconTile(icon = Icons.Outlined.WbSunny, backgroundColor = Color(0xFF0EA5E9))
                        Column {
                            Text("Suasana Cuaca Langit", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("Otomatis mengikuti jam HP (pagi/siang/sore/malam) atau pilih manual", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(WeatherMood.entries) { mood ->
                            GlassPillSelectChip(
                                label = mood.label,
                                selected = state.preferences.weatherMood == mood,
                                accent = colors.accentBlue,
                                onClick = { onSetWeatherMood(mood) }
                            )
                        }
                    }
                }
            }
        }

        // Keamanan & Data section
        item(key = "sec_security_backup") {
            ProfileSectionGroup(title = "Keamanan & Data Lokal") {
                ProfileSwitchRow(
                    icon = Icons.Outlined.Fingerprint,
                    tileColor = Color(0xFF059669),
                    title = "Kunci Biometrik / PIN HP",
                    subtitle = "Minta sidik jari atau kunci layar saat SakuKu dibuka",
                    checked = state.preferences.biometricLockEnabled,
                    onCheckedChange = { wantEnable ->
                        if (!wantEnable) {
                            onSetBiometricLock(false)
                        } else {
                            val manager = BiometricManager.from(context)
                            val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
                                BiometricManager.Authenticators.DEVICE_CREDENTIAL
                            if (manager.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS) {
                                onSetBiometricLock(true)
                            } else {
                                onShowError("Aktifkan kunci layar atau sidik jari di Pengaturan HP Anda terlebih dahulu")
                            }
                        }
                    }
                )
                HorizontalDivider(color = colors.border.copy(alpha = 0.55f))
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Semua transaksi, jadwal, anggaran, dan target tersimpan 100% lokal di SQLite perangkat Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onExportCsv,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 46.dp)
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export CSV")
                        }
                        Button(
                            onClick = onExportJson,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 46.dp)
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Backup JSON")
                        }
                    }
                    OutlinedButton(
                        onClick = onImportJson,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 46.dp)
                    ) {
                        Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restore dari Backup JSON")
                    }
                }
            }
        }
    }

    // Dialogs
    if (showProfileDialog) {
        var nameInput by remember { mutableStateOf(state.preferences.displayName) }
        var roleInput by remember { mutableStateOf(state.preferences.profileRole) }
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("Ubah Profil Lokal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(40) },
                        label = { Text("Nama Panggilan / Lengkap") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = roleInput,
                        onValueChange = { roleInput = it.take(48) },
                        label = { Text("Peran / Catatan Singkat") },
                        placeholder = { Text("Contoh: Software Engineer / Freelancer") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(nameInput, roleInput)
                        showProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showProfileDialog = false }) { Text("Batal") } }
        )
    }

    if (showPaydayDialog) {
        var selectedDay by remember { mutableIntStateOf(state.preferences.paydayStartDay) }
        AlertDialog(
            onDismissRequest = { showPaydayDialog = false },
            title = { Text("Tanggal Mulai Siklus Gajian") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Pilih tanggal awal perhitungan laporan bulanan (1 sampai 28).",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(onClick = { if (selectedDay > 1) selectedDay-- }) { Text("-") }
                        Text(
                            text = "Tanggal $selectedDay",
                            style = SakuKuNumericStyles.sectionAmount,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        OutlinedButton(onClick = { if (selectedDay < 28) selectedDay++ }) { Text("+") }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(1, 5, 10, 25, 28)) { quickDay ->
                            FilterChip(
                                selected = selectedDay == quickDay,
                                onClick = { selectedDay = quickDay },
                                label = { Text("Tgl $quickDay") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetPaydayStartDay(selectedDay)
                        showPaydayDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showPaydayDialog = false }) { Text("Batal") } }
        )
    }

    if (showWalletDialog) {
        WalletEditorDialogV2(
            existing = editingWallet,
            onDismiss = { showWalletDialog = false },
            onSave = { name, type, initialBalance ->
                val iconKey = when (type) {
                    WalletType.CASH -> "wallet"
                    WalletType.BANK -> "bank"
                    WalletType.EWALLET -> "ewallet"
                }
                val colorToken = when (type) {
                    WalletType.CASH -> "emerald"
                    WalletType.BANK -> "navy"
                    WalletType.EWALLET -> "amber"
                }
                onSaveWallet(editingWallet?.id, name, type, initialBalance, iconKey, colorToken)
                showWalletDialog = false
            }
        )
    }

    if (showCategoryDialog) {
        CategoryEditorDialogV2(
            onDismiss = { showCategoryDialog = false },
            onSave = { name, type, iconKey, colorToken ->
                onSaveCustomCategory(name, type, iconKey, colorToken)
                showCategoryDialog = false
            }
        )
    }

    if (showPresetDialog) {
        PresetEditorDialogV2(
            state = state,
            existing = editingPreset,
            onDismiss = { showPresetDialog = false },
            onSave = { existingId, title, type, amount, catId, walletId, note ->
                onSaveQuickPreset(existingId, title, type, amount, catId, walletId, note)
                showPresetDialog = false
            }
        )
    }
}

@Composable
private fun HeroProfilePill(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .border(BorderStroke(0.8.dp, Color.White.copy(alpha = 0.28f)), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun ProfileSectionGroup(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = SakuKuThemeTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textMuted,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun ProfileActionRow(
    icon: ImageVector,
    tileColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = SakuKuThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GlassIconTile(icon = icon, backgroundColor = tileColor)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = colors.textMuted
        )
    }
}

@Composable
private fun ProfileSwitchRow(
    icon: ImageVector,
    tileColor: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = SakuKuThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GlassIconTile(icon = icon, backgroundColor = tileColor)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = colors.primary,
                checkedThumbColor = Color.White
            )
        )
    }
}

@Composable
private fun WalletEditorDialogV2(
    existing: WalletEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, type: WalletType, initialBalance: Long) -> Unit
) {
    val colors = SakuKuThemeTokens.colors
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: WalletType.BANK) }
    var balanceDigits by remember { mutableStateOf((existing?.initialBalance ?: 0L).toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tambah Dompet" else "Ubah Dompet") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(30); error = null },
                    label = { Text("Nama Dompet") },
                    placeholder = { Text("Contoh: BCA / GoPay") },
                    isError = error != null,
                    supportingText = { if (error != null) Text(error!!, color = colors.expense) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        WalletType.CASH to "Tunai",
                        WalletType.BANK to "Bank",
                        WalletType.EWALLET to "E-Wallet"
                    ).forEach { (wType, label) ->
                        FilterChip(
                            selected = type == wType,
                            onClick = { type = wType },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = balanceDigits,
                    onValueChange = { balanceDigits = it.filter { c -> c.isDigit() }.take(12) },
                    label = { Text("Saldo Awal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = { Text(MoneyFormatter.formatRupiah(balanceDigits.toLongOrNull() ?: 0L)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) error = "Nama dompet wajib diisi"
                    else onSave(name.trim(), type, balanceDigits.toLongOrNull() ?: 0L)
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun CategoryEditorDialogV2(
    onDismiss: () -> Unit,
    onSave: (name: String, type: TransactionType, iconKey: String, colorToken: String) -> Unit
) {
    val colors = SakuKuThemeTokens.colors
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TransactionType.EXPENSE) }
    var iconKey by remember { mutableStateOf("other") }
    var colorToken by remember { mutableStateOf("emerald") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Kategori") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(28); error = null },
                    label = { Text("Nama Kategori") },
                    isError = error != null,
                    supportingText = { if (error != null) Text(error!!, color = colors.expense) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == TransactionType.EXPENSE,
                        onClick = { type = TransactionType.EXPENSE },
                        label = { Text("Pengeluaran") }
                    )
                    FilterChip(
                        selected = type == TransactionType.INCOME,
                        onClick = { type = TransactionType.INCOME },
                        label = { Text("Pemasukan") }
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(IconCatalog.categoryOptions, key = { it.first }) { (key, label) ->
                        FilterChip(
                            selected = iconKey == key,
                            onClick = { iconKey = key },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) error = "Nama kategori wajib diisi"
                    else onSave(name.trim(), type, iconKey, colorToken)
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
fun PresetEditorDialogV2(
    state: MainUiState,
    existing: QuickPresetEntity? = null,
    onDismiss: () -> Unit,
    onSave: (existingId: String?, title: String, type: TransactionType, amount: Long, categoryId: String, walletId: String, note: String) -> Unit
) {
    val colors = SakuKuThemeTokens.colors
    val activeWallets = state.walletsWithBalance.filter { !it.wallet.isArchived }.map { it.wallet }
    var type by remember(existing?.id) { mutableStateOf(existing?.type ?: TransactionType.EXPENSE) }
    val matchingCats = state.categories.filter { it.type == type }

    var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var amountDigits by remember(existing?.id) { mutableStateOf(existing?.amount?.toString() ?: "") }
    var categoryId by remember(existing?.id, type) {
        mutableStateOf(
            existing?.categoryId?.takeIf { id -> matchingCats.any { it.id == id } }
                ?: matchingCats.firstOrNull()?.id.orEmpty()
        )
    }
    var walletId by remember(existing?.id) {
        mutableStateOf(existing?.walletId ?: activeWallets.firstOrNull()?.id.orEmpty())
    }
    var note by remember(existing?.id) { mutableStateOf(existing?.note ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tambah Template Cepat" else "Ubah Template Cepat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = type == TransactionType.EXPENSE, onClick = { type = TransactionType.EXPENSE }, label = { Text("Pengeluaran") })
                    FilterChip(selected = type == TransactionType.INCOME, onClick = { type = TransactionType.INCOME }, label = { Text("Pemasukan") })
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(24); error = null },
                    label = { Text("Label Tombol") },
                    placeholder = { Text("Contoh: Kopi / Bensin Motor") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountDigits,
                    onValueChange = { amountDigits = MoneyFormatter.sanitizeDigits(it); error = null },
                    label = { Text("Nominal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = {
                        MoneyFormatter.parsePositiveRupiahInput(amountDigits)?.let { Text(MoneyFormatter.formatRupiah(it)) }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(120) },
                    label = { Text("Catatan (Opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(matchingCats, key = { it.id }) { cat ->
                        FilterChip(
                            selected = categoryId == cat.id,
                            onClick = { categoryId = cat.id },
                            label = { Text(cat.name) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(activeWallets, key = { it.id }) { w ->
                        FilterChip(
                            selected = walletId == w.id,
                            onClick = { walletId = w.id },
                            label = { Text(w.name) }
                        )
                    }
                }
                if (error != null) Text(error!!, style = MaterialTheme.typography.bodySmall, color = colors.expense)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = MoneyFormatter.parsePositiveRupiahInput(amountDigits)
                    if (title.isBlank()) error = "Label wajib diisi"
                    else if (amt == null) error = "Nominal harus lebih dari Rp 0"
                    else if (categoryId.isBlank() || walletId.isBlank()) error = "Pilih kategori dan dompet"
                    else onSave(existing?.id, title.trim(), type, amt, categoryId, walletId, note.trim().ifBlank { title.trim() })
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
            ) { Text(if (existing == null) "Simpan" else "Perbarui") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
