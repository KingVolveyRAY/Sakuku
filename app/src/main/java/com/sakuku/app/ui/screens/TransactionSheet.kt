package com.sakuku.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sakuku.app.data.local.QuickPresetEntity
import com.sakuku.app.data.local.TransactionEntity
import com.sakuku.app.data.local.TransactionType
import com.sakuku.app.domain.MoneyFormatter
import com.sakuku.app.ui.MainUiState
import com.sakuku.app.ui.components.IconCatalog
import com.sakuku.app.ui.components.LiquidGlassCard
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeWallets = remember(state.walletsWithBalance) {
        state.walletsWithBalance.filter { !it.wallet.isArchived }.map { it.wallet }
    }

    val defaultWalletId = editingTransaction?.walletId
        ?: initialPreset?.walletId
        ?: state.preferences.lastWalletId?.takeIf { id -> activeWallets.any { it.id == id } }
        ?: activeWallets.firstOrNull()?.id

    var selectedType by remember {
        mutableStateOf(
            editingTransaction?.type
                ?: initialPreset?.type
                ?: TransactionType.EXPENSE
        )
    }
    var amountDigits by remember {
        mutableStateOf(
            editingTransaction?.amount?.toString()
                ?: initialPreset?.amount?.toString()
                ?: ""
        )
    }
    var selectedWalletId by remember { mutableStateOf(defaultWalletId) }
    var selectedTargetWalletId by remember {
        mutableStateOf(
            editingTransaction?.targetWalletId
                ?: activeWallets.firstOrNull { it.id != defaultWalletId }?.id
        )
    }
    var selectedCategoryId by remember {
        mutableStateOf(
            editingTransaction?.categoryId
                ?: initialPreset?.categoryId
                ?: state.categories.firstOrNull { it.type == selectedType }?.id
        )
    }
    var note by remember {
        mutableStateOf(editingTransaction?.note ?: initialPreset?.note ?: "")
    }
    var occurredAt by remember {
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface.copy(alpha = 0.94f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SakuKuSpacing.md)
                .padding(bottom = SakuKuSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(SakuKuSpacing.md)
        ) {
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
                if (editingTransaction != null) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.defaultMinSize(
                            minWidth = SakuKuSpacing.minTouch,
                            minHeight = SakuKuSpacing.minTouch
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Hapus transaksi",
                            tint = colors.expense
                        )
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val options = listOf(
                    TransactionType.EXPENSE to "Keluar",
                    TransactionType.INCOME to "Masuk",
                    TransactionType.TRANSFER to "Transfer"
                )
                options.forEachIndexed { idx, (type, label) ->
                    SegmentedButton(
                        selected = selectedType == type,
                        onClick = {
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
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = options.size),
                        modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                    ) {
                        Text(label)
                    }
                }
            }

            if (editingTransaction == null && state.quickPresets.isNotEmpty() && selectedType != TransactionType.TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Isi Cepat dari Template",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.quickPresets, key = { it.id }) { preset ->
                            LiquidGlassCard(
                                onClick = {
                                    selectedType = preset.type
                                    amountDigits = preset.amount.toString()
                                    selectedCategoryId = preset.categoryId
                                    if (activeWallets.any { it.id == preset.walletId }) {
                                        selectedWalletId = preset.walletId
                                    }
                                    note = preset.note
                                    errorField = null
                                    errorMessage = null
                                },
                                shape = RoundedCornerShape(SakuKuRadius.chip),
                                animateEntrance = false,
                                modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.FlashOn,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${preset.title} · ${MoneyFormatter.formatRupiah(preset.amount)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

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
                    shape = RoundedCornerShape(SakuKuRadius.input),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10_000L to "+10rb", 25_000L to "+25rb", 50_000L to "+50rb", 100_000L to "+100rb").forEach { (delta, label) ->
                        OutlinedButton(
                            onClick = {
                                val current = amountDigits.toLongOrNull() ?: 0L
                                amountDigits = (current + delta).coerceAtMost(999_999_999_999L).toString()
                                if (errorField == "amount") {
                                    errorField = null
                                    errorMessage = null
                                }
                            },
                            shape = RoundedCornerShape(SakuKuRadius.chip),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (selectedType == TransactionType.TRANSFER) "Dari Dompet" else "Dompet",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(activeWallets, key = { it.id }) { wallet ->
                        FilterChip(
                            selected = selectedWalletId == wallet.id,
                            onClick = {
                                selectedWalletId = wallet.id
                                if (errorField == "wallet" || errorField == "targetWallet") {
                                    errorField = null
                                    errorMessage = null
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = IconCatalog.resolve(wallet.iconKey),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(wallet.name) },
                            modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.primarySoft,
                                selectedLabelColor = colors.primary
                            )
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
                            FilterChip(
                                selected = selectedTargetWalletId == wallet.id,
                                onClick = {
                                    selectedTargetWalletId = wallet.id
                                    if (errorField == "targetWallet") {
                                        errorField = null
                                        errorMessage = null
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = IconCatalog.resolve(wallet.iconKey),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(wallet.name) },
                                modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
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
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = {
                                    selectedCategoryId = cat.id
                                    if (errorField == "category") {
                                        errorField = null
                                        errorMessage = null
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = IconCatalog.resolve(cat.iconKey),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(cat.name) },
                                modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.primarySoft,
                                    selectedLabelColor = colors.primary
                                )
                            )
                        }
                    }
                    if (errorField == "category" && errorMessage != null) {
                        Text(text = errorMessage!!, style = MaterialTheme.typography.bodySmall, color = colors.expense)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SakuKuSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(SakuKuRadius.input),
                    modifier = Modifier.defaultMinSize(minHeight = SakuKuSpacing.minTouch)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(formattedDate)
                }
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
                shape = RoundedCornerShape(SakuKuRadius.input),
                modifier = Modifier.fillMaxWidth()
            )

            if (errorField == "general" && errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.expense
                )
            }

            Button(
                onClick = {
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
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                shape = RoundedCornerShape(SakuKuRadius.input),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = if (editingTransaction == null) "Simpan Transaksi" else "Simpan Perubahan",
                    style = MaterialTheme.typography.labelLarge
                )
            }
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
                ) {
                    Text("Pilih")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Batal")
                }
            }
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
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Batal")
                }
            }
        )
    }
}
