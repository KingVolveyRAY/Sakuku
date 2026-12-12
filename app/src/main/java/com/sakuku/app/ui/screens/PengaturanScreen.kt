package com.sakuku.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.biometric.BiometricManager
import com.sakuku.app.data.local.CategoryEntity
import com.sakuku.app.data.local.TransactionType
import com.sakuku.app.data.local.WalletEntity
import com.sakuku.app.data.local.WalletType
import com.sakuku.app.data.preferences.ThemeMode
import com.sakuku.app.domain.MoneyFormatter
import com.sakuku.app.ui.MainUiState
import com.sakuku.app.ui.components.IconCatalog
import com.sakuku.app.ui.components.LiquidGlassCard
import com.sakuku.app.ui.components.WordRevealHeading
import com.sakuku.app.ui.theme.SakuKuNumericStyles
import com.sakuku.app.ui.theme.SakuKuRadius
import com.sakuku.app.ui.theme.SakuKuSpacing
import com.sakuku.app.ui.theme.SakuKuThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PengaturanScreen(
    state: MainUiState,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetPaydayStartDay: (Int) -> Unit,
    onSetBiometricLock: (Boolean) -> Unit,
    onShowError: (String) -> Unit,
    onSaveWallet: (id: String?, name: String, type: WalletType, initialBalance: Long, iconKey: String, colorToken: String) -> Unit,
    onToggleWalletArchived: (WalletEntity) -> Unit,
    onSaveCustomCategory: (name: String, type: TransactionType, iconKey: String, colorToken: String) -> Unit,
    onDeleteCustomCategory: (CategoryEntity) -> Unit,
    onSaveQuickPreset: (title: String, type: TransactionType, amount: Long, categoryId: String, walletId: String, note: String) -> Unit,
    onDeleteQuickPreset: (String) -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SakuKuThemeTokens.colors
    val context = LocalContext.current

    var showPaydayDialog by remember { mutableStateOf(false) }
    var showWalletDialog by remember { mutableStateOf(false) }
    var editingWallet by remember { mutableStateOf<WalletEntity?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showPresetDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = SakuKuSpacing.md,
            end = SakuKuSpacing.md,
            top = SakuKuSpacing.sm,
            bottom = 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(SakuKuSpacing.md)
    ) {
        item(key = "sec_appearance") {
            SettingsCard(title = "Tampilan & Siklus Gajian") {
                Text(
                    text = "Tema Aplikasi",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val modes = listOf(
                        ThemeMode.SYSTEM to "Sistem",
                        ThemeMode.LIGHT to "Terang",
                        ThemeMode.DARK to "Gelap"
                    )
                    modes.forEachIndexed { idx, (mode, label) ->
                        SegmentedButton(
                            selected = state.preferences.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
                            modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                        ) {
                            Text(label)
                        }
                    }
                }

                HorizontalDivider(color = colors.border)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tanggal Mulai Siklus Gajian",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Aktif: setiap tanggal ${state.preferences.paydayStartDay}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                    OutlinedButton(
                        onClick = { showPaydayDialog = true },
                        shape = RoundedCornerShape(SakuKuRadius.chip),
                        modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                    ) {
                        Text("Ubah")
                    }
                }
            }
        }

        item(key = "sec_security") {
            SettingsCard(title = "Keamanan Lokal") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kunci Aplikasi (Biometrik / PIN HP)",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Minta sidik jari atau kunci layar HP saat SakuKu dibuka",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                    Switch(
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
                }
            }
        }

        item(key = "sec_wallets") {
            SettingsCard(
                title = "Dompet & Rekening",
                headerAction = {
                    TextButton(
                        onClick = {
                            editingWallet = null
                            showWalletDialog = true
                        },
                        modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Tambah")
                    }
                }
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
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.size(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (wallet.isArchived) "${wallet.name} (Arsip)" else wallet.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (wallet.isArchived) colors.textMuted else colors.textPrimary
                            )
                            Text(
                                text = MoneyFormatter.formatRupiah(item.currentBalance, state.preferences.privacyBlurEnabled),
                                style = SakuKuNumericStyles.captionAmount,
                                color = colors.textMuted
                            )
                        }
                        IconButton(
                            onClick = {
                                editingWallet = wallet
                                showWalletDialog = true
                            },
                            modifier = Modifier.defaultMinSize(
                                minWidth = SakuKuSpacing.minTouch,
                                minHeight = SakuKuSpacing.minTouch
                            )
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Ubah ${wallet.name}", tint = colors.textMuted)
                        }
                        IconButton(
                            onClick = { onToggleWalletArchived(wallet) },
                            modifier = Modifier.defaultMinSize(
                                minWidth = SakuKuSpacing.minTouch,
                                minHeight = SakuKuSpacing.minTouch
                            )
                        ) {
                            Icon(
                                imageVector = if (wallet.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                contentDescription = if (wallet.isArchived) "Aktifkan ${wallet.name}" else "Arsipkan ${wallet.name}",
                                tint = colors.textMuted
                            )
                        }
                    }
                }
            }
        }

        item(key = "sec_presets") {
            SettingsCard(
                title = "Template Catat Cepat",
                headerAction = {
                    TextButton(
                        onClick = { showPresetDialog = true },
                        modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Tambah")
                    }
                }
            ) {
                if (state.quickPresets.isEmpty()) {
                    Text(
                        text = "Belum ada template cepat. Tambahkan pengeluaran rutin seperti kopi atau parkir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                } else {
                    for (preset in state.quickPresets) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = MoneyFormatter.formatRupiah(preset.amount),
                                    style = SakuKuNumericStyles.captionAmount,
                                    color = colors.textMuted
                                )
                            }
                            IconButton(
                                onClick = { onDeleteQuickPreset(preset.id) },
                                modifier = Modifier.defaultMinSize(
                                    minWidth = SakuKuSpacing.minTouch,
                                    minHeight = SakuKuSpacing.minTouch
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Hapus template ${preset.title}",
                                    tint = colors.textMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "sec_categories") {
            SettingsCard(
                title = "Kategori Kustom",
                headerAction = {
                    TextButton(
                        onClick = { showCategoryDialog = true },
                        modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Tambah")
                    }
                }
            ) {
                val customCats = state.categories.filter { !it.isDefault }
                if (customCats.isEmpty()) {
                    Text(
                        text = "${state.categories.size} kategori bawaan aktif. Anda bisa menambah kategori tambahan sesuai kebutuhan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                } else {
                    for (cat in customCats) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = IconCatalog.resolve(cat.iconKey),
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(10.dp))
                            Text(
                                text = "${cat.name} (${if (cat.type == TransactionType.EXPENSE) "Keluar" else "Masuk"})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onDeleteCustomCategory(cat) },
                                modifier = Modifier.defaultMinSize(
                                    minWidth = SakuKuSpacing.minTouch,
                                    minHeight = SakuKuSpacing.minTouch
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Hapus kategori ${cat.name}",
                                    tint = colors.textMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "sec_backup") {
            SettingsCard(title = "Backup & Export Data") {
                Text(
                    text = "Semua data tersimpan lokal di HP Anda. Lakukan backup JSON berkala sebelum mengganti perangkat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onExportCsv,
                        shape = RoundedCornerShape(SakuKuRadius.input),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Export CSV")
                    }
                    Button(
                        onClick = onExportJson,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                        shape = RoundedCornerShape(SakuKuRadius.input),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Backup JSON")
                    }
                }
                OutlinedButton(
                    onClick = onImportJson,
                    shape = RoundedCornerShape(SakuKuRadius.input),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                ) {
                    Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Restore dari Backup JSON")
                }
            }
        }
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
                        OutlinedButton(
                            onClick = { if (selectedDay > 1) selectedDay-- },
                            modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                        ) { Text("-") }
                        Text(
                            text = "Tanggal $selectedDay",
                            style = SakuKuNumericStyles.sectionAmount,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        OutlinedButton(
                            onClick = { if (selectedDay < 28) selectedDay++ },
                            modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                        ) { Text("+") }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(1, 5, 10, 25, 28)) { quickDay ->
                            FilterChip(
                                selected = selectedDay == quickDay,
                                onClick = { selectedDay = quickDay },
                                label = { Text("Tgl $quickDay") },
                                modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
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
            dismissButton = {
                TextButton(onClick = { showPaydayDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showWalletDialog) {
        WalletEditorDialog(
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
        CategoryEditorDialog(
            onDismiss = { showCategoryDialog = false },
            onSave = { name, type, iconKey, colorToken ->
                onSaveCustomCategory(name, type, iconKey, colorToken)
                showCategoryDialog = false
            }
        )
    }

    if (showPresetDialog) {
        PresetEditorDialog(
            state = state,
            onDismiss = { showPresetDialog = false },
            onSave = { title, type, amount, catId, walletId, note ->
                onSaveQuickPreset(title, type, amount, catId, walletId, note)
                showPresetDialog = false
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    headerAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = SakuKuThemeTokens.colors
    LiquidGlassCard(
        shape = RoundedCornerShape(SakuKuRadius.card),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(SakuKuSpacing.md),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                WordRevealHeading(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                if (headerAction != null) headerAction()
            }
            content()
        }
    }
}

@Composable
private fun WalletEditorDialog(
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
                    onValueChange = {
                        name = it.take(30)
                        error = null
                    },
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
                            label = { Text(label) },
                            modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                        )
                    }
                }
                OutlinedTextField(
                    value = balanceDigits,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(12)
                        balanceDigits = digits
                    },
                    label = { Text("Saldo Awal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = {
                        val v = balanceDigits.toLongOrNull() ?: 0L
                        Text(MoneyFormatter.formatRupiah(v))
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        error = "Nama dompet wajib diisi"
                    } else {
                        onSave(name.trim(), type, balanceDigits.toLongOrNull() ?: 0L)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun CategoryEditorDialog(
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
                    onValueChange = {
                        name = it.take(28)
                        error = null
                    },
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
                        label = { Text("Pengeluaran") },
                        modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                    )
                    FilterChip(
                        selected = type == TransactionType.INCOME,
                        onClick = { type = TransactionType.INCOME },
                        label = { Text("Pemasukan") },
                        modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(IconCatalog.categoryOptions, key = { it.first }) { (key, label) ->
                        FilterChip(
                            selected = iconKey == key,
                            onClick = { iconKey = key },
                            leadingIcon = {
                                Icon(IconCatalog.resolve(key), contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(label) },
                            modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(IconCatalog.colorTokenOptions, key = { it.first }) { (token, label) ->
                        FilterChip(
                            selected = colorToken == token,
                            onClick = { colorToken = token },
                            label = { Text(label) },
                            modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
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
private fun PresetEditorDialog(
    state: MainUiState,
    onDismiss: () -> Unit,
    onSave: (title: String, type: TransactionType, amount: Long, categoryId: String, walletId: String, note: String) -> Unit
) {
    val colors = SakuKuThemeTokens.colors
    val activeWallets = state.walletsWithBalance.filter { !it.wallet.isArchived }.map { it.wallet }
    val expenseCats = state.categories.filter { it.type == TransactionType.EXPENSE }

    var title by remember { mutableStateOf("") }
    var amountDigits by remember { mutableStateOf("") }
    var categoryId by remember { mutableStateOf(expenseCats.firstOrNull()?.id.orEmpty()) }
    var walletId by remember { mutableStateOf(activeWallets.firstOrNull()?.id.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Template Cepat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(24)
                        error = null
                    },
                    label = { Text("Label Tombol") },
                    placeholder = { Text("Contoh: Bensin Motor") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountDigits,
                    onValueChange = {
                        amountDigits = MoneyFormatter.sanitizeDigits(it)
                        error = null
                    },
                    label = { Text("Nominal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(expenseCats, key = { it.id }) { cat ->
                        FilterChip(
                            selected = categoryId == cat.id,
                            onClick = { categoryId = cat.id },
                            label = { Text(cat.name) },
                            modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(activeWallets, key = { it.id }) { w ->
                        FilterChip(
                            selected = walletId == w.id,
                            onClick = { walletId = w.id },
                            label = { Text(w.name) },
                            modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                        )
                    }
                }
                if (error != null) {
                    Text(text = error!!, style = MaterialTheme.typography.bodySmall, color = colors.expense)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = MoneyFormatter.parsePositiveRupiahInput(amountDigits)
                    when {
                        title.trim().isEmpty() -> error = "Label template wajib diisi"
                        parsed == null -> error = "Nominal harus lebih dari Rp 0"
                        categoryId.isBlank() || walletId.isBlank() -> error = "Pilih kategori dan dompet"
                        else -> onSave(title.trim(), TransactionType.EXPENSE, parsed, categoryId, walletId, title.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
