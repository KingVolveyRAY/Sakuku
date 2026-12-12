package com.sakuku.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakuku.app.data.local.QuickPresetEntity
import com.sakuku.app.data.local.TransactionEntity
import com.sakuku.app.data.local.TransactionType
import com.sakuku.app.domain.MoneyFormatter
import com.sakuku.app.ui.MainUiState
import com.sakuku.app.ui.components.IconCatalog
import com.sakuku.app.ui.components.LiquidGlassBottomSheetOverlay
import com.sakuku.app.ui.components.WordRevealHeading
import com.sakuku.app.ui.theme.SakuKuNumericStyles
import com.sakuku.app.ui.theme.SakuKuRadius
import com.sakuku.app.ui.theme.SakuKuSpacing
import com.sakuku.app.ui.theme.SakuKuThemeTokens
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val indoSheetLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()
private val sheetDateFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", indoSheetLocale)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionSheet(
    state: MainUiState,
    editingTransaction: TransactionEntity?,
    initialPreset: QuickPresetEntity?,
    onDismiss: () -> Unit,
    onEditPreset: (QuickPresetEntity) -> Unit,
    onSubmit: (
        existingId: String?,
        type: TransactionType,
        amount: Long?,
        walletId: String?,
        targetWalletId: String?,
        categoryId: String?,
        note: String,
        occurredAt: Long,
        onFieldError: (String, String) -> Unit
    ) -> Unit,
    onDelete: (String) -> Unit
) {
    val colors = SakuKuThemeTokens.colors
    val activeWallets = remember(state.walletsWithBalance) {
        state.walletsWithBalance.filter { !it.wallet.isArchived }.map { it.wallet }
    }

    val defaultWalletId = editingTransaction?.walletId
        ?: initialPreset?.walletId
        ?: state.preferences.lastWalletId?.takeIf { id -> activeWallets.any { it.id == id } }
        ?: activeWallets.firstOrNull()?.id

    var selectedType by remember(editingTransaction?.id, initialPreset?.id) {
        mutableStateOf(
            editingTransaction?.type
                ?: initialPreset?.type
                ?: TransactionType.EXPENSE
        )
    }
    var amountDigits by remember(editingTransaction?.id, initialPreset?.id) {
        mutableStateOf(
            editingTransaction?.amount?.toString()
                ?: initialPreset?.amount?.toString()
                ?: ""
        )
    }
    var selectedWalletId by remember(editingTransaction?.id, initialPreset?.id) { mutableStateOf(defaultWalletId) }
    var selectedTargetWalletId by remember(editingTransaction?.id, initialPreset?.id) {
        mutableStateOf(
            editingTransaction?.targetWalletId
                ?: activeWallets.firstOrNull { it.id != defaultWalletId }?.id
        )
    }
    var selectedCategoryId by remember(editingTransaction?.id, initialPreset?.id) {
        mutableStateOf(
            editingTransaction?.categoryId
                ?: initialPreset?.categoryId
                ?: state.categories.firstOrNull { it.type == selectedType }?.id
        )
    }
    var note by remember(editingTransaction?.id, initialPreset?.id) {
        mutableStateOf(editingTransaction?.note ?: initialPreset?.note ?: "")
    }
    var occurredAt by remember(editingTransaction?.id) {
        mutableLongStateOf(editingTransaction?.occurredAt ?: System.currentTimeMillis())
    }

    var errorField by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val categoriesForType = remember(state.categories, selectedType) {
        state.categories.filter { it.type == selectedType }
    }

    val formattedDate = remember(occurredAt) {
        Instant.ofEpochMilli(occurredAt).atZone(ZoneId.systemDefault()).toLocalDate()
            .format(sheetDateFormatter)
    }

    val glassFieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color.White.copy(alpha = if (colors.isDark) 0.10f else 0.65f),
        unfocusedContainerColor = Color.White.copy(alpha = if (colors.isDark) 0.06f else 0.45f),
        focusedBorderColor = colors.accentBlue,
        unfocusedBorderColor = colors.border,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedLabelColor = colors.accentBlue,
        unfocusedLabelColor = colors.textMuted
    )

    LiquidGlassBottomSheetOverlay(
        visible = true,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                WordRevealHeading(
                    text = if (editingTransaction == null) "Catat Transaksi" else "Ubah Transaksi",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (editingTransaction != null) {
                        SheetGlassIconBtn(
                            icon = Icons.Outlined.DeleteOutline,
                            desc = "Hapus transaksi",
                            tint = colors.expense,
                            onClick = { showDeleteConfirm = true }
                        )
                    }
                    SheetGlassIconBtn(
                        icon = Icons.Outlined.Close,
                        desc = "Tutup",
                        tint = colors.textPrimary,
                        onClick = onDismiss
                    )
                }
            }

            // Crystal Liquid Glass 3-Segment Type Switcher (matches Riwayat & Beranda!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White.copy(alpha = if (colors.isDark) 0.08f else 0.42f))
                    .border(BorderStroke(1.dp, colors.glassRimTop.copy(alpha = 0.25f)), RoundedCornerShape(22.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val options = listOf(
                    Triple(TransactionType.EXPENSE, "Keluar", colors.expense),
                    Triple(TransactionType.INCOME, "Masuk", colors.income),
                    Triple(TransactionType.TRANSFER, "Transfer", colors.accentBlue)
                )
                for ((type, label, accent) in options) {
                    val active = selectedType == type
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (active) accent.copy(alpha = if (colors.isDark) 0.26f else 0.16f)
                                else Color.Transparent
                            )
                            .let { m ->
                                if (active) m.border(BorderStroke(1.dp, accent.copy(alpha = 0.55f)), RoundedCornerShape(18.dp))
                                else m
                            }
                            .clickable {
                                selectedType = type
                                errorField = null
                                errorMessage = null
                                if (type != TransactionType.TRANSFER) {
                                    val stillMatches = state.categories.any { it.id == selectedCategoryId && it.type == type }
                                    if (!stillMatches) {
                                        selectedCategoryId = state.categories.firstOrNull { it.type == type }?.id
                                    }
                                } else if (selectedTargetWalletId == null || selectedTargetWalletId == selectedWalletId) {
                                    selectedTargetWalletId = activeWallets.firstOrNull { it.id != selectedWalletId }?.id
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) accent else colors.textMuted
                        )
                    }
                }
            }

            // Compact Horizontal Quick Presets Strip WITH Edit trigger!
            if (editingTransaction == null && state.quickPresets.isNotEmpty() && selectedType != TransactionType.TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Template Cepat (ketuk isi · ikon pensil ubah)",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.quickPresets, key = { it.id }) { preset ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = if (colors.isDark) 0.09f else 0.56f))
                                    .border(BorderStroke(1.dp, colors.glassRimTop.copy(alpha = 0.28f)), RoundedCornerShape(16.dp))
                                    .clickable {
                                        selectedType = preset.type
                                        amountDigits = preset.amount.toString()
                                        selectedCategoryId = preset.categoryId
                                        if (activeWallets.any { it.id == preset.walletId }) {
                                            selectedWalletId = preset.walletId
                                        }
                                        note = preset.note
                                        errorField = null
                                        errorMessage = null
                                    }
                                    .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FlashOn,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${preset.title} · ${MoneyFormatter.formatRupiah(preset.amount)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textPrimary
                                )
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = if (colors.isDark) 0.10f else 0.65f))
                                        .clickable { onEditPreset(preset) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Ubah ${preset.title}",
                                        tint = colors.textMuted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Nominal Crystal Glass Input + Quick Amount Pills
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val parsedAmount = MoneyFormatter.parsePositiveRupiahInput(amountDigits)
                OutlinedTextField(
                    value = amountDigits,
                    onValueChange = { raw ->
                        amountDigits = MoneyFormatter.sanitizeDigits(raw)
                        if (errorField == "amount") {
                            errorField = null
                            errorMessage = null
                        }
                    },
                    label = { Text("Nominal (Rp)") },
                    placeholder = { Text("0") },
                    supportingText = {
                        if (errorField == "amount" && errorMessage != null) {
                            Text(text = errorMessage!!, color = colors.expense)
                        } else if (parsedAmount != null) {
                            Text(
                                text = MoneyFormatter.formatRupiah(parsedAmount),
                                style = SakuKuNumericStyles.rowAmount,
                                color = colors.primary
                            )
                        }
                    },
                    isError = errorField == "amount",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = glassFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10_000L to "+10rb", 25_000L to "+25rb", 50_000L to "+50rb", 100_000L to "+100rb").forEach { (delta, label) ->
                        GlassPillSelectChip(
                            label = label,
                            selected = false,
                            onClick = {
                                val current = amountDigits.toLongOrNull() ?: 0L
                                amountDigits = (current + delta).coerceAtMost(999_999_999_999L).toString()
                                if (errorField == "amount") {
                                    errorField = null
                                    errorMessage = null
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Wallet selector pills
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (selectedType == TransactionType.TRANSFER) "Dari Dompet" else "Dompet",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(activeWallets, key = { it.id }) { wallet ->
                        GlassPillSelectChip(
                            label = wallet.name,
                            icon = IconCatalog.resolve(wallet.iconKey),
                            selected = selectedWalletId == wallet.id,
                            accent = colors.primary,
                            onClick = {
                                selectedWalletId = wallet.id
                                if (errorField == "wallet" || errorField == "targetWallet") {
                                    errorField = null
                                    errorMessage = null
                                }
                            }
                        )
                    }
                }
                if (errorField == "wallet" && errorMessage != null) {
                    Text(text = errorMessage!!, style = MaterialTheme.typography.bodySmall, color = colors.expense)
                }
            }

            if (selectedType == TransactionType.TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Ke Dompet Tujuan",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(activeWallets, key = { "tgt_${it.id}" }) { wallet ->
                            GlassPillSelectChip(
                                label = wallet.name,
                                icon = IconCatalog.resolve(wallet.iconKey),
                                selected = selectedTargetWalletId == wallet.id,
                                accent = colors.accentBlue,
                                onClick = {
                                    selectedTargetWalletId = wallet.id
                                    if (errorField == "targetWallet") {
                                        errorField = null
                                        errorMessage = null
                                    }
                                }
                            )
                        }
                    }
                    if (errorField == "targetWallet" && errorMessage != null) {
                        Text(text = errorMessage!!, style = MaterialTheme.typography.bodySmall, color = colors.expense)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Kategori",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (cat in categoriesForType) {
                            GlassPillSelectChip(
                                label = cat.name,
                                icon = IconCatalog.resolve(cat.iconKey),
                                selected = selectedCategoryId == cat.id,
                                accent = colors.primary,
                                onClick = {
                                    selectedCategoryId = cat.id
                                    if (errorField == "category") {
                                        errorField = null
                                        errorMessage = null
                                    }
                                }
                            )
                        }
                    }
                    if (errorField == "category" && errorMessage != null) {
                        Text(text = errorMessage!!, style = MaterialTheme.typography.bodySmall, color = colors.expense)
                    }
                }
            }

            // Date & Note row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassPillSelectChip(
                    label = formattedDate,
                    icon = Icons.Outlined.CalendarToday,
                    selected = false,
                    onClick = { showDatePicker = true }
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { raw ->
                    note = raw.take(120)
                    if (errorField == "note") {
                        errorField = null
                        errorMessage = null
                    }
                },
                label = { Text("Catatan (opsional)") },
                placeholder = { Text("Contoh: Makan siang warteg") },
                supportingText = {
                    if (errorField == "note" && errorMessage != null) {
                        Text(text = errorMessage!!, color = colors.expense)
                    } else {
                        Text("${note.length}/120")
                    }
                },
                isError = errorField == "note",
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = glassFieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorField == "general" && errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.expense
                )
            }

            // Luminous Crystal Save CTA
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(colors.primary, colors.accentBlue)
                        )
                    )
                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.42f)), RoundedCornerShape(20.dp))
                    .clickable {
                        val parsed = MoneyFormatter.parsePositiveRupiahInput(amountDigits)
                        onSubmit(
                            editingTransaction?.id,
                            selectedType,
                            parsed,
                            selectedWalletId,
                            if (selectedType == TransactionType.TRANSFER) selectedTargetWalletId else null,
                            if (selectedType == TransactionType.TRANSFER) null else selectedCategoryId,
                            note,
                            occurredAt
                        ) { field, msg ->
                            errorField = field
                            errorMessage = msg
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (editingTransaction == null) "Simpan Transaksi" else "Simpan Perubahan",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showDatePicker) {
        val currentLocal = Instant.ofEpochMilli(occurredAt).atZone(ZoneId.systemDefault())
        val initialUtcMillis = currentLocal.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedUtc = pickerState.selectedDateMillis
                        if (selectedUtc != null) {
                            val pickedDate = Instant.ofEpochMilli(selectedUtc).atZone(ZoneOffset.UTC).toLocalDate()
                            val keepTime = LocalTime.of(currentLocal.hour, currentLocal.minute)
                            occurredAt = pickedDate.atTime(keepTime).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        }
                        showDatePicker = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Batal") } }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDeleteConfirm && editingTransaction != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus transaksi ini?") },
            text = { Text("Saldo dompet akan otomatis disesuaikan kembali.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(editingTransaction.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.expense)
                ) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") } }
        )
    }
}

@Composable
fun GlassPillSelectChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    accent: Color = SakuKuThemeTokens.colors.accentBlue
) {
    val colors = SakuKuThemeTokens.colors
    val bg = if (selected) accent.copy(alpha = if (colors.isDark) 0.24f else 0.16f)
    else Color.White.copy(alpha = if (colors.isDark) 0.08f else 0.50f)
    val rim = if (selected) accent.copy(alpha = 0.72f) else colors.glassRimTop.copy(alpha = 0.26f)
    val textColor = if (selected) accent else colors.textPrimary

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(BorderStroke(1.dp, rim), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun SheetGlassIconBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    tint: Color,
    onClick: () -> Unit
) {
    val colors = SakuKuThemeTokens.colors
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = if (colors.isDark) 0.10f else 0.55f))
            .border(BorderStroke(1.dp, colors.glassRimTop.copy(alpha = 0.28f)), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}
